# Shared checks for the scripts in this folder. Dot-source it: . "$PSScriptRoot\common.ps1"

function Assert-Java17 {
    if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
        throw "Java was not found on PATH. Install JDK 17 or newer and set JAVA_HOME."
    }
    # 'java -version' writes to stderr; run it through cmd so Windows PowerShell does not treat that as an error.
    $versionLine = (cmd /c "java -version 2>&1" | Select-Object -First 1) -as [string]
    if ($versionLine -match '"(\d+)(\.(\d+))?') {
        $major = [int]$Matches[1]
        if ($major -eq 1) { $major = [int]$Matches[3] }
        if ($major -lt 17) { throw "Java 17 or newer is required. Found: $versionLine" }
    }
    Write-Host "Java: $versionLine"
}

function Assert-Maven {
    if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
        throw @"
Maven was not found on PATH. Install Apache Maven 3.9 or newer:
  1. Download the binary zip from https://maven.apache.org/download.cgi
  2. Unzip it, e.g. to C:\tools\apache-maven-3.9.x
  3. Add C:\tools\apache-maven-3.9.x\bin to PATH and open a new PowerShell window
(Alternatively open the project in IntelliJ IDEA, which includes Maven.)
"@
    }
    $mavenLine = (cmd /c "mvn -v 2>&1" | Select-Object -First 1) -as [string]
    Write-Host "Maven: $mavenLine"
}

function Resolve-PgPassword([string]$Given, [string]$PgUser) {
    if ($Given) { return $Given }
    if ($env:PGPASSWORD) { return $env:PGPASSWORD }
    $secure = Read-Host "PostgreSQL password for user '$PgUser'" -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}
