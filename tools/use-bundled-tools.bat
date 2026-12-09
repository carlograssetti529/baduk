@echo off
rem ---------------------------------------------------------------------------------------------
rem Points this command window at the tools stored INSIDE the project, so that nothing has to be
rem installed on the computer and no internet is needed:
rem
rem   Java (JDK)      toolchain\windows-x64\jdk
rem   Android SDK     toolchain\windows-x64\android-sdk
rem   Gradle's files  .gradle-home   (made during the first build; safe to delete)
rem
rem Other scripts use it like this:   call "%~dp0tools\use-bundled-tools.bat" || exit /b 1
rem It must not use "setlocal": the variables it sets are meant for the script that calls it.
rem ---------------------------------------------------------------------------------------------

for %%i in ("%~dp0..") do set "BADUK_ROOT=%%~fi"
set "BADUK_TOOLS=%BADUK_ROOT%\toolchain\windows-x64"

if not exist "%BADUK_TOOLS%\jdk\bin\java.exe" goto :no_java
if not exist "%BADUK_TOOLS%\android-sdk\platforms" goto :no_sdk

rem The compilers for Android cannot handle very long folder names or spaces in them.
if not "%BADUK_ROOT:~60,1%"=="" echo WARNING: this folder has a long path. If the build fails, move the project to a short one such as C:\baduk
if not "%BADUK_ROOT%"=="%BADUK_ROOT: =%" echo WARNING: this folder has a space in its path. If the build fails, move the project to a path without spaces such as C:\baduk

set "JAVA_HOME=%BADUK_TOOLS%\jdk"
set "ANDROID_HOME=%BADUK_TOOLS%\android-sdk"
rem An old name for the same setting; if it pointed somewhere else the build would stop with an error.
set "ANDROID_SDK_ROOT="
rem Gradle keeps its unpacked files here instead of in the user's profile: everything stays in one
rem folder, and a user name with unusual letters cannot get in the way.
set "GRADLE_USER_HOME=%BADUK_ROOT%\.gradle-home"
set "PATH=%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%PATH%"
exit /b 0

:no_java
echo ERROR: Java is missing. Expected: "%BADUK_TOOLS%\jdk\bin\java.exe"
echo The folder "toolchain" was not copied completely. See docs\BUILDING.md.
exit /b 1

:no_sdk
echo ERROR: The Android SDK is missing. Expected: "%BADUK_TOOLS%\android-sdk\platforms"
echo The folder "toolchain" was not copied completely. See docs\BUILDING.md.
exit /b 1
