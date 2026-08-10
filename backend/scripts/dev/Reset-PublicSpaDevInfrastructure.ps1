[CmdletBinding()]
param(
    [switch]$ConfirmReset
)

$ErrorActionPreference = 'Stop'
if (-not $ConfirmReset) {
    throw 'Reset deletes the persistent fake development database/cache/object-storage volumes. Re-run with -ConfirmReset.'
}

$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Push-Location $backendRoot
try {
    $composeModel = docker compose --env-file .env.dev --profile object-storage config --format json |
        ConvertFrom-Json
    if ($LASTEXITCODE -ne 0 -or $composeModel.name -ne 'ikal-ops-local') {
        throw 'Refusing reset because the resolved Compose project is not ikal-ops-local.'
    }
    docker compose --env-file .env.dev --profile object-storage down --volumes --remove-orphans
    if ($LASTEXITCODE -ne 0) { throw 'Docker Compose reset failed.' }
} finally {
    Pop-Location
}

& (Join-Path $PSScriptRoot 'Start-PublicSpaDevInfrastructure.ps1')

Write-Output 'Persistent fake development infrastructure was reset and restarted.'
