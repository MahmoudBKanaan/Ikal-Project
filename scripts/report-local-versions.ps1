[CmdletBinding()]
param()

$ErrorActionPreference = 'Continue'
$workspaceRoot = Split-Path -Parent $PSScriptRoot
$backendRoot = Join-Path $workspaceRoot 'backend'

function Invoke-VersionCommand {
    param([string]$Label, [scriptblock]$Command)
    Write-Output "`n[$Label]"
    try {
        & $Command 2>&1 | ForEach-Object { $_.ToString() }
    } catch {
        Write-Output "UNAVAILABLE: $($_.Exception.Message)"
    }
}

Write-Output "Ikal local toolchain report"
Write-Output "Workspace: <repository-root>"
Write-Output "Generated: $((Get-Date).ToString('o'))"

Invoke-VersionCommand 'Git' { git --version }
Invoke-VersionCommand 'Java (PATH)' { java -version }
Invoke-VersionCommand 'Maven Wrapper' {
    Push-Location $backendRoot
    try { & (Join-Path $backendRoot 'mvnw.cmd') --version }
    finally { Pop-Location }
}
Invoke-VersionCommand 'Node.js' { node --version }
Invoke-VersionCommand 'Corepack' { corepack --version }
Invoke-VersionCommand 'pnpm' { pnpm --version }
Invoke-VersionCommand 'Docker' { docker --version }
Invoke-VersionCommand 'Docker Compose' { docker compose version }

