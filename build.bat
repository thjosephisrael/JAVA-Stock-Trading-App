@echo off
setlocal

if not exist build\classes mkdir build\classes
dir /s /b src\main\java\*.java > build\main-sources.txt
javac -encoding UTF-8 -d build\classes @build\main-sources.txt
if errorlevel 1 exit /b 1

echo Main application compiled into build\classes
