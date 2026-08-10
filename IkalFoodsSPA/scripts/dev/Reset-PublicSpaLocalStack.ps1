<#
.SYNOPSIS
  Y-006: One-command clean reset for database, object storage, scanner/rate-limit state, and seeded data.

.DESCRIPTION
  Invokes the backend baseline reset (Compose project ikal-ops-local only):

  1. Stop host-run backend on SERVER_PORT (java/javaw only)
  2. docker compose down --volumes (postgres + redis + MinIO fake data)
  3. Start infrastructure, wait for health, re-init private bucket
  4. Flyway migrate
  5. Apply seed-dev-dataset.sql + seed-dev-complete-dataset.sql

  Redis wipe clears public-form / upload rate-limit keys (scanner is in-process;
  a fresh backend process has clean scanner adapter state).

  Scope: fake/resettable local development only. Never production.

.PARAMETER ConfirmReset
  Required. Refuses to run without this switch.

.PARAMETER StartBackend
  After reset, launch Start-PublicSpaDevBackend.ps1 in a new window and wait for readiness.

.PARAMETER Smoke
  After readiness (or if backend already up), run Smoke-PublicSpaBackend.ps1.

.PARAMETER BackendRoot
  Path to backend repo (default: ../backend relative to IkalFoodsSPA).
#>
[CmdletBinding()]
param(
    [switch]$ConfirmReset,
    [switch]$StartBackend,
    [switch]$Smoke,
    [string]$BackendRoot = ''
)

$ErrorActionPreference = 'Stop'
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not $BackendRoot) {
    $candidate = Join-Path $spaRoot '..\backend'
    if (-not (Test-Path -LiteralPath $candidate)) {
        throw "Backend root not found at $candidate. Pass -BackendRoot."
    }
    $BackendRoot = (Resolve-Path -LiteralPath $candidate).Path
}

if (-not $ConfirmReset) {
    throw @'
Y-006 clean reset deletes ALL fake local volumes (database, Redis, MinIO objects)
and re-seeds development fixtures. Re-run with -ConfirmReset.

Examples:
  npm run reset:local -- -ConfirmReset
  npm run reset:local -- -ConfirmReset -StartBackend -Smoke
  # or:
  .\scripts\dev\Reset-PublicSpaLocalStack.ps1 -ConfirmReset
'@
}

$baseline = Join-Path $BackendRoot 'scripts\dev\Reset-PublicSpaDevBaseline.ps1'
if (-not (Test-Path -LiteralPath $baseline)) {
    throw "Baseline reset script not found: $baseline"
}

Write-Host '=== Y-006 Public SPA local stack clean reset ===' -ForegroundColor Cyan
Write-Host "Backend root: $BackendRoot"
Write-Host 'Steps: stop backend → wipe volumes → infra health → Flyway → seed fixtures'
Write-Host ''

& $baseline -ConfirmReset
if ($LASTEXITCODE -ne 0 -and $null -ne $LASTEXITCODE) {
    throw "Reset-PublicSpaDevBaseline.ps1 failed with exit code $LASTEXITCODE"
}

Write-Host ''
Write-Host 'PASS: database, object storage, Redis (rate limits), and seed data reset.' -ForegroundColor Green
Write-Host 'Scanner state: clean on next backend process start (in-process DEV_SCANNER adapter).'

if ($StartBackend) {
    $startScript = Join-Path $BackendRoot 'scripts\dev\Start-PublicSpaDevBackend.ps1'
    if (-not (Test-Path -LiteralPath $startScript)) {
        throw "Backend start script not found: $startScript"
    }
    Write-Host 'Starting backend in a new process…'
    Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $startScript
    ) -WorkingDirectory $BackendRoot -WindowStyle Minimized

    $ready = $false
    for ($i = 0; $i -lt 90; $i++) {
        try {
            $response = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/actuator/health/readiness' -UseBasicParsing -TimeoutSec 3
            if ($response.StatusCode -eq 200 -and $response.Content -match '"status"\s*:\s*"UP"') {
                $ready = $true
                break
            }
        }
        catch {
            # still starting
        }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) {
        throw 'Backend readiness did not become UP within timeout after reset.'
    }
    Write-Host 'PASS: backend readiness UP' -ForegroundColor Green
}

if ($Smoke) {
    $smoke = Join-Path $BackendRoot 'scripts\dev\Smoke-PublicSpaBackend.ps1'
    if (-not (Test-Path -LiteralPath $smoke)) {
        Write-Host "WARN: smoke script missing at $smoke"
    }
    else {
        Write-Host 'Running backend smoke…'
        & $smoke
        if ($LASTEXITCODE -ne 0 -and $null -ne $LASTEXITCODE) {
            throw "Smoke-PublicSpaBackend.ps1 failed with exit code $LASTEXITCODE"
        }
        Write-Host 'PASS: smoke' -ForegroundColor Green
    }
}

Write-Host ''
Write-Host 'Next steps:' -ForegroundColor Cyan
Write-Host '  1. Start backend (if not -StartBackend): backend\scripts\dev\Start-PublicSpaDevBackend.ps1'
Write-Host '  2. Public SPA: npm run dev'
Write-Host '  3. Optional IFM publish: docs\controlled\local-development\IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md'
Write-Host '  4. Operator handbook: docs\controlled\local-development\OPERATOR_LOCAL_RUNBOOK.md'
exit 0
