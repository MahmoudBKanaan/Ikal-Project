[CmdletBinding()]
param(
    [string]$LanAddress = '',
    [switch]$SkipFirewall,
    [switch]$LaunchConnectedAndroid
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$backendRoot = Join-Path $projectRoot 'backend'
$publicSpaRoot = Join-Path $projectRoot 'IkalFoodsSPA'
$managementSpaRoot = Join-Path $projectRoot 'IkalMgmtSPA'
$luqmaRoot = Join-Path $projectRoot 'Lugma'
$logRoot = Join-Path ([System.IO.Path]::GetTempPath()) 'ikal-lan-dev'
New-Item -ItemType Directory -Force -Path $logRoot | Out-Null

function Get-PrivateLanAddress {
    $candidates = @(
        Get-NetIPConfiguration |
            Where-Object {
                $_.NetAdapter.Status -eq 'Up' -and
                $null -ne $_.IPv4DefaultGateway -and
                $null -ne $_.IPv4Address
            } |
            ForEach-Object { $_.IPv4Address.IPAddress }
    )
    foreach ($candidate in $candidates) {
        $octets = ([System.Net.IPAddress]::Parse($candidate)).GetAddressBytes()
        if (
            $octets[0] -eq 10 -or
            ($octets[0] -eq 172 -and $octets[1] -ge 16 -and $octets[1] -le 31) -or
            ($octets[0] -eq 192 -and $octets[1] -eq 168)
        ) {
            return $candidate
        }
    }
    throw 'No active RFC1918 IPv4 address with a default gateway was found.'
}

function Assert-PrivateIpv4([string]$Address) {
    $parsed = $null
    if (-not [System.Net.IPAddress]::TryParse($Address, [ref]$parsed) -or
        $parsed.AddressFamily -ne [System.Net.Sockets.AddressFamily]::InterNetwork) {
        throw 'LanAddress must be an IPv4 address.'
    }
    $octets = $parsed.GetAddressBytes()
    if (-not (
        $octets[0] -eq 10 -or
        ($octets[0] -eq 172 -and $octets[1] -ge 16 -and $octets[1] -le 31) -or
        ($octets[0] -eq 192 -and $octets[1] -eq 168)
    )) {
        throw 'LanAddress must be an RFC1918 private address.'
    }
}

function Test-AnyListener([int]$Port) {
    return $null -ne (Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
        Select-Object -First 1)
}

function Test-LanListener([int]$Port, [string]$Address) {
    return $null -ne (Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
        Where-Object { $_.LocalAddress -in @('0.0.0.0', '::', $Address) } |
        Select-Object -First 1)
}

function Stop-VerifiedLoopbackBackendForLan([string]$Address) {
    if (-not (Test-AnyListener -Port 8080) -or (Test-LanListener -Port 8080 -Address $Address)) {
        return
    }
    $owners = @(
        Get-NetTCPConnection -State Listen -LocalPort 8080 -ErrorAction Stop |
            Select-Object -ExpandProperty OwningProcess -Unique
    )
    if ($owners.Count -ne 1) {
        throw 'Port 8080 has a loopback-only listener without one identifiable owner.'
    }
    $owner = Get-CimInstance Win32_Process -Filter "ProcessId=$($owners[0])"
    $verifiedProjectBackend =
        $owner.Name -eq 'java.exe' -and
        [string]$owner.CommandLine -match '(?i)\\ikal-backend-dev-runtime-[^\\]+\\ikal-ops-backend\.jar'
    if (-not $verifiedProjectBackend) {
        throw 'Port 8080 is occupied by an unrecognized loopback-only process; the LAN launcher will not stop it.'
    }
    Stop-Process -Id $owners[0]
    $deadline = [DateTime]::UtcNow.AddSeconds(20)
    while ((Test-AnyListener -Port 8080) -and [DateTime]::UtcNow -lt $deadline) {
        Start-Sleep -Milliseconds 250
    }
    if (Test-AnyListener -Port 8080) {
        throw 'The verified loopback backend did not release port 8080 within 20 seconds.'
    }
    Write-Host 'Stopped the verified Ikal loopback backend so it can restart in LAN mode.'
}

function Start-LoggedProcess(
    [string]$Name,
    [string]$FilePath,
    [string[]]$ArgumentList,
    [string]$WorkingDirectory,
    [int]$Port,
    [string]$Address
) {
    if (Test-LanListener -Port $Port -Address $Address) {
        Write-Host "$Name already has a LAN listener on port $Port."
        return $null
    }
    if (Test-AnyListener -Port $Port) {
        throw "$Name cannot start for LAN use because port $Port is occupied by a loopback-only listener. Stop that listener and rerun this command."
    }
    $stdout = Join-Path $logRoot "$Name.stdout.log"
    $stderr = Join-Path $logRoot "$Name.stderr.log"
    $process = Start-Process `
        -FilePath $FilePath `
        -ArgumentList $ArgumentList `
        -WorkingDirectory $WorkingDirectory `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -PassThru
    Write-Host "Started $Name (process $($process.Id)); logs: $stdout"
    return $process
}

function Wait-ForHttp(
    [string]$Name,
    [string]$Uri,
    [int]$TimeoutSeconds,
    [System.Diagnostics.Process]$Process
) {
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Uri -TimeoutSec 3
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) {
                Write-Host "$Name is ready: $Uri"
                return
            }
        } catch {
            # The service is still starting.
        }
        if ($Process -and $Process.HasExited) {
            $details = @(
                Get-Content -LiteralPath (Join-Path $logRoot "$Name.stdout.log") -Tail 30 -ErrorAction SilentlyContinue
                Get-Content -LiteralPath (Join-Path $logRoot "$Name.stderr.log") -Tail 30 -ErrorAction SilentlyContinue
            ) -join [Environment]::NewLine
            throw "$Name exited before becoming ready.$([Environment]::NewLine)$details"
        }
        Start-Sleep -Seconds 2
    }
    throw "$Name did not become ready at $Uri within $TimeoutSeconds seconds."
}

