@echo off
setlocal
set APP_HOME=%~dp0
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%APP_HOME%.gradle-cache
if not exist "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" (
  echo Gradle Wrapper jar missing: %APP_HOME%gradle\wrapper\gradle-wrapper.jar
  exit /b 1
)
java -classpath "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
endlocal
