@echo off
cd /d "%~dp0"
REM Abre o app desktop (precisa ter rodado "mvn package" antes)
start "" javaw -jar target\curious-hat-desktop.jar
