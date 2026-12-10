<#
.SYNOPSIS
    Builds the project and runs every test: unit tests and the PostgreSQL integration tests.

.DESCRIPTION
    Integration tests run against a dedicated local database, merchant_platform_test, which this script
    drops and rebuilds from the schema dump and seed scripts first. No Docker is needed.
    Your main database (merchant_platform) is never touched.

.EXAMPLE
    .\scripts\test.ps1 -PgPassword secret          # everything
    .\scripts\test.ps1 -UnitOnly                    # unit tests only, no database needed
#>
[CmdletBinding()]
param(
    [string]$PgHost = "localhost",
    [int]$PgPort = 5432,
    [string]$PgUser = "postgres",
    [string]$PgPassword,
    [switch]$UnitOnly,
    [switch]$SkipDbSetup
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot "common.ps1")
Assert-Java17
$mvn = Assert-Maven

$pom = Join-Path $root "pom.xml"

if ($UnitOnly) {
    & $mvn -B -f $pom clean test
    exit $LASTEXITCODE
}

$PgPassword = Resolve-PgPassword $PgPassword $PgUser

if (-not $SkipDbSetup) {
    $setup = @{
        Database = "merchant_platform_test"
        PgHost   = $PgHost
        PgPort   = $PgPort
        PgUser   = $PgUser
        Recreate = $true
    }
    $setup.PgPassword = $PgPassword
    & (Join-Path $PSScriptRoot "setup-database.ps1") @setup
}

$env:TEST_DB_URL = "jdbc:postgresql://${PgHost}:${PgPort}/merchant_platform_test"
$env:TEST_DB_USERNAME = $PgUser
$env:TEST_DB_PASSWORD = $PgPassword

& $mvn -B -f $pom clean verify
$code = $LASTEXITCODE
if ($code -eq 0) {
    Write-Host "All tests passed. Reports: target\surefire-reports and target\failsafe-reports" -ForegroundColor Green
} else {
    Write-Host "Build or tests failed (exit code $code). See the output above and target\*-reports." -ForegroundColor Red
}
exit $code
