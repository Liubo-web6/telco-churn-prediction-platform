@echo off
chcp 65001 >nul
echo Stopping services on ports 8000 / 8080 / 5173 ...
for %%P in (8000 8080 5173) do (
  for /f "tokens=5" %%a in ('netstat -ano ^| findstr /R /C:":%%P .*LISTENING"') do (
    taskkill /F /PID %%a >nul 2>&1
  )
)
timeout /t 2 /nobreak >nul
netstat -ano | findstr /R /C:":8000 .*LISTENING" /C:":8080 .*LISTENING" /C:":5173 .*LISTENING" >nul
if errorlevel 1 (echo All stopped. You can close the three black windows now.) else (echo WARNING: some ports are still listening, please close the black windows manually.)
pause
