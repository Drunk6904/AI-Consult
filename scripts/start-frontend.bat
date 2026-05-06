@echo off
chcp 65001 >nul
title AI Customer Service - Frontend

echo ============================================
echo   AI Customer Service - Frontend Service
echo ============================================
echo.

cd /d "%~dp0\..\ai_consult_frontend\apps\client"

echo [INFO] Starting frontend service...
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
    echo [ERROR] Frontend service failed to start
    pause
) else (
    echo.
    echo [INFO] Frontend service stopped
)

pause
