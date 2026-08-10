[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',
    [string]$BackendRoot
)

$ErrorActionPreference = 'Stop'
$BackendRoot = if ($BackendRoot) { $BackendRoot } else { Join-Path $PSScriptRoot '..\..\..\backend' }
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$contractDirectory = Join-Path $spaRoot 'contracts\openapi'
$snapshotPath = Join-Path $contractDirectory 'ikal-public-api-v1.json'
$manifestPath = Join-Path $contractDirectory 'manifest.json'
$generatedDirectory = Join-Path $spaRoot 'src\shared\api\generated'
$contractUrl = $BackendOrigin.TrimEnd('/') + '/api-docs/ikal-public-api-v1'
$temporaryPath = [System.IO.Path]::GetTempFileName()

New-Item -ItemType Directory -Force -Path $contractDirectory | Out-Null

try {
    Invoke-WebRequest -Uri $contractUrl -UseBasicParsing -TimeoutSec 60 -OutFile $temporaryPath
    $contract = Get-Content -LiteralPath $temporaryPath -Raw | ConvertFrom-Json
    if (-not $contract.openapi -or -not $contract.paths) {
        throw 'The downloaded document is not a usable OpenAPI contract.'
    }

    $paths = @($contract.paths.PSObject.Properties.Name)
    if ($paths.Count -eq 0) {
        throw 'The public OpenAPI contract contains no operations.'
    }
    $unexpectedPaths = @($paths | Where-Object { $_ -notlike '/api/v1/public/*' })
    if ($unexpectedPaths.Count -gt 0) {
        throw "Public contract contains non-public paths: $($unexpectedPaths -join ', ')"
    }

    Move-Item -LiteralPath $temporaryPath -Destination $snapshotPath -Force
} finally {
    if (Test-Path -LiteralPath $temporaryPath) {
        Remove-Item -LiteralPath $temporaryPath -Force
    }
}

$backendRevision = (& git -C $BackendRoot rev-parse HEAD).Trim()
if ($LASTEXITCODE -ne 0 -or -not $backendRevision) {
    throw 'Could not determine the backend Git revision.'
}
$backendDirty = [bool](& git -C $BackendRoot status --porcelain --untracked-files=no)
$checksum = (Get-FileHash -LiteralPath $snapshotPath -Algorithm SHA256).Hash.ToLowerInvariant()
$manifest = [ordered]@{
    schemaVersion = 1
    contract = 'ikal-public-api-v1'
    sourceUrl = $contractUrl
    backendCommit = $backendRevision
    backendWorkingTreeDirty = $backendDirty
    sha256 = $checksum
    capturedAtUtc = (Get-Date).ToUniversalTime().ToString('o')
}
$manifest | ConvertTo-Json | Set-Content -LiteralPath $manifestPath -Encoding utf8

Push-Location $spaRoot
try {
    & npm.cmd run api:generate
    if ($LASTEXITCODE -ne 0) { throw 'TypeScript client generation failed.' }
    & npm.cmd run typecheck:generated
    if ($LASTEXITCODE -ne 0) { throw 'Generated TypeScript client failed strict compilation.' }
    & npm.cmd run typecheck:fixtures
    if ($LASTEXITCODE -ne 0) { throw 'Typed contract fixtures failed strict compilation.' }
} finally {
    Pop-Location
}

Write-Output "Captured $($paths.Count) public paths from $contractUrl"
Write-Output "Backend commit: $backendRevision (working tree dirty: $backendDirty)"
Write-Output "OpenAPI SHA-256: $checksum"
Write-Output "Generated client: $generatedDirectory"
