@echo off
setlocal
cd /d "%~dp0"
call tools\dtpro-env.bat
title DTPRO Social TCP
call mvn -q compile exec:java@run-server
if errorlevel 1 pause
