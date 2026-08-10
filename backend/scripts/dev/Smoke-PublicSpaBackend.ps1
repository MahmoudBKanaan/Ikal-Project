[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [ValidateSet('ar', 'en')]
    [string]$Locale = 'ar'
)

$ErrorActionPreference = 'Stop'

$checks = @(
    @{ Name = 'health'; Path = '/actuator/health'; Envelope = $false; RequireData = $false },
    @{ Name = 'public page'; Path = '/api/v1/public/pages/home'; Envelope = $true; RequireData = $true },
    @{ Name = 'public brands'; Path = '/api/v1/public/brands'; Envelope = $true; RequireData = $true },
    @{ Name = 'public jobs'; Path = '/api/v1/public/jobs'; Envelope = $true; RequireData = $true },
    @{ Name = 'public legal document'; Path = '/api/v1/public/legal-documents/PRIVACY_POLICY'; Envelope = $true; RequireData = $true }
)

$failures = [System.Collections.Generic.List[string]]::new()

foreach ($check in $checks) {
    $uri = $BackendOrigin.TrimEnd('/') + $check.Path
    try {
        $response = Invoke-RestMethod -Uri $uri -Headers @{ 'Accept-Language' = $Locale } -TimeoutSec 15

        if ($check.Envelope) {
            if ($response.success -ne $true -or $null -eq $response.meta.requestId) {
                $failures.Add("$($check.Name): invalid API envelope")
                continue
            }
            if ($response.meta.locale -ne $Locale) {
                $failures.Add("$($check.Name): expected locale $Locale, received $($response.meta.locale)")
                continue
            }
            if ($check.RequireData -and $null -eq $response.data) {
                $failures.Add("$($check.Name): response data is missing")
                continue
            }
            if ($check.RequireData -and $response.data -is [array] -and $response.data.Count -eq 0) {
                $failures.Add("$($check.Name): representative dataset is empty")
                continue
            }
        } elseif ($response.status -ne 'UP') {
            $failures.Add("$($check.Name): expected status UP")
            continue
        }

        Write-Host "PASS $($check.Name) $uri"
    } catch {
        $failures.Add("$($check.Name): $($_.Exception.Message)")
    }
}

if ($failures.Count -gt 0) {
    $failures | ForEach-Object { Write-Error $_ }
    throw "Backend public smoke failed with $($failures.Count) failure(s)."
}

Write-Host "Backend public smoke passed ($($checks.Count) checks, locale=$Locale)."
