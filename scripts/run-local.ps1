<#
.SYNOPSIS
    Starts the backend locally on Java 17+ against your PostgreSQL, ready for manual testing.

.DESCRIPTION
    - Optional -SetupDatabase prepares the database first (create if missing, load schema if missing, seeds).
    - JWT_SECRET and OTP_PEPPER are generated once and kept in .local-secrets (git-ignored), so tokens
      survive restarts. Delete that file to rotate them.
    - OTP_DELIVERY=DEV_RESPONSE: OTP codes are returned in API responses. Local development only.
    - -FixedOtp (default 1234) makes every OTP that code; pass -FixedOtp "" for random codes.
    - -AdminMobile / -AdminPassword create the first platform admin if none exists yet.

.EXAMPLE
    .\scripts\run-local.ps1 -PgPassword secret -SetupDatabase -AdminMobile 9000000001 -AdminPassword Admin12345
    Then open http://localhost:8080/swagger-ui.html
#>
[CmdletBinding()]
param(
    [string]$Database = "merchant_platform",
    [string]$PgHost = "localhost",
    [int]$PgPort = 5432,
    [string]$PgUser = "postgres",
    [string]$PgPassword,
    [int]$Port = 8080,
    [string]$AdminMobile,
    [string]$AdminPassword,
    [string]$FixedOtp = "1234",
    [switch]$SetupDatabase
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot "common.ps1")
Assert-Java17
$mvn = Assert-Maven
$PgPassword = Resolve-PgPassword $PgPassword $PgUser

if ($SetupDatabase) {
    $setup = @{ Database = $Database; PgHost = $PgHost; PgPort = $PgPort; PgUser = $PgUser }
    $setup.PgPassword = $PgPassword
    & (Join-Path $PSScriptRoot "setup-database.ps1") @setup
}

function New-Secret {
    $bytes = New-Object byte[] 48
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $generator.GetBytes($bytes)
    $generator.Dispose()
    return [Convert]::ToBase64String($bytes)
}

$secretsFile = Join-Path $root ".local-secrets"
if (-not (Test-Path $secretsFile)) {
    @("JWT_SECRET=$(New-Secret)", "OTP_PEPPER=$(New-Secret)") | Set-Content -Path $secretsFile -Encoding ASCII
    Write-Host "Generated local secrets in $secretsFile"
}
Get-Content $secretsFile | ForEach-Object {
    $parts = $_ -split '=', 2
    if ($parts.Count -eq 2) { Set-Item -Path ("Env:" + $parts[0].Trim()) -Value $parts[1].Trim() }
}

$env:DB_URL = "jdbc:postgresql://${PgHost}:${PgPort}/$Database"
$env:DB_USERNAME = $PgUser
$env:DB_PASSWORD = $PgPassword
$env:SERVER_PORT = "$Port"
$env:OTP_DELIVERY = "DEV_RESPONSE"
if ($FixedOtp) {
    $env:OTP_FIXED_CODE = $FixedOtp
} else {
    Remove-Item Env:OTP_FIXED_CODE -ErrorAction SilentlyContinue
}
if ($AdminMobile -and $AdminPassword) {
    $env:ADMIN_BOOTSTRAP_MOBILE = $AdminMobile
    $env:ADMIN_BOOTSTRAP_PASSWORD = $AdminPassword
}

Write-Host "Starting on http://localhost:$Port  (Swagger UI: http://localhost:$Port/swagger-ui.html)" -ForegroundColor Green
Write-Host "Database: $($env:DB_URL)   OTP delivery: DEV_RESPONSE (codes returned in responses)"
if ($FixedOtp) { Write-Host "Fixed OTP for every request: $FixedOtp (development only)" -ForegroundColor Yellow }
& $mvn -B -f (Join-Path $root "pom.xml") spring-boot:run
exit $LASTEXITCODE
