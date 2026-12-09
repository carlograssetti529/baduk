@echo off
rem =============================================================================================
rem  Builds the Baduk Lens app (an .apk file) on a computer with NOTHING installed and NO internet.
rem  Everything it needs is inside this folder: Java, the Android SDK, Gradle, every library,
rem  the AI engine and its neural networks.
rem
rem    build-apk.bat                    builds the app for testing (the "debug" APK)
rem    build-apk.bat assembleRelease    any Gradle tasks can be given instead
rem    build-apk.bat --stop             stops the background processes of the build
rem                                     (do this before you move or delete the folder)
rem
rem  More: docs\BUILDING.md
rem =============================================================================================
setlocal EnableExtensions
call :main %*
set "BADUK_EXIT=%errorlevel%"
call "%~dp0tools\pause-if-double-clicked.bat" "%~nx0"
exit /b %BADUK_EXIT%

:main
call "%~dp0tools\use-bundled-tools.bat" || exit /b 1
call "%BADUK_ROOT%\tools\join-large-files.bat" || exit /b 1

if exist "%BADUK_ROOT%\local.properties" echo Note: the file local.properties exists, so the Android SDK named in it is used, not the one in this folder.

if /i "%~1"=="--stop" goto :stop

set "BADUK_TASKS=%*"
if "%~1"=="" set "BADUK_TASKS=assembleDebug"

echo.
echo Running: gradlew --offline %BADUK_TASKS%
echo The first build unpacks Gradle and compiles everything: allow 5 to 15 minutes. Later builds are quick.
echo.
call "%BADUK_ROOT%\gradlew.bat" -p "%BADUK_ROOT%" --offline %BADUK_TASKS%
if errorlevel 1 goto :failed

if not "%~1"=="" exit /b 0
echo.
echo Done. The app is here:
echo   %BADUK_ROOT%\app\build\outputs\apk\debug\app-debug.apk
echo Copy that file to a phone and open it there, or connect the phone by USB and run install-apk.bat
exit /b 0

:failed
echo.
echo The build FAILED. Look for the line "What went wrong" above: the text under it says why.
echo Help: docs\BUILDING.md, section "If something goes wrong".
exit /b 1

rem ---- build-apk.bat --stop -------------------------------------------------------------------
rem Gradle's own process stops when asked. The Kotlin compiler keeps a helper process as well, which
rem would hold files of this folder open for two more hours. It is ended by its command line: only
rem Java processes that were started from this folder are touched.
:stop
call "%BADUK_ROOT%\gradlew.bat" -p "%BADUK_ROOT%" --offline --stop
powershell -NoProfile -Command "$here = $env:BADUK_ROOT.ToLower() + '\'; Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -and $_.CommandLine.ToLower().Contains($here) } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }" >nul 2>&1
echo The build processes of this folder are stopped.
exit /b 0
