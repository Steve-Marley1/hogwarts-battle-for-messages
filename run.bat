@echo off
rem Compiles the project into out\ and starts it.
rem   run.bat              opens the window
rem   run.bat --console    runs the text version
rem   run.bat --console --delay 500   same, waiting 500 ms after each step
setlocal enabledelayedexpansion

rem Work from the folder of this script, wherever it is called from.
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo Error: javac was not found. Install a JDK, version 25 or later, and try again.
    exit /b 1
)

rem Version number of javac, for example 25 from "javac 25.0.1".
set JAVA_MAJOR=
for /f "tokens=2 delims=. " %%v in ('javac -version 2^>^&1') do if not defined JAVA_MAJOR set JAVA_MAJOR=%%v
if not defined JAVA_MAJOR (
    echo Error: could not read the javac version. JDK 25 or later is required.
    exit /b 1
)
if %JAVA_MAJOR% LSS 25 (
    echo Error: JDK 25 or later is required, found version %JAVA_MAJOR%.
    exit /b 1
)

if not exist out mkdir out
if exist out\sources.txt del out\sources.txt
rem javac reads backslashes in a file list as escapes, so use forward slashes.
for /r src %%f in (*.java) do (
    set "FILE=%%f"
    echo "!FILE:\=/!">> out\sources.txt
)
javac -d out @out\sources.txt
if errorlevel 1 exit /b 1
del out\sources.txt

java -cp out Main %*
