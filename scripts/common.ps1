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

function Find-Maven {
    $command = Get-Command mvn -ErrorAction SilentlyContinue
    if ($command) { return $command.Source }
    foreach ($homeVar in @($env:MAVEN_HOME, $env:M2_HOME)) {
        if ($homeVar -and (Test-Path (Join-Path $homeVar "bin\mvn.cmd"))) { return (Join-Path $homeVar "bin\mvn.cmd") }
    }
    # Maven bundled with IntelliJ IDEA (standard install, JetBrains Toolbox), then Maven-wrapper downloads.
    $patterns = @(
        "$env:LOCALAPPDATA\Programs\IntelliJ IDEA*\plugins\maven\lib\maven3\bin\mvn.cmd",
        "$env:ProgramFiles\JetBrains\IntelliJ IDEA*\plugins\maven\lib\maven3\bin\mvn.cmd",
        "$env:LOCALAPPDATA\JetBrains\Toolbox\apps\*\*\plugins\maven\lib\maven3\bin\mvn.cmd",
        "$env:LOCALAPPDATA\JetBrains\Toolbox\apps\*\*\*\plugins\maven\lib\maven3\bin\mvn.cmd",
        "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-*\*\apache-maven-*\bin\mvn.cmd",
        "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-*\*\bin\mvn.cmd"
    )
    foreach ($pattern in $patterns) {
        $found = Get-ChildItem -Path $pattern -ErrorAction SilentlyContinue |
            Sort-Object FullName -Descending | Select-Object -First 1
        if ($found) { return $found.FullName }
    }
    # Newer IntelliJ versions may keep the bundled Maven elsewhere inside the installation: search it.
    $ideRoots = @(
        "$env:LOCALAPPDATA\Programs\IntelliJ IDEA*",
        "$env:ProgramFiles\JetBrains\IntelliJ IDEA*"
    )
    foreach ($ideRoot in $ideRoots) {
        foreach ($ide in (Get-ChildItem -Path $ideRoot -Directory -ErrorAction SilentlyContinue)) {
            $found = Get-ChildItem -Path (Join-Path $ide.FullName "plugins") -Filter "mvn.cmd" -Recurse -Depth 8 `
                    -ErrorAction SilentlyContinue |
                Where-Object { $_.Directory.Name -eq "bin" } | Select-Object -First 1
            if ($found) { return $found.FullName }
        }
    }
    return $null
}

# Returns the path of the Maven command to run (mvn on PATH, MAVEN_HOME, or the copy bundled with IntelliJ IDEA).
function Assert-Maven {
    $maven = Find-Maven
    if (-not $maven) {
        throw @"
Maven was not found (not on PATH, no MAVEN_HOME, no IntelliJ IDEA bundled copy). Install Apache Maven 3.9+:
  1. Download the binary zip from https://maven.apache.org/download.cgi
  2. Unzip it, e.g. to C:\tools\apache-maven-3.9.x
  3. Add C:\tools\apache-maven-3.9.x\bin to PATH and open a new PowerShell window
"@
    }
    # 'mvn -v' prints to standard output, so it can be read directly (the path may contain spaces).
    $mavenLine = (& $maven -v | Select-Object -First 1) -as [string]
    Write-Host "Maven: $maven"
    Write-Host "       $mavenLine"
    return $maven
}

function Resolve-PgPassword([string]$Given, [string]$PgUser) {
    # Order: -PgPassword, then $env:PGPASSWORD, then the local development default from application.yml (1111).
    if ($Given) { return $Given }
    if ($env:PGPASSWORD) { return $env:PGPASSWORD }
    return "1111"
}
