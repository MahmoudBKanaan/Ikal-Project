<#
.SYNOPSIS
  Local public-write failure drills for V-006 / V-007 (fake data only).

.DESCRIPTION
  Posts synthetic invalid or repeated bodies to the host-run public API so Contact,
  job-application, and CV endpoints return validation (400) or rate-limit (429)
  responses without using production PII.

  Full operator procedures: docs/controlled/local-development/LOCAL_FAILURE_INJECTION.md
#>
[CmdletBinding()]
param(
    [ValidateSet(
        'ValidationAll',
        'ValidationContact',
        'ValidationJobApplication',
        'ValidationCvGrant',
        'ValidationCvComplete',
        'RateLimitContact',
        'ShowCacheHeaders'
    )]
    [string]$Scenario = 'ValidationAll',

    [string]$BackendOrigin = 'http://127.0.0.1:8080',

    [int]$ContactAttempts = 6,

    [Guid]$DummyJobPostId = [Guid]::Parse('00000000-0000-4000-8000-000000000001'),

    [Guid]$DummyUploadId = [Guid]::Parse('00000000-0000-4000-8000-000000000002')
)

$ErrorActionPreference = 'Stop'

function Invoke-PublicJsonPost {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][string]$Body,
        [string]$Label
    )

    $uri = $BackendOrigin.TrimEnd('/') + $Path
    $status = $null
    $responseBody = $null
    try {
        $response = Invoke-WebRequest -Uri $uri -Method POST `
            -ContentType 'application/json; charset=utf-8' `
            -Headers @{
                'Accept'          = 'application/json'
                'Accept-Language' = 'en'
            } `
            -Body $Body `
            -UseBasicParsing
        $status = [int]$response.StatusCode
        $responseBody = $response.Content
    } catch {
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
            try {
                $stream = $_.Exception.Response.GetResponseStream()
                if ($stream) {
                    $reader = New-Object System.IO.StreamReader($stream)
                    $responseBody = $reader.ReadToEnd()
                    $reader.Dispose()
                }
            } catch {
                $responseBody = $null
            }
        } else {
            throw "Request to $uri failed: $($_.Exception.Message)"
        }
    }

    $code = $null
    if ($responseBody) {
        try {
            $parsed = $responseBody | ConvertFrom-Json
            if ($parsed.error -and $parsed.error.code) {
                $code = [string]$parsed.error.code
            }
        } catch {
            # Non-JSON error body is still reported below.
        }
    }

    $prefix = if ($Label) { $Label } else { $Path }
    Write-Output ("{0} -> HTTP {1} code={2}" -f $prefix, $status, $(if ($code) { $code } else { '(none)' }))
    if ($responseBody -and $responseBody.Length -lt 1200) {
        Write-Output $responseBody
    } elseif ($responseBody) {
        Write-Output ($responseBody.Substring(0, 1200) + '…')
    }

    return [pscustomobject]@{
        Path   = $Path
        Status = $status
        Code   = $code
        Body   = $responseBody
    }
}

function Assert-ValidationShape {
    param(
        [Parameter(Mandatory = $true)]$Result,
        [Parameter(Mandatory = $true)][string]$Label
    )
    if ($Result.Status -ne 400) {
        throw "$Label expected HTTP 400, got $($Result.Status)."
    }
    if ($Result.Code -and $Result.Code -ne 'validation.failed' -and $Result.Code -ne 'request.invalid') {
        Write-Warning "$Label returned code=$($Result.Code) (expected validation.failed or request.invalid)."
    }
}

function Invoke-ValidationContact {
    $body = @{
        senderName  = ''
        senderEmail = 'not-an-email'
        messageBody = ''
        sourcePage  = '/contact'
        sourceApp   = 'ikal-foods-public-spa-dev'
    } | ConvertTo-Json -Compress
    $result = Invoke-PublicJsonPost -Path '/api/v1/public/contact-messages' -Body $body -Label 'ValidationContact'
    Assert-ValidationShape -Result $result -Label 'ValidationContact'
}

function Invoke-ValidationJobApplication {
    $body = @{
        jobPostId       = $null
        applicantName   = ''
        applicantEmail  = 'bad'
        applicantPhone  = ''
        coverLetter     = ''
    } | ConvertTo-Json -Compress
    $result = Invoke-PublicJsonPost -Path '/api/v1/public/job-applications' -Body $body -Label 'ValidationJobApplication'
    Assert-ValidationShape -Result $result -Label 'ValidationJobApplication'
}

