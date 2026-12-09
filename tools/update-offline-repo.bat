@echo off
rem ---------------------------------------------------------------------------------------------
rem Refills offline\maven, the project's own copy of all plugins and libraries.
rem This is the ONE job that needs the internet. Run it after changing a version number or adding
rem a library, on a computer that is online; then copy the project to the offline computer again.
rem See offline\README.md.
rem ---------------------------------------------------------------------------------------------
setlocal EnableExtensions
call :main %*
set "BADUK_EXIT=%errorlevel%"
call "%~dp0pause-if-double-clicked.bat" "%~nx0"
exit /b %BADUK_EXIT%

:main
call "%~dp0use-bundled-tools.bat" || exit /b 1
call "%BADUK_ROOT%\tools\join-large-files.bat" || exit /b 1
set "ONLINE_HOME=%BADUK_ROOT%\build\gradle-home-online"

rem Start from an empty download folder: what is left in it from an older run would be copied too.
if exist "%ONLINE_HOME%" call :clean_up

call "%BADUK_ROOT%\gradlew.bat" -p "%BADUK_ROOT%" updateOfflineRepo -Pbaduk.online=true -g "%ONLINE_HOME%" --rerun-tasks
if errorlevel 1 goto :failed

call :clean_up
echo.
echo Done. Now test without the internet:  build-apk.bat clean test assembleDebug
exit /b 0

rem Stops the helper processes of this run and throws away its download folder (about 1.5 GB).
rem Gradle's own process stops when asked. The Kotlin compiler's helper would stay for two hours and
rem keep files in the folder open, so it is ended by its command line - which names this folder.
:clean_up
call "%BADUK_ROOT%\gradlew.bat" -p "%BADUK_ROOT%" --stop -g "%ONLINE_HOME%" >nul 2>&1
powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -like '*gradle-home-online*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }" >nul 2>&1
rem (a pause of 3 seconds, so that the ended processes let go of their files)
ping -n 4 127.0.0.1 >nul 2>&1
rmdir /s /q "%ONLINE_HOME%" 2>nul
if exist "%ONLINE_HOME%" echo Note: "%ONLINE_HOME%" could not be deleted completely. Delete it by hand later; it is not needed any more.
exit /b 0

:failed
echo.
echo FAILED - offline\maven was not updated, or only partly. Read the messages above, fix the cause, run this again.
exit /b 1
