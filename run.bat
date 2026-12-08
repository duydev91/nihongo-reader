@echo off
cd /d "%~dp0"
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%~dp0.gradle-cache
gradlew.bat bootRun
