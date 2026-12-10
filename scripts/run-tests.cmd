@echo off
REM Builds the project and runs all unit and integration tests (uses database merchant_platform_test).
cd /d "%~dp0.."
powershell -NoProfile -NoExit -ExecutionPolicy Bypass -File "%~dp0test.ps1"
