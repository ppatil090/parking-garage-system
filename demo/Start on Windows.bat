@echo off
rem Double-click to start the demo on Windows.
title Parking garage demo
cd /d "%~dp0"
java -jar demo-files\start-demo.jar demo-files
echo.
echo If nothing opened: this demo needs Java 21 or newer. It is free at https://adoptium.net
echo Install it, then double-click this file again.
pause
