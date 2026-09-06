[CmdletBinding()]
param(
    [ValidateSet('Debug', 'Release')]
    [string]$Configuration = 'Release',
[ValidateSet('BlueStacks', 'UsbDevice')]
[string]$LocalTarget = 'UsbDevice',
    [switch]$Install,
    [string]$DeviceSerial,
    [switch]$SkipInstall,
    [switch]$SkipPrebuild,
    [switch]$Universal,
    [string]$ApiUrl = ''
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$AndroidRoot = Join-Path $ProjectRoot 'android'
$IsDemo = $env:EXPO_PUBLIC_APP_ENV -eq 'demo'
$ApplicationId = if ($IsDemo) { 'com.ikal.luqma.demo' } else { 'com.ikal.luqma' }
$OutputApk = Join-Path $ProjectRoot $(if ($IsDemo) { 'Luqma-Demo.apk' } else { 'Luqma.apk' })
$ToolRoot = Join-Path $ProjectRoot '.build-tools'
$ToolDrive = 'L:'
$GradleHome = "$ToolDrive\gradle-home"
$LocalSdkRoot = "$ToolDrive\android-sdk"
$NdkRoot = "$LocalSdkRoot\ndk\27.1.12297006"
$CmakeRoot = "$LocalSdkRoot\cmake\3.22.1"
$JavaRoot = "$GradleHome\jdks\eclipse_adoptium-17-amd64-windows.2"
$SdkRoot = if ($env:ANDROID_HOME) {
    $env:ANDROID_HOME
} elseif ($env:ANDROID_SDK_ROOT) {
    $env:ANDROID_SDK_ROOT
} else {
    Join-Path $env:LOCALAPPDATA 'Android\Sdk'
}

function Assert-Command {
    param([Parameter(Mandatory)][string]$Name)
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "Required command '$Name' was not found on PATH."
    }
}

Set-Location -LiteralPath $ProjectRoot
$LocalApiUrl = if ($ApiUrl) { $ApiUrl.TrimEnd('/') } elseif ($LocalTarget -eq 'UsbDevice') { 'http://127.0.0.1:8080' } else { 'http://10.0.2.2:8080' }
Write-Warning "LOCAL TESTING BUILD: API URL is $LocalApiUrl and cleartext HTTP is enabled only for local hosts. Do not distribute this configuration to production."
Assert-Command -Name 'node'
Assert-Command -Name 'npm.cmd'
Assert-Command -Name 'npx.cmd'

