@echo off
REM Compiles, then runs the 102 automatic checks in this window.
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\parking\Main.java
if errorlevel 1 (
  pause
  exit /b 1
)
java -cp out parking.Main --test
pause
