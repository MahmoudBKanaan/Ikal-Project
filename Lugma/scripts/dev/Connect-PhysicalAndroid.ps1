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
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path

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

function Test-BackendHealth {
  try {
    $response = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/actuator/health' -TimeoutSec 3
    return $response.status -eq 'UP'
  } catch {
    return $false
  }
}

function Wait-ForBackend([DateTime]$Deadline, [System.Diagnostics.Process]$StartedProcess) {
  while ([DateTime]::UtcNow -lt $Deadline) {
    if (Test-BackendHealth) { return $true }

    # A second launcher may win the startup race. Keep waiting while something owns
    # the port instead of treating our helper process exiting as a backend failure.
    if ($StartedProcess -and $StartedProcess.HasExited -and -not (Test-TcpPort 8080)) {
      return $false
    }
    Start-Sleep -Seconds 3
  }
  return (Test-BackendHealth)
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

function Stop-UnresponsiveProjectMetro([string]$ExpectedProjectRoot) {
  $ownerIds = @(
    Get-NetTCPConnection -State Listen -LocalPort 8081 -ErrorAction SilentlyContinue |
      Select-Object -ExpandProperty OwningProcess -Unique
  )
  if ($ownerIds.Count -eq 0) { return }
  if ($ownerIds.Count -ne 1) {
    throw "Metro status is unresponsive and port 8081 has multiple owners: $($ownerIds -join ', ')."
  }

  $ownerId = [int]$ownerIds[0]
  $owner = Get-CimInstance Win32_Process -Filter "ProcessId=$ownerId" -ErrorAction SilentlyContinue
  $commandLine = [string]$owner.CommandLine
  $isThisProjectMetro =
    $commandLine -match [regex]::Escape($ExpectedProjectRoot) -and
    $commandLine -match '(?i)expo(?:\\|/)bin(?:\\|/)cli.+\bstart\b'
  if (-not $isThisProjectMetro) {
    throw "Port 8081 is owned by process $ownerId, but it is not this project's Metro process. Stop it manually before continuing. Command: $commandLine"
  }

  Write-Host "Metro process $ownerId owns port 8081 but failed its status check. Restarting the unresponsive project bundler..."
  Stop-Process -Id $ownerId -Force
  $deadline = [DateTime]::UtcNow.AddSeconds(15)
  while ((Test-TcpPort 8081) -and [DateTime]::UtcNow -lt $deadline) {
    Start-Sleep -Milliseconds 250
  }
  if (Test-TcpPort 8081) {
    throw "The unresponsive Metro process $ownerId stopped, but port 8081 did not close within 15 seconds."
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

if (-not (Test-BackendHealth)) {
  $backendRoot = (Resolve-Path (Join-Path $projectRoot '..\backend')).Path
  $backendLauncher = Join-Path $backendRoot 'scripts\dev\Start-PublicSpaDevBackend.ps1'
  $expoDirectory = Join-Path $projectRoot '.expo'
  New-Item -ItemType Directory -Force -Path $expoDirectory | Out-Null
  $backendOutput = Join-Path $expoDirectory 'backend-usb.stdout.log'
  $backendError = Join-Path $expoDirectory 'backend-usb.stderr.log'
  $backendProcess = $null

  if (Test-TcpPort 8080) {
    Write-Host 'Port 8080 is open but the backend is not healthy. Waiting for the existing process...'
  } else {
    $powerShellCommand = Get-Command powershell.exe -ErrorAction SilentlyContinue
    if (-not $powerShellCommand) {
      throw 'The backend is offline and powershell.exe was not found, so it could not be started automatically.'
    }
    if (-not (Test-Path -LiteralPath $backendLauncher)) {
      throw "The backend is offline and its development launcher was not found at $backendLauncher."
    }

    Write-Host 'The backend is offline. Starting it now; a cold Spring Boot initialization can take several minutes...'
    $backendProcess = Start-Process `
      -FilePath $powerShellCommand.Source `
      -ArgumentList @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', "`"$backendLauncher`"") `
      -WorkingDirectory $backendRoot `
      -WindowStyle Hidden `
      -RedirectStandardOutput $backendOutput `
      -RedirectStandardError $backendError `
      -PassThru
  }

  if (-not (Wait-ForBackend -Deadline ([DateTime]::UtcNow.AddMinutes(5)) -StartedProcess $backendProcess)) {
    $details = @(
      Get-Content -LiteralPath $backendOutput -Tail 30 -ErrorAction SilentlyContinue
      Get-Content -LiteralPath $backendError -Tail 30 -ErrorAction SilentlyContinue
    ) -join [Environment]::NewLine
    throw "The backend did not become healthy within five minutes. Check $backendOutput and $backendError.$([Environment]::NewLine)$details"
  }
  if ($backendProcess -and -not $backendProcess.HasExited) {
    Write-Host "The backend is healthy (launcher process $($backendProcess.Id))."
  } else {
    Write-Host 'The backend is healthy.'
  }
}
$metroStatus = Get-MetroStatus
if (-not (Test-TcpPort 8081) -or $metroStatus -notmatch 'packager-status:running') {
  if (Test-TcpPort 8081) {
    Stop-UnresponsiveProjectMetro -ExpectedProjectRoot $projectRoot
  }
  $npmCommand = Get-Command npm.cmd -ErrorAction SilentlyContinue
  if (-not $npmCommand) {
    throw 'Metro is offline and npm.cmd was not found, so it could not be started automatically.'
  }

  $expoDirectory = Join-Path $projectRoot '.expo'
  New-Item -ItemType Directory -Force -Path $expoDirectory | Out-Null
  $metroOutput = Join-Path $expoDirectory 'metro-usb.stdout.log'
  $metroError = Join-Path $expoDirectory 'metro-usb.stderr.log'
  Write-Host 'Metro is offline. Starting it now; a cold initialization can take up to five minutes...'
  $previousApiUrl = $env:EXPO_PUBLIC_API_URL
  try {
    # The physical-device workflow installs ADB reverse for port 8080 below, so
    # the bundle must use device loopback rather than a possibly stale Wi-Fi IP.
    $env:EXPO_PUBLIC_API_URL = 'http://127.0.0.1:8080'
    $metroProcess = Start-Process `
      -FilePath $npmCommand.Source `
      -ArgumentList @('run', 'start:debug') `
      -WorkingDirectory $projectRoot `
      -WindowStyle Hidden `
      -RedirectStandardOutput $metroOutput `
      -RedirectStandardError $metroError `
      -PassThru
  } finally {
    if ($null -eq $previousApiUrl) {
      Remove-Item Env:EXPO_PUBLIC_API_URL -ErrorAction SilentlyContinue
    } else {
      $env:EXPO_PUBLIC_API_URL = $previousApiUrl
    }
  }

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

$usbForwardPorts = @(8080, 8081)
if (Test-TcpPort 10000) {
  $usbForwardPorts += 10000
} else {
  Write-Warning 'Object storage is offline on port 10000. Lugma will launch normally, but file uploads remain unavailable.'
}
foreach ($port in $usbForwardPorts) {
  & $adbCommand.Source -s $deviceSerial reverse "tcp:$port" "tcp:$port" | Out-Null
}

$reverseList = @(& $adbCommand.Source -s $deviceSerial reverse --list)
foreach ($port in $usbForwardPorts) {
  if (-not ($reverseList -match "tcp:$port\s+tcp:$port")) {
    throw "ADB reverse mapping for port $port could not be verified."
  }
}

Remove-PersistedDebugHost
$routedServices = if ($usbForwardPorts -contains 10000) {
  'backend :8080, dual-stack Metro :8081, and private object storage :10000'
} else {
  'backend :8080 and dual-stack Metro :8081'
}
Write-Host "Physical Android device $deviceSerial has $routedServices routed through USB."

if ($LaunchApp) {
  & $adbCommand.Source -s $deviceSerial logcat -c | Out-Null
  & $adbCommand.Source -s $deviceSerial shell am force-stop com.ikal.luqma | Out-Null
  & $adbCommand.Source -s $deviceSerial shell monkey -p com.ikal.luqma -c android.intent.category.LAUNCHER 1 | Out-Null

  # A first Android bundle on this Windows workspace can take more than 100
  # seconds even after Metro's status endpoint is ready.
  $launchDeadline = [DateTime]::UtcNow.AddMinutes(5)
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
    throw 'Luqma launched but did not initialize React Native within five minutes. Check .expo/metro-usb.stdout.log and adb logcat.'
  }
  Write-Host 'Luqma was restarted and its Metro bundle connection was verified on the phone.'
}
