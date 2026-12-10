@echo off
REM End-to-end check of a running instance (start it with start-app.cmd first).
cd /d "%~dp0.."
powershell -NoProfile -NoExit -ExecutionPolicy Bypass -File "%~dp0smoke-test.ps1" -AdminMobile 9000000001 -AdminPassword Admin12345
