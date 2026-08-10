[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$composeFile = Join-Path $backendRoot "docker-compose.dev-ephemeral.yml"

docker compose --project-directory $backendRoot -f $composeFile down --remove-orphans
if ($LASTEXITCODE -ne 0) {
    throw "Could not remove the ephemeral Dev services."
}

Write-Host "Ephemeral Dev PostgreSQL and Redis data have been destroyed."
