@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0projeto.ps1" compilar
if errorlevel 1 pause

