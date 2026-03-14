@echo off

set JAR_PATH=report_generator-0.0.1-SNAPSHOT.jar
set URL=http://localhost:8080

echo Starting application...
start "" java -jar "%JAR_PATH%"

echo Waiting for server to start...
timeout /t 8 >nul

start chrome "%URL%"