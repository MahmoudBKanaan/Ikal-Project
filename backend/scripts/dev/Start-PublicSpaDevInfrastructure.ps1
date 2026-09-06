[CmdletBinding()]
param(
    [string]$ObjectStorageCorsAllowedOrigins = ''
)

$ErrorActionPreference = 'Stop'
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$environmentPath = Join-Path $backendRoot '.env.dev'
if (-not (Test-Path -LiteralPath $environmentPath -PathType Leaf)) {
    throw 'Missing backend/.env.dev. Copy .env.dev.example and keep the local file ignored.'
}

Push-Location $backendRoot
$previousObjectStorageCorsAllowedOrigins = $env:OBJECT_STORAGE_CORS_ALLOWED_ORIGINS
try {
    if ($ObjectStorageCorsAllowedOrigins) {
        $env:OBJECT_STORAGE_CORS_ALLOWED_ORIGINS = $ObjectStorageCorsAllowedOrigins
    }
    docker compose --env-file .env.dev --profile object-storage config --quiet
    if ($LASTEXITCODE -ne 0) { throw 'Docker Compose configuration validation failed.' }
    docker compose --env-file .env.dev --profile object-storage up -d --wait `
        postgres redis object-storage
    if ($LASTEXITCODE -ne 0) { throw 'Local infrastructure startup failed.' }
    docker compose --env-file .env.dev --profile object-storage run --rm --no-deps `
        object-storage-init
    if ($LASTEXITCODE -ne 0) { throw 'Private development bucket initialization failed.' }
} finally {
    Pop-Location
    if ($null -eq $previousObjectStorageCorsAllowedOrigins) {
        Remove-Item Env:OBJECT_STORAGE_CORS_ALLOWED_ORIGINS -ErrorAction SilentlyContinue
    } else {
        $env:OBJECT_STORAGE_CORS_ALLOWED_ORIGINS = $previousObjectStorageCorsAllowedOrigins
    }
}

Write-Output 'Local infrastructure is started; persistent development data was preserved.'
