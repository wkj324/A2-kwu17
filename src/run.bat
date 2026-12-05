@echo off
rem Compile every source file into out\ and run the simulation.
if not exist out mkdir out
javac -d out src\*.java
if errorlevel 1 goto :failed
java -cp out AssignmentTwo
goto :eof

:failed
echo Compilation failed - see the errors above.