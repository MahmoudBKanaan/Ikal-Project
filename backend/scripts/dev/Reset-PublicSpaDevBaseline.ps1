[CmdletBinding()]
param(
    [switch]$ConfirmReset
)

$ErrorActionPreference = 'Stop'
if (-not $ConfirmReset) {
    throw 'This deletes and recreates all fake Public SPA development data. Re-run with -ConfirmReset.'
}

$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$environmentPath = Join-Path $backendRoot '.env.dev'
if (-not (Test-Path -LiteralPath $environmentPath -PathType Leaf)) {
    throw "Backend environment file not found: $environmentPath"
}

foreach ($line in Get-Content -LiteralPath $environmentPath) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
    $parts = $trimmed.Split('=', 2)
    if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z][A-Z0-9_]*$') {
        throw 'Invalid entry in backend/.env.dev.'
    }
    Set-Item -LiteralPath ('Env:' + $parts[0]) -Value $parts[1]
}

$serverPort = [int]$env:SERVER_PORT
$backendProcessIds = Get-NetTCPConnection -LocalPort $serverPort -State Listen -ErrorAction SilentlyContinue |
    Select-Object -ExpandProperty OwningProcess -Unique
foreach ($backendProcessId in $backendProcessIds) {
    $process = Get-Process -Id $backendProcessId -ErrorAction Stop
    if ($process.ProcessName -notin @('java', 'javaw')) {
        throw "Port $serverPort is owned by unexpected process $($process.ProcessName) ($($process.Id)); refusing to stop it."
    }
    Stop-Process -Id $process.Id -Force
    Write-Output "Stopped backend process $($process.Id) before the clean reset."
}

& (Join-Path $PSScriptRoot 'Reset-PublicSpaDevInfrastructure.ps1') -ConfirmReset

Push-Location $backendRoot
try {
    & .\mvnw.cmd flyway:migrate
    if ($LASTEXITCODE -ne 0) { throw 'Flyway migration failed during baseline reset.' }
} finally {
    Pop-Location
}

& (Join-Path $PSScriptRoot 'Seed-DevDataset.ps1')

Write-Output 'Public SPA development baseline reset completed.'
Write-Output 'Start the backend with scripts/dev/Start-PublicSpaDevBackend.ps1, then run scripts/dev/Smoke-PublicSpaBackend.ps1.'
