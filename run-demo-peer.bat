@echo off
setlocal
cd /d "%~dp0"
call tools\dtpro-env.bat
title DTPRO Social - Second account
if not exist ".dtpro-demo\server-data\tls\dtpro.cer" (
  echo Start run-demo.bat first.
  pause
  exit /b 1
)
java "-Ddtpro.cert=%CD%\.dtpro-demo\server-data\tls\dtpro.cer" "-Ddtpro.host=127.0.0.1:53838" "-Ddtpro.preferences=dtpro/local-peer" -cp "target\LTM-MXH-DiTuVippro-1.0.1.jar" com.dituvippro.client.ClientApplication
if errorlevel 1 pause
