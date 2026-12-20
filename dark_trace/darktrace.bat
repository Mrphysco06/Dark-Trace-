@echo off
rem Usage: darktrace.bat build ^| run ^| import [file] [--force]
cd /d "%~dp0"

if "%1"=="build" goto build
if "%1"=="run" goto run
if "%1"=="import" goto import
echo Usage: darktrace.bat build ^| run ^| import [file] [--force]
exit /b 1

:build
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out -cp "lib\*" @sources.txt
if errorlevel 1 (del sources.txt & exit /b 1)
del sources.txt
xcopy /s /y /i resources out >nul
echo Build OK -^> out\
exit /b 0

:run
if not exist out call "%~f0" build
java -cp "out;lib\*" DarkTrace
exit /b 0

:import
if not exist out call "%~f0" build
shift
java -cp "out;lib\*" wordlist.Import %1 %2
exit /b 0
