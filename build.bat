@echo off
rem Builds dist\SM3: SM3.exe with its own Java inside, so players have nothing to install.
rem Needs a Java JDK, version 22 or newer, on the PATH (or set JDK_HOME to its folder).
rem The game is not part of this project: players choose their own copy in the start window.
setlocal
cd /d "%~dp0"
set "JDK="
if defined JDK_HOME set "JDK=%JDK_HOME%\bin\"
set "OUT=dist\SM3"

if exist build rmdir /s /q build
if exist dist rmdir /s /q dist
mkdir build\classes
mkdir build\input
dir /s /b src\*.java > build\sources.txt
"%JDK%javac" -encoding utf-8 -d build\classes @build\sources.txt || (pause & exit /b 1)
copy /y src\pc\pictures.txt build\classes\pc\pictures.txt >nul
"%JDK%jar" --create --file build\input\sm3.jar -C build\classes . || (pause & exit /b 1)

"%JDK%jpackage" --type app-image --name SM3 --app-version 1.3 ^
  --input build\input --main-jar sm3.jar --main-class Launcher --icon icon.ico ^
  --java-options "--enable-native-access=ALL-UNNAMED" ^
  --add-modules java.base,java.desktop ^
  --jlink-options "--strip-debug --no-header-files --no-man-pages --compress=zip-6" ^
  --dest dist || (pause & exit /b 1)

copy /y README.md "%OUT%\README.txt" >nul
mkdir "%OUT%\textures"
copy /y "textures\READ ME.txt" "%OUT%\textures\READ ME.txt" >nul
echo Done: %OUT%