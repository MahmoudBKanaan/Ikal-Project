[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Push-Location $backendRoot
try {
    docker compose --env-file .env.dev --profile object-storage down --remove-orphans
    if ($LASTEXITCODE -ne 0) { throw 'Local infrastructure shutdown failed.' }
} finally {
    Pop-Location
}

Write-Output 'Local infrastructure is stopped; persistent development data was preserved.'
