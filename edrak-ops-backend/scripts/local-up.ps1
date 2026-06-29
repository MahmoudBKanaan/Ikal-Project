. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    Assert-DockerAvailable
    docker compose -f docker/docker-compose.local.yml up -d
}

Write-Host "Local PostgreSQL and Redis are starting."
Write-Host "PostgreSQL: $env:DB_HOST`:$env:DB_PORT/$env:DB_NAME"
Write-Host "Redis: localhost:6379"
