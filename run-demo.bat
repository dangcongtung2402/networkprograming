@echo off
setlocal
cd /d "%~dp0"
call tools\dtpro-env.bat
title DTPRO Social Demo
if not exist "target\test-classes\com\dituvippro\demo\DemoLauncher.class" call mvn -q package
if not exist "target\LTM-MXH-DiTuVippro-1.0.1.jar" call mvn -q package
java -cp "target\test-classes;target\LTM-MXH-DiTuVippro-1.0.1.jar" com.dituvippro.demo.DemoLauncher %*
if errorlevel 1 pause
