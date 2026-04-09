@echo off
chcp 65001 >nul
title AI Customer Service - Start All Services

echo ============================================
echo   AI Customer Service - Start All Services
echo ============================================
echo.

set "SCRIPT_DIR=%~dp0"
set BACKEND_URL=http://localhost:8080
set ADMIN_URL=http://localhost:3000
set FRONTEND_URL=http://localhost:3001

echo [INFO] Preparing to start all services...
echo [INFO] Backend: %BACKEND_URL%
echo [INFO] Admin: %ADMIN_URL%
echo [INFO] Frontend: %FRONTEND_URL%
echo.

echo [INFO] Checking port usage...
netstat -ano | findstr ":8080" >nul
if not errorlevel 1 (
    echo [WARN] Port 8080 is in use, backend may already be running
)
netstat -ano | findstr ":3000" >nul
if not errorlevel 1 (
    echo [WARN] Port 3000 is in use, admin may already be running
)
netstat -ano | findstr ":3001" >nul
if not errorlevel 1 (
    echo [WARN] Port 3001 is in use, frontend may already be running
)

echo.
echo ============================================
echo   Starting Backend Service...
echo ============================================
start "AI Backend Service" cmd /k "cd /d %SCRIPT_DIR% && call start-backend.bat"

echo [INFO] Waiting for backend to start (5s)...
timeout /t 5 /nobreak >nul

echo.
echo ============================================
echo   Starting Admin Panel...
echo ============================================
start "AI Admin Panel" cmd /k "cd /d %SCRIPT_DIR% && call start-admin.bat"

echo [INFO] Waiting for admin to start (3s)...
timeout /t 3 /nobreak >nul

echo.
echo ============================================
echo   Starting Frontend Service...
echo ============================================
start "AI Frontend Service" cmd /k "cd /d %SCRIPT_DIR% && call start-frontend.bat"

echo.
echo ============================================
echo   All services start commands sent!
echo ============================================
echo.
echo [INFO] Check the popup windows for startup logs
echo.
echo [Service URLs]
echo   Backend API: %BACKEND_URL%
echo   Admin Panel: %ADMIN_URL%
echo   Frontend:    %FRONTEND_URL%
echo.
echo Press any key to close this window (services will keep running)...
pause >nul
