. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    .\mvnw.cmd verify "-Dspring.profiles.active=test"
}
