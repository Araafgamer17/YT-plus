@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
set "WRAPPER=%SCRIPT_DIR%gradlew.bat"

if not exist "%WRAPPER%" (
    echo Error: gradlew.bat not found at "%WRAPPER%" 1>&2
    exit /b 1
)

if "%~1"=="" (
    call "%WRAPPER%" assembleDebug
) else (
    call "%WRAPPER%" %*
)

exit /b %ERRORLEVEL%
