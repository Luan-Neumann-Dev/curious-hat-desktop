@echo off
REM 1) Gera o jar executável (fat jar) em target\curious-hat-desktop.jar
REM 2) Gera um executável Windows com Java embutido em dist\CuriousHat\ (não precisa de Java instalado)
call mvn -B clean package || exit /b 1
if exist dist rmdir /s /q dist
mkdir target\pkg
copy target\curious-hat-desktop.jar target\pkg\ > nul
if defined JAVA_HOME (set JPACKAGE="%JAVA_HOME%\bin\jpackage") else (set JPACKAGE=jpackage)
%JPACKAGE% --type app-image --name CuriousHat --app-version 1.0.0 ^
  --input target\pkg --main-jar curious-hat-desktop.jar --main-class com.curioushat.Launcher ^
  --add-launcher CuriousHatAPI=api-launcher.properties ^
  --dest dist || exit /b 1
echo.
echo Pronto: dist\CuriousHat\CuriousHat.exe (app) e dist\CuriousHat\CuriousHatAPI.exe (API)
