<#
.SYNOPSIS
  Y-005: One-command health summary for every local Public SPA service.

.DESCRIPTION
  Probes Docker Compose services (when available), host TCP ports, backend
  actuator readiness/health, optional public API smoke probes, and Public SPA HTTP.

.PARAMETER BackendOrigin
  Default http://127.0.0.1:8080

.PARAMETER SpaOrigin
  Default http://127.0.0.1:6001

.PARAMETER IfmOrigin
  Default http://127.0.0.1:6002 (optional component)

.PARAMETER BackendRoot
  Path to backend repo (default ../backend)

.PARAMETER Json
  Emit machine-readable JSON summary
#>
[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [string]$SpaOrigin = 'http://127.0.0.1:6001',
    [string]$IfmOrigin = 'http://127.0.0.1:6002',
    [string]$BackendRoot = '',
    [switch]$Json
)

$ErrorActionPreference = 'Continue'
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not $BackendRoot) {
    $candidate = Join-Path $spaRoot '..\backend'
    if (Test-Path -LiteralPath $candidate) {
        $BackendRoot = (Resolve-Path -LiteralPath $candidate).Path
    }
}

$results = [System.Collections.Generic.List[object]]::new()

function Add-Result {
    param(
        [string]$Name,
        [string]$Status,
        [string]$Detail = ''
    )
    $results.Add([pscustomobject]@{
            Name   = $Name
            Status = $Status
            Detail = $Detail
        }) | Out-Null
}

function Test-TcpPort {
    param([string]$HostName, [int]$Port, [int]$TimeoutMs = 800)
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $async = $client.BeginConnect($HostName, $Port, $null, $null)
        $ok = $async.AsyncWaitHandle.WaitOne($TimeoutMs, $false)
        if (-not $ok) {
            $client.Close()
            return $false
        }
        $client.EndConnect($async)
        $client.Close()
        return $true
    }
    catch {
        return $false
    }
}

function ConvertTo-HttpBodyText {
    param($Content)
    if ($null -eq $Content) { return '' }
    if ($Content -is [byte[]]) {
        return [System.Text.Encoding]::UTF8.GetString($Content)
    }
    if ($Content -is [System.Array] -and $Content.Length -gt 0 -and $Content[0] -is [byte]) {
        return [System.Text.Encoding]::UTF8.GetString([byte[]]$Content)
    }
    return [string]$Content
}

function Test-Http {
    param([string]$Uri, [int]$TimeoutSec = 5)
    try {
        $response = Invoke-WebRequest -Uri $Uri -UseBasicParsing -TimeoutSec $TimeoutSec
        $bodyText = ConvertTo-HttpBodyText -Content $response.Content
        return @{ Ok = $true; Code = [int]$response.StatusCode; Body = $bodyText }
    }
    catch {
        $code = $null
        if ($_.Exception.Response) {
            $code = [int]$_.Exception.Response.StatusCode
        }
        return @{ Ok = $false; Code = $code; Body = $_.Exception.Message }
    }
}

# --- Docker ---
try {
    $docker = & docker version --format '{{.Server.Version}}' 2>$null
    if ($LASTEXITCODE -eq 0 -and $docker) {
        Add-Result -Name 'Docker engine' -Status 'UP' -Detail "server $docker"
    }
    else {
        Add-Result -Name 'Docker engine' -Status 'DOWN' -Detail 'docker version failed'
    }
}
catch {
    Add-Result -Name 'Docker engine' -Status 'DOWN' -Detail $_.Exception.Message
}

# --- Compose services (best-effort) ---
$composeServices = @(
    @{ Name = 'PostgreSQL container'; Filter = 'ikal-ops-postgres' },
    @{ Name = 'Redis container'; Filter = 'ikal-ops-redis' },
    @{ Name = 'MinIO container'; Filter = 'object-storage'; Match = 'object' }
)

foreach ($svc in $composeServices) {
    try {
        $names = @(docker ps --format '{{.Names}}' 2>$null)
        $hit = $names | Where-Object { $_ -match $svc.Filter -or ($svc.Match -and $_ -match $svc.Match) }
        if ($hit) {
            Add-Result -Name $svc.Name -Status 'UP' -Detail ($hit -join ', ')
        }
        else {
            Add-Result -Name $svc.Name -Status 'DOWN' -Detail 'no matching running container'
        }
    }
    catch {
        Add-Result -Name $svc.Name -Status 'UNKNOWN' -Detail $_.Exception.Message
    }
}

# --- Host ports ---
$portChecks = @(
    @{ Name = 'Port Postgres 5433'; Port = 5433 },
    @{ Name = 'Port Redis 6380'; Port = 6380 },
    @{ Name = 'Port MinIO 10000'; Port = 10000 },
    @{ Name = 'Port Backend 8080'; Port = 8080 },
    @{ Name = 'Port Public SPA 6001'; Port = 6001 },
    @{ Name = 'Port IFM 6002'; Port = 6002 }
)

