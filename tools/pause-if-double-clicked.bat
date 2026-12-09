@echo off
rem ---------------------------------------------------------------------------------------------
rem Keeps the window open when a script was started by a double-click. (Otherwise the window
rem closes the moment the script ends, and nobody can read whether it worked.) It does nothing
rem when the script was started from a command prompt.
rem
rem Scripts call it as their last step, with their own file name:
rem     call "%~dp0tools\pause-if-double-clicked.bat" "%~nx0"
rem
rem To switch it off, for example in automated runs:   set BADUK_NO_PAUSE=1
rem ---------------------------------------------------------------------------------------------
if defined BADUK_NO_PAUSE exit /b 0
setlocal EnableExtensions EnableDelayedExpansion
rem A double-click makes Windows run   cmd.exe /c ""C:\...\the-script.bat" "   - so the command line
rem of this window contains the script's name. At a command prompt it does not.
set "HOW=!cmdcmdline!"
if "!HOW:%~1=!"=="!HOW!" exit /b 0
echo.
pause
exit /b 0
