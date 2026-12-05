@echo off
call "%~dp0run-node.cmd" "%~dp0install-dependencies.mjs"
exit /b %errorlevel%
