@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

rem Locate a Java 17+ runtime. The sources use java.util.HexFormat (Java 17+),
rem so an older JVM fails at runtime rather than at startup - check the version
rem here instead of hardcoding one machine's install path.
set "JAVA="

if defined JAVA_HOME call :try "%JAVA_HOME%\bin\java.exe"

if not defined JAVA for %%R in (
    "C:\Program Files\Eclipse Adoptium"
    "C:\Program Files\Java"
    "C:\Program Files\Microsoft"
    "C:\Program Files\Amazon Corretto"
) do (
    if exist %%R for /f "delims=" %%D in ('dir /b /ad /o-n %%R 2^>nul') do (
        if not defined JAVA call :try "%%~R\%%D\bin\java.exe"
    )
)

if not defined JAVA for %%J in (java.exe) do if not "%%~$PATH:J"=="" call :try "%%~$PATH:J"

if not defined JAVA (
    echo ERROR: no Java 17 or newer runtime was found.
    echo Install a JDK 17+ ^(or set JAVA_HOME^) and run this script again.
    pause
    exit /b 1
)

echo Using Java: %JAVA%

rem bin\ is untracked (see .gitignore), so a fresh clone has no classes to run.
rem Build once here instead of failing with ClassNotFoundException three windows deep.
if not exist "bin\ServerMain.class" (
    echo bin\ is empty - building first...
    call "%~dp0build.bat"
    if errorlevel 1 (
        pause
        exit /b 1
    )
)

set "CP=bin;lib\*"

start "KFchess Server" cmd /k ""%JAVA%" -cp "%CP%" ServerMain 8080"
timeout /t 2 /nobreak >nul
start "KFchess Client - Player 1" cmd /k ""%JAVA%" -cp "%CP%" ClientMain localhost 8080"
start "KFchess Client - Player 2" cmd /k ""%JAVA%" -cp "%CP%" ClientMain localhost 8080"
exit /b 0

rem %1 = candidate java.exe. Sets JAVA only if it exists and reports major >= 17.
rem The version banner goes to a temp file rather than through a pipe: piping
rem inside for /f re-parses the command line and mangles quoted paths that
rem contain spaces, e.g. C:\Program Files\...
:try
if not exist %1 goto :eof
%1 -version 2>"%TEMP%\kfchess_jver.txt" >nul
for /f "tokens=3" %%v in ('findstr /i "version" "%TEMP%\kfchess_jver.txt"') do (
    set "V=%%~v"
    for /f "delims=. tokens=1" %%m in ("!V!") do if %%m GEQ 17 set "JAVA=%~1"
)
del "%TEMP%\kfchess_jver.txt" >nul 2>&1
goto :eof
