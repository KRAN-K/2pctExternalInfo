@echo off
rem Builds 2pctSDinfo.exe (one file, asks for administrator rights, uses the emblem icon).
rem Run this on your Windows PC, in this folder. Needs Python 3.9+ with Tkinter.
setlocal
for %%F in (2pctSDinfo_v*.py) do set SCRIPT=%%F
echo Building from %SCRIPT% ...
python -m pip install --upgrade pyinstaller || goto :err
python -m PyInstaller --onefile --noconsole --uac-admin --name 2pctSDinfo --icon assets\2pctSDinfo.ico "%SCRIPT%" || goto :err
echo.
echo Done: dist\2pctSDinfo.exe
goto :eof
:err
echo Build failed - see the messages above.
exit /b 1
