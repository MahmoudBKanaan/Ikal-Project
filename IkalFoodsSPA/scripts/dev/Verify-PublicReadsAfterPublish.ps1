<#
.SYNOPSIS
  U-004–U-006: verify anonymous public reads after IFM (or fixture) publish lifecycle.

.DESCRIPTION
  Does not start IFM and does not authenticate. Calls only public GET operations.
  Use after U-003–U-006 management steps to confirm published projections.

.PARAMETER BackendOrigin
  Default http://127.0.0.1:8080

.PARAMETER HomeMarker
  Optional unique string expected in GET /pages/home body (U-004)

.PARAMETER ExpectBrandCode
  Optional brand code that must appear (ACTIVE) or, with -BrandMustBeAbsent, must not

.PARAMETER BrandMustBeAbsent
  When set with ExpectBrandCode, fails if the code is in the public list

.PARAMETER ExpectJobId
  Optional published job id that must be GET-able

.PARAMETER JobMustBeUnavailable
  When set with ExpectJobId, expects non-success detail (closed/unpublished)
#>
[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [string]$HomeMarker = '',
    [string]$ExpectBrandCode = '',
    [switch]$BrandMustBeAbsent,
    [string]$ExpectJobId = '',
    [switch]$JobMustBeUnavailable,
    [ValidateSet('ar', 'en')]
    [string]$Locale = 'en'
)

$ErrorActionPreference = 'Stop'
$origin = $BackendOrigin.TrimEnd('/')

function Get-PublicJson([string]$Path) {
    $requestId = [guid]::NewGuid().ToString()
    $response = Invoke-WebRequest -Uri ($origin + $Path) -Method Get -UseBasicParsing -TimeoutSec 30 -Headers @{
        Accept = 'application/json'
        'Accept-Language' = $Locale
        'X-Request-Id' = $requestId
    }
    $body = $response.Content | ConvertFrom-Json
    return [pscustomobject]@{
        StatusCode = [int]$response.StatusCode
        Body       = $body
        RequestId  = $requestId
    }
}

$health = Invoke-RestMethod -Uri ($origin + '/actuator/health/readiness') -TimeoutSec 15
if ($health.status -ne 'UP') { throw 'Backend readiness is not UP. Start the local backend first.' }
Write-Host 'PASS readiness'

# U-004: Home page
$home = Get-PublicJson '/api/v1/public/pages/home'
if ($home.StatusCode -ne 200 -or $home.Body.success -ne $true) {
    throw "Home page not published (HTTP $($home.StatusCode)). U-003 publish may be missing."
}
Write-Host "PASS [$Locale] GET /api/v1/public/pages/home"
if ($HomeMarker) {
    $serialized = ($home.Body | ConvertTo-Json -Depth 20 -Compress)
    if ($serialized -notlike "*$HomeMarker*") {
        throw "HomeMarker '$HomeMarker' not found in public home projection after revalidation."
    }
    Write-Host "PASS HomeMarker present: $HomeMarker"
}

# U-005: brands
$brands = Get-PublicJson '/api/v1/public/brands'
if ($brands.StatusCode -ne 200 -or $brands.Body.success -ne $true) {
    throw 'Public brand list failed.'
}
$codes = @($brands.Body.data | ForEach-Object { [string]$_.brandCode })
Write-Host "PASS public brands count=$($codes.Count)"
if ($ExpectBrandCode) {
    $present = $codes -contains $ExpectBrandCode
    if ($BrandMustBeAbsent) {
        if ($present) { throw "Brand $ExpectBrandCode still present on public list (expected deactivated)." }
        Write-Host "PASS brand $ExpectBrandCode absent from public list"
    }
    else {
        if (-not $present) { throw "Brand $ExpectBrandCode missing from public list (expected ACTIVE)." }
        $detail = Get-PublicJson ("/api/v1/public/brands/" + [uri]::EscapeDataString($ExpectBrandCode))
        if ($detail.StatusCode -ne 200 -or $detail.Body.success -ne $true) {
            throw "Brand detail for $ExpectBrandCode was not successful."
        }
        Write-Host "PASS brand $ExpectBrandCode detail 200"
    }
}

# U-006: jobs
$jobs = Get-PublicJson '/api/v1/public/jobs'
if ($jobs.StatusCode -ne 200 -or $jobs.Body.success -ne $true) {
    throw 'Public jobs list failed.'
}
Write-Host "PASS public jobs count=$(@($jobs.Body.data).Count)"
if ($ExpectJobId) {
    $detail = Get-PublicJson ("/api/v1/public/jobs/" + [uri]::EscapeDataString($ExpectJobId))
    if ($JobMustBeUnavailable) {
        if ($detail.StatusCode -eq 200 -and $detail.Body.success -eq $true) {
            throw "Job $ExpectJobId still publicly readable (expected closed/unpublished)."
        }
        Write-Host "PASS job $ExpectJobId not publicly readable"
    }
    else {
        if ($detail.StatusCode -ne 200 -or $detail.Body.success -ne $true) {
            throw "Job $ExpectJobId not publicly readable (expected published)."
        }
        Write-Host "PASS job $ExpectJobId detail 200"
    }
}

Write-Host 'PASS Verify-PublicReadsAfterPublish (anonymous public GETs only; Public SPA access rules unchanged).'
