[CmdletBinding()]
param(
    [string]$Container = 'ikal-ops-postgres',
    [string]$Database = 'ikal_ops_dev',
    [string]$User = 'ikal'
)

$ErrorActionPreference = 'Stop'
$scriptDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$sqlPath = Join-Path $scriptDirectory 'sync-luqma-offers.sql'
$containerSqlPath = '/tmp/ikal-sync-luqma-offers.sql'

if (-not (Test-Path -LiteralPath $sqlPath -PathType Leaf)) {
    throw "Offer SQL was not found: $sqlPath"
}

$actualDatabase = (& docker exec $Container psql -U $User -d $Database -Atqc 'select current_database()').Trim()
if ($LASTEXITCODE -ne 0 -or $actualDatabase -ne 'ikal_ops_dev') {
    throw "Refusing to replace offers in database '$actualDatabase'. Expected ikal_ops_dev."
}

& docker cp $sqlPath "${Container}:$containerSqlPath"
if ($LASTEXITCODE -ne 0) { throw 'Failed to copy the offer SQL into PostgreSQL.' }

try {
    & docker exec $Container psql -U $User -d $Database -v ON_ERROR_STOP=1 -f $containerSqlPath
    if ($LASTEXITCODE -ne 0) { throw 'The Luqma offer transaction failed.' }
}
finally {
    & docker exec $Container rm -f $containerSqlPath | Out-Null
}