if (-not $LanAddress) {
    $LanAddress = Get-PrivateLanAddress
}
Assert-PrivateIpv4 -Address $LanAddress

$publicOrigin = "http://${LanAddress}:6001"
$managementOrigin = "http://${LanAddress}:6002"
$apiOrigin = "http://${LanAddress}:8080"
$metroOrigin = "http://${LanAddress}:8081"
$keycloakOrigin = "http://${LanAddress}:18080"
$objectStorageOrigin = "http://${LanAddress}:10000"
$allowedOrigins = @(
    'http://localhost:6001',
    'http://127.0.0.1:6001',
    'http://localhost:6002',
    'http://127.0.0.1:6002',
    $publicOrigin,
    $managementOrigin
) -join ','

if (-not $SkipFirewall) {
    $principal = [Security.Principal.WindowsPrincipal]::new(
        [Security.Principal.WindowsIdentity]::GetCurrent()
    )
    if ($principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
        foreach ($port in @(6001, 6002, 8080, 8081, 10000, 10001, 18080)) {
            $displayName = "Ikal LAN Development TCP $port"
            if (-not (Get-NetFirewallRule -DisplayName $displayName -ErrorAction SilentlyContinue)) {
                New-NetFirewallRule `
                    -DisplayName $displayName `
                    -Group 'Ikal LAN Development' `
                    -Direction Inbound `
                    -Action Allow `
                    -Protocol TCP `
                    -LocalPort $port `
                    -Profile Private `
                    -RemoteAddress LocalSubnet | Out-Null
            }
        }
        Write-Host 'Windows Firewall allows the required ports from the Private local subnet only.'
    } else {
        Write-Warning 'This shell is not elevated, so it could not create scoped Windows Firewall rules. Existing program/container rules will be tested; rerun this script once as Administrator if another device cannot connect.'
    }
}

$managementInfrastructure = Join-Path $backendRoot 'scripts\dev\Start-ManagementDevInfrastructure.ps1'
& $managementInfrastructure `
    -LanAddress $LanAddress `
    -ObjectStorageCorsAllowedOrigins $allowedOrigins

