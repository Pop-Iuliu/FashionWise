@echo off
rem FashionWise - pornire pe Windows (dublu-click pe acest fisier)
setlocal
chcp 65001 >nul
title FashionWise

echo ==============================================
echo    FashionWise - Asistent cumparaturi
echo ==============================================
echo.

rem --- 1. verifica Java ---
where java >nul 2>nul
if errorlevel 1 (
    echo [EROARE] Java nu este instalat pe acest calculator.
    echo.
    echo Instaleaza Java 21 (gratuit) cu una dintre variante:
    echo    1) In PowerShell:  winget install EclipseAdoptium.Temurin.21.JDK
    echo    2) Sau descarca de la: https://adoptium.net/temurin/releases/?version=21
    echo.
    echo Dupa instalare, redeschide acest fisier.
    pause
    exit /b 1
)

rem --- 2. verifica .env (cheia AI) ---
if not exist .env (
    echo [INFO] Fisierul .env lipseste - aplicatia porneste, dar AI-ul
    echo        va folosi doar regulile locale de fallback.
    echo.
)

rem --- 3. pornire (baza H2 locala + date demo) ---
echo Pornesc aplicatia...
echo Cand apare mesajul "Started FashionWiseApplication", deschide:
echo     http://localhost:8080
echo.
echo (Aplicatia se opreste inchizand aceasta fereastra sau cu Ctrl+C)
echo.

call mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=h2,demo

echo.
echo Aplicatia s-a oprit.
pause
