@echo off
rem © Murr · https://github.com/vtstv
setlocal
"%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -File "%~dp0build.ps1" -Release
if errorlevel 1 (
    echo Release build failed. Do not distribute previous output.
    pause
    exit /b 1
)
echo Release files are in "%~dp0release"
pause
