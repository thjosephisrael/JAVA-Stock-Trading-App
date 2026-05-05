@echo off
setlocal

if not exist build\classes mkdir build\classes
if not exist build\test-classes mkdir build\test-classes

dir /s /b src\main\java\*.java > build\main-sources.txt
javac -encoding UTF-8 -d build\classes @build\main-sources.txt
if errorlevel 1 exit /b 1

dir /s /b src\test\java\*.java > build\test-sources.txt
javac -encoding UTF-8 -cp build\classes -d build\test-classes @build\test-sources.txt
if errorlevel 1 exit /b 1

java -cp build\classes;build\test-classes com.joseph.trader.TestRunner
