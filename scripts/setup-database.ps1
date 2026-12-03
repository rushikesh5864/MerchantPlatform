<#
.SYNOPSIS
    Creates a PostgreSQL database and loads the frozen schema plus the INSERT-only seed data.

.DESCRIPTION
    - Creates the database if it does not exist.
    - Loads the schema dump only if schema "app" is not there yet (an existing schema is never touched).
    - Runs every script in database\seed (idempotent INSERTs; safe to repeat).
    - With -Recreate the database is dropped first. This is only allowed for names ending in "_test",
      unless -Force is also given, so the main database cannot be wiped by accident.

.EXAMPLE
    .\scripts\setup-database.ps1 -PgPassword secret
    .\scripts\setup-database.ps1 -Database merchant_platform_test -Recreate -PgPassword secret
#>
[CmdletBinding()]
param(
    [string]$Database = "merchant_platform",
    [string]$PgHost = "localhost",
    [int]$PgPort = 5432,
    [string]$PgUser = "postgres",
    [string]$PgPassword,
    [string]$SchemaFile,
    [switch]$Recreate,
    [switch]$Force
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot "common.ps1")
if (-not $SchemaFile) {
    $SchemaFile = Join-Path $root "src\test\resources\db\merchant_platform_schema.sql"
}
$seedDir = Join-Path $root "database\seed"

if ($Database -notmatch '^[a-z_][a-z0-9_]{0,62}$') {
    throw "Database name '$Database' must be lower-case letters, digits and underscores."
}
if ($Recreate -and ($Database -notlike "*_test") -and -not $Force) {
    throw "Refusing to drop '$Database'. -Recreate is only for *_test databases (add -Force to override)."
}
if (-not (Test-Path $SchemaFile)) {
    throw "Schema file not found: $SchemaFile"
}

function Find-Psql {
    $command = Get-Command psql -ErrorAction SilentlyContinue
    if ($command) { return $command.Source }
    $candidates = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object { [int]($_.Directory.Parent.Name -replace '\D', '') } -Descending
    if ($candidates) { return $candidates[0].FullName }
    throw "psql was not found. Add PostgreSQL's bin folder to PATH, e.g. C:\Program Files\PostgreSQL\18\bin"
}

$psql = Find-Psql
$env:PGPASSWORD = Resolve-PgPassword $PgPassword $PgUser

function Invoke-Psql([string]$Db, [string[]]$Arguments) {
    & $psql -h $PgHost -p $PgPort -U $PgUser -d $Db -X -q -v ON_ERROR_STOP=1 @Arguments | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "psql failed (exit code $LASTEXITCODE) running: $($Arguments -join ' ')" }
}

function Get-Scalar([string]$Db, [string]$Sql) {
    $output = & $psql -h $PgHost -p $PgPort -U $PgUser -d $Db -X -t -A -c $Sql
    if ($LASTEXITCODE -ne 0) { throw "psql failed (exit code $LASTEXITCODE) running: $Sql" }
    return ($output | Out-String).Trim()
}

Write-Host "Using $psql"
Write-Host "Server $PgHost`:$PgPort as $PgUser, database '$Database'"

$exists = Get-Scalar "postgres" "SELECT 1 FROM pg_database WHERE datname = '$Database'"
if ($exists -eq "1" -and $Recreate) {
    Write-Host "Dropping $Database ..."
    Invoke-Psql "postgres" @("-c", "DROP DATABASE $Database WITH (FORCE)")
    $exists = ""
}
if ($exists -ne "1") {
    Write-Host "Creating $Database ..."
    Invoke-Psql "postgres" @("-c", "CREATE DATABASE $Database")
}

$hasSchema = Get-Scalar $Database "SELECT 1 FROM pg_namespace WHERE nspname = 'app'"
if ($hasSchema -ne "1") {
    Write-Host "Loading schema from $SchemaFile ..."
    Invoke-Psql $Database @("-f", $SchemaFile)
} else {
    Write-Host "Schema 'app' already exists - left unchanged."
}

Get-ChildItem $seedDir -Filter "*.sql" | Sort-Object Name | ForEach-Object {
    Write-Host "Seeding $($_.Name) ..."
    Invoke-Psql $Database @("-f", $_.FullName)
}

$tables = Get-Scalar $Database "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'app'"
$roles = Get-Scalar $Database "SELECT count(*) FROM app.identity_roles"
$categories = Get-Scalar $Database "SELECT count(*) FROM app.merchant_categories"
Write-Host "Done: $tables tables, $roles roles, $categories merchant categories in '$Database'." -ForegroundColor Green
