@echo off
cd /d "%~dp0"
chcp 65001 > nul
title Curious Hat API
REM Sobe a API REST local (porta 8080, 500 ms de atraso simulado para o loading aparecer)
java -Dstdout.encoding=UTF-8 -cp target\curious-hat-desktop.jar com.curioushat.api.LocalApiServer 8080 500
pause
