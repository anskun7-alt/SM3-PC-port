@echo off
rem Starts SM3 straight from the sources (for trying a change).
rem Needs a Java JDK, version 22 or newer, on the PATH (or set JDK_HOME to its folder).
rem   run.bat            wide, or as chosen in the game's Settings
rem   run.bat original   the phone's own shape (352 x 416)
rem   run.bat 16:9       or 16:10, 21:9, 4:3
setlocal
cd /d "%~dp0"
set "JDK="
if defined JDK_HOME set "JDK=%JDK_HOME%\bin\"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > out\sources.txt
"%JDK%javac" -encoding utf-8 -d out @out\sources.txt || (pause & exit /b 1)
copy /y src\pc\pictures.txt out\pc\pictures.txt >nul
"%JDK%java" --enable-native-access=ALL-UNNAMED -cp out Launcher %*
if errorlevel 1 pause