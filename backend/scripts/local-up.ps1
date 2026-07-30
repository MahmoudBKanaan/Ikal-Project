. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    Start-LocalPostgresAndRedis
}

Write-Host "Local PostgreSQL and Redis are starting."
Write-Host "PostgreSQL: $env:DB_HOST`:$env:DB_PORT/$env:DB_NAME"
Write-Host "Redis: localhost:6379"
