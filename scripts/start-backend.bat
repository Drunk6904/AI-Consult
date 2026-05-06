@echo off
chcp 65001 >nul
title AI Customer Service - Backend

echo ============================================
echo   AI Customer Service - Backend Service
echo ============================================
echo.

cd /d "%~dp0\..\ai_consult_backend"

echo [INFO] Starting backend service...
echo [INFO] Working directory: %CD%
echo.

if not exist "mvnw.cmd" (
    echo [ERROR] mvnw.cmd not found, please run from correct directory
    pause
    exit /b 1
)

call .\mvnw spring-boot:run

if errorlevel 1 (
    echo.
    echo [ERROR] Backend service failed to start
    pause
) else (
    echo.
    echo [INFO] Backend service stopped
)

pause
