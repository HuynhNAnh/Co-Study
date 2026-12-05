@echo off
setlocal
set "COSTUDY_NODE="
for /f "delims=" %%N in ('where node.exe 2^>nul') do if not defined COSTUDY_NODE set "COSTUDY_NODE=%%N"
if not defined COSTUDY_NODE (
  for /f "usebackq delims=" %%N in (`powershell.exe -NoProfile -NonInteractive -Command "$p=$null; foreach($candidate in (Get-AppxPackage -Name 'OpenAI.CodexPrimaryRuntime*')){if(-not $p -or [version]$candidate.Version -gt [version]$p.Version){$p=$candidate}}; if($p){Join-Path $p.InstallLocation 'dependencies\node\bin\node.exe'}"`) do set "COSTUDY_NODE=%%N"
)
if not defined COSTUDY_NODE (
  echo Node.js was not found. Install Node.js 24+ from https://nodejs.org/ and reopen the terminal.
  exit /b 1
)
if not exist "%COSTUDY_NODE%" (
  echo Node.js executable was not found. Install Node.js 24+ from https://nodejs.org/.
  exit /b 1
)
"%COSTUDY_NODE%" %*
exit /b %errorlevel%
