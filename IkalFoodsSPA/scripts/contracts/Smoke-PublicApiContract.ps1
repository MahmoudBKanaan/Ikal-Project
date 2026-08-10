[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [ValidateSet('ar', 'en', 'all')]
    [string]$Locale = 'all'
)

$ErrorActionPreference = 'Stop'
$origin = $BackendOrigin.TrimEnd('/')
$locales = if ($Locale -eq 'all') { @('ar', 'en') } else { @($Locale) }

function Invoke-PublicContractGet([string]$Path, [string]$ActiveLocale) {
    $requestId = [guid]::NewGuid().ToString()
    $response = Invoke-WebRequest -Uri ($origin + $Path) -Method Get -UseBasicParsing -TimeoutSec 30 -Headers @{
        Accept = 'application/json'
        'Accept-Language' = $ActiveLocale
        'X-Request-Id' = $requestId
    }
    if ($response.StatusCode -ne 200) { throw "$Path returned HTTP $($response.StatusCode)." }
    if ($response.Headers['Content-Type'] -notlike 'application/json*') { throw "$Path did not return JSON." }
    if ($response.Headers['X-Request-Id'] -ne $requestId) { throw "$Path did not echo the request ID." }

    $body = $response.Content | ConvertFrom-Json
    if ($body.success -ne $true -or $null -eq $body.data) { throw "$Path did not return a success envelope with data." }
    if ($body.meta.requestId -ne $requestId) { throw "$Path response metadata has the wrong request ID." }
    if ($body.meta.locale -ne $ActiveLocale) { throw "$Path response metadata has locale '$($body.meta.locale)'." }
    $expectedDirection = if ($ActiveLocale -eq 'ar') { 'rtl' } else { 'ltr' }
    if ($body.meta.direction -ne $expectedDirection) { throw "$Path response metadata has direction '$($body.meta.direction)'." }
    Write-Host "PASS [$ActiveLocale] GET $Path"
    return $body
}

$health = Invoke-RestMethod -Uri ($origin + '/actuator/health/readiness') -TimeoutSec 15
if ($health.status -ne 'UP') { throw 'Backend readiness is not UP.' }
Write-Output 'PASS backend readiness'

foreach ($activeLocale in $locales) {
    $null = Invoke-PublicContractGet '/api/v1/public/pages/home' $activeLocale

    $brandEnvelope = Invoke-PublicContractGet '/api/v1/public/brands' $activeLocale
    $brands = @($brandEnvelope.data)
    if ($brands.Count -eq 0) { throw 'The deterministic baseline has no active brands.' }
    $menuItemId = $null
    foreach ($brand in $brands) {
        $brandCode = [uri]::EscapeDataString([string]$brand.brandCode)
        $null = Invoke-PublicContractGet "/api/v1/public/brands/$brandCode" $activeLocale
        $menuEnvelope = Invoke-PublicContractGet "/api/v1/public/brands/$brandCode/menu" $activeLocale
        $items = @($menuEnvelope.data.items)
        if (-not $menuItemId -and $items.Count -gt 0) { $menuItemId = [string]$items[0].id }
    }
    if (-not $menuItemId) { throw 'No public menu item is available for getMenuItem smoke coverage.' }
    $null = Invoke-PublicContractGet ("/api/v1/public/menu-items/" + [uri]::EscapeDataString($menuItemId)) $activeLocale

    $jobEnvelope = Invoke-PublicContractGet '/api/v1/public/jobs' $activeLocale
    $jobs = @($jobEnvelope.data)
    if ($jobs.Count -eq 0) { throw 'The deterministic baseline has no active published jobs.' }
    $jobId = [uri]::EscapeDataString([string]$jobs[0].id)
    $null = Invoke-PublicContractGet "/api/v1/public/jobs/$jobId" $activeLocale

    $null = Invoke-PublicContractGet '/api/v1/public/legal-documents/PRIVACY_POLICY' $activeLocale
}

Write-Output "Public API live contract smoke passed for locales: $($locales -join ', ')."
