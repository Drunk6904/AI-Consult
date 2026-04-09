@echo off
chcp 65001 >nul
title AI Customer Service - Admin Panel

echo ============================================
echo   AI Customer Service - Admin Panel
echo ============================================
echo.

cd /d "%~dp0\..\ai_consult_frontend\apps\admin"

echo [INFO] Starting admin panel...
echo [INFO] Working directory: %CD%
echo.

where pnpm >nul 2>nul
if errorlevel 1 (
    echo [ERROR] pnpm not found, please install pnpm first
    echo [INFO] Install command: npm install -g pnpm
    pause
    exit /b 1
)

if not exist "node_modules" (
    echo [INFO] First run, installing dependencies...
    call pnpm install
    if errorlevel 1 (
        echo [ERROR] Failed to install dependencies
        pause
        exit /b 1
    )
)

call pnpm run dev

if errorlevel 1 (
    echo.
    echo [ERROR] Admin panel failed to start
    pause
) else (
    echo.
    echo [INFO] Admin panel stopped
)

pause
