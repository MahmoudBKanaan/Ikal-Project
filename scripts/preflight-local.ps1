[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$workspaceRoot = Split-Path -Parent $PSScriptRoot
$script:failures = 0
$script:warnings = 0

function Write-Check {
    param(
        [ValidateSet('PASS', 'WARN', 'FAIL')][string]$State,
        [string]$Message
    )
    if ($State -eq 'FAIL') { $script:failures++ }
    if ($State -eq 'WARN') { $script:warnings++ }
    Write-Output ("[{0}] {1}" -f $State, $Message)
}

function Test-CommandAvailable {
    param([string]$Name)
    if (Get-Command $Name -ErrorAction SilentlyContinue) {
        Write-Check PASS "Tool available: $Name"
        return
    }
    Write-Check FAIL "Missing tool: $Name"
}

function Test-RequiredFile {
    param([string]$RelativePath, [string]$Purpose)
    $path = Join-Path $workspaceRoot $RelativePath
    if (Test-Path -LiteralPath $path -PathType Leaf) {
        Write-Check PASS "${Purpose}: $RelativePath"
        return
    }
    Write-Check FAIL "Missing ${Purpose}: $RelativePath"
}

function Get-PortListeners {
    param([int]$Port)
    @(Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
}

function Test-Port {
    param(
        [int]$Port,
        [string]$Service,
        [string[]]$ExpectedProcesses,
        [string]$ExpectedContainer = '',
        [switch]$Conditional
    )

    $listeners = Get-PortListeners $Port
    if ($listeners.Count -eq 0) {
        $suffix = if ($Conditional) { ' (conditional)' } else { '' }
        Write-Check PASS "Port $Port is free for $Service$suffix"
        return
    }

    if ($ExpectedContainer -and (Get-Command docker -ErrorAction SilentlyContinue)) {
        try {
            $containerState = docker inspect --format '{{.State.Status}}|{{if .State.Health}}{{.State.Health.Status}}{{end}}' $ExpectedContainer 2>$null
            if ($LASTEXITCODE -eq 0 -and $containerState -match '^running\|(healthy)?$') {
                Write-Check PASS "Port $Port is occupied by expected container $ExpectedContainer ($containerState)"
                return
            }
        } catch { }
    }

    $processNames = @()
    foreach ($listener in $listeners) {
        $process = Get-Process -Id $listener.OwningProcess -ErrorAction SilentlyContinue
        if ($process) { $processNames += $process.ProcessName }
    }
    $matching = @($processNames | Where-Object { $_ -in $ExpectedProcesses })
    if ($matching.Count -gt 0) {
        Write-Check PASS "Port $Port is occupied by expected $Service process: $($matching -join ', ')"
        return
    }

    Write-Check FAIL "Port $Port required by $Service is occupied unexpectedly (processes: $($processNames -join ', '))"
}

Write-Output 'Ikal Local Development Preflight'
Write-Output 'Workspace: <repository-root>'

$gitOk = [bool](Get-Command git -ErrorAction SilentlyContinue)
$javaOk = [bool](Get-Command java -ErrorAction SilentlyContinue)
$nodeOk = [bool](Get-Command node -ErrorAction SilentlyContinue)
$pnpmOk = [bool](Get-Command pnpm -ErrorAction SilentlyContinue)
$dockerOk = [bool](Get-Command docker -ErrorAction SilentlyContinue)
Test-CommandAvailable git
Test-CommandAvailable java
Test-CommandAvailable node
Test-CommandAvailable pnpm
Test-CommandAvailable docker

if ($javaOk) {
    $javaText = (cmd /d /c "java -version 2>&1" | Out-String)
    if ($javaText -match 'version "21\.') {
        Write-Check PASS 'Java on PATH is version 21'
    } else {
        Write-Check WARN 'Java on PATH is not version 21; Maven Wrapper verification determines backend usability'
    }
}

$wrapper = Join-Path $workspaceRoot 'backend\mvnw.cmd'
if (Test-Path -LiteralPath $wrapper -PathType Leaf) {
    try {
        Push-Location (Join-Path $workspaceRoot 'backend')
        $wrapperText = (& $wrapper --version 2>&1 | Out-String)
        if ($LASTEXITCODE -eq 0 -and $wrapperText -match 'Apache Maven 3\.9\.10' -and $wrapperText -match 'Java version: 21\.') {
            Write-Check PASS 'Maven Wrapper 3.9.10 runs with Java 21'
        } else {
            Write-Check FAIL 'Maven Wrapper must run as Maven 3.9.10 with Java 21'
        }
    } catch {
        Write-Check FAIL "Maven Wrapper unavailable: $($_.Exception.Message)"
    } finally {
        Pop-Location
    }
} else {
    Write-Check FAIL 'Missing backend/mvnw.cmd'
}

if ($nodeOk) {
    $nodeVersion = (& node --version).Trim()
    if ($nodeVersion -eq 'v24.14.0') {
        Write-Check PASS 'Node.js matches the existing frontend pin (24.14.0)'
    } else {
        Write-Check WARN "Node.js is $nodeVersion; existing frontend pin is 24.14.0"
    }
}
if ($pnpmOk) {
    $pnpmVersion = (& pnpm --version).Trim()
    if ($pnpmVersion -eq '11.9.0') { Write-Check PASS 'pnpm matches pin 11.9.0' }
    else { Write-Check WARN "pnpm is $pnpmVersion; existing frontend pin is 11.9.0" }
}

if ($dockerOk) {
    try {
        $null = docker info --format '{{.ServerVersion}}' 2>$null
        if ($LASTEXITCODE -eq 0) { Write-Check PASS 'Docker daemon is available' }
        else { Write-Check FAIL 'Docker CLI is installed but the daemon is unavailable' }
    } catch {
        Write-Check FAIL 'Docker CLI is installed but the daemon is unavailable'
    }
    try {
        $composeText = (docker compose version 2>&1 | Out-String)
        if ($LASTEXITCODE -eq 0) { Write-Check PASS "Docker Compose is available: $($composeText.Trim())" }
        else { Write-Check FAIL 'Docker Compose is unavailable' }
    } catch { Write-Check FAIL 'Docker Compose is unavailable' }
}

Test-RequiredFile 'IkalFoodsSPA\.env.example' 'Public SPA environment template'
Test-RequiredFile 'IkalFoodsSPA\.env.local' 'Public SPA local environment file'
Test-RequiredFile 'backend\.env.dev.example' 'Backend dev environment template'
Test-RequiredFile 'backend\.env.dev' 'Backend dev local environment file'

Test-Port 5433 'PostgreSQL dev' @('com.docker.backend', 'wslrelay') 'ikal-ops-postgres-dev'
Test-Port 6380 'Redis dev' @('com.docker.backend', 'wslrelay') 'ikal-ops-redis-dev'
Test-Port 8080 'backend dev' @('java')
Test-Port 6001 'Public SPA' @('node')
Test-Port 6002 'Management SPA / IFM' @('node') -Conditional
Test-Port 10000 'object-storage API' @('com.docker.backend', 'wslrelay') 'ikal-ops-object-storage' -Conditional
Test-Port 10001 'object-storage console' @('com.docker.backend', 'wslrelay') 'ikal-ops-object-storage' -Conditional
Test-Port 18080 'development OIDC' @('java', 'node', 'com.docker.backend', 'wslrelay') -Conditional

Write-Output "`nSummary: $script:failures failure(s), $script:warnings warning(s)"
if ($script:failures -gt 0) { exit 1 }
exit 0
