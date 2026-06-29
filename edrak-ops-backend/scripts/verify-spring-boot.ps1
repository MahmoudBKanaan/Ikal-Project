. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    Assert-DockerAvailable

    $postgresContainer = docker ps --filter "name=edrak-ops-postgres" --filter "status=running" --format "{{.Names}}"
    if (-not $postgresContainer) {
        Write-Host "Starting local PostgreSQL and Redis..."
        docker compose up -d postgres redis
    }

    Write-Host "Waiting for PostgreSQL to accept connections..."
    $deadline = (Get-Date).AddMinutes(2)
    do {
        docker exec edrak-ops-postgres pg_isready -U $env:DB_USER -d $env:DB_NAME | Out-Null
        if ($LASTEXITCODE -eq 0) {
            break
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    if ($LASTEXITCODE -ne 0) {
        throw "PostgreSQL did not become ready before the timeout."
    }

    Assert-RedisAvailable

    Write-Host "Packaging application for local startup verification..."
    .\mvnw.cmd -q -DskipTests package

    Write-Host "Verifying Spring Boot starts with profile '$env:SPRING_PROFILES_ACTIVE'..."
    Assert-SpringBootStarts

    Write-Host "Spring Boot local startup verified."
}