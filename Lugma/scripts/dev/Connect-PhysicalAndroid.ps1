[CmdletBinding()]
param(
  [string]$Serial,
  [switch]$LaunchApp
)

$ErrorActionPreference = 'Stop'
$adbCommand = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adbCommand) {
  throw 'adb was not found. Install Android platform-tools or add adb to PATH.'
}

$deviceLines = @(
  @(& $adbCommand.Source devices) |
    Where-Object { $_ -match "`tdevice$" }
)

if ($Serial) {
  $deviceLines = @($deviceLines | Where-Object { $_ -match "^$([regex]::Escape($Serial))`t" })
}

if ($deviceLines.Count -eq 0) {
  throw 'No authorized Android device was found. Unlock the phone and accept the USB debugging prompt.'
}
if ($deviceLines.Count -gt 1 -and -not $Serial) {
  throw 'More than one Android device is connected. Re-run with -Serial <device-serial>.'
}

$deviceSerial = ($deviceLines[0] -split "`t")[0]

function Test-TcpPort([int]$Port) {
  $client = [System.Net.Sockets.TcpClient]::new()
  try {
    $connection = $client.ConnectAsync('127.0.0.1', $Port)
    if (-not $connection.Wait(1500)) { return $false }
    return $client.Connected
  } catch {
    return $false
  } finally {
    $client.Dispose()
  }
}

function Get-MetroStatus {
  try {
    $response = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8081/status' -TimeoutSec 3
    if ($response.Content -is [byte[]]) {
      return [System.Text.Encoding]::UTF8.GetString($response.Content)
    }
    return [string]$response.Content
  } catch {
    return $null
  }
}

function Remove-PersistedDebugHost {
  $preferenceFile = 'shared_prefs/com.ikal.luqma_preferences.xml'
  $readCommand = "run-as com.ikal.luqma sh -c 'if [ -f $preferenceFile ]; then cat $preferenceFile; fi'"
  $content = @(& $adbCommand.Source -s $deviceSerial shell $readCommand) -join ''
  if ($LASTEXITCODE -ne 0 -or $content -notmatch 'debug_http_host') { return }

  $updated = $content -replace '<string name="debug_http_host">[^<]*</string>', ''
  $encoded = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes($updated))
  & $adbCommand.Source -s $deviceSerial shell "run-as com.ikal.luqma sh -c 'echo $encoded | base64 -d > $preferenceFile'" | Out-Null
  if ($LASTEXITCODE -ne 0) {
    throw 'Could not clear the persisted React Native debug host from the phone.'
  }
  Write-Host 'Cleared the stale React Native debug-host override; USB loopback is authoritative.'
}

if (-not (Test-TcpPort 8080)) {
  throw 'The backend is not listening on PC port 8080. Start it before connecting the phone.'
}
$metroStatus = Get-MetroStatus
if (-not (Test-TcpPort 8081) -or $metroStatus -notmatch 'packager-status:running') {
  $npmCommand = Get-Command npm.cmd -ErrorAction SilentlyContinue
  if (-not $npmCommand) {
    throw 'Metro is offline and npm.cmd was not found, so it could not be started automatically.'
  }

  $projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
  $expoDirectory = Join-Path $projectRoot '.expo'
  New-Item -ItemType Directory -Force -Path $expoDirectory | Out-Null
  $metroOutput = Join-Path $expoDirectory 'metro-usb.stdout.log'
  $metroError = Join-Path $expoDirectory 'metro-usb.stderr.log'
  Write-Host 'Metro is offline. Starting it now; a cold initialization can take up to five minutes...'
  $metroProcess = Start-Process `
    -FilePath $npmCommand.Source `
    -ArgumentList @('run', 'start:debug') `
    -WorkingDirectory $projectRoot `
    -WindowStyle Hidden `
    -RedirectStandardOutput $metroOutput `
    -RedirectStandardError $metroError `
    -PassThru

  # Expo SDK 57 can spend more than three minutes initializing its dependency graph on a cold
  # Windows start. Keep the launcher alive long enough to finish USB routing and app verification.
  $metroDeadline = [DateTime]::UtcNow.AddMinutes(5)
  while ((Get-MetroStatus) -notmatch 'packager-status:running' -and [DateTime]::UtcNow -lt $metroDeadline) {
    if ($metroProcess.HasExited) {
      $details = @(
        Get-Content -LiteralPath $metroOutput -Tail 30 -ErrorAction SilentlyContinue
        Get-Content -LiteralPath $metroError -Tail 30 -ErrorAction SilentlyContinue
      ) -join [Environment]::NewLine
      throw "Metro exited before opening port 8081.$([Environment]::NewLine)$details"
    }
    Start-Sleep -Seconds 3
  }
  if ((Get-MetroStatus) -notmatch 'packager-status:running') {
    throw "Metro did not expose its IPv4 status endpoint within five minutes. Check $metroOutput and $metroError."
  }
  Write-Host "Metro is ready (process $($metroProcess.Id))."
}

& $adbCommand.Source -s $deviceSerial reverse tcp:8080 tcp:8080 | Out-Null
& $adbCommand.Source -s $deviceSerial reverse tcp:8081 tcp:8081 | Out-Null

$reverseList = @(& $adbCommand.Source -s $deviceSerial reverse --list)
foreach ($port in 8080, 8081) {
  if (-not ($reverseList -match "tcp:$port\s+tcp:$port")) {
    throw "ADB reverse mapping for port $port could not be verified."
  }
}

Remove-PersistedDebugHost
Write-Host "Physical Android device $deviceSerial has backend :8080 and dual-stack Metro :8081 routed through USB."

if ($LaunchApp) {
  & $adbCommand.Source -s $deviceSerial logcat -c | Out-Null
  & $adbCommand.Source -s $deviceSerial shell am force-stop com.ikal.luqma | Out-Null
  & $adbCommand.Source -s $deviceSerial shell monkey -p com.ikal.luqma -c android.intent.category.LAUNCHER 1 | Out-Null

  $launchDeadline = [DateTime]::UtcNow.AddSeconds(90)
  $launchLogs = ''
  while ([DateTime]::UtcNow -lt $launchDeadline) {
    $launchLogs = @(& $adbCommand.Source -s $deviceSerial logcat -d -t 500 2>$null) -join [Environment]::NewLine
    if ($launchLogs -match 'ReactNativeJS: Running "main"') { break }
    if ($launchLogs -match 'Unable to load script') {
      throw 'Luqma could not load its JavaScript bundle through ADB reverse. Stop Metro, run npm run start:debug, then rerun npm run android:usb.'
    }
    Start-Sleep -Seconds 2
  }
  if ($launchLogs -notmatch 'ReactNativeJS: Running "main"') {
    throw 'Luqma launched but did not initialize React Native within 90 seconds. Check .expo/metro-usb.stdout.log and adb logcat.'
  }
  Write-Host 'Luqma was restarted and its Metro bundle connection was verified on the phone.'
}
