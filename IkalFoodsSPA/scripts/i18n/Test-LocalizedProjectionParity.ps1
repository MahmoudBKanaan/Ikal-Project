[CmdletBinding()]
param([string]$BackendOrigin = 'http://127.0.0.1:8080')

$ErrorActionPreference = 'Stop'
$origin = $BackendOrigin.TrimEnd('/')

function Invoke-Projection([string]$Path, [string]$Locale) {
    $response = Invoke-RestMethod -Uri ($origin + $Path) -TimeoutSec 20 -Headers @{
        Accept = 'application/json'
        'Accept-Language' = $Locale
        'X-Request-Id' = [guid]::NewGuid().ToString()
    }
    if ($response.success -ne $true -or $null -eq $response.data) { throw "[$Locale] $Path did not return a successful data envelope." }
    $expectedDirection = if ($Locale -eq 'ar') { 'rtl' } else { 'ltr' }
    if ([string]$response.meta.locale -ne $Locale) { throw "[$Locale] $Path returned locale '$($response.meta.locale)'." }
    if ([string]$response.meta.direction -ine $expectedDirection) { throw "[$Locale] $Path returned direction '$($response.meta.direction)'." }
    return $response
}

function Assert-EqualJson([object]$Arabic, [object]$English, [string]$Label) {
    $arJson = $Arabic | ConvertTo-Json -Depth 20 -Compress
    $enJson = $English | ConvertTo-Json -Depth 20 -Compress
    if ($arJson -cne $enJson) { throw "$Label differs between Arabic and English projections.`nAR: $arJson`nEN: $enJson" }
    Write-Output "PASS $Label"
}

function Property-Shape([object]$Value) {
    return @($Value.PSObject.Properties.Name | Sort-Object)
}

$health = Invoke-RestMethod -Uri ($origin + '/actuator/health/readiness') -TimeoutSec 10
if ($health.status -ne 'UP') { throw 'Backend readiness is not UP.' }
Write-Output 'PASS backend readiness'

foreach ($slug in @('home', 'about', 'services', 'contact', 'faq')) {
    $path = "/api/v1/public/pages/$slug"
    $ar = Invoke-Projection $path 'ar'
    $en = Invoke-Projection $path 'en'
    Assert-EqualJson (Property-Shape $ar.data) (Property-Shape $en.data) "page $slug response shape"
    $arStable = [ordered]@{
        slug = $ar.data.slug
        pageType = $ar.data.pageType
        publishedAt = $ar.data.publishedAt
        blocks = @($ar.data.contentBlocks | Sort-Object sortOrder | ForEach-Object { [ordered]@{ blockKey = $_.blockKey; type = $_.type; sortOrder = $_.sortOrder } })
    }
    $enStable = [ordered]@{
        slug = $en.data.slug
        pageType = $en.data.pageType
        publishedAt = $en.data.publishedAt
        blocks = @($en.data.contentBlocks | Sort-Object sortOrder | ForEach-Object { [ordered]@{ blockKey = $_.blockKey; type = $_.type; sortOrder = $_.sortOrder } })
    }
    Assert-EqualJson $arStable $enStable "page $slug stable seeded identity"
}

$arBrands = Invoke-Projection '/api/v1/public/brands' 'ar'
$enBrands = Invoke-Projection '/api/v1/public/brands' 'en'
Assert-EqualJson @($arBrands.data[0].PSObject.Properties.Name | Sort-Object) @($enBrands.data[0].PSObject.Properties.Name | Sort-Object) 'brand response shape'
$arBrandStable = @($arBrands.data | Sort-Object brandCode | ForEach-Object { [ordered]@{ brandCode = $_.brandCode; brandType = $_.brandType; positioning = $_.positioning } })
$enBrandStable = @($enBrands.data | Sort-Object brandCode | ForEach-Object { [ordered]@{ brandCode = $_.brandCode; brandType = $_.brandType; positioning = $_.positioning } })
Assert-EqualJson $arBrandStable $enBrandStable 'active brand stable seeded identities'

$arJobs = Invoke-Projection '/api/v1/public/jobs' 'ar'
$enJobs = Invoke-Projection '/api/v1/public/jobs' 'en'
Assert-EqualJson @($arJobs.data[0].PSObject.Properties.Name | Sort-Object) @($enJobs.data[0].PSObject.Properties.Name | Sort-Object) 'job response shape'
$arJobStable = @($arJobs.data | Sort-Object id | ForEach-Object { [ordered]@{ id = $_.id; jobType = $_.jobType; publishedAt = $_.publishedAt } })
$enJobStable = @($enJobs.data | Sort-Object id | ForEach-Object { [ordered]@{ id = $_.id; jobType = $_.jobType; publishedAt = $_.publishedAt } })
Assert-EqualJson $arJobStable $enJobStable 'published job stable seeded identities'

foreach ($type in @('PRIVACY_POLICY', 'APPLICANT_PRIVACY_NOTICE')) {
    $path = "/api/v1/public/legal-documents/$type"
    $ar = Invoke-Projection $path 'ar'
    $en = Invoke-Projection $path 'en'
    Assert-EqualJson (Property-Shape $ar.data) (Property-Shape $en.data) "legal $type response shape"
    $arStable = [ordered]@{ type = $ar.data.type; version = $ar.data.version; publishedAt = $ar.data.publishedAt }
    $enStable = [ordered]@{ type = $en.data.type; version = $en.data.version; publishedAt = $en.data.publishedAt }
    Assert-EqualJson $arStable $enStable "legal $type stable seeded identity"
}

Write-Output "Localized projection parity passed against $origin for Arabic and English."
