<#
.SYNOPSIS
  X-020: Archive local test reports, screenshots, OpenAPI checksum, and git commits.

.DESCRIPTION
  Builds a timestamped evidence bundle under:
    docs/controlled/evidence/local-completion/runs/<stamp>/

  Includes:
  - OpenAPI manifest checksum + contract path
  - Frontend and backend git commit SHAs (and dirty flags)
  - Copies of playwright-report / test-results when present
  - Package scripts inventory for re-run
  - MANIFEST.md suitable for Local Dev Operational sign-off

.PARAMETER BackendRoot
  Path to backend repo (default ../backend).

.PARAMETER IncludePlaywrightHtml
  Copy playwright-report HTML (can be large). Default: true.

.PARAMETER Stamp
  Optional fixed stamp folder name (default: yyyy-MM-dd_HHmmss).
#>
[CmdletBinding()]
param(
    [string]$BackendRoot = '',
    [bool]$IncludePlaywrightHtml = $true,
    [string]$Stamp = ''
)

$ErrorActionPreference = 'Stop'
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not $BackendRoot) {
    $BackendRoot = (Resolve-Path (Join-Path $spaRoot '..\backend')).Path
}

if (-not $Stamp) {
    $Stamp = Get-Date -Format 'yyyy-MM-dd_HHmmss'
}

$evidenceRoot = Join-Path $spaRoot 'docs\controlled\evidence\local-completion'
$runDir = Join-Path $evidenceRoot "runs\$Stamp"
$artifactsDir = Join-Path $runDir 'artifacts'
New-Item -ItemType Directory -Force -Path $artifactsDir | Out-Null

function Get-GitMeta([string]$RepoPath) {
    $meta = [ordered]@{
        path              = $RepoPath
        exists            = (Test-Path -LiteralPath $RepoPath)
        commit            = ''
        shortCommit       = ''
        branch            = ''
        dirty             = $false
        statusPorcelain   = ''
    }
    if (-not $meta.exists) { return $meta }
    Push-Location $RepoPath
    try {
        $meta.commit = (& git rev-parse HEAD 2>$null)
        $meta.shortCommit = (& git rev-parse --short HEAD 2>$null)
        $meta.branch = (& git rev-parse --abbrev-ref HEAD 2>$null)
        $status = (& git status --porcelain 2>$null)
        $meta.statusPorcelain = ($status -join "`n")
        $meta.dirty = [bool]$status
    }
    catch {
        $meta.commit = 'unavailable'
    }
    finally {
        Pop-Location
    }
    return $meta
}

$frontend = Get-GitMeta $spaRoot
# SPA may be nested; also record monorepo root if present.
$repoRoot = (Resolve-Path (Join-Path $spaRoot '..')).Path
$rootMeta = Get-GitMeta $repoRoot
$backend = Get-GitMeta $BackendRoot

$openapiManifest = Join-Path $spaRoot 'contracts\openapi\manifest.json'
$openapiSnapshot = Join-Path $spaRoot 'contracts\openapi\ikal-public-api-v1.json'
$openapi = [ordered]@{
    manifestPath = $openapiManifest
    snapshotPath = $openapiSnapshot
    manifest     = $null
    snapshotSha256 = ''
}

if (Test-Path -LiteralPath $openapiManifest) {
    $openapi.manifest = Get-Content -LiteralPath $openapiManifest -Raw | ConvertFrom-Json
    Copy-Item -LiteralPath $openapiManifest -Destination (Join-Path $artifactsDir 'openapi-manifest.json') -Force
}
if (Test-Path -LiteralPath $openapiSnapshot) {
    $hash = Get-FileHash -LiteralPath $openapiSnapshot -Algorithm SHA256
    $openapi.snapshotSha256 = $hash.Hash.ToLowerInvariant()
    # Do not copy the full OpenAPI JSON by default (large); checksum is authoritative.
    Set-Content -LiteralPath (Join-Path $artifactsDir 'openapi-sha256.txt') -Value $openapi.snapshotSha256
}

# Copy reports when present
$copyMap = @(
    @{ Src = (Join-Path $spaRoot 'playwright-report'); Dst = (Join-Path $artifactsDir 'playwright-report'); Enabled = $IncludePlaywrightHtml }
    @{ Src = (Join-Path $spaRoot 'test-results'); Dst = (Join-Path $artifactsDir 'test-results'); Enabled = $true }
    @{ Src = (Join-Path $spaRoot 'coverage'); Dst = (Join-Path $artifactsDir 'coverage'); Enabled = $true }
)

foreach ($entry in $copyMap) {
    if (-not $entry.Enabled) { continue }
    if (Test-Path -LiteralPath $entry.Src) {
        Copy-Item -LiteralPath $entry.Src -Destination $entry.Dst -Recurse -Force
    }
}

# Snapshot package scripts for re-run instructions
$packageJson = Join-Path $spaRoot 'package.json'
if (Test-Path -LiteralPath $packageJson) {
    Copy-Item -LiteralPath $packageJson -Destination (Join-Path $artifactsDir 'package.json') -Force
}

