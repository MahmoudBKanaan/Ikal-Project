. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    Assert-DockerAvailable

    $redisContainer = docker ps --filter "name=edrak-ops-redis" --filter "status=running" --format "{{.Names}}"
    if (-not $redisContainer) {
        Write-Host "Starting local Redis..."
        docker compose up -d redis
    }

    Write-Host "Verifying Redis connection at $env:REDIS_HOST`:$env:REDIS_PORT..."
    Assert-RedisAvailable

    $response = docker exec edrak-ops-redis redis-cli ping
    if ($response -ne "PONG") {
        throw "Redis ping returned '$response' instead of PONG."
    }

    Write-Host "Redis connection verified: $response"
}