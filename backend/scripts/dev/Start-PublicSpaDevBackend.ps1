[CmdletBinding()]
param(
    [string]$EnvironmentFile = '.env.dev'
)

$ErrorActionPreference = 'Stop'
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$environmentPath = Join-Path $backendRoot $EnvironmentFile
if (-not (Test-Path -LiteralPath $environmentPath -PathType Leaf)) {
    throw "Backend environment file not found: $environmentPath"
}

foreach ($line in Get-Content -LiteralPath $environmentPath) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
    $parts = $trimmed.Split('=', 2)
    if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z][A-Z0-9_]*$') {
        throw "Invalid environment entry in $EnvironmentFile"
    }
    Set-Item -LiteralPath ("Env:" + $parts[0]) -Value $parts[1]
}

$env:SPRING_PROFILES_ACTIVE = 'dev'
Push-Location $backendRoot
try {
    & .\mvnw.cmd spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw "Backend exited with code $LASTEXITCODE." }
} finally {
    Pop-Location
}
