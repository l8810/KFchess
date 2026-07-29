@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

rem Compiles every file listed in sources.txt (src\ and test\) into bin\.
rem bin\ is deliberately untracked - see .gitignore - so this script is the step
rem that turns a fresh clone into something run-demo.bat can actually start.

rem Locate a JDK 17+. A JRE is not enough: javac is required, and the sources use
rem java.util.HexFormat (17+), so an older compiler fails on real syntax rather
rem than on a clear version message.
set "JAVAC="

if defined JAVA_HOME call :try "%JAVA_HOME%\bin\javac.exe"

if not defined JAVAC for %%R in (
    "C:\Program Files\Eclipse Adoptium"
    "C:\Program Files\Java"
    "C:\Program Files\Microsoft"
    "C:\Program Files\Amazon Corretto"
) do (
    if exist %%R for /f "delims=" %%D in ('dir /b /ad /o-n %%R 2^>nul') do (
        if not defined JAVAC call :try "%%~R\%%D\bin\javac.exe"
    )
)

if not defined JAVAC for %%J in (javac.exe) do if not "%%~$PATH:J"=="" call :try "%%~$PATH:J"

if not defined JAVAC (
    echo ERROR: no JDK 17 or newer was found.
    echo A JRE is not enough - javac is required to build this project.
    echo Install a JDK 17+ ^(or set JAVA_HOME^) and run this script again.
    pause
    exit /b 1
)

echo Using javac: %JAVAC%
if not exist bin mkdir bin

"%JAVAC%" -d bin -cp "lib/*" @sources.txt
if errorlevel 1 (
    echo.
    echo BUILD FAILED - no classes were updated.
    exit /b 1
)

echo BUILD OK - classes written to bin\
exit /b 0

rem %1 = candidate javac.exe. Sets JAVAC only if it exists and reports major >= 17.
rem Since Java 9 "javac -version" prints to stdout, but redirect both streams so a
rem stray JDK 8 on the machine is still read rather than silently skipped. The
rem banner goes to a temp file rather than through a pipe: piping inside for /f
rem re-parses the command line and mangles quoted paths containing spaces.
:try
if not exist %1 goto :eof
%1 -version >"%TEMP%\kfchess_javacver.txt" 2>&1
for /f "tokens=2" %%v in ('findstr /i "javac" "%TEMP%\kfchess_javacver.txt"') do (
    set "V=%%~v"
    for /f "delims=. tokens=1" %%m in ("!V!") do if %%m GEQ 17 set "JAVAC=%~1"
)
del "%TEMP%\kfchess_javacver.txt" >nul 2>&1
goto :eof
