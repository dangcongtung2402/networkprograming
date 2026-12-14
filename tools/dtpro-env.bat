@echo off
if exist "%USERPROFILE%\.jdks\jbr-21.0.10\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\jbr-21.0.10"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where mvn >nul 2>&1
if errorlevel 1 if exist "C:\Code\mxh\.tools\apache-maven-3.9.9\bin\mvn.cmd" set "PATH=C:\Code\mxh\.tools\apache-maven-3.9.9\bin;%PATH%"
where ffmpeg >nul 2>&1
if errorlevel 1 if exist "C:\Code\ffmpeg-9.0.1-essentials_build\bin\ffmpeg.exe" set "PATH=C:\Code\ffmpeg-9.0.1-essentials_build\bin;%PATH%"
