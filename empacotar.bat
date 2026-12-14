@echo off
setlocal EnableDelayedExpansion
REM Empacota o Curious Hat Desktop:
REM  1) Gera o jar executavel (fat jar) em target\curious-hat-desktop.jar
REM  2) Gera o executavel Windows com Java embutido em dist\CuriousHat\
REM     (quem recebe nao precisa ter Java instalado)
cd /d "%~dp0"

REM ---- Encontra um JDK 21 (precisa ter o jpackage) ----
if defined JAVA_HOME if not exist "%JAVA_HOME%\bin\jpackage.exe" set "JAVA_HOME="
if not defined JAVA_HOME (
  for /d %%D in ("%USERPROFILE%\.jdks\*21*" "C:\Program Files\Java\jdk-21*" "C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Microsoft\jdk-21*") do (
    if exist "%%~D\bin\jpackage.exe" set "JAVA_HOME=%%~D"
  )
)
if not defined JAVA_HOME (
  echo [ERRO] Nao encontrei um JDK 21 com jpackage. Instale o JDK 21 ou defina JAVA_HOME.
  exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo JDK:   %JAVA_HOME%

REM ---- Encontra o Maven (PATH, MAVEN_HOME ou o que vem com o IntelliJ) ----
set "MVN="
where mvn >nul 2>nul && set "MVN=mvn"
if not defined MVN if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "MVN="%MAVEN_HOME%\bin\mvn.cmd""
if not defined MVN (
  for /d %%D in ("C:\Program Files\JetBrains\IntelliJ IDEA*" "%LOCALAPPDATA%\Programs\IntelliJ IDEA*") do (
    if exist "%%~D\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN="%%~D\plugins\maven\lib\maven3\bin\mvn.cmd""
  )
)
if not defined MVN (
  echo [ERRO] Nao encontrei o Maven. Instale o Maven ou abra o projeto no IntelliJ.
  exit /b 1
)
echo Maven: !MVN!
echo.

REM ---- 1) Compila e gera o jar ----
call !MVN! -B -q clean package -DskipTests
if errorlevel 1 (
  echo [ERRO] Falha ao compilar com o Maven.
  exit /b 1
)

REM ---- 2) Gera o executavel ----
if exist dist rmdir /s /q dist
if exist dist (
  echo [ERRO] Nao consegui apagar a pasta dist. Feche o CuriousHat e a API e tente de novo.
  exit /b 1
)
mkdir target\pkg
copy /y target\curious-hat-desktop.jar target\pkg\ >nul
jpackage --type app-image --name CuriousHat --app-version 1.0.0 ^
  --input target\pkg --main-jar curious-hat-desktop.jar --main-class com.curioushat.Launcher ^
  --add-launcher CuriousHatAPI=api-launcher.properties ^
  --dest dist
if errorlevel 1 (
  echo [ERRO] Falha no jpackage.
  exit /b 1
)

echo.
echo Pronto:
echo   dist\CuriousHat\CuriousHatAPI.exe  (API local - abra primeiro)
echo   dist\CuriousHat\CuriousHat.exe     (app)
endlocal