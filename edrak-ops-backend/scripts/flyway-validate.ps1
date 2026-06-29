. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    .\mvnw.cmd flyway:validate
}
