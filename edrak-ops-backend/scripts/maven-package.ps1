. "$PSScriptRoot\local-env.ps1"

Invoke-FromProjectRoot {
    .\mvnw.cmd package "-Dspring.profiles.active=test"
}