function Invoke-ValidationCvGrant {
    $body = @{
        jobPostId         = $null
        originalFilename  = ''
        contentType       = ''
        sizeBytes         = 0
    } | ConvertTo-Json -Compress
    $result = Invoke-PublicJsonPost -Path '/api/v1/public/job-applications/cv/upload-request' `
        -Body $body -Label 'ValidationCvGrant'
    Assert-ValidationShape -Result $result -Label 'ValidationCvGrant'
}

function Invoke-ValidationCvComplete {
    $body = @{ completionToken = '' } | ConvertTo-Json -Compress
    $path = "/api/v1/public/job-applications/cv/upload-request/$DummyUploadId/complete"
    $result = Invoke-PublicJsonPost -Path $path -Body $body -Label 'ValidationCvComplete'
    Assert-ValidationShape -Result $result -Label 'ValidationCvComplete'
}

function Invoke-RateLimitContact {
    Write-Output @"
RateLimitContact: posts synthetic Contact messages until HTTP 429.
Prefer temporary lowered limits (CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS=1) for a short window.
Default backend allows 5 successful posts per hour per IP before 429.
"@
    $hit429 = $false
    for ($i = 1; $i -le $ContactAttempts; $i++) {
        $body = @{
            senderName  = "Dev Rate Limit $i"
            senderEmail = "rate-limit-$i@ikal.test"
            messageBody = "Synthetic local rate-limit drill message $i. Fake/resettable only."
            sourcePage  = '/contact'
            sourceApp   = 'ikal-foods-public-spa-dev'
        } | ConvertTo-Json -Compress
        $result = Invoke-PublicJsonPost -Path '/api/v1/public/contact-messages' `
            -Body $body -Label ("RateLimitContact attempt {0}" -f $i)
        if ($result.Status -eq 429) {
            $hit429 = $true
            if ($result.Code -and $result.Code -ne 'rate_limit.exceeded') {
                Write-Warning "429 without rate_limit.exceeded (code=$($result.Code))."
            }
            break
        }
        if ($result.Status -lt 200 -or $result.Status -ge 300) {
            Write-Warning "Unexpected status $($result.Status) on attempt $i; continuing."
        }
    }
    if (-not $hit429) {
        throw "Did not observe HTTP 429 after $ContactAttempts attempts. Lower CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS and restart the backend, then retry."
    }
    Write-Output 'RateLimitContact: observed 429 as expected.'
}

function Show-CacheHeaders {
    $paths = @(
        '/api/v1/public/pages/home',
        '/api/v1/public/brands',
        '/api/v1/public/jobs',
        '/api/v1/public/legal-documents/PRIVACY_POLICY'
    )
    foreach ($path in $paths) {
        $uri = $BackendOrigin.TrimEnd('/') + $path
        try {
            $response = Invoke-WebRequest -Uri $uri -Method GET `
                -Headers @{ 'Accept-Language' = 'ar'; 'Accept' = 'application/json' } `
                -UseBasicParsing
            $cc = $response.Headers['Cache-Control']
            if (-not $cc) { $cc = '(absent — SPA uses published-read defaults: page 30s / legal 15s)' }
            Write-Output ("GET {0} -> HTTP {1}; Cache-Control: {2}" -f $path, [int]$response.StatusCode, $cc)
        } catch {
            if ($_.Exception.Response) {
                Write-Output ("GET {0} -> HTTP {1}" -f $path, [int]$_.Exception.Response.StatusCode)
            } else {
                Write-Output ("GET {0} -> unreachable: {1}" -f $path, $_.Exception.Message)
            }
        }
    }
}

Write-Output "Public write failure drills against $BackendOrigin (scenario=$Scenario)."
Write-Output 'Fake/resettable local development only.'

switch ($Scenario) {
    'ValidationAll' {
        Invoke-ValidationContact
        Invoke-ValidationJobApplication
        Invoke-ValidationCvGrant
        Invoke-ValidationCvComplete
        Write-Output 'ValidationAll: all four public write classes returned HTTP 400 validation shapes.'
    }
    'ValidationContact' { Invoke-ValidationContact }
    'ValidationJobApplication' { Invoke-ValidationJobApplication }
    'ValidationCvGrant' { Invoke-ValidationCvGrant }
    'ValidationCvComplete' { Invoke-ValidationCvComplete }
    'RateLimitContact' { Invoke-RateLimitContact }
    'ShowCacheHeaders' { Show-CacheHeaders }
}

Write-Output 'Done. See LOCAL_FAILURE_INJECTION.md for browser steps (V-008–V-010) and restore.'
