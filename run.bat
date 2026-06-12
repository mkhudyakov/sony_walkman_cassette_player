@echo off
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java not found. Install a JDK 17+ from https://adoptium.net then re-run.
  pause
  exit /b 1
)
java -jar Walkman.jar
