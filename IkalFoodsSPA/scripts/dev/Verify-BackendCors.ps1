[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [string[]]$SpaOrigins = @('http://localhost:6001', 'http://127.0.0.1:6001')
)

$ErrorActionPreference = 'Stop'
$endpoint = $BackendOrigin.TrimEnd('/') + '/api/v1/public/pages/home'

foreach ($spaOrigin in $SpaOrigins) {
    $response = Invoke-WebRequest -Uri $endpoint -Method Options -UseBasicParsing -TimeoutSec 15 -Headers @{
        Origin = $spaOrigin
        'Access-Control-Request-Method' = 'GET'
        'Access-Control-Request-Headers' = 'accept-language,x-request-id'
    }
    if ($response.StatusCode -notin @(200, 204)) {
        throw "CORS preflight from $spaOrigin returned HTTP $($response.StatusCode)."
    }
    if ($response.Headers['Access-Control-Allow-Origin'] -ne $spaOrigin) {
        throw "Backend did not allow the intended SPA origin $spaOrigin."
    }
    $allowedMethods = [string]$response.Headers['Access-Control-Allow-Methods']
    if ($allowedMethods -notmatch '(^|,\s*)GET(,|$)') {
        throw "Backend CORS response does not allow GET for $spaOrigin."
    }
    Write-Output "PASS backend CORS allows $spaOrigin"
}

Write-Output "Backend direct-origin CORS verification passed for $($SpaOrigins.Count) SPA origins."
