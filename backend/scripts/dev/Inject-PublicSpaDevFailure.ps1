<#
.SYNOPSIS
  Controlled local failure injection helpers for Public SPA drills (V-001–V-003 restore paths).

.DESCRIPTION
  Stops or starts individual Compose services and optionally the host-run backend process
  without destroying named volumes. Also clears local Redis rate-limit keys (V-006).
  Scanner/CAPTCHA/validation/offline drills are configuration or SPA-side; see
  IkalFoodsSPA/docs/controlled/local-development/LOCAL_FAILURE_INJECTION.md (V-001–V-010).

  Scope: fake/resettable local development only (Compose project ikal-ops-local).
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet(
        'ShowHealth',
        'StopBackend',
        'StopDatabase',
        'StartDatabase',
        'StopObjectStorage',
        'StartObjectStorage',
        'RestoreInfrastructure',
        'ClearRateLimitKeys'
    )]
    [string]$Scenario,

    [string]$EnvironmentFile = '.env.dev',

    [int]$BackendPort = 0
)

$ErrorActionPreference = 'Stop'
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$environmentPath = Join-Path $backendRoot $EnvironmentFile

function Get-DevEnvMap {
    $map = @{}
    if (-not (Test-Path -LiteralPath $environmentPath -PathType Leaf)) {
        return $map
    }
    foreach ($line in Get-Content -LiteralPath $environmentPath) {
        $trimmed = $line.Trim()
        if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
        $parts = $trimmed.Split('=', 2)
        if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z][A-Z0-9_]*$') {
            throw "Invalid environment entry in $EnvironmentFile"
        }
        $map[$parts[0]] = $parts[1]
    }
    return $map
}

function Invoke-Compose {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$ComposeArgs
    )
    Push-Location $backendRoot
    try {
        & docker compose --env-file $EnvironmentFile --profile object-storage @ComposeArgs
        if ($LASTEXITCODE -ne 0) {
            throw "docker compose $($ComposeArgs -join ' ') failed with exit code $LASTEXITCODE."
        }
    } finally {
        Pop-Location
    }
}

function Get-BackendListenPort {
    if ($BackendPort -gt 0) { return $BackendPort }
    $envMap = Get-DevEnvMap
    if ($envMap.ContainsKey('SERVER_PORT') -and $envMap['SERVER_PORT'] -match '^\d+$') {
        return [int]$envMap['SERVER_PORT']
    }
    return 8080
}

function Show-BackendHealth {
    $port = Get-BackendListenPort
    foreach ($path in @('/actuator/health', '/actuator/health/readiness')) {
        $uri = "http://127.0.0.1:${port}${path}"
        try {
            $response = Invoke-WebRequest -Uri $uri -UseBasicParsing -TimeoutSec 5
            Write-Output ("{0} -> HTTP {1} {2}" -f $uri, [int]$response.StatusCode, $response.Content)
        } catch {
            $status = $null
            if ($_.Exception.Response) {
                $status = [int]$_.Exception.Response.StatusCode
            }
            if ($null -ne $status) {
                Write-Output ("{0} -> HTTP {1} (failure body suppressed)" -f $uri, $status)
            } else {
                Write-Output ("{0} -> unreachable: {1}" -f $uri, $_.Exception.Message)
            }
        }
    }
}

function Stop-BackendListener {
    $port = Get-BackendListenPort
    $pids = @()

    try {
        $connections = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        if ($connections) {
            $pids = @($connections | Select-Object -ExpandProperty OwningProcess -Unique)
        }
    } catch {
        # Fallback below for hosts without the NetTCP module path.
    }

    if (-not $pids -or $pids.Count -eq 0) {
        $listeners = netstat -ano | Select-String -Pattern (":$port\s+.*LISTENING\s+(\d+)\s*$")
        foreach ($match in $listeners) {
            if ($match.Line -match '\s(\d+)\s*$') {
                $pids += [int]$Matches[1]
            }
        }
        $pids = @($pids | Select-Object -Unique)
    }

    if (-not $pids -or $pids.Count -eq 0) {
        Write-Output "No process is listening on port $port (backend already stopped?)."
        return
    }

    foreach ($processId in $pids) {
        $proc = Get-Process -Id $processId -ErrorAction SilentlyContinue
        if (-not $proc) { continue }
        Write-Output ("Stopping PID {0} ({1}) on port {2}..." -f $processId, $proc.ProcessName, $port)
        Stop-Process -Id $processId -Force
    }
    Write-Output "Backend listener on port $port was signaled to stop. SPA may remain running."
}

