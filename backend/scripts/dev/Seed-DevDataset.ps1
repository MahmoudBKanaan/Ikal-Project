[CmdletBinding()]
param(
    [string]$Container = "ikal-ops-postgres",
    [string]$Database = "ikal_ops_dev"
)

$ErrorActionPreference = "Stop"
$backendRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$baseFixtures = @(
    (Join-Path $PSScriptRoot "seed-dev-dataset.sql"),
    (Join-Path $PSScriptRoot "seed-dev-complete-dataset.sql"),
    (Join-Path $PSScriptRoot "seed-dev-delivery-couriers.sql")
)
$portfolioFixtures = @(
    (Join-Path $PSScriptRoot "apply-business-portfolio.sql"),
    (Join-Path $PSScriptRoot "apply-business-public-content.sql")
)
$fixtures = @($baseFixtures + $portfolioFixtures)
$catalogSync = Join-Path $backendRoot "scripts\catalog\sync-luqma-catalog.ps1"

foreach ($fixture in $fixtures) {
    if (-not (Test-Path -LiteralPath $fixture)) {
        throw "Development fixture not found: $fixture"
    }
}

$runningContainer = docker ps --filter "name=^$Container$" --format "{{.Names}}"
if ($runningContainer -ne $Container) {
    throw "The $Container development container is not running."
}

function Invoke-DevelopmentFixture([string]$Fixture) {
    Write-Host "Applying $(Split-Path -Leaf $Fixture)..."
    # Copy the UTF-8 file instead of piping PowerShell text to Docker. The
    # native pipeline can transcode Arabic literals into question marks.
    $containerFixture = "/tmp/ikal-$(Split-Path -Leaf $Fixture)"
    docker cp $Fixture "${Container}:${containerFixture}"
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to copy development fixture $Fixture into $Container."
    }

    docker exec $Container psql -v ON_ERROR_STOP=1 -U ikal -d $Database -f $containerFixture

    if ($LASTEXITCODE -ne 0) {
        throw "Development dataset creation failed while applying $Fixture."
    }
}

foreach ($fixture in $baseFixtures) {
    Invoke-DevelopmentFixture $fixture
}

if (-not (Test-Path -LiteralPath $catalogSync)) {
    throw "Luqma catalog synchronizer not found: $catalogSync"
}

Write-Host "Synchronizing the canonical Luqma catalog..."
& $catalogSync -Container $Container -Database $Database -User "ikal"

# The catalog importer can create provisional organization records from source
# spreadsheets. Apply the approved business portfolio last so those temporary
# legal entities, brands, outlets, kitchens, and scopes cannot reappear.
foreach ($fixture in $portfolioFixtures) {
    Invoke-DevelopmentFixture $fixture
}

Write-Host "IFM development dataset is ready in $Database."
