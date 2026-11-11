@echo off
title Smart Parking Management System
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java was not found on this computer.
  echo Install Java 8 or newer from https://adoptium.net ^(tick "Add to PATH" during setup^), then try again.
  pause
  exit /b 1
)
java -jar SmartParking.jar
if errorlevel 1 (
  echo.
  echo The program stopped with an error. Details are in error-log.txt in this folder.
  pause
)
