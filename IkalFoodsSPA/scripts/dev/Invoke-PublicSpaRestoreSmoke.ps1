<#
.SYNOPSIS
  V-015: restore local infra (optional) and rerun Public SPA smoke without manual DB repair.

.DESCRIPTION
  - Optionally runs backend Inject-PublicSpaDevFailure RestoreInfrastructure + ClearRateLimitKeys
  - Waits for /actuator/health/readiness UP
  - Runs contract smoke, CORS verify, and unit packs for V-011–V-014 safety properties
  Never edits Flyway history or production databases.
#>
[CmdletBinding()]
param(
    [string]$BackendOrigin = 'http://127.0.0.1:8080',

    [string]$BackendRoot = '',

    [switch]$RestoreInfrastructure,

    [switch]$SkipContractSmoke,

    [switch]$SkipCors,

    [switch]$SkipUnitPack,

    [switch]$SkipI18nParity,

    [int]$ReadinessTimeoutSeconds = 120
)

$ErrorActionPreference = 'Stop'
$spaRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not $BackendRoot) {
    $BackendRoot = (Resolve-Path (Join-Path $spaRoot '..\backend')).Path
}

$origin = $BackendOrigin.TrimEnd('/')
$injectScript = Join-Path $BackendRoot 'scripts\dev\Inject-PublicSpaDevFailure.ps1'

function Wait-BackendReadiness {
    $deadline = (Get-Date).AddSeconds($ReadinessTimeoutSeconds)
    $uri = "$origin/actuator/health/readiness"
    do {
        try {
            $health = Invoke-RestMethod -Uri $uri -TimeoutSec 5
            if ($health.status -eq 'UP') {
                Write-Output "PASS readiness UP at $uri"
                return
            }
            Write-Output "Waiting for readiness (status=$($health.status))..."
        } catch {
            Write-Output "Waiting for readiness (unreachable)..."
        }
        Start-Sleep -Seconds 3
    } while ((Get-Date) -lt $deadline)

    throw @"
Backend readiness did not become UP within ${ReadinessTimeoutSeconds}s at $uri.
Restore Compose (RestoreInfrastructure), start the host backend with Start-PublicSpaDevBackend.ps1,
and do not attempt manual database repair. See LOCAL_FAILURE_INJECTION.md V-015.
"@
}

function Invoke-Npm {
    param([Parameter(Mandatory = $true)][string[]]$NpmArgs)
    Push-Location $spaRoot
    try {
        # Use npm.cmd — PowerShell's npm.ps1 shim mis-parses `& npm …` as command "pm".
        $npm = if (Get-Command npm.cmd -ErrorAction SilentlyContinue) {
            (Get-Command npm.cmd).Source
        } else {
            'npm'
        }
        & $npm @NpmArgs
        if ($LASTEXITCODE -ne 0) {
            throw "npm $($NpmArgs -join ' ') failed with exit code $LASTEXITCODE."
        }
    } finally {
        Pop-Location
    }
}

Write-Output 'V-015 Public SPA restore smoke (fake/resettable local only).'
Write-Output "SPA root: $spaRoot"
Write-Output "Backend origin: $origin"

if ($RestoreInfrastructure) {
    if (-not (Test-Path -LiteralPath $injectScript -PathType Leaf)) {
        throw "Inject script not found: $injectScript"
    }
    Write-Output 'Restoring Compose infrastructure (volumes preserved)...'
    & $injectScript -Scenario RestoreInfrastructure
    if ($LASTEXITCODE -ne 0) { throw 'RestoreInfrastructure failed.' }
    & $injectScript -Scenario ClearRateLimitKeys
    # ClearRateLimitKeys may no-op if redis was empty; still continue.
}

Wait-BackendReadiness

if (-not $SkipContractSmoke) {
    Write-Output 'Running contract:smoke:local...'
    Invoke-Npm -NpmArgs @('run', 'contract:smoke:local')
}

if (-not $SkipCors) {
    Write-Output 'Running cors:verify:local...'
    Invoke-Npm -NpmArgs @('run', 'cors:verify:local')
}

if (-not $SkipI18nParity) {
    Write-Output 'Running i18n:parity:local...'
    Invoke-Npm -NpmArgs @('run', 'i18n:parity:local')
}

if (-not $SkipUnitPack) {
    Write-Output 'Running V-011–V-014 unit safety pack...'
    Invoke-Npm -NpmArgs @(
        'run', 'unit', '--', '--run',
        'src/shared/api/response-policy',
        'src/shared/api/diagnostics',
        'src/shared/api/cache-and-query',
        'src/features/job-application/cv-grant-lifecycle'
    )
}

Write-Output @'
PASS V-015 restore smoke complete.
- No manual database repair was required by this script.
- If readiness failed, start Start-PublicSpaDevBackend.ps1 after RestoreInfrastructure.
- Destructive volume reset remains Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset only.
'@
