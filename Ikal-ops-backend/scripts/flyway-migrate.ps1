. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    .\mvnw.cmd flyway:migrate
    Assert-LastCommandSucceeded "Flyway migration failed."
}