$powerShell = (Get-Command powershell.exe -ErrorAction Stop).Source
$backendLauncher = Join-Path $backendRoot 'scripts\dev\Start-PublicSpaDevBackend.ps1'
Stop-VerifiedLoopbackBackendForLan -Address $LanAddress
$backendProcess = Start-LoggedProcess `
    -Name 'backend' `
    -FilePath $powerShell `
    -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', "`"$backendLauncher`"",
        '-ServerAddress', '0.0.0.0',
        '-CorsAllowedOrigins', $allowedOrigins,
        '-OidcIssuerUri', "$keycloakOrigin/realms/ikal-dev",
        '-OidcJwkSetUri', 'http://127.0.0.1:18080/realms/ikal-dev/protocol/openid-connect/certs',
        '-ObjectStorageEndpoint', $objectStorageOrigin
    ) `
    -WorkingDirectory $backendRoot `
    -Port 8080 `
    -Address $LanAddress
Wait-ForHttp -Name 'backend' -Uri "$apiOrigin/actuator/health" -TimeoutSeconds 420 -Process $backendProcess

$npm = (Get-Command npm.cmd -ErrorAction Stop).Source

$previousBackendOrigin = $env:DEV_BACKEND_ORIGIN
$env:DEV_BACKEND_ORIGIN = 'http://127.0.0.1:8080'
try {
    $publicProcess = Start-LoggedProcess `
        -Name 'public-spa' `
        -FilePath $npm `
        -ArgumentList @('run', 'dev:lan') `
        -WorkingDirectory $publicSpaRoot `
        -Port 6001 `
        -Address $LanAddress
} finally {
    if ($null -eq $previousBackendOrigin) { Remove-Item Env:DEV_BACKEND_ORIGIN -ErrorAction SilentlyContinue }
    else { $env:DEV_BACKEND_ORIGIN = $previousBackendOrigin }
}

$managementEnvironment = @{
    VITE_API_BASE_URL = $apiOrigin
    VITE_APP_ENV = 'local'
    VITE_AUTH_MODE = 'oidc'
    VITE_DATA_SOURCE = 'backend'
    VITE_RELEASE_ID = 'lan-dev'
}
$previousManagementEnvironment = @{}
foreach ($name in $managementEnvironment.Keys) {
    $previousManagementEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
    Set-Item -LiteralPath "Env:$name" -Value $managementEnvironment[$name]
}
try {
    $managementVite = Join-Path $managementSpaRoot 'node_modules\.bin\vite.cmd'
    if (-not (Test-Path -LiteralPath $managementVite -PathType Leaf)) {
        throw "Management SPA dependencies are not installed; missing $managementVite"
    }
    $managementProcess = Start-LoggedProcess `
        -Name 'management-spa' `
        -FilePath $managementVite `
        -ArgumentList @('--mode', 'devlocal', '--host', '0.0.0.0', '--port', '6002', '--strictPort') `
        -WorkingDirectory $managementSpaRoot `
        -Port 6002 `
        -Address $LanAddress
} finally {
    foreach ($name in $managementEnvironment.Keys) {
        if ($null -eq $previousManagementEnvironment[$name]) { Remove-Item "Env:$name" -ErrorAction SilentlyContinue }
        else { Set-Item -LiteralPath "Env:$name" -Value $previousManagementEnvironment[$name] }
    }
}

$previousExpoApiUrl = $env:EXPO_PUBLIC_API_URL
$previousAllowLocalHttp = $env:IKAL_ALLOW_LOCAL_HTTP
$env:EXPO_PUBLIC_API_URL = $apiOrigin
$env:IKAL_ALLOW_LOCAL_HTTP = 'true'
$metroModeMarker = Join-Path $logRoot 'metro-api-origin.txt'
$recordedMetroApiOrigin = if (Test-Path -LiteralPath $metroModeMarker -PathType Leaf) {
    (Get-Content -Raw -LiteralPath $metroModeMarker).Trim()
} else {
    ''
}
if ((Test-LanListener -Port 8081 -Address $LanAddress) -and $recordedMetroApiOrigin -ne $apiOrigin) {
    $metroOwners = @(
        Get-NetTCPConnection -State Listen -LocalPort 8081 -ErrorAction Stop |
            Select-Object -ExpandProperty OwningProcess -Unique
    )
    if ($metroOwners.Count -ne 1) {
        throw 'Metro must be restarted for LAN API routing, but port 8081 does not have one identifiable owner.'
    }
    $metroOwner = Get-CimInstance Win32_Process -Filter "ProcessId=$($metroOwners[0])"
    if (
        [string]$metroOwner.CommandLine -notmatch [regex]::Escape($luqmaRoot) -or
        [string]$metroOwner.CommandLine -notmatch '(?i)expo.+\bstart\b'
    ) {
        throw 'Port 8081 is not owned by this project, so the LAN launcher will not stop it.'
    }
    Stop-Process -Id $metroOwners[0] -Force
    $metroStopDeadline = [DateTime]::UtcNow.AddSeconds(15)
    while ((Test-AnyListener -Port 8081) -and [DateTime]::UtcNow -lt $metroStopDeadline) {
        Start-Sleep -Milliseconds 250
    }
    if (Test-AnyListener -Port 8081) {
        throw 'The previous Metro process did not release port 8081 within 15 seconds.'
    }
    Write-Host 'Restarted this project Metro process so its bundle uses the LAN backend URL.'
}
try {
    $metroProcess = Start-LoggedProcess `
        -Name 'metro' `
        -FilePath $npm `
        -ArgumentList @('run', 'start:lan') `
        -WorkingDirectory $luqmaRoot `
        -Port 8081 `
        -Address $LanAddress
    if ($metroProcess) {
        [System.IO.File]::WriteAllText($metroModeMarker, $apiOrigin)
    }
} finally {
    if ($null -eq $previousExpoApiUrl) { Remove-Item Env:EXPO_PUBLIC_API_URL -ErrorAction SilentlyContinue }
    else { $env:EXPO_PUBLIC_API_URL = $previousExpoApiUrl }
    if ($null -eq $previousAllowLocalHttp) { Remove-Item Env:IKAL_ALLOW_LOCAL_HTTP -ErrorAction SilentlyContinue }
    else { $env:IKAL_ALLOW_LOCAL_HTTP = $previousAllowLocalHttp }
}

Wait-ForHttp -Name 'public-spa' -Uri $publicOrigin -TimeoutSeconds 120 -Process $publicProcess
Wait-ForHttp -Name 'management-spa' -Uri $managementOrigin -TimeoutSeconds 120 -Process $managementProcess
Wait-ForHttp -Name 'metro' -Uri "$metroOrigin/status" -TimeoutSeconds 300 -Process $metroProcess
Wait-ForHttp -Name 'keycloak' -Uri "$keycloakOrigin/realms/ikal-dev/.well-known/openid-configuration" -TimeoutSeconds 30 -Process $null
Wait-ForHttp -Name 'object-storage' -Uri "$objectStorageOrigin/minio/health/live" -TimeoutSeconds 30 -Process $null

if ($LaunchConnectedAndroid) {
    $adb = Get-Command adb -ErrorAction Stop
    $deviceLines = @(& $adb.Source devices | Where-Object { $_ -match "`tdevice$" })
    if ($deviceLines.Count -ne 1) {
        throw 'LaunchConnectedAndroid requires exactly one authorized Android device.'
    }
    $serial = ($deviceLines[0] -split "`t")[0]
    $reverseList = @(& $adb.Source -s $serial reverse --list)
    foreach ($port in @(8080, 8081, 10000)) {
        if ($reverseList -match "tcp:$port\s+tcp:$port") {
            & $adb.Source -s $serial reverse --remove "tcp:$port" | Out-Null
            if ($LASTEXITCODE -ne 0) {
                throw "ADB reverse mapping for port $port could not be removed."
            }
        }
    }
    $encodedMetroUrl = [Uri]::EscapeDataString($metroOrigin)
    $developmentUrl = "exp+lugma://expo-development-client/?url=$encodedMetroUrl"
    & $adb.Source -s $serial logcat -c | Out-Null
    & $adb.Source -s $serial shell am force-stop com.ikal.luqma | Out-Null
    & $adb.Source -s $serial shell am start -W -a android.intent.action.VIEW -d $developmentUrl com.ikal.luqma | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw 'The Luqma development client could not be launched on the connected Android phone.'
    }
    $appDeadline = [DateTime]::UtcNow.AddMinutes(5)
    $appLogs = ''
    while ([DateTime]::UtcNow -lt $appDeadline) {
        $appLogs = @(& $adb.Source -s $serial logcat -d -t 1000) -join [Environment]::NewLine
        if ($appLogs -match 'ReactNativeJS: Running "main"') { break }
        if ($appLogs -match 'Unable to load script') {
            throw 'Luqma could not load its Metro bundle over the LAN.'
        }
        Start-Sleep -Seconds 2
    }
    if ($appLogs -notmatch 'ReactNativeJS: Running "main"') {
        throw 'Luqma did not initialize React Native over the LAN within five minutes.'
    }
    Write-Host "Launched and verified Luqma on Android device $serial through Wi-Fi (ADB reverse is disabled)."
}

Write-Host ''
Write-Host 'Ikal LAN development stack is ready:'
Write-Host "  Public SPA:     $publicOrigin"
Write-Host "  Management SPA: $managementOrigin"
Write-Host "  Backend API:    $apiOrigin"
Write-Host "  Expo / Metro:   $metroOrigin"
Write-Host "  Keycloak:       $keycloakOrigin"
Write-Host "  Object storage: $objectStorageOrigin"
Write-Host "  Logs:           $logRoot"
