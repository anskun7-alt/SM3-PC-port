@echo off
cd /d "%~dp0"
if not exist game.jar (echo Put game.jar in this folder first. & pause & exit /b 1)
if exist out rmdir /s /q out
mkdir out
javac -encoding utf-8 -d out src\Launcher.java src\javax\microedition\lcdui\Canvas.java src\javax\microedition\lcdui\Display.java src\javax\microedition\lcdui\Displayable.java src\javax\microedition\lcdui\Font.java src\javax\microedition\lcdui\Graphics.java src\javax\microedition\lcdui\Image.java src\javax\microedition\lcdui\Window.java src\javax\microedition\lcdui\game\GameCanvas.java src\javax\microedition\media\Manager.java src\javax\microedition\media\Player.java src\javax\microedition\midlet\MIDlet.java src\javax\microedition\rms\RecordStore.java || (pause & exit /b 1)
java -cp "out;game.jar" Launcher
pause
