@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\dev-logs.ps1" %*
