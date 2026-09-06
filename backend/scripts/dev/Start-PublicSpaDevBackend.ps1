[CmdletBinding()]
param(
    [string]$EnvironmentFile = '.env.dev',
    [ValidateSet('dev', 'local')]
    [string]$Profile = 'dev',
    [string]$SignedUrlTtl = '',
    [string]$ServerAddress = '',
    [string]$CorsAllowedOrigins = '',
    [string]$OidcIssuerUri = '',
    [string]$OidcJwkSetUri = '',
    [string]$ObjectStorageEndpoint = ''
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

$env:SPRING_PROFILES_ACTIVE = $Profile
if ($ServerAddress) {
    $env:SERVER_ADDRESS = $ServerAddress
}
if ($CorsAllowedOrigins) {
    $env:CORS_ALLOWED_ORIGINS = $CorsAllowedOrigins
}
if ($OidcIssuerUri) {
    $env:OIDC_ISSUER_URI = $OidcIssuerUri
}
if ($OidcJwkSetUri) {
    $env:OIDC_JWK_SET_URI = $OidcJwkSetUri
}
if ($ObjectStorageEndpoint) {
    # This is the URL embedded in signed links returned to browsers and phones.
    # OBJECT_STORAGE_INTERNAL_ENDPOINT remains the loopback URL loaded above.
    $env:OBJECT_STORAGE_ENDPOINT = $ObjectStorageEndpoint
}
if ($SignedUrlTtl) {
    $env:OBJECT_STORAGE_SIGNED_UPLOAD_TTL = $SignedUrlTtl
    $env:OBJECT_STORAGE_SIGNED_DOWNLOAD_TTL = $SignedUrlTtl
}
$javaExecutable = if ($env:JAVA_HOME) {
    Join-Path $env:JAVA_HOME 'bin\java.exe'
} else {
    $null
}
if (-not $javaExecutable -or -not (Test-Path -LiteralPath $javaExecutable -PathType Leaf)) {
    throw 'JAVA_HOME must point to the project Java 21 installation.'
}
$runtimeRoot = Join-Path ([System.IO.Path]::GetTempPath()) (
    'ikal-backend-dev-runtime-' + [System.Guid]::NewGuid().ToString('N')
)
Push-Location $backendRoot
try {
    # Compile and package production code without compiling unrelated tests.
    # The running JVM must not use target/classes directly: another Maven
    # invocation can replace those files and permanently poison the active
    # classloader with NoClassDefFoundError until the service is restarted.
    # Clean first so renamed or deleted resources (especially Flyway migrations)
    # cannot survive in target/classes and be repackaged as ghost resources.
    & .\mvnw.cmd '-Dmaven.test.skip=true' clean package
    if ($LASTEXITCODE -ne 0) { throw "Backend packaging exited with code $LASTEXITCODE." }

    $applicationJar = Get-ChildItem -LiteralPath (Join-Path $backendRoot 'target') -File -Filter '*.jar' |
        Where-Object { $_.Name -notlike '*.original' } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if (-not $applicationJar) {
        throw 'Packaged backend application JAR was not found.'
    }

    New-Item -ItemType Directory -Path $runtimeRoot | Out-Null
    $runtimeJar = Join-Path $runtimeRoot 'ikal-ops-backend.jar'
    Copy-Item -LiteralPath $applicationJar.FullName -Destination $runtimeJar

    & $javaExecutable -jar $runtimeJar
    if ($LASTEXITCODE -ne 0) { throw "Backend exited with code $LASTEXITCODE." }
} finally {
    Pop-Location
    if (Test-Path -LiteralPath $runtimeRoot) {
        Remove-Item -LiteralPath $runtimeRoot -Recurse -Force
    }
}
