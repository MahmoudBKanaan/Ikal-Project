<#
.SYNOPSIS
  X-019: Clean reset (optional), restart services, run the entire automated suite.

.DESCRIPTION
  Orchestrates local completion verification for the Public SPA:
  1) Optional destructive infrastructure/data reset (requires -ConfirmReset)
  2) Start infrastructure + backend when -StartServices is set
  3) Run unit, component, contract, and Playwright packs
  4) Write a summary log under docs/controlled/evidence/local-completion/

  Does not deploy, touch production, or weaken public access.

.PARAMETER ConfirmReset
  Destructively reset fake local volumes via backend Reset-PublicSpaDevBaseline.ps1.

.PARAMETER StartServices
  Start Compose infrastructure and Spring Boot backend before tests.

.PARAMETER SkipE2E
  Run unit/component/contract only (useful when backend cannot start).

.PARAMETER SkipUnit
  Skip Vitest unit/component packs.

.PARAMETER BackendRoot
  Path to the backend repository root (default: ../backend relative to SPA).
#>
[CmdletBinding()]
param(
    [switch]$ConfirmReset,
    [switch]$StartServices,
    [switch]$SkipE2E,
    [switch]$SkipUnit,
    [string]$BackendRoot = ''
)

$ErrorActionPreference = 'Stop'
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not $BackendRoot) {
    $BackendRoot = (Resolve-Path (Join-Path $spaRoot '..\backend')).Path
}

$stamp = Get-Date -Format 'yyyy-MM-dd_HHmmss'
$evidenceRoot = Join-Path $spaRoot 'docs\controlled\evidence\local-completion'
$runDir = Join-Path $evidenceRoot "runs\$stamp"
New-Item -ItemType Directory -Force -Path $runDir | Out-Null
$summaryPath = Join-Path $runDir 'full-suite-summary.md'

function Write-Step([string]$Message) {
    $line = "[$(Get-Date -Format o)] $Message"
    Write-Host $line
    Add-Content -LiteralPath $summaryPath -Value $line
}

function Invoke-Npm([string]$ScriptName) {
    Write-Step "npm run $ScriptName"
    Push-Location $spaRoot
    try {
        # Use npm.cmd — PowerShell's npm.ps1 shim mis-parses `& npm run …` as command "pm".
        $npm = if (Get-Command npm.cmd -ErrorAction SilentlyContinue) {
            (Get-Command npm.cmd).Source
        } else {
            'npm'
        }
        & $npm run $ScriptName
        if ($LASTEXITCODE -ne 0) {
            throw "npm run $ScriptName failed with exit code $LASTEXITCODE"
        }
    }
    finally {
        Pop-Location
    }
    Write-Step "PASS npm run $ScriptName"
}

Set-Content -LiteralPath $summaryPath -Value @"
# X-019 full suite run

- Started: $(Get-Date -Format o)
- SPA root: $spaRoot
- Backend root: $BackendRoot
- ConfirmReset: $ConfirmReset
- StartServices: $StartServices
"@

if ($ConfirmReset) {
    Write-Step 'Destructive reset of fake local infrastructure/data…'
    $resetScript = Join-Path $BackendRoot 'scripts\dev\Reset-PublicSpaDevBaseline.ps1'
    if (-not (Test-Path -LiteralPath $resetScript)) {
        throw "Reset script not found: $resetScript"
    }
    & $resetScript -ConfirmReset
    Write-Step 'PASS reset baseline'
}
elseif ($StartServices) {
    Write-Step 'Starting infrastructure (volumes preserved)…'
    $infra = Join-Path $BackendRoot 'scripts\dev\Start-PublicSpaDevInfrastructure.ps1'
    if (Test-Path -LiteralPath $infra) {
        & $infra
        Write-Step 'PASS infrastructure start'
    }
    else {
        Write-Step "WARN missing $infra — start infra manually"
    }
}

if ($StartServices -or $ConfirmReset) {
    Write-Step 'Starting backend…'
    $backendStart = Join-Path $BackendRoot 'scripts\dev\Start-PublicSpaDevBackend.ps1'
    if (-not (Test-Path -LiteralPath $backendStart)) {
        throw "Backend start script not found: $backendStart"
    }
    # Backend is long-running; start in a new process so this script can continue.
    Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $backendStart
    ) -WorkingDirectory $BackendRoot -WindowStyle Minimized
    Write-Step 'Backend start process launched; waiting for readiness…'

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
        throw 'Backend readiness did not become UP within timeout. Check Start-PublicSpaDevBackend output.'
    }
    Write-Step 'PASS backend readiness UP'
}

if (-not $SkipUnit) {
    Invoke-Npm 'unit:x-pack'
    Invoke-Npm 'unit:x-pack-2'
    Invoke-Npm 'unit:x-pack-3'
    Invoke-Npm 'component:x-pack'
    try {
        Invoke-Npm 'contract:x-pack'
    }
    catch {
        Write-Step "WARN contract:x-pack failed (OpenAPI hash / generate): $($_.Exception.Message)"
        throw
    }
}

if (-not $SkipE2E) {
    # Preflight: require a live local backend so backend E2E packs do not soft-skip to a false green.
    Write-Step 'E2E preflight: backend readiness + public home…'
    $backendReady = $false
    try {
        $probe = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/v1/public/pages/home' `
            -Headers @{ Accept = 'application/json'; 'Accept-Language' = 'en' } `
            -UseBasicParsing -TimeoutSec 8
        if ($probe.StatusCode -eq 200) { $backendReady = $true }
    }
    catch {
        $backendReady = $false
    }
    if (-not $backendReady) {
        throw @'
Local backend is not serving public APIs (GET /api/v1/public/pages/home failed).
Start infrastructure + backend (npm run start:local or Start-PublicSpaDevBackend.ps1),
then re-run: npm run suite:full:local
Or pass -StartServices to this script. Soft-skips would hide a real stack outage.
'@
    }
    Write-Step 'PASS E2E preflight (public home HTTP 200)'

    # Clear local rate-limit keys so contact/apply write scenarios are not blocked by prior drills.
    $inject = Join-Path $BackendRoot 'scripts\dev\Inject-PublicSpaDevFailure.ps1'
    if (Test-Path -LiteralPath $inject) {
        try {
            & $inject -Scenario ClearRateLimitKeys | Out-Host
            Write-Step 'PASS ClearRateLimitKeys'
        }
        catch {
            Write-Step "WARN ClearRateLimitKeys: $($_.Exception.Message)"
        }
    }

    Invoke-Npm 'e2e:x-pack'
    Invoke-Npm 'e2e:scenarios'
    Invoke-Npm 'e2e:visual'
    Invoke-Npm 'a11y:x-pack'
    Invoke-Npm 'e2e:z-pack'
    Invoke-Npm 'e2e:z-closure'
}

Write-Step "Completed: $(Get-Date -Format o)"
Write-Host ""
Write-Host "Summary written to: $summaryPath"
Write-Host "Next: npm run evidence:archive:local"
exit 0
