[CmdletBinding()]
param([Parameter(Mandatory)][string]$ApiUrl, [switch]$SkipInstall)
$ErrorActionPreference = 'Stop'
$uri = [Uri]$ApiUrl
if ($uri.Scheme -notin @('http','https') -or -not $uri.IsAbsoluteUri) { throw 'ApiUrl must be an absolute URL reachable by the phone.' }
$previous = @{}
$keys = @('EXPO_PUBLIC_APP_ENV','EXPO_PUBLIC_API_URL','NODE_ENV','EXPO_NO_TELEMETRY',
    'JAVA_HOME','Path','ANDROID_HOME','ANDROID_SDK_ROOT','GRADLE_USER_HOME')
foreach ($key in $keys) { $previous[$key] = [Environment]::GetEnvironmentVariable($key, 'Process') }
Push-Location
try {
    $env:EXPO_PUBLIC_APP_ENV = 'demo'
    & (Join-Path $PSScriptRoot '..\..\Lugma\Build-AndroidApk.ps1') -Configuration Release -ApiUrl $ApiUrl -SkipInstall:$SkipInstall
} finally {
    Pop-Location
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key, $previous[$key], 'Process') }
}
