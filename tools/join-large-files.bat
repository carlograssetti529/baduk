@echo off
rem ---------------------------------------------------------------------------------------------
rem Puts the files back together that are stored in pieces. (Git hosting sites refuse single files
rem above 100 MB, so such files are cut up; see tools\large-files.txt.)
rem
rem Each line of tools\large-files.txt:   <file>|<number of pieces>|<size in bytes>|<SHA-256>
rem The pieces lie next to the file:      <file>.part01, <file>.part02, ...
rem
rem A file that is already there with the right size is left alone, so this takes no time when
rem it is run again. build-apk.bat runs it before every build. To cut a file up again after you
rem replaced it: tools\split-large-files.ps1.
rem ---------------------------------------------------------------------------------------------
setlocal EnableExtensions EnableDelayedExpansion
for %%i in ("%~dp0..") do set "ROOT=%%~fi"
set "LIST=%ROOT%\tools\large-files.txt"
if not exist "%LIST%" exit /b 0

for /f "usebackq eol=# tokens=1-4 delims=|" %%a in ("%LIST%") do (
    call :join "%%a" %%b %%c %%d || exit /b 1
)
exit /b 0

rem ---- :join <file> <pieces> <bytes> <sha256> --------------------------------------------------
:join
set "FILE=%ROOT%\%~1"
set "FILE=%FILE:/=\%"
set "COUNT=%2"
set "SIZE=%3"
set "HASH=%4"
if exist "%FILE%" for %%f in ("%FILE%") do if "%%~zf"=="%SIZE%" exit /b 0

set "PIECES="
for /l %%n in (1,1,%COUNT%) do (
    set "NUMBER=0%%n"
    set "PIECE=%FILE%.part!NUMBER:~-2!"
    if not exist "!PIECE!" (
        echo ERROR: a piece of a large file is missing: "!PIECE!"
        echo The project folder was not copied completely.
        exit /b 1
    )
    if defined PIECES (set "PIECES=!PIECES!+"!PIECE!"") else (set "PIECES="!PIECE!"")
)

echo Putting together %~1 ...
copy /b /y !PIECES! "%FILE%" >nul
if errorlevel 1 goto :join_failed

for %%f in ("%FILE%") do if not "%%~zf"=="%SIZE%" goto :join_failed
set "ACTUAL="
for /f "skip=1 delims=" %%h in ('certutil -hashfile "%FILE%" SHA256') do if not defined ACTUAL set "ACTUAL=%%h"
set "ACTUAL=%ACTUAL: =%"
if /i not "%ACTUAL%"=="%HASH%" goto :join_failed
exit /b 0

:join_failed
echo ERROR: "%FILE%" could not be put together correctly (wrong size or checksum).
echo One of its pieces is damaged or the disk is full. Copy the project folder again.
if exist "%FILE%" del "%FILE%"
exit /b 1
