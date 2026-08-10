[CmdletBinding()]
param(
    [string]$Container = "ikal-ops-postgres",
    [string]$Database = "ikal_ops_dev"
)

$ErrorActionPreference = "Stop"
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$fixtures = @(
    (Join-Path $PSScriptRoot "seed-dev-dataset.sql"),
    (Join-Path $PSScriptRoot "seed-dev-complete-dataset.sql")
)

foreach ($fixture in $fixtures) {
    if (-not (Test-Path -LiteralPath $fixture)) {
        throw "Development fixture not found: $fixture"
    }
}

$runningContainer = docker ps --filter "name=^$Container$" --format "{{.Names}}"
if ($runningContainer -ne $Container) {
    throw "The $Container development container is not running."
}

foreach ($fixture in $fixtures) {
    Write-Host "Applying $(Split-Path -Leaf $fixture)..."
    Get-Content -LiteralPath $fixture -Raw |
        docker exec -i $Container psql -U ikal -d $Database

    if ($LASTEXITCODE -ne 0) {
        throw "Development dataset creation failed while applying $fixture."
    }
}

Write-Host "IFM development dataset is ready in $Database."
