@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

rem Builds first, then runs every JUnit class listed in sources.txt. The class list
rem is derived from sources.txt rather than hardcoded here, so adding a test file
rem to that list is all it takes for this script to pick it up.

call "%~dp0build.bat"
if errorlevel 1 exit /b 1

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
    exit /b 1
)

rem test/game/model/BoardTest.java -> game.model.BoardTest
rem "test/" is exactly 5 characters, so the prefix is dropped by offset rather
rem than by substring replacement, which would also match paths like texttests/.
set "TESTS="
for /f "usebackq delims=" %%F in ("sources.txt") do (
    set "C=%%F"
    if "!C:~0,5!"=="test/" if "!C:~-9!"=="Test.java" (
        set "C=!C:~5!"
        set "C=!C:.java=!"
        set "C=!C:/=.!"
        set "TESTS=!TESTS! !C!"
    )
)

if not defined TESTS (
    echo ERROR: no test classes found in sources.txt.
    exit /b 1
)

echo.
"%JAVA%" -cp "bin;lib/*" org.junit.runner.JUnitCore%TESTS%
exit /b %errorlevel%

rem %1 = candidate java.exe. Sets JAVA only if it exists and reports major >= 17.
:try
if not exist %1 goto :eof
%1 -version >"%TEMP%\kfchess_jver.txt" 2>&1
for /f "tokens=3" %%v in ('findstr /i "version" "%TEMP%\kfchess_jver.txt"') do (
    set "V=%%~v"
    for /f "delims=. tokens=1" %%m in ("!V!") do if %%m GEQ 17 set "JAVA=%~1"
)
del "%TEMP%\kfchess_jver.txt" >nul 2>&1
goto :eof
