[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$environmentPath = Join-Path $backendRoot '.env.dev'
$composePath = Join-Path $backendRoot 'docker-compose.dev-ephemeral.yml'

if (-not (Test-Path -LiteralPath $environmentPath -PathType Leaf)) {
    throw 'Missing backend/.env.dev. Copy .env.dev.example and keep the local file ignored.'
}

$configuration = @{}
foreach ($line in Get-Content -LiteralPath $environmentPath) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
    $parts = $trimmed.Split('=', 2)
    if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z][A-Z0-9_]*$') {
        throw 'Invalid environment entry in backend/.env.dev.'
    }
    $configuration[$parts[0]] = $parts[1]
}

$keycloakPort = if ($configuration['KEYCLOAK_PORT']) {
    $configuration['KEYCLOAK_PORT']
} else {
    '18080'
}
$expectedIssuer = "http://localhost:$keycloakPort/realms/ikal-dev"
if ($configuration['OIDC_ISSUER_URI'] -ne $expectedIssuer) {
    throw "OIDC_ISSUER_URI must be $expectedIssuer for the local Management SPA identity provider."
}
if (-not $configuration['IKAL_DEV_ADMIN_PASSWORD']) {
    throw 'IKAL_DEV_ADMIN_PASSWORD must be set in backend/.env.dev before starting Management SPA identity infrastructure.'
}

& (Join-Path $PSScriptRoot 'Start-PublicSpaDevInfrastructure.ps1')

Push-Location $backendRoot
try {
    docker compose --env-file .env.dev -f $composePath config --quiet
    if ($LASTEXITCODE -ne 0) { throw 'Management infrastructure Compose validation failed.' }

    docker compose --env-file .env.dev -f $composePath up -d keycloak-dev
    if ($LASTEXITCODE -ne 0) { throw 'Local Keycloak startup failed.' }

    $discoveryUri = "$expectedIssuer/.well-known/openid-configuration"
    $ready = $false
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $discoveryUri -TimeoutSec 2
            if ($response.StatusCode -eq 200) {
                $ready = $true
                break
            }
        } catch {
            # Keycloak is still starting.
        }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) {
        throw "Local Keycloak did not become ready at $discoveryUri."
    }

    $passwordEnvironment = "IKAL_DEV_ADMIN_PASSWORD=$($configuration['IKAL_DEV_ADMIN_PASSWORD'])"
    # Keep this shell program on one line: PowerShell CRLF line endings otherwise
    # interfere with Bash backslash continuations inside the Linux container.
    $bootstrapCommand = '/opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" && /opt/keycloak/bin/kcadm.sh set-password --target-realm ikal-dev --username dev.admin@ikal.test --new-password "$IKAL_DEV_ADMIN_PASSWORD" && /opt/keycloak/bin/kcadm.sh set-password --target-realm ikal-dev --username courier.ahmed@dev.ikal.test --new-password "$IKAL_DEV_ADMIN_PASSWORD" && /opt/keycloak/bin/kcadm.sh set-password --target-realm ikal-dev --username courier.khalid@dev.ikal.test --new-password "$IKAL_DEV_ADMIN_PASSWORD" && /opt/keycloak/bin/kcadm.sh set-password --target-realm ikal-dev --username courier.salem@dev.ikal.test --new-password "$IKAL_DEV_ADMIN_PASSWORD"'
    docker compose --env-file .env.dev -f $composePath exec -T `
      -e $passwordEnvironment keycloak-dev /bin/bash -ec $bootstrapCommand
    if ($LASTEXITCODE -ne 0) { throw 'Local Keycloak administrator bootstrap failed.' }
} finally {
    Pop-Location
}

Write-Output "Management development infrastructure is ready; OIDC issuer: $expectedIssuer"
