@echo off
REM Compiles the source code into the "out" folder, then runs it.
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\parking\Main.java
if errorlevel 1 (
  echo Compilation failed. Is the JDK installed and on PATH? See README.md.
  pause
  exit /b 1
)
java -cp out parking.Main %*
pause