function Wait-ComposeServiceHealthy {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ServiceName,
        [int]$TimeoutSeconds = 90
    )
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        Push-Location $backendRoot
        try {
            $json = & docker compose --env-file $EnvironmentFile --profile object-storage ps --format json $ServiceName 2>$null
        } finally {
            Pop-Location
        }
        if ($LASTEXITCODE -eq 0 -and $json) {
            $rows = $json | ConvertFrom-Json
            if ($rows -isnot [System.Array]) { $rows = @($rows) }
            foreach ($row in $rows) {
                $health = [string]$row.Health
                $state = [string]$row.State
                if ($health -eq 'healthy' -or ($state -eq 'running' -and [string]::IsNullOrWhiteSpace($health))) {
                    Write-Output ("Service '{0}' is ready (State={1}, Health={2})." -f $ServiceName, $state, $health)
                    return
                }
            }
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    throw "Timed out waiting for Compose service '$ServiceName' to become healthy."
}

switch ($Scenario) {
    'ShowHealth' {
        Show-BackendHealth
    }
    'StopBackend' {
        Stop-BackendListener
    }
    'StopDatabase' {
        Invoke-Compose -ComposeArgs @('stop', 'postgres')
        Write-Output 'PostgreSQL stopped; named volume preserved. Expect backend readiness failure (V-002).'
        Show-BackendHealth
    }
    'StartDatabase' {
        Invoke-Compose -ComposeArgs @('start', 'postgres')
        Wait-ComposeServiceHealthy -ServiceName 'postgres'
        Write-Output 'PostgreSQL started. Re-check /actuator/health when the backend reconnects.'
        Show-BackendHealth
    }
    'StopObjectStorage' {
        Invoke-Compose -ComposeArgs @('stop', 'object-storage')
        Write-Output 'Object storage stopped; named volume preserved. Use during CV upload (V-003).'
    }
    'StartObjectStorage' {
        Invoke-Compose -ComposeArgs @('start', 'object-storage')
        Wait-ComposeServiceHealthy -ServiceName 'object-storage'
        Write-Output 'Object storage started. Run object-storage-init if bucket checks fail.'
    }
    'RestoreInfrastructure' {
        Invoke-Compose -ComposeArgs @('up', '-d', '--wait', 'postgres', 'redis', 'object-storage')
        Invoke-Compose -ComposeArgs @('run', '--rm', '--no-deps', 'object-storage-init')
        Write-Output 'Infrastructure restored; persistent development data was preserved.'
        Show-BackendHealth
    }
    'ClearRateLimitKeys' {
        # Local Compose Redis only — never flush shared instances.
        $container = 'ikal-ops-redis'
        $running = docker ps --filter "name=^/${container}$" --filter 'status=running' --format '{{.Names}}'
        if (-not $running) {
            # Host-mapped name without leading slash patterns on some Docker Desktop versions.
            $running = docker ps --filter "name=$container" --filter 'status=running' --format '{{.Names}}' |
                Select-Object -First 1
        }
        if (-not $running) {
            throw "Local Redis container '$container' is not running. Start infrastructure first."
        }
        $keys = & docker exec $container redis-cli --scan --pattern 'ikal:rate-limit:*'
        if ($LASTEXITCODE -ne 0) {
            throw 'redis-cli scan failed inside the local Redis container.'
        }
        $keyList = @($keys | Where-Object { $_ -and $_.Trim() })
        if ($keyList.Count -eq 0) {
            Write-Output 'No ikal:rate-limit:* keys found on local Redis.'
            return
        }
        foreach ($key in $keyList) {
            & docker exec $container redis-cli DEL $key | Out-Null
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to delete rate-limit key (name redacted from output for safety)."
            }
        }
        Write-Output ("Deleted {0} local rate-limit key(s) matching ikal:rate-limit:*." -f $keyList.Count)
    }
}
