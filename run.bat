@echo off
cd /d "%~dp0"
if exist AgriMatch.jar (
    java --enable-native-access=ALL-UNNAMED -jar AgriMatch.jar
) else (
    java --enable-native-access=ALL-UNNAMED -jar target\AgriMatch.jar
)
if errorlevel 1 pause