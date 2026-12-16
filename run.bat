@echo off
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java was not found. Install JDK 17 or newer, e.g. https://adoptium.net
  pause
  exit /b 1
)
echo Starting the game. The first run downloads libraries, so it may take a few minutes...
call mvnw.cmd javafx:run
if errorlevel 1 (
  echo.
  echo [ERROR] The game could not start. See the messages above.
  pause
)
