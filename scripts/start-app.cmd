@echo off
REM Starts the backend on http://localhost:8080 with local-development settings.
REM Creates the platform admin 9000000001 / Admin12345 on first start if no admin exists (local use only).
cd /d "%~dp0.."
powershell -NoProfile -NoExit -ExecutionPolicy Bypass -File "%~dp0run-local.ps1" -SetupDatabase -AdminMobile 9000000001 -AdminPassword Admin12345
