@echo off
rem =============================================================================================
rem  Installs the app that build-apk.bat made on a phone (or emulator) connected to this computer.
rem
rem    install-apk.bat                    the debug app
rem    install-apk.bat path\to\some.apk   another APK
rem
rem  On the phone, "USB debugging" must be switched on (Settings - Developer options), and the
rem  phone must have allowed this computer: it asks when the cable is plugged in.
rem =============================================================================================
setlocal EnableExtensions
call :main %*
set "BADUK_EXIT=%errorlevel%"
call "%~dp0tools\pause-if-double-clicked.bat" "%~nx0"
exit /b %BADUK_EXIT%

:main
call "%~dp0tools\use-bundled-tools.bat" || exit /b 1

set "BADUK_APK=%BADUK_ROOT%\app\build\outputs\apk\debug\app-debug.apk"
if not "%~1"=="" set "BADUK_APK=%~1"
if not exist "%BADUK_APK%" goto :no_apk

adb devices
adb install -r "%BADUK_APK%"
if errorlevel 1 goto :failed
echo.
echo Installed. Look for "Baduk Lens" among the apps on the phone.
exit /b 0

:no_apk
echo There is no APK yet: "%BADUK_APK%"
echo Run build-apk.bat first.
exit /b 1

:failed
echo.
echo Installing FAILED. Is a phone listed above under "List of devices attached"?
echo If the list is empty: check the cable, switch on USB debugging, and allow this computer on the phone.
echo   A computer without the internet may also lack the phone's USB driver. Then copy the APK file
echo   to the phone (it shows up as a drive) and open it there.
echo If it says INSTALL_FAILED_UPDATE_INCOMPATIBLE: the app on the phone was built on another computer.
echo   Remove the app from the phone, then install again.
exit /b 1
