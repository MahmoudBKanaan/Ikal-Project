[CmdletBinding()]
param(
    [string]$Container = 'ikal-ops-postgres',
    [string]$Database = 'ikal_ops_dev',
    [string]$User = 'ikal'
)

$ErrorActionPreference = 'Stop'
$scriptDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDirectory = (Resolve-Path -LiteralPath (Join-Path $scriptDirectory '..\..')).Path
$catalogPath = Join-Path $backendDirectory 'catalog\luqma\items.csv'
$imageDirectory = Join-Path $backendDirectory 'catalog\luqma\images'
$sqlPath = Join-Path $scriptDirectory 'sync-luqma-catalog.sql'
$offerSqlPath = Join-Path $scriptDirectory 'sync-luqma-offers.sql'
$containerCatalogPath = '/tmp/ikal-luqma-items.csv'
$containerSqlPath = '/tmp/ikal-sync-luqma-catalog.sql'
$containerOfferSqlPath = '/tmp/ikal-sync-luqma-offers.sql'

if (-not (Test-Path -LiteralPath $catalogPath -PathType Leaf)) {
    throw "Catalog source was not found: $catalogPath"
}
if (-not (Test-Path -LiteralPath $sqlPath -PathType Leaf)) {
    throw "Catalog SQL was not found: $sqlPath"
}
if (-not (Test-Path -LiteralPath $offerSqlPath -PathType Leaf)) {
    throw "Offer SQL was not found: $offerSqlPath"
}

$expectedImageNames = 1..73 | ForEach-Object { '{0:D2}.webp' -f $_ }
$actualImageNames = Get-ChildItem -LiteralPath $imageDirectory -File -Filter '*.webp' |
    Sort-Object Name |
    Select-Object -ExpandProperty Name
$catalogRows = @(Import-Csv -LiteralPath $catalogPath -Encoding UTF8)
if ($catalogRows.Count -ne 73 -or
    (Compare-Object -ReferenceObject $expectedImageNames -DifferenceObject $actualImageNames)) {
    throw 'The Luqma source of truth must contain 73 CSV rows and images 01.webp through 73.webp.'
}

# Import-Csv replaces malformed byte sequences instead of failing. Validate the
# source strictly so corrupted Arabic can never reach PostgreSQL as placeholders.
$utf8 = [System.Text.UTF8Encoding]::new($false, $true)
try {
    $null = $utf8.GetString([System.IO.File]::ReadAllBytes($catalogPath))
}
catch {
    throw "The Luqma catalog must be valid UTF-8: $catalogPath"
}

if ($catalogRows | Where-Object {
    $_.category_ar -match '\?{2,}|\uFFFD' -or $_.name_ar -match '\?{2,}|\uFFFD'
}) {
    throw 'The Luqma catalog contains corrupted Arabic placeholder characters.'
}

$actualDatabase = (& docker exec $Container psql -U $User -d $Database -Atqc 'select current_database()').Trim()
if ($LASTEXITCODE -ne 0 -or $actualDatabase -ne 'ikal_ops_dev') {
    throw "Refusing to replace the catalog in database '$actualDatabase'. Expected ikal_ops_dev."
}

& docker cp $catalogPath "${Container}:$containerCatalogPath"
if ($LASTEXITCODE -ne 0) { throw 'Failed to copy the catalog into PostgreSQL.' }
& docker cp $sqlPath "${Container}:$containerSqlPath"
if ($LASTEXITCODE -ne 0) { throw 'Failed to copy the catalog SQL into PostgreSQL.' }
& docker cp $offerSqlPath "${Container}:$containerOfferSqlPath"
if ($LASTEXITCODE -ne 0) { throw 'Failed to copy the offer SQL into PostgreSQL.' }

try {
    & docker exec $Container psql -U $User -d $Database -v ON_ERROR_STOP=1 -f $containerSqlPath
    if ($LASTEXITCODE -ne 0) { throw 'The Luqma catalog transaction failed.' }
    & docker exec $Container psql -U $User -d $Database -v ON_ERROR_STOP=1 -f $containerOfferSqlPath
    if ($LASTEXITCODE -ne 0) { throw 'The Luqma offer transaction failed.' }
}
finally {
    & docker exec $Container rm -f $containerCatalogPath $containerSqlPath $containerOfferSqlPath | Out-Null
}
