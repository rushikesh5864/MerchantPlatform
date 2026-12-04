<#
.SYNOPSIS
    End-to-end check of a running instance (start it with run-local.ps1 first, in another window).

.DESCRIPTION
    Walks through the three authentication parts with fresh random mobile numbers:
      1. Customer: OTP -> register -> profile -> customer-portal login
      2. Merchant: OTP -> register owner + business (with latitude/longitude) -> check the coordinates were
                   saved -> merchant-portal login -> admin approval (skipped when auto-approved)
      3. Staff:    owner adds a cashier -> OTP activation -> staff-portal login -> merchant details
    Needs OTP_DELIVERY=DEV_RESPONSE (run-local.ps1 sets it). Step 2's approval and step 3 need the admin
    credentials passed to run-local.ps1.

.EXAMPLE
    .\scripts\smoke-test.ps1 -AdminMobile 9000000001 -AdminPassword Admin12345
#>
[CmdletBinding()]
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$AdminMobile,
    [string]$AdminPassword
)

$ErrorActionPreference = "Stop"
$script:failures = 0

function Invoke-Api([string]$Method, [string]$Path, $Body, [string]$Token) {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $parameters = @{ Method = $Method; Uri = "$BaseUrl$Path"; Headers = $headers; ContentType = "application/json" }
    if ($null -ne $Body) { $parameters.Body = ($Body | ConvertTo-Json -Depth 6) }
    try {
        return Invoke-RestMethod @parameters
    } catch {
        $detail = $_.ErrorDetails.Message
        throw "$Method $Path failed: $($_.Exception.Message) $detail"
    }
}

function Step([string]$Name, [scriptblock]$Action) {
    try {
        $result = & $Action
        Write-Host "  [OK]   $Name" -ForegroundColor Green
        return $result
    } catch {
        $script:failures++
        Write-Host "  [FAIL] $Name - $($_.Exception.Message)" -ForegroundColor Red
        return $null
    }
}

function New-Mobile { return "9" + (Get-Random -Minimum 100000000 -Maximum 999999999) }

function Get-Otp([string]$Mobile, [string]$Purpose) {
    $response = Invoke-Api POST "/api/v1/auth/otp/request" @{ mobileNumber = $Mobile; purpose = $Purpose }
    if (-not $response.data.devOtp) { throw "No devOtp in the response: is OTP_DELIVERY=DEV_RESPONSE?" }
    return $response.data.devOtp
}

$password = "Secret123"

Write-Host "Checking $BaseUrl"
Step "Health is UP" { $h = Invoke-RestMethod "$BaseUrl/actuator/health"; if ($h.status -ne "UP") { throw "status $($h.status)" } } | Out-Null
Step "Merchant categories are listed" { $c = Invoke-Api GET "/api/v1/merchant-categories"; if ($c.data.Count -lt 1) { throw "no categories" } } | Out-Null

Write-Host "Part 1 - Customer"
$customerMobile = New-Mobile
$customer = Step "Register customer $customerMobile" {
    $otp = Get-Otp $customerMobile "REGISTER"
    (Invoke-Api POST "/api/v1/auth/register/customer" @{ mobileNumber = $customerMobile; otp = $otp; firstName = "Smoke"; password = $password }).data
}
if ($customer) {
    Step "Read own profile" { $me = Invoke-Api GET "/api/v1/me" $null $customer.accessToken; if (-not $me.data.customerCode) { throw "no customer code" } } | Out-Null
    Step "Customer-portal login" { Invoke-Api POST "/api/v1/auth/login/customer" @{ mobileNumber = $customerMobile; password = $password } | Out-Null } | Out-Null
}

Write-Host "Part 2 - Merchant"
$ownerMobile = New-Mobile
$merchant = Step "Register merchant owner $ownerMobile" {
    $otp = Get-Otp $ownerMobile "REGISTER"
    (Invoke-Api POST "/api/v1/auth/register/merchant" @{
        mobileNumber = $ownerMobile; otp = $otp; firstName = "Owner"; password = $password
        business = @{ businessName = "Smoke Salon"; categoryCode = "SALON"
                      address = @{ addressLine1 = "1 Main Road"; city = "Pune"; state = "Maharashtra"; pincode = "411001"
                                   latitude = 18.5204303; longitude = 73.8567437 } }
    }).data
}
$ownerToken = $null
$merchantId = $null
if ($merchant) {
    $ownerToken = $merchant.session.accessToken
    $merchantId = $merchant.merchant.id
    Write-Host "         merchant $merchantId ($($merchant.merchant.merchantCode)) status $($merchant.merchant.status)"
    Step "Merchant-portal login" { Invoke-Api POST "/api/v1/auth/login/merchant" @{ mobileNumber = $ownerMobile; password = $password } | Out-Null } | Out-Null
    Step "Latitude/longitude saved (read back from the database)" {
        $address = (Invoke-Api GET "/api/v1/merchants/$merchantId" $null $ownerToken).data.primaryAddress
        if ([decimal]$address.latitude -ne [decimal]"18.5204303" -or [decimal]$address.longitude -ne [decimal]"73.8567437") {
            throw "got latitude=$($address.latitude) longitude=$($address.longitude)"
        }
    } | Out-Null
}

$approved = $false
if ($merchant -and $merchant.merchant.status -eq "ACTIVE") {
    Write-Host "  [OK]   Merchant is ACTIVE at once (auto-approve on, no admin step)" -ForegroundColor Green
    $approved = $true
} elseif ($merchantId -and $AdminMobile -and $AdminPassword) {
    $approved = Step "Admin approves the merchant" {
        $admin = (Invoke-Api POST "/api/v1/auth/login" @{ mobileNumber = $AdminMobile; password = $AdminPassword }).data.accessToken
        $result = Invoke-Api PATCH "/api/v1/admin/merchants/$merchantId/status" @{ status = "ACTIVE" } $admin
        if ($result.data.status -ne "ACTIVE") { throw "status $($result.data.status)" }
        $true
    }
} else {
    Write-Host "  [SKIP] Admin approval and Part 3 (pass -AdminMobile and -AdminPassword)" -ForegroundColor Yellow
}

if ($approved) {
    Write-Host "Part 3 - Staff"
    $staffMobile = New-Mobile
    Step "Owner adds cashier $staffMobile" {
        $added = Invoke-Api POST "/api/v1/merchants/$merchantId/staff" @{ mobileNumber = $staffMobile; firstName = "Cashier"; role = "MERCHANT_CASHIER" } $ownerToken
        if ($added.data.nextStep -ne "ACTIVATE_ACCOUNT_WITH_OTP") { throw "unexpected next step $($added.data.nextStep)" }
    } | Out-Null
    $staff = Step "Cashier activates the login with an OTP" {
        $otp = Get-Otp $staffMobile "STAFF_ACTIVATION"
        (Invoke-Api POST "/api/v1/auth/staff/activate" @{ mobileNumber = $staffMobile; otp = $otp; password = "Staff1234" }).data
    }
    Step "Staff-portal login" { Invoke-Api POST "/api/v1/auth/login/staff" @{ mobileNumber = $staffMobile; password = "Staff1234" } | Out-Null } | Out-Null
    if ($staff) {
        Step "Cashier reads merchant details" { Invoke-Api GET "/api/v1/merchants/$merchantId" $null $staff.accessToken | Out-Null } | Out-Null
    }
}

if ($script:failures -eq 0) {
    Write-Host "Smoke test passed." -ForegroundColor Green
    exit 0
}
Write-Host "Smoke test finished with $($script:failures) failure(s)." -ForegroundColor Red
exit 1
