@echo off
setlocal
set ELECTRON_RUN_AS_NODE=1
if exist "%~dp0node_modules\electron\dist\electron.exe" (
  "%~dp0node_modules\electron\dist\electron.exe" "%~dp0agy_hook.js" "%~dp0node_modules\electron\dist\electron.exe" "%~dp0."
  exit /b %errorlevel%
)
if exist "%~dp0app.asar" (
  for %%F in ("%~dp0..\*.exe") do (
    "%%~fF" "%~dp0agy_hook.js" "%%~fF"
    exit /b %errorlevel%
  )
)
echo {}
