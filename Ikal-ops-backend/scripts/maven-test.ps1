. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    .\mvnw.cmd test "-Dspring.profiles.active=test"
}
