<#
.SYNOPSIS
  Y-004: Minimal daily start for infrastructure + backend (+ optional SPA/IFM).

.DESCRIPTION
  Assumes a prior clean-clone setup (Y-001). Ensures env files exist, starts
  Compose infrastructure if needed, starts backend if readiness is down, then
  optionally launches Public SPA and IFM windows.

.PARAMETER StartSpa
  Open npm run dev for IkalFoodsSPA in a new PowerShell window.

.PARAMETER StartIfm
  Open pnpm dev:local for IkalMgmtSPA in a new window (content publish days).

.PARAMETER SkipInfra
  Do not call Start-PublicSpaDevInfrastructure.ps1.

.PARAMETER SkipBackend
  Do not start the backend process.

.PARAMETER BackendRoot
  Path to backend (default ../backend).

.PARAMETER SkipHealth
  Do not run Get-PublicSpaLocalHealth.ps1 at the end.
#>
[CmdletBinding()]
param(
    [switch]$StartSpa,
    [switch]$StartIfm,
    [switch]$SkipInfra,
    [switch]$SkipBackend,
    [switch]$SkipHealth,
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

function Test-BackendReady {
    try {
        $response = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/actuator/health/readiness' -UseBasicParsing -TimeoutSec 3
        return ($response.StatusCode -eq 200 -and $response.Content -match '"status"\s*:\s*"UP"')
    }
    catch {
        return $false
    }
}

function Ensure-EnvFile {
    param([string]$Example, [string]$Target, [string]$Label)
    if (Test-Path -LiteralPath $Target) {
        Write-Host "OK $Label exists: $Target"
        return
    }
    if (-not (Test-Path -LiteralPath $Example)) {
        throw "Missing example env for $Label : $Example"
    }
    Copy-Item -LiteralPath $Example -Destination $Target
    Write-Host "Created $Label from example: $Target" -ForegroundColor Yellow
}

Write-Host '=== Y-004 daily local start ===' -ForegroundColor Cyan
Write-Host "SPA:     $spaRoot"
Write-Host "Backend: $BackendRoot"

Ensure-EnvFile `
    -Example (Join-Path $BackendRoot '.env.dev.example') `
    -Target (Join-Path $BackendRoot '.env.dev') `
    -Label 'backend/.env.dev'

Ensure-EnvFile `
    -Example (Join-Path $spaRoot '.env.example') `
    -Target (Join-Path $spaRoot '.env.local') `
    -Label 'IkalFoodsSPA/.env.local'

if (-not $SkipInfra) {
    Write-Host 'Starting / ensuring infrastructure…'
    $infra = Join-Path $BackendRoot 'scripts\dev\Start-PublicSpaDevInfrastructure.ps1'
    & $infra
    Write-Host 'PASS infrastructure script' -ForegroundColor Green
}

if (-not $SkipBackend) {
    if (Test-BackendReady) {
        Write-Host 'PASS backend already readiness UP' -ForegroundColor Green
    }
    else {
        $startScript = Join-Path $BackendRoot 'scripts\dev\Start-PublicSpaDevBackend.ps1'
        Write-Host 'Launching backend in a new window…'
        Start-Process -FilePath 'powershell.exe' -ArgumentList @(
            '-NoProfile', '-ExecutionPolicy', 'Bypass', '-NoExit', '-File', $startScript
        ) -WorkingDirectory $BackendRoot

        Write-Host 'Waiting for readiness…'
        $ready = $false
        for ($i = 0; $i -lt 90; $i++) {
            if (Test-BackendReady) {
                $ready = $true
                break
            }
            Start-Sleep -Seconds 2
        }
        if (-not $ready) {
            throw 'Backend readiness did not become UP. Check the backend window logs.'
        }
        Write-Host 'PASS backend readiness UP' -ForegroundColor Green
    }
}

if ($StartSpa) {
    Write-Host 'Launching Public SPA (npm run dev)…'
    Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass', '-NoExit', '-Command',
        "Set-Location -LiteralPath '$spaRoot'; npm run dev"
    ) -WorkingDirectory $spaRoot
}

if ($StartIfm) {
    $ifmRoot = Join-Path $spaRoot '..\IkalMgmtSPA'
    if (-not (Test-Path -LiteralPath $ifmRoot)) {
        Write-Host "WARN IFM path not found: $ifmRoot" -ForegroundColor DarkYellow
    }
    else {
        $ifmRoot = (Resolve-Path -LiteralPath $ifmRoot).Path
        Write-Host 'Launching IFM (pnpm dev:local)…'
        Start-Process -FilePath 'powershell.exe' -ArgumentList @(
            '-NoProfile', '-ExecutionPolicy', 'Bypass', '-NoExit', '-Command',
            "Set-Location -LiteralPath '$ifmRoot'; pnpm dev:local"
        ) -WorkingDirectory $ifmRoot
    }
}

if (-not $SkipHealth) {
    $health = Join-Path $PSScriptRoot 'Get-PublicSpaLocalHealth.ps1'
    & $health
}

Write-Host ''
Write-Host 'Daily start complete.' -ForegroundColor Cyan
Write-Host '  Public SPA: http://127.0.0.1:6001/'
Write-Host '  Backend:    http://127.0.0.1:8080/actuator/health/readiness'
if ($StartIfm) {
    Write-Host '  IFM:        http://127.0.0.1:6002/'
}
if (-not $StartSpa) {
    Write-Host '  Next: npm run dev   (or re-run with -StartSpa)'
}
exit 0