foreach ($p in $portChecks) {
    if (Test-TcpPort -HostName '127.0.0.1' -Port $p.Port) {
        Add-Result -Name $p.Name -Status 'UP' -Detail "127.0.0.1:$($p.Port) accepting TCP"
    }
    else {
        $status = if ($p.Port -eq 6002) { 'OPTIONAL_DOWN' } else { 'DOWN' }
        Add-Result -Name $p.Name -Status $status -Detail "127.0.0.1:$($p.Port) not listening"
    }
}

# --- Backend actuator ---
$healthUri = $BackendOrigin.TrimEnd('/') + '/actuator/health'
$readyUri = $BackendOrigin.TrimEnd('/') + '/actuator/health/readiness'
$h = Test-Http -Uri $healthUri
if ($h.Ok -and $h.Body -match '"status"\s*:\s*"UP"') {
    Add-Result -Name 'Backend /actuator/health' -Status 'UP' -Detail "HTTP $($h.Code)"
}
elseif ($h.Code) {
    Add-Result -Name 'Backend /actuator/health' -Status 'DOWN' -Detail "HTTP $($h.Code)"
}
else {
    Add-Result -Name 'Backend /actuator/health' -Status 'DOWN' -Detail $h.Body
}

$r = Test-Http -Uri $readyUri
if ($r.Ok -and $r.Body -match '"status"\s*:\s*"UP"') {
    Add-Result -Name 'Backend readiness' -Status 'UP' -Detail "HTTP $($r.Code)"
}
elseif ($r.Code) {
    Add-Result -Name 'Backend readiness' -Status 'DOWN' -Detail "HTTP $($r.Code)"
}
else {
    Add-Result -Name 'Backend readiness' -Status 'DOWN' -Detail $r.Body
}

# --- Public API sample ---
$pageUri = $BackendOrigin.TrimEnd('/') + '/api/v1/public/pages/home'
$p = Test-Http -Uri $pageUri
if ($p.Ok -and $p.Body -match '"success"\s*:\s*true') {
    Add-Result -Name 'Public API GET /pages/home' -Status 'UP' -Detail "HTTP $($p.Code)"
}
elseif ($p.Code) {
    Add-Result -Name 'Public API GET /pages/home' -Status 'DOWN' -Detail "HTTP $($p.Code)"
}
else {
    Add-Result -Name 'Public API GET /pages/home' -Status 'DOWN' -Detail $p.Body
}

# --- SPA / IFM HTTP ---
$spa = Test-Http -Uri ($SpaOrigin.TrimEnd('/') + '/')
if ($spa.Ok) {
    Add-Result -Name 'Public SPA HTTP' -Status 'UP' -Detail "HTTP $($spa.Code) $SpaOrigin"
}
else {
    Add-Result -Name 'Public SPA HTTP' -Status 'DOWN' -Detail $(if ($spa.Code) { "HTTP $($spa.Code)" } else { $spa.Body })
}

$ifm = Test-Http -Uri ($IfmOrigin.TrimEnd('/') + '/')
if ($ifm.Ok) {
    Add-Result -Name 'IFM HTTP' -Status 'UP' -Detail "HTTP $($ifm.Code) $IfmOrigin"
}
else {
    Add-Result -Name 'IFM HTTP' -Status 'OPTIONAL_DOWN' -Detail 'not required for anonymous Public SPA'
}

# --- Output ---
if ($Json) {
    $results | ConvertTo-Json -Depth 4
}
else {
    Write-Host ''
    Write-Host '=== Public SPA local health (Y-005) ===' -ForegroundColor Cyan
    Write-Host ("{0,-36} {1,-14} {2}" -f 'Service', 'Status', 'Detail')
    Write-Host ('-' * 90)
    foreach ($row in $results) {
        $color = switch ($row.Status) {
            'UP' { 'Green' }
            'OPTIONAL_DOWN' { 'DarkYellow' }
            'UNKNOWN' { 'DarkYellow' }
            default { 'Red' }
        }
        Write-Host ("{0,-36} {1,-14} {2}" -f $row.Name, $row.Status, $row.Detail) -ForegroundColor $color
    }
    Write-Host ''
}

$blockingDown = @($results | Where-Object {
        $_.Status -eq 'DOWN' -and $_.Name -notmatch 'IFM|6002'
    })

if ($blockingDown.Count -gt 0) {
    Write-Host "HEALTH: DEGRADED ($($blockingDown.Count) required check(s) DOWN)" -ForegroundColor Red
    if (-not $Json) {
        Write-Host 'See LOCAL_SETUP_GUIDE.md / OPERATOR_LOCAL_RUNBOOK.md §6' -ForegroundColor DarkYellow
    }
    exit 1
}

Write-Host 'HEALTH: OK (required services UP; IFM optional)' -ForegroundColor Green
exit 0
