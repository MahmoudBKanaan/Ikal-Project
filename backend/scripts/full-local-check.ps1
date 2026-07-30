. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    Assert-DockerAvailable

    Write-Host "Starting local PostgreSQL and Redis..."
    Start-LocalPostgresAndRedis

    Write-Host "Waiting for PostgreSQL to accept connections..."
    $deadline = (Get-Date).AddMinutes(2)
    do {
        docker exec ikal-ops-postgres pg_isready -U $env:DB_USER -d $env:DB_NAME | Out-Null
        if ($LASTEXITCODE -eq 0) {
            break
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    if ($LASTEXITCODE -ne 0) {
        throw "PostgreSQL did not become ready before the timeout."
    }

    Write-Host "Waiting for Redis to accept connections..."
    Assert-RedisAvailable

    Write-Host "Running Flyway migration..."
    .\mvnw.cmd flyway:migrate
    Assert-LastCommandSucceeded "Flyway migration failed."

    Write-Host "Running Flyway validation..."
    .\mvnw.cmd flyway:validate
    Assert-LastCommandSucceeded "Flyway validation failed."

    Write-Host "Running Maven tests..."
    .\mvnw.cmd test "-Dspring.profiles.active=test"
    Assert-LastCommandSucceeded "Maven test failed."

    Write-Host "Running Maven verify..."
    .\mvnw.cmd verify "-Dspring.profiles.active=test"
    Assert-LastCommandSucceeded "Maven verify failed."

    Write-Host "Running Maven package..."
    .\mvnw.cmd package "-Dspring.profiles.active=test"
    Assert-LastCommandSucceeded "Maven package failed."

    $env:SPRING_PROFILES_ACTIVE = "local"
    Write-Host "Verifying Spring Boot starts locally..."
    Assert-SpringBootStarts
}

Write-Host "Full local check completed successfully."
