<#
.SYNOPSIS
  U-008 / U-009: ensure a draft/unpublished marker never appears on anonymous public GETs.

.DESCRIPTION
  Call after creating IFM draft content with a unique marker, or after unpublishing
  while leaving draft markers in management-only state. Uses only anonymous public APIs.
#>
[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [Parameter(Mandatory = $true)]
    [string]$DraftMarker,
    [ValidateSet('ar', 'en')]
    [string]$Locale = 'en'
)

$ErrorActionPreference = 'Stop'
$origin = $BackendOrigin.TrimEnd('/')

if ([string]::IsNullOrWhiteSpace($DraftMarker)) {
    throw 'DraftMarker is required.'
}

function Get-PublicBody([string]$Path) {
    try {
        $response = Invoke-WebRequest -Uri ($origin + $Path) -Method Get -UseBasicParsing -TimeoutSec 30 -Headers @{
            Accept = 'application/json'
            'Accept-Language' = $Locale
            'X-Request-Id' = [guid]::NewGuid().ToString()
        }
        return $response.Content
    }
    catch {
        # Non-success is acceptable (draft not exposed). Still scan error body if any.
        if ($_.ErrorDetails.Message) { return $_.ErrorDetails.Message }
        return ''
    }
}

$paths = @(
    '/api/v1/public/pages/home',
    '/api/v1/public/pages/about',
    '/api/v1/public/pages/services',
    '/api/v1/public/pages/contact',
    '/api/v1/public/pages/faq',
    '/api/v1/public/brands',
    '/api/v1/public/jobs',
    '/api/v1/public/legal-documents/PRIVACY_POLICY',
    '/api/v1/public/legal-documents/TERMS_AND_CONDITIONS',
    '/api/v1/public/legal-documents/APPLICANT_PRIVACY_NOTICE',
    '/api/v1/public/legal-documents/CUSTOMER_PRIVACY_NOTICE'
)

$health = Invoke-RestMethod -Uri ($origin + '/actuator/health/readiness') -TimeoutSec 15
if ($health.status -ne 'UP') { throw 'Backend readiness is not UP.' }

$leaks = @()
foreach ($path in $paths) {
    $body = Get-PublicBody $path
    if ($body -like "*$DraftMarker*") {
        $leaks += $path
        Write-Host "FAIL leak on $path"
    }
    else {
        Write-Host "PASS no draft marker on $path"
    }
}

# Closed / missing job id reserved by baseline must not echo marker either
$missingJob = Get-PublicBody '/api/v1/public/jobs/ffffffff-ffff-ffff-ffff-ffffffffffff'
if ($missingJob -like "*$DraftMarker*") {
    $leaks += 'missing-job-detail'
}

if ($leaks.Count -gt 0) {
    throw "Draft/unpublished marker leaked on: $($leaks -join ', ')"
}

Write-Host "PASS Verify-PublicDraftIsolation for marker '$DraftMarker' (U-008/U-009)."
