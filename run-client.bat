@echo off
setlocal
cd /d "%~dp0"
call tools\dtpro-env.bat
title DTPRO Social
call mvn -q compile javafx:run
if errorlevel 1 pause
