@echo off
if not exist "%~dp0.env" (
  echo Configure backend/.env with your SQL Server connection before starting.
  exit /b 1
)
if not exist "%~dp0node_modules\mssql\package.json" (
  call "%~dp0install-dependencies.cmd"
  if errorlevel 1 exit /b 1
)
call "%~dp0run-node.cmd" --env-file-if-exists="%~dp0.env" "%~dp0server.mjs"
exit /b %errorlevel%
