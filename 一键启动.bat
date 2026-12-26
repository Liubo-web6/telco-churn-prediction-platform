@echo off
chcp 65001 >nul
title Churn-Platform-Launcher
cd /d "%~dp0"

set "PY=python"
where python >nul 2>&1
if errorlevel 1 (
  if exist "C:\python313\python.exe" (
    set "PY=C:\python313\python.exe"
  ) else (
    echo [ERROR] Python not found in PATH. Please install Python 3.10+ first.
    pause
    exit /b 1
  )
)

if not exist "web\node_modules" (
  echo [WARN] web\node_modules not found. If the frontend window reports an error,
  echo        run "cd web" and "npm install" once, then double click this script again.
)
if not exist "src\target\churn-backend-1.0.0.jar" (
  echo [WARN] backend jar not found. It will be started by Maven Wrapper ^(mvnw.cmd^); first run takes longer.
)

echo [1/3] starting model service  (port 8000) ...
start "P2-Model-8000" /d "%~dp0" cmd /k %PY% serve\main.py

echo [2/3] starting backend        (port 8080) ...
if exist "src\target\churn-backend-1.0.0.jar" (
  start "P3-Backend-8080" /d "%~dp0src" cmd /k java -jar target\churn-backend-1.0.0.jar
) else (
  start "P3-Backend-8080" /d "%~dp0src" cmd /k mvnw.cmd spring-boot:run
)

echo [3/3] starting web frontend   (port 5173) ...
start "P4-Web-5173" /d "%~dp0web" cmd /k npm run dev -- --host 0.0.0.0 --port 5173

echo.
echo Waiting for all services (usually 20-40 seconds) ...
set /a n=0
:wait
set /a n+=1
if %n% gtr 45 goto timeout
curl -s -o nul --max-time 2 http://127.0.0.1:8000/health || goto retry
curl -s -o nul --max-time 2 http://127.0.0.1:8080/api/health || goto retry
curl -s -o nul --max-time 2 http://127.0.0.1:5173/ || goto retry
goto ready
:retry
timeout /t 2 /nobreak >nul
goto wait
:ready
echo.
echo All services are UP. Opening http://localhost:5173 ...
echo.
echo Login: admin / 123456
echo.
echo Others in the same WiFi can open  http://YOUR-LAN-IP:5173  in their browser:
ipconfig | findstr /C:"IPv4"
echo (use the 10.x or 192.168.x address shown above)
start "" http://localhost:5173
timeout /t 4 /nobreak >nul
exit /b 0
:timeout
echo.
echo TIMEOUT: some service did not start. Please look at the three black windows.
pause
exit /b 1
