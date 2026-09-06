[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$compose = Join-Path $PSScriptRoot '..\..\compose.demo.yml'
& docker compose -p ikal-demo -f $compose down
if ($LASTEXITCODE -ne 0) { throw 'Could not stop the demo stack.' }
Write-Host 'Demo containers stopped. Demo database and files are preserved.'
