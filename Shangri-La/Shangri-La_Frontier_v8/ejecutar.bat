@echo off
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
javac -encoding UTF-8 -d out src\*.java
if errorlevel 1 pause & exit /b 1
xcopy /e /i /q /y src\sprites out\sprites >nul
if exist src\audio xcopy /e /i /q /y src\audio out\audio >nul
copy /y src\portada.png out\portada.png >nul
java -cp out MenuPrincipal
