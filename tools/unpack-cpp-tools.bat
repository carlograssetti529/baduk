@echo off
rem ---------------------------------------------------------------------------------------------
rem Unpacks the C++ tools - the Android NDK and CMake - from
rem     toolchain\windows-x64\cpp-tools\cpp-tools-*.zip
rem into the project's own Android SDK (toolchain\windows-x64\android-sdk). Needs no internet.
rem
rem You need them ONLY to compile the C++ code yourself: the AI engine (KataGo) and the board
rem reader. A normal build packs the ready-made libraries and never asks for these tools.
rem
rem Takes a few minutes and about 2.3 GB of disk space. Running it again does nothing.
rem tools\update-native-libs.bat runs it by itself. The reverse, for maintainers: tools\pack-cpp-tools.ps1
rem ---------------------------------------------------------------------------------------------
setlocal EnableExtensions
call :main %*
set "BADUK_EXIT=%errorlevel%"
call "%~dp0pause-if-double-clicked.bat" "%~nx0"
exit /b %BADUK_EXIT%

:main
call "%~dp0use-bundled-tools.bat" || exit /b 1
set "PACK=%BADUK_TOOLS%\cpp-tools"
set "DONE=%ANDROID_HOME%\cpp-tools-unpacked.txt"
if exist "%DONE%" (
    echo The C++ tools are unpacked already.
    exit /b 0
)
if not exist "%PACK%\cpp-tools-01.zip" goto :no_pack

rem The NDK has files with long names; Windows allows about 260 characters for a whole path.
if not "%BADUK_ROOT:~40,1%"=="" echo WARNING: this folder has a long path. If unpacking fails, move the project to a short one such as C:\baduk

echo Unpacking the C++ tools (NDK and CMake). This takes a few minutes ...
for %%z in ("%PACK%\cpp-tools-*.zip") do call :unpack "%%~fz" || goto :failed

rem cmake.exe needs three Microsoft runtime files that a fresh Windows may not have. The JDK brings them.
for /d %%c in ("%ANDROID_HOME%\cmake\*") do call :add_runtime "%%~fc\bin"

> "%DONE%" echo The C++ tools were unpacked from toolchain\windows-x64\cpp-tools. To unpack them again, delete this file and the folders ndk and cmake next to it.
echo Done. The C++ tools are ready.
exit /b 0

rem ---- :unpack <zip file> ----------------------------------------------------------------------
:unpack
echo   %~nx1
if not exist "%SystemRoot%\System32\tar.exe" goto :unpack_with_powershell
"%SystemRoot%\System32\tar.exe" -xf "%~1" -C "%ANDROID_HOME%"
exit /b %errorlevel%

rem Windows before version 1803 has no tar.exe. This way is slower but works there too.
:unpack_with_powershell
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%~1' -DestinationPath '%ANDROID_HOME%' -Force"
exit /b %errorlevel%

rem ---- :add_runtime <folder of cmake.exe> ------------------------------------------------------
:add_runtime
for %%d in (msvcp140.dll vcruntime140.dll vcruntime140_1.dll) do if not exist "%~1\%%d" copy /y "%JAVA_HOME%\bin\%%d" "%~1\" >nul
exit /b 0

:no_pack
echo ERROR: the C++ tools pack is missing. Expected: "%PACK%\cpp-tools-01.zip"
echo The folder "toolchain" was not copied completely. See docs\BUILDING.md.
exit /b 1

:failed
echo.
echo ERROR: unpacking FAILED. Possible causes: the disk is full (2.3 GB are needed), the project
echo folder has a very long path, or a zip file was damaged while copying.
echo Delete the folders "ndk" and "cmake" in "%ANDROID_HOME%" before you try again.
exit /b 1
