@echo off
rem Starts Minecraft with the mod, the same way as "gradlew.bat runClient" in a terminal.
rem The launcher finds the project from its own location, so it has to stay in the project folder.
rem To start it from somewhere else, make a shortcut to it.

setlocal DisableDelayedExpansion
title Electricity Power

if not exist "%~dp0gradlew.bat" (
    echo This launcher has to stay in the mod's project folder, next to the file gradlew.bat.
    echo.
    echo If you opened it inside a ZIP file, extract the whole ZIP file first.
    echo To start the game from somewhere else, make a shortcut to the launcher.
    echo.
    pause
    exit /b 1
)

pushd "%~dp0"
if not exist run mkdir run

rem Gradle does not start with every Java version, but it does with any Java 25. Look for one in the
rem usual places, unless JAVA_HOME already is one. If there is none, Gradle's own error ends up in the log.
set "java25="
if defined JAVA_HOME call :check "%JAVA_HOME%"
if not defined java25 (
    for /d %%V in ("%ProgramFiles%\*" "%LOCALAPPDATA%\Programs\*") do (
        for /d %%J in ("%%~V\*25*") do call :check "%%~J"
    )
    for /d %%J in ("%USERPROFILE%\.jdks\*25*" "%USERPROFILE%\.gradle\jdks\*25*") do call :check "%%~J"
) 2>nul
if defined java25 set "JAVA_HOME=%java25%"

echo Building the mod and starting Minecraft. This can take a minute, and much longer the first time.
echo.
echo Keep this window open while you play. It closes by itself when you quit the game.

set "failed="
call .\gradlew.bat --console=plain runClient > "run\launcher.log" 2>&1 || set "failed=1"
if not defined failed exit /b 0

echo.
echo Minecraft did not start, or it crashed. The log says what went wrong: run\launcher.log
echo.
choice /c YN /m "Open the log"
if not errorlevel 2 start "" notepad "run\launcher.log"
exit /b 1

rem Remembers the folder %1 if it contains a Java 25.
:check
if exist "%~1\bin\java.exe" findstr /b /r /c:"JAVA_VERSION=.25" "%~1\release" >nul 2>&1 && set "java25=%~1"
exit /b 0