New-Item -ItemType Directory -Path $ToolRoot -Force | Out-Null
if (-not (Test-Path -LiteralPath "$ToolDrive\" -PathType Container)) {
    & subst.exe $ToolDrive $ToolRoot
    if ($LASTEXITCODE -ne 0) { throw "Could not map $ToolDrive to '$ToolRoot'." }
}

if (-not (Test-Path -LiteralPath $SdkRoot -PathType Container)) {
    throw "Android SDK was not found at '$SdkRoot'. Install it with Android Studio or set ANDROID_HOME."
}

$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot
$env:GRADLE_USER_HOME = $GradleHome
$env:EXPO_NO_TELEMETRY = '1'
$env:NODE_ENV = if ($Configuration -eq 'Release') { 'production' } else { 'development' }
$env:EXPO_PUBLIC_API_URL = $LocalApiUrl

if (Test-Path -LiteralPath $JavaRoot -PathType Container) {
    $env:JAVA_HOME = $JavaRoot
    $env:Path = "$(Join-Path $JavaRoot 'bin');$env:Path"
}
Assert-Command -Name 'java'

New-Item -ItemType Directory -Path $GradleHome -Force | Out-Null

if (-not $SkipInstall) {
    if (Test-Path -LiteralPath (Join-Path $ProjectRoot 'package-lock.json')) {
        & npm.cmd ci
    } else {
        & npm.cmd install
    }
    if ($LASTEXITCODE -ne 0) { throw 'npm dependency installation failed.' }
}

# Prepare the supplied English default and Arabic locale launcher and splash
# resources. Expo plugins repeat generation after prebuild for persistence.
& npm.cmd run brand:prepare:android
if ($LASTEXITCODE -ne 0) { throw 'Could not prepare the localized Android launcher icons.' }

& npm.cmd run typecheck
if ($LASTEXITCODE -ne 0) { throw 'TypeScript validation failed.' }

if (-not $SkipPrebuild -or -not (Test-Path -LiteralPath $AndroidRoot -PathType Container)) {
    & npx.cmd expo prebuild --platform android --no-install
    if ($LASTEXITCODE -ne 0) { throw 'Expo Android prebuild failed.' }
}

$LocalProperties = Join-Path $AndroidRoot 'local.properties'
$EscapedSdk = $SdkRoot.Replace('\', '\\')
$Properties = @("sdk.dir=$EscapedSdk")
if (Test-Path -LiteralPath $NdkRoot -PathType Container) {
    $Properties += "ndk.dir=$($NdkRoot.Replace('\', '\\'))"
}
if (Test-Path -LiteralPath $CmakeRoot -PathType Container) {
    $Properties += "cmake.dir=$($CmakeRoot.Replace('\', '\\'))"
}
Set-Content -LiteralPath $LocalProperties -Value $Properties -Encoding ascii

$GradleWrapper = Join-Path $AndroidRoot 'gradlew.bat'
if (-not (Test-Path -LiteralPath $GradleWrapper -PathType Leaf)) {
    throw "Gradle wrapper was not generated at '$GradleWrapper'."
}

$GradleTask = if ($Configuration -eq 'Release') { 'assembleRelease' } else { 'assembleDebug' }
if ($IsDemo) { $GradleTask = ":app:$GradleTask" }
$GradleArguments = @('--no-daemon', $GradleTask)
if ($IsDemo) { $GradleArguments += '--max-workers=2' }
if ($Configuration -eq 'Release') {
    $GradleArguments += '-Pandroid.enableMinifyInReleaseBuilds=true'
    $GradleArguments += '-Pandroid.enableShrinkResourcesInReleaseBuilds=true'
    $GradleArguments += '-Pexpo.useLegacyPackaging=true'
}
if (-not $Universal) {
    $GradleArguments += '-PreactNativeArchitectures=arm64-v8a'
}
Push-Location -LiteralPath $AndroidRoot
try {
    & $GradleWrapper @GradleArguments
    if ($LASTEXITCODE -ne 0) { throw "Gradle task '$GradleTask' failed." }
} finally {
    Pop-Location
}

$Variant = $Configuration.ToLowerInvariant()
$SourceApk = Join-Path $AndroidRoot "app\build\outputs\apk\$Variant\app-$Variant.apk"
if (-not (Test-Path -LiteralPath $SourceApk -PathType Leaf)) {
    throw "Expected APK was not produced at '$SourceApk'."
}

Copy-Item -LiteralPath $SourceApk -Destination $OutputApk -Force
$Hash = (Get-FileHash -LiteralPath $OutputApk -Algorithm SHA256).Hash
$SizeMb = [math]::Round((Get-Item -LiteralPath $OutputApk).Length / 1MB, 2)

Write-Host ''
Write-Host "APK built successfully: $OutputApk"
Write-Host "Configuration: $Configuration"
Write-Host "Architectures: $(if ($Universal) { 'arm64-v8a, armeabi-v7a, x86, x86_64' } else { 'arm64-v8a' })"
Write-Host "Size: $SizeMb MB"
Write-Host "SHA-256: $Hash"

if ($Install) {
    $Adb = Join-Path $SdkRoot 'platform-tools\adb.exe'
    if (-not (Test-Path -LiteralPath $Adb -PathType Leaf)) {
        throw "ADB was not found at '$Adb'."
    }

    $ConnectedDevices = @(
        & $Adb devices |
            Select-Object -Skip 1 |
            ForEach-Object { ($_ -split '\s+')[0] } |
            Where-Object { $_ }
    )
    if ($LASTEXITCODE -ne 0) { throw 'Could not query connected Android devices.' }

    $SelectedDevice = $DeviceSerial
    if (-not $SelectedDevice) {
        if ($ConnectedDevices.Count -eq 0) { throw 'No authorized Android device is connected.' }
        if ($ConnectedDevices.Count -gt 1) {
            throw "Multiple Android devices are connected. Rerun with -DeviceSerial <serial>. Found: $($ConnectedDevices -join ', ')"
        }
        $SelectedDevice = $ConnectedDevices[0]
    } elseif ($SelectedDevice -notin $ConnectedDevices) {
        throw "Android device '$SelectedDevice' is not connected or authorized."
    }

    if ($LocalTarget -eq 'UsbDevice') {
        $ApiPort = ([Uri]$LocalApiUrl).Port
        & $Adb -s $SelectedDevice reverse "tcp:$ApiPort" "tcp:$ApiPort"
        if ($LASTEXITCODE -ne 0) { throw "Could not reverse backend port $ApiPort." }
        if ($Configuration -eq 'Debug') {
            & $Adb -s $SelectedDevice reverse tcp:8081 tcp:8081
            if ($LASTEXITCODE -ne 0) { throw 'Could not reverse Metro port 8081.' }
        }
    }

    if ($Configuration -eq 'Debug') {
        try {
            $MetroStatus = (Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8081/status' -TimeoutSec 5).Content
            if ($MetroStatus -is [byte[]]) {
                $MetroStatus = [System.Text.Encoding]::UTF8.GetString($MetroStatus)
            }
        } catch {
            throw 'The debug APK requires Metro, but 127.0.0.1:8081 is not healthy. Run "npm run start:debug" for the required dual-stack listener, then rerun this command. A release APK does not require Metro.'
        }
        if ($MetroStatus -notmatch 'packager-status:running') {
            throw "Metro returned an unexpected status: $MetroStatus"
        }
    }

    & $Adb -s $SelectedDevice install -r $OutputApk
    if ($LASTEXITCODE -ne 0) { throw "Could not install the APK on '$SelectedDevice'." }

    & $Adb -s $SelectedDevice shell am force-stop $ApplicationId
    & $Adb -s $SelectedDevice shell monkey -p $ApplicationId -c android.intent.category.LAUNCHER 1 | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "The APK installed, but Luqma could not be launched on '$SelectedDevice'." }

    Write-Host "Installed and launched on device: $SelectedDevice"
    if ($LocalTarget -eq 'UsbDevice') {
        Write-Host "Backend through USB: $LocalApiUrl -> host port $ApiPort"
    }
}
