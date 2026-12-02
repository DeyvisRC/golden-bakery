@echo off
title Golden Bakery
cd /d "%~dp0"

REM Si MySQL de XAMPP no esta encendido, se intenta encender automaticamente
tasklist /FI "IMAGENAME eq mysqld.exe" | find /I "mysqld.exe" >nul
if errorlevel 1 (
    if exist "C:\xampp\mysql\bin\mysqld.exe" (
        echo Encendiendo MySQL de XAMPP...
        start "" /B "C:\xampp\mysql\bin\mysqld.exe" --defaults-file="C:\xampp\mysql\bin\my.ini" --standalone
        timeout /t 4 /nobreak >nul
    )
)

start "" javaw -jar "GoldenBakery.jar"
