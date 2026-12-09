@echo off
rem ---------------------------------------------------------------------------------------------
rem Compiles the C++ code - the AI engine (KataGo) and the board reader - and stores the new
rem libraries in engine\prebuilt and vision\prebuilt. Run it after you changed a C++ file.
rem
rem Needs no internet and nothing installed: the compiler (NDK) and CMake are unpacked from
rem toolchain\windows-x64\cpp-tools on the first run. Compiling takes 10 to 30 minutes.
rem See docs\BUILDING.md, section 5.
rem ---------------------------------------------------------------------------------------------
setlocal EnableExtensions
call :main %*
set "BADUK_EXIT=%errorlevel%"
call "%~dp0pause-if-double-clicked.bat" "%~nx0"
exit /b %BADUK_EXIT%

:main
call "%~dp0use-bundled-tools.bat" || exit /b 1
call "%BADUK_ROOT%\tools\join-large-files.bat" || exit /b 1
call "%BADUK_ROOT%\tools\unpack-cpp-tools.bat" || exit /b 1

call "%BADUK_ROOT%\gradlew.bat" -p "%BADUK_ROOT%" --offline updatePrebuiltNative -Pbaduk.nativeFromSource=true
if errorlevel 1 goto :failed
echo.
echo Done. A normal build (build-apk.bat) now packs the new libraries.
exit /b 0

:failed
echo.
echo FAILED - the libraries were not updated. Look for "What went wrong" above.
exit /b 1
