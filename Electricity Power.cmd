@echo off
rem Starts Minecraft with the mod, the same way as "gradlew.bat runClient" in a terminal.
rem The launcher finds the project from its own location, so it has to stay in the project folder.
rem To start it from somewhere else, make a shortcut to it.
rem
rem Gradle has to keep running while the game runs, so this window starts a second, hidden copy of the
rem launcher (:play) that runs Gradle. The window closes when the log says that the game window is open.
rem If the game fails, also later, the hidden copy opens a new window that says so (:failed).

setlocal DisableDelayedExpansion
title Electricity Power
set "launcher=%~f0"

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
if "%~1"==":play" goto play
if "%~1"==":failed" goto failed

if not exist run mkdir run
del "run\launcher.log" >nul 2>&1
if exist "run\launcher.log" (
    echo Minecraft is already running from this folder, or another program is using the file run\launcher.log.
    echo Close it and try again.
    echo.
    pause
    exit /b 1
)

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
echo This window closes by itself when the game opens.

rem The second copy fills in the path itself (%%), so that special characters in a folder name do no harm here.
set "arguments=/d /s /c ""%%launcher%%" :play""
powershell -NoProfile -NonInteractive -Command "Start-Process $env:ComSpec -WindowStyle Hidden -ArgumentList $env:arguments" || goto play

:wait
ping -n 2 127.0.0.1 >nul
findstr /l /c:"Created window using" /c:"Launcher: finished" "run\launcher.log" >nul 2>&1 || goto wait
exit /b 0

:play
set "failed="
rem The configuration cache keeps the full paths of the Java versions that Gradle has downloaded. When Gradle
rem replaces them with newer ones, the game does not start any more, so do without the cache here.
call .\gradlew.bat --console=plain --no-configuration-cache runClient > "run\launcher.log" 2>&1 || set "failed=1"
echo Launcher: finished>> "run\launcher.log"
if defined failed start "Electricity Power" "%ComSpec%" /d /s /c ""%%launcher%%" :failed"
exit /b 0

:failed
echo Minecraft did not start, or it crashed. The log says what went wrong: run\launcher.log
echo.
choice /c YN /m "Open the log"
if not errorlevel 2 start "" notepad "run\launcher.log"
exit /b 1

rem Remembers the folder %1 if it contains a Java 25.
:check
if exist "%~1\bin\java.exe" findstr /b /r /c:"JAVA_VERSION=.25" "%~1\release" >nul 2>&1 && set "java25=%~1"
exit /b 0
