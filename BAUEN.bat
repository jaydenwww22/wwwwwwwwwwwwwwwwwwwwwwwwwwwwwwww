@echo off
cd /d "%~dp0"
call gradlew.bat build
echo.
echo Fertige Mod: build\libs\killsound-1.0.0.jar
pause
