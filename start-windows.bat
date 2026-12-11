@echo off
rem FashionWise - pornire pe Windows (dublu-click pe acest fisier)
setlocal EnableExtensions
title FashionWise
cd /d "%~dp0"

echo ==============================================
echo    FashionWise - Asistent cumparaturi
echo ==============================================
echo.

rem --- 1. verifica JDK (javac) ---
where javac >nul 2>nul
if not errorlevel 1 goto :jdk_ok

echo [EROARE] JDK 21 nu este instalat pe acest calculator.
echo.
echo Instaleaza Java 21 JDK gratuit cu una dintre variante:
echo    1. In PowerShell:  winget install EclipseAdoptium.Temurin.21.JDK
echo    2. Sau descarca de la: https://adoptium.net/temurin/releases/?version=21
echo.
echo Dupa instalare, redeschide acest fisier.
pause
exit /b 1

:jdk_ok
rem --- 2. verifica .env (cheia AI) ---
if exist ".env" goto :env_ok
echo [INFO] Fisierul .env lipseste - aplicatia porneste, dar AI-ul
echo        va folosi doar regulile locale de fallback.
echo.

:env_ok
rem --- 3. pornire (baza H2 locala + date demo) ---
rem Folosim variabila de mediu SPRING_PROFILES_ACTIVE ca sa evitam problemele
rem cmd.exe cu virgula si semnul egal din -Dspring-boot.run.profiles=h2,demo
set "SPRING_PROFILES_ACTIVE=h2,demo"

echo Pornesc aplicatia...
echo Cand apare mesajul "Started FashionWiseApplication", deschide in browser:
echo     http://localhost:8080
echo.
echo Pentru oprire: inchide fereastra sau apasa Ctrl+C.
echo.

call mvnw.cmd spring-boot:run

echo.
echo Aplicatia s-a oprit.
pause
