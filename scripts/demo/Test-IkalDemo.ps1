[CmdletBinding()]
param([string]$DemoHost = '127.0.0.1')
$ErrorActionPreference = 'Stop'
$api = "http://${DemoHost}:8180"
$session = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
$login = Invoke-RestMethod "$api/api/v1/auth/login" -Method Post -WebSession $session -ContentType 'application/json' `
    -Body (@{email='manager@demo.ikal.test';password='IkalDemo!2026'} | ConvertTo-Json)
if (-not $login.success -or $login.data.mfaRequired) { throw 'Management demo login failed.' }
$me = Invoke-RestMethod "$api/api/v1/auth/session" -WebSession $session
if ($me.data.userType -ne 'INTERNAL' -or $me.data.effectivePermissions.Count -lt 20) { throw 'Management session/permissions invalid.' }
$customer = Invoke-RestMethod "$api/api/v1/auth/customer/login" -Method Post -ContentType 'application/json' `
    -Body (@{identifier='customer@demo.ikal.test';password='LuqmaDemo!2026'} | ConvertTo-Json)
if ($customer.data.tokenType -ne 'Local' -or -not $customer.data.accessToken) { throw 'Luqma local authentication failed.' }
$headers = @{Authorization="Local $($customer.data.accessToken)"}
foreach ($path in @('/api/v1/customer/profile','/api/v1/customer/orders','/api/v1/public/brands','/api/v1/public/brands/LUQMA/hero-images')) {
    $response = Invoke-RestMethod "$api$path" -Headers $headers
    if (-not $response.success) { throw "Demo API failed: $path" }
}
foreach ($port in @(6101,6102)) {
    $page = Invoke-WebRequest "http://${DemoHost}:$port" -UseBasicParsing
    if ($page.StatusCode -ne 200) { throw "Demo website unavailable on $port" }
}
Write-Host 'Demo smoke passed: management session, customer local session, profile, orders, brands, heroes and both websites.'
