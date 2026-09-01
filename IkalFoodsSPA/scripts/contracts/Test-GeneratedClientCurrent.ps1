[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$contractPath = [System.IO.Path]::Combine(
    $spaRoot,
    'contracts',
    'openapi',
    'ikal-public-api-v1.json'
)
$checkedInDirectory = [System.IO.Path]::Combine(
    $spaRoot,
    'src',
    'shared',
    'api',
    'generated'
)
$generatorDirectory = [System.IO.Path]::Combine($spaRoot, 'node_modules', '.bin')
$generatorName = if ([System.Environment]::OSVersion.Platform -eq 'Win32NT') {
    'openapi-ts.cmd'
} else {
    'openapi-ts'
}
$generator = Join-Path $generatorDirectory $generatorName
$temporaryParent = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$temporaryDirectory = Join-Path $temporaryParent ('ikal-public-client-check-' + [guid]::NewGuid().ToString('N'))
$temporaryDirectory = [System.IO.Path]::GetFullPath($temporaryDirectory)
$directorySeparator = [System.IO.Path]::DirectorySeparatorChar
$temporaryParentPrefix = $temporaryParent.TrimEnd('\', '/') + $directorySeparator

if (-not $temporaryDirectory.StartsWith($temporaryParentPrefix, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw 'Refusing to create a comparison directory outside the system temporary directory.'
}
if (-not (Test-Path -LiteralPath $contractPath -PathType Leaf)) {
    throw "Checked-in OpenAPI snapshot is missing: $contractPath"
}
if (-not (Test-Path -LiteralPath $checkedInDirectory -PathType Container)) {
    throw "Checked-in generated client is missing: $checkedInDirectory"
}
if (-not (Test-Path -LiteralPath $generator -PathType Leaf)) {
    throw 'OpenAPI generator is not installed. Run npm install.'
}

function Get-TreeHashMap([string]$Root) {
    $map = @{}
    $rootPath = [System.IO.Path]::GetFullPath($Root).TrimEnd('\', '/') + $directorySeparator
    Get-ChildItem -LiteralPath $Root -Recurse -File | ForEach-Object {
        $filePath = [System.IO.Path]::GetFullPath($_.FullName)
        if (-not $filePath.StartsWith($rootPath, [System.StringComparison]::OrdinalIgnoreCase)) {
            throw "Generated file resolved outside the expected tree: $filePath"
        }
        $relative = $filePath.Substring($rootPath.Length).Replace('\', '/')
        $stream = [System.IO.File]::OpenRead($_.FullName)
        try {
            $sha256 = [System.Security.Cryptography.SHA256]::Create()
            try {
                $map[$relative] = [System.BitConverter]::ToString(
                    $sha256.ComputeHash($stream)
                ).Replace('-', '')
            } finally {
                $sha256.Dispose()
            }
        } finally {
            $stream.Dispose()
        }
    }
    return $map
}

New-Item -ItemType Directory -Path $temporaryDirectory | Out-Null
try {
    & $generator --input $contractPath --output $temporaryDirectory --plugins `
        '@hey-api/client-fetch' '@hey-api/typescript' '@hey-api/sdk' --silent --no-log-file
    if ($LASTEXITCODE -ne 0) { throw 'Temporary OpenAPI client generation failed.' }

    $expected = Get-TreeHashMap $checkedInDirectory
    $actual = Get-TreeHashMap $temporaryDirectory
    $differences = [System.Collections.Generic.List[string]]::new()

    foreach ($path in $expected.Keys) {
        if (-not $actual.ContainsKey($path)) { $differences.Add("missing after generation: $path"); continue }
        if ($expected[$path] -ne $actual[$path]) { $differences.Add("changed: $path") }
    }
    foreach ($path in $actual.Keys) {
        if (-not $expected.ContainsKey($path)) { $differences.Add("new after generation: $path") }
    }

    if ($differences.Count -gt 0) {
        throw "Generated Public API client is stale relative to the checked-in snapshot.`n$($differences -join "`n")`nRun npm run api:generate and commit the result."
    }
    Write-Output "PASS generated client is current ($($expected.Count) files)."
} finally {
    if (Test-Path -LiteralPath $temporaryDirectory) {
        $resolved = [System.IO.Path]::GetFullPath($temporaryDirectory)
        if (-not $resolved.StartsWith($temporaryParentPrefix, [System.StringComparison]::OrdinalIgnoreCase)) {
            throw 'Refusing to remove an unexpected temporary directory.'
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
