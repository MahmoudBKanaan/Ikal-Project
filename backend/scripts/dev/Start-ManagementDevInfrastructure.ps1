[CmdletBinding()]
param(
    [string]$LanAddress = '',
    [string]$ObjectStorageCorsAllowedOrigins = ''
)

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
$configuredIssuer = "http://localhost:$keycloakPort/realms/ikal-dev"
if ($configuration['OIDC_ISSUER_URI'] -ne $configuredIssuer) {
    throw "OIDC_ISSUER_URI must be $configuredIssuer for the local Management SPA identity provider."
}
if (-not $configuration['IKAL_DEV_ADMIN_PASSWORD']) {
    throw 'IKAL_DEV_ADMIN_PASSWORD must be set in backend/.env.dev before starting Management SPA identity infrastructure.'
}

$expectedIssuer = $configuredIssuer
$managementOrigin = ''
if ($LanAddress) {
    $parsedAddress = $null
    if (-not [System.Net.IPAddress]::TryParse($LanAddress, [ref]$parsedAddress) -or
        $parsedAddress.AddressFamily -ne [System.Net.Sockets.AddressFamily]::InterNetwork) {
        throw 'LanAddress must be an IPv4 address.'
    }
    $octets = $parsedAddress.GetAddressBytes()
    $privateAddress =
        $octets[0] -eq 10 -or
        ($octets[0] -eq 172 -and $octets[1] -ge 16 -and $octets[1] -le 31) -or
        ($octets[0] -eq 192 -and $octets[1] -eq 168)
    if (-not $privateAddress) {
        throw 'LanAddress must be an RFC1918 private IPv4 address.'
    }
    $expectedIssuer = "http://${LanAddress}:$keycloakPort/realms/ikal-dev"
    $managementOrigin = "http://${LanAddress}:6002"
}

& (Join-Path $PSScriptRoot 'Start-PublicSpaDevInfrastructure.ps1') `
    -ObjectStorageCorsAllowedOrigins $ObjectStorageCorsAllowedOrigins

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

    if ($managementOrigin) {
        $readClientCommand = '/opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" >/dev/null && CLIENT_UUID=$(/opt/keycloak/bin/kcadm.sh get clients -r ikal-dev -q clientId=ikal-management-spa --fields id --format csv --noquotes) && test -n "$CLIENT_UUID" && /opt/keycloak/bin/kcadm.sh get clients/$CLIENT_UUID -r ikal-dev'
        $clientJson = @(
            docker compose --env-file .env.dev -f $composePath exec -T `
              keycloak-dev /bin/bash -ec $readClientCommand
        ) -join [Environment]::NewLine
        if ($LASTEXITCODE -ne 0) { throw 'Management SPA identity client could not be read.' }

        $client = $clientJson | ConvertFrom-Json
        $client.redirectUris = @(
            'http://127.0.0.1:6002/auth/callback'
            'http://localhost:6002/auth/callback'
            "$managementOrigin/auth/callback"
        )
        $client.webOrigins = @(
            'http://127.0.0.1:6002'
            'http://localhost:6002'
            $managementOrigin
        )
        $client.attributes.'post.logout.redirect.uris' =
            "http://127.0.0.1:6002/auth/login##http://localhost:6002/auth/login##$managementOrigin/auth/login"
        $client.attributes.'pkce.code.challenge.method' = 'S256'

        $temporaryClientFile = [System.IO.Path]::GetTempFileName()
        try {
            $serializedClient = $client | ConvertTo-Json -Depth 20
            [System.IO.File]::WriteAllText(
                $temporaryClientFile,
                $serializedClient,
                [System.Text.UTF8Encoding]::new($false)
            )
            docker cp $temporaryClientFile 'ikal-keycloak-dev:/tmp/ikal-management-client.json'
            if ($LASTEXITCODE -ne 0) { throw 'Management SPA identity client update could not be staged.' }
            $updateClientCommand = '/opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" >/dev/null && CLIENT_UUID=$(/opt/keycloak/bin/kcadm.sh get clients -r ikal-dev -q clientId=ikal-management-spa --fields id --format csv --noquotes) && test -n "$CLIENT_UUID" && /opt/keycloak/bin/kcadm.sh update clients/$CLIENT_UUID -r ikal-dev -f /tmp/ikal-management-client.json'
            docker compose --env-file .env.dev -f $composePath exec -T `
              keycloak-dev /bin/bash -ec $updateClientCommand
            if ($LASTEXITCODE -ne 0) { throw 'Management SPA LAN redirect registration failed.' }
            docker exec --user 0 ikal-keycloak-dev rm -f /tmp/ikal-management-client.json
            if ($LASTEXITCODE -ne 0) { throw 'Temporary Management SPA client configuration cleanup failed.' }
        } finally {
            Remove-Item -LiteralPath $temporaryClientFile -Force -ErrorAction SilentlyContinue
        }
    }
} finally {
    Pop-Location
}

Write-Output "Management development infrastructure is ready; OIDC issuer: $expectedIssuer"
