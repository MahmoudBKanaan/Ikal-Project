<#
.SYNOPSIS
  U-007: confirm current published legal documents and FAQ page for anonymous clients.
#>
[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [string]$PrivacyMarker = '',
    [string]$TermsMarker = '',
    [string]$ApplicantNoticeMarker = '',
    [string]$ContactNoticeMarker = '',
    [string]$FaqMarker = '',
    [ValidateSet('ar', 'en')]
    [string]$Locale = 'en',
    [switch]$AllowMissingTerms
)

$ErrorActionPreference = 'Stop'
$origin = $BackendOrigin.TrimEnd('/')

function Get-Public([string]$Path) {
    $requestId = [guid]::NewGuid().ToString()
    try {
        $response = Invoke-WebRequest -Uri ($origin + $Path) -Method Get -UseBasicParsing -TimeoutSec 30 -Headers @{
            Accept = 'application/json'
            'Accept-Language' = $Locale
            'X-Request-Id' = $requestId
        }
        $body = $response.Content | ConvertFrom-Json
        return [pscustomobject]@{ Ok = $true; Status = [int]$response.StatusCode; Body = $body }
    }
    catch {
        $status = $null
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
        }
        return [pscustomobject]@{ Ok = $false; Status = $status; Body = $null }
    }
}

function Assert-PublishedLegal([string]$Type, [string]$Marker) {
    $result = Get-Public "/api/v1/public/legal-documents/$Type"
    if (-not $result.Ok -or $result.Body.success -ne $true) {
        throw "Legal type $Type is not publicly published (status=$($result.Status))."
    }
    $data = $result.Body.data
    if (-not $data.version) { throw "Legal type $Type missing version." }
    if (-not $data.title -or -not $data.body) { throw "Legal type $Type missing title/body." }
    Write-Host "PASS [$Locale] $Type version=$($data.version)"
    if ($Marker) {
        $blob = ($data | ConvertTo-Json -Depth 8 -Compress)
        if ($blob -notlike "*$Marker*") { throw "Marker '$Marker' not found in $Type." }
        Write-Host "PASS $Type marker present"
    }
}

$health = Invoke-RestMethod -Uri ($origin + '/actuator/health/readiness') -TimeoutSec 15
if ($health.status -ne 'UP') { throw 'Backend readiness is not UP.' }

Assert-PublishedLegal 'PRIVACY_POLICY' $PrivacyMarker

$terms = Get-Public '/api/v1/public/legal-documents/TERMS_AND_CONDITIONS'
if ($terms.Ok -and $terms.Body.success -eq $true) {
    Write-Host "PASS [$Locale] TERMS_AND_CONDITIONS version=$($terms.Body.data.version)"
    if ($TermsMarker) {
        $blob = ($terms.Body.data | ConvertTo-Json -Depth 8 -Compress)
        if ($blob -notlike "*$TermsMarker*") { throw "Terms marker missing." }
    }
}
elseif ($AllowMissingTerms) {
    Write-Host "WARN TERMS_AND_CONDITIONS not published (allowed by -AllowMissingTerms)"
}
else {
    throw 'TERMS_AND_CONDITIONS not published. Publish current Terms or pass -AllowMissingTerms for draft-only baselines.'
}

Assert-PublishedLegal 'APPLICANT_PRIVACY_NOTICE' $ApplicantNoticeMarker
Assert-PublishedLegal 'CUSTOMER_PRIVACY_NOTICE' $ContactNoticeMarker

$faq = Get-Public '/api/v1/public/pages/faq'
if (-not $faq.Ok -or $faq.Body.success -ne $true) {
    throw "FAQ page not published (status=$($faq.Status))."
}
Write-Host "PASS [$Locale] GET /pages/faq"
if ($FaqMarker) {
    $blob = ($faq.Body | ConvertTo-Json -Depth 20 -Compress)
    if ($blob -notlike "*$FaqMarker*") { throw "FAQ marker '$FaqMarker' not found." }
    Write-Host 'PASS FAQ marker present'
}

Write-Host 'PASS Verify-LegalAndFaqPublished (U-007).'
