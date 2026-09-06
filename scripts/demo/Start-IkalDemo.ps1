[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$SkipSmokeTest,
    [string]$LanAddress = ''
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$compose = Join-Path $repo 'compose.demo.yml'

function Assert-Exit([string]$Action) {
    if ($LASTEXITCODE -ne 0) { throw "$Action failed (exit $LASTEXITCODE)." }
}

# Explicitly separate demo resources from the existing local/development stack.
# No other Compose project or container is stopped or reset.
$saved = @{}
$variables = @('DEMO_BIND_ADDRESS','DEMO_STORAGE_PUBLIC_URL','DEMO_ORIGINS',
    'VITE_APP_ENV','VITE_AUTH_MODE','VITE_API_BASE_URL','VITE_DATA_SOURCE','VITE_RELEASE_ID',
    'VITE_API_DIAGNOSTICS_ENABLED','VITE_CAPTCHA_SITE_KEY','VITE_COOKIE_CONSENT_ENABLED','VITE_PUBLIC_ASSET_ORIGIN')
foreach ($key in $variables) { $saved[$key] = [Environment]::GetEnvironmentVariable($key, 'Process') }
try {
    $env:DEMO_BIND_ADDRESS = '127.0.0.1'
    $env:DEMO_STORAGE_PUBLIC_URL = 'http://127.0.0.1:10100'
    $env:DEMO_ORIGINS = 'http://localhost:6101,http://localhost:6102,http://127.0.0.1:6101,http://127.0.0.1:6102'
    if ($LanAddress) {
        $ip = [System.Net.IPAddress]::Parse($LanAddress)
        $b = $ip.GetAddressBytes()
        if ($b.Length -ne 4 -or -not ($b[0] -eq 10 -or ($b[0] -eq 192 -and $b[1] -eq 168) -or
            ($b[0] -eq 172 -and $b[1] -ge 16 -and $b[1] -le 31))) {
            throw 'LanAddress must be a private IPv4 address reachable by the demo phone.'
        }
        $env:DEMO_BIND_ADDRESS = $LanAddress
        $env:DEMO_STORAGE_PUBLIC_URL = "http://${LanAddress}:10100"
        $env:DEMO_ORIGINS = "http://${LanAddress}:6101,http://${LanAddress}:6102"
    }
    $demoHost = if ($LanAddress) { $LanAddress } else { '127.0.0.1' }
    if (-not $SkipBuild) {
        Push-Location (Join-Path $repo 'backend')
        try {
            & .\mvnw.cmd '-Dmaven.test.skip=true' '-Dikal.build.directory=target-demo' clean package
            Assert-Exit 'Backend demo build'
        } finally { Pop-Location }
        foreach ($app in @('IkalFoodsSPA','IkalMgmtSPA')) {
            Push-Location (Join-Path $repo $app)
            try {
                if (-not (Test-Path 'node_modules/.bin/vite.cmd')) {
                    if ($app -eq 'IkalMgmtSPA') { & pnpm.cmd install --frozen-lockfile }
                    else { & npm.cmd ci }
                    Assert-Exit "$app dependency installation"
                }
                foreach ($line in Get-Content '.env.demo.example') {
                    if ($line -match '^([A-Z][A-Z0-9_]*)=(.*)$') {
                        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
                    }
                }
                & .\node_modules\.bin\tsc.cmd --project tsconfig.app.json --noEmit
                Assert-Exit "$app type check"
                & .\node_modules\.bin\vite.cmd build --mode demo --outDir dist-demo
                Assert-Exit "$app demo build"
            } finally { Pop-Location }
        }
        & docker compose -p ikal-demo -f $compose build
        Assert-Exit 'Demo Docker build'
    }
    & docker compose -p ikal-demo -f $compose up -d
    Assert-Exit 'Demo startup'
    $ready = $false
    for ($attempt = 0; $attempt -lt 120; $attempt++) {
        try {
            $health = Invoke-RestMethod "http://${demoHost}:8180/actuator/health" -TimeoutSec 5
            if ($health.status -eq 'UP') { $ready = $true; break }
        } catch { }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) { throw 'Demo backend did not become ready. Inspect: docker compose -f compose.demo.yml logs backend' }
    & docker compose -p ikal-demo -f $compose exec -T postgres sh /seed/demo/seed-demo.sh
    Assert-Exit 'Demo seed'
    if (-not $SkipSmokeTest) {
        & (Join-Path $PSScriptRoot 'Test-IkalDemo.ps1') -DemoHost $demoHost
    }
    Write-Host "Public website: http://${demoHost}:6101"
    Write-Host "Management: http://${demoHost}:6102 (manager@demo.ikal.test / IkalDemo!2026)"
    Write-Host "Luqma API: http://${demoHost}:8180 (customer@demo.ikal.test / LuqmaDemo!2026)"
} finally {
    foreach ($key in $variables) { [Environment]::SetEnvironmentVariable($key, $saved[$key], 'Process') }
}