# Manual acceptance placeholders
$manualKeyboard = Join-Path $runDir 'manual-keyboard.md'
$manualSr = Join-Path $runDir 'manual-screen-reader.md'
if (-not (Test-Path -LiteralPath $manualKeyboard)) {
    Set-Content -LiteralPath $manualKeyboard -Value @"
# Manual keyboard acceptance (X-018)

- Run date:
- Operator:
- Viewport: 390×844

| Check | Result (pass/fail) | Notes |
|---|---|---|
| K-01 Skip link |  |  |
| K-02 Header order |  |  |
| K-03 Bottom nav |  |  |
| K-04 More sheet |  |  |
| K-05 Forms |  |  |
| K-06 Error summary |  |  |
| K-07 Dialogs/sheets |  |  |
| K-08 Application shell |  |  |
| K-09 Focus-visible |  |  |
| K-10 Language switch |  |  |

See ``docs/design-system/A11Y_KEYBOARD_SR_ACCEPTANCE.md``.
"@
}
if (-not (Test-Path -LiteralPath $manualSr)) {
    Set-Content -LiteralPath $manualSr -Value @"
# Manual screen-reader acceptance (X-018)

- Run date:
- Operator:
- Tool (NVDA / VoiceOver / other):

| Check | Result (pass/fail) | Notes |
|---|---|---|
| SR-01 Page title / h1 |  |  |
| SR-02 Landmarks |  |  |
| SR-03 Nav names |  |  |
| SR-04 Forms |  |  |
| SR-05 Status panels |  |  |
| SR-06 Live regions |  |  |
| SR-07 Legal reader |  |  |
| SR-08 CV upload |  |  |
| SR-09 Language |  |  |
| SR-10 Generic unavailable |  |  |

See ``docs/design-system/A11Y_KEYBOARD_SR_ACCEPTANCE.md``.
"@
}

$manifestBody = @"
# Local completion evidence (X-020)

- Recorded (UTC): $((Get-Date).ToUniversalTime().ToString('o'))
- Stamp: $Stamp
- Bundle path: ``docs/controlled/evidence/local-completion/runs/$Stamp/``

## Git commits

| Tree | Path | Branch | Commit | Dirty |
|---|---|---|---|---|
| Frontend SPA | $($frontend.path) | $($frontend.branch) | ``$($frontend.commit)`` | $($frontend.dirty) |
| Backend | $($backend.path) | $($backend.branch) | ``$($backend.commit)`` | $($backend.dirty) |
| Repo root | $($rootMeta.path) | $($rootMeta.branch) | ``$($rootMeta.commit)`` | $($rootMeta.dirty) |

## OpenAPI

| Field | Value |
|---|---|
| Contract | $($openapi.manifest.contract) |
| Manifest SHA-256 | ``$($openapi.manifest.sha256)`` |
| Snapshot file SHA-256 | ``$($openapi.snapshotSha256)`` |
| Captured at (manifest) | $($openapi.manifest.capturedAtUtc) |
| Backend commit (manifest) | ``$($openapi.manifest.backendCommit)`` |

## Artifacts included

| Artifact | Present |
|---|---|
| playwright-report | $(Test-Path (Join-Path $artifactsDir 'playwright-report')) |
| test-results | $(Test-Path (Join-Path $artifactsDir 'test-results')) |
| coverage | $(Test-Path (Join-Path $artifactsDir 'coverage')) |
| openapi-manifest.json | $(Test-Path (Join-Path $artifactsDir 'openapi-manifest.json')) |
| openapi-sha256.txt | $(Test-Path (Join-Path $artifactsDir 'openapi-sha256.txt')) |
| manual-keyboard.md | true |
| manual-screen-reader.md | true |

## Recommended commands that produced this evidence

``````powershell
Set-Location .\IkalFoodsSPA
npm run unit:x-pack
npm run unit:x-pack-2
npm run unit:x-pack-3
npm run component:x-pack
npm run contract:x-pack
npm run e2e:x-pack
npm run e2e:scenarios
npm run e2e:visual
npm run a11y:x-pack
# Optional full reset + suite:
# npm run suite:full:local -- -ConfirmReset -StartServices
npm run evidence:archive:local
``````

## Sign-off

| Role | Name | Date | Result |
|---|---|---|---|
| Frontend Lead |  |  |  |
| QA Lead |  |  |  |
| Backend API Owner |  |  |  |

Status values: Pass / Pass with notes / Blocked.
"@

Set-Content -LiteralPath (Join-Path $runDir 'MANIFEST.md') -Value $manifestBody -Encoding UTF8

# Pointer to latest run
Set-Content -LiteralPath (Join-Path $evidenceRoot 'LATEST.md') -Value @"
# Latest local completion evidence

- Stamp: $Stamp
- Path: ``runs/$Stamp/``
- Manifest: ``runs/$Stamp/MANIFEST.md``
- Recorded: $((Get-Date).ToUniversalTime().ToString('o'))
"@ -Encoding UTF8

Write-Host "Archived local completion evidence to: $runDir"
Write-Host "Open: $(Join-Path $runDir 'MANIFEST.md')"
exit 0
