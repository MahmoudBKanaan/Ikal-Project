[CmdletBinding()]
param(
  [ValidateRange(2, 300)]
  [int]$PollSeconds = 5,
  [switch]$Once
)

$ErrorActionPreference = 'Continue'
$adbCommand = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adbCommand) {
  throw 'adb was not found. Install Android platform-tools or add adb to PATH.'
}

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$connectScript = Join-Path $PSScriptRoot 'Connect-PhysicalAndroid.ps1'
$logDirectory = Join-Path $projectRoot '.expo'
$logPath = Join-Path $logDirectory 'adb-connection-watcher.log'
New-Item -ItemType Directory -Force -Path $logDirectory | Out-Null

function Write-WatcherLog([string]$Message) {
  $line = "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') $Message"
  Add-Content -LiteralPath $logPath -Value $line
  Write-Host $line
}

function Get-AuthorizedDevices {
  return @(
    @(& $adbCommand.Source devices 2>$null) |
      Where-Object { $_ -match "^([^`t]+)`tdevice$" } |
      ForEach-Object { ($_ -split "`t")[0] }
  )
}

function Test-TcpPort([int]$Port) {
  $client = [System.Net.Sockets.TcpClient]::new()
  try {
    $connection = $client.ConnectAsync('127.0.0.1', $Port)
    if (-not $connection.Wait(1000)) { return $false }
    return $client.Connected
  } catch {
    return $false
  } finally {
    $client.Dispose()
  }
}

function Test-BackendHealth {
  try {
    $response = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/actuator/health' -TimeoutSec 2
    return $response.status -eq 'UP'
  } catch {
    return $false
  }
}

function Test-MetroHealth {
  try {
    $response = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8081/status' -TimeoutSec 2
    $content = if ($response.Content -is [byte[]]) {
      [System.Text.Encoding]::UTF8.GetString($response.Content)
    } else {
      [string]$response.Content
    }
    return $content -match 'packager-status:running'
  } catch {
    return $false
  }
}

function Test-RequiredReverseMappings([string]$Serial) {
  $mappings = @(& $adbCommand.Source -s $Serial reverse --list 2>$null)
  if ($LASTEXITCODE -ne 0) { return $false }
  return ($mappings -match 'tcp:8080\s+tcp:8080') -and
    ($mappings -match 'tcp:8081\s+tcp:8081')
}

function Repair-DeviceConnection([string]$Serial) {
  Write-WatcherLog "Repairing Luqma development connection for Android device $Serial."
  $appPid = (@(& $adbCommand.Source -s $Serial shell pidof com.ikal.luqma 2>$null) -join '').Trim()
  $arguments = @(
    '-NoProfile',
    '-ExecutionPolicy', 'Bypass',
    '-File', $connectScript,
    '-Serial', $Serial
  )
  if ($appPid) {
    $arguments += '-LaunchApp'
    Write-WatcherLog "Luqma is already running on $Serial; it will be restarted after routing is repaired."
  }
  $output = @(
    & powershell.exe @arguments 2>&1
  )
  foreach ($line in $output) {
    Write-WatcherLog "[$Serial] $line"
  }
  if ($LASTEXITCODE -ne 0) {
    Write-WatcherLog "Repair failed for $Serial; the watcher will retry in $PollSeconds seconds."
    return $false
  }
  Write-WatcherLog "Luqma connection is ready for $Serial."
  return $true
}

Write-WatcherLog "Watcher started for $projectRoot."
$knownDevices = @{}

do {
  $devices = @(Get-AuthorizedDevices)
  $connected = @{}
  foreach ($serial in $devices) {
    $connected[$serial] = $true
    if (-not $knownDevices.ContainsKey($serial)) {
      Write-WatcherLog "Authorized Android device connected: $serial."
      $knownDevices[$serial] = $false
    }

    $healthy = (Test-RequiredReverseMappings $serial) -and
      (Test-BackendHealth) -and (Test-MetroHealth)
    if (-not $healthy) {
      $healthy = Repair-DeviceConnection $serial
    }
    $knownDevices[$serial] = $healthy
  }

  foreach ($serial in @($knownDevices.Keys)) {
    if (-not $connected.ContainsKey($serial)) {
      Write-WatcherLog "Android device disconnected: $serial."
      $knownDevices.Remove($serial)
    }
  }

  if (-not $Once) {
    Start-Sleep -Seconds $PollSeconds
  }
} while (-not $Once)

Write-WatcherLog 'One-time watcher check completed.'
