@echo off
rem Compiles and starts GeneScope. Double-click this file, or run it from the GeneScope folder.
if not exist out mkdir out
javac -d out src\genescope\GeneScope.java
if errorlevel 1 (
    echo Compilation failed. Check that the JDK is installed.
    pause
    exit /b 1
)
java -cp out genescope.GeneScope
pause
