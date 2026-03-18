@REM ----------------------------------------------------------------------------
@REM Maven Wrapper startup batch script, version 3.3.2
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "MVNW_REPOURL=https://repo.maven.apache.org/maven2"
set "MVNW_VERBOSE=false"

set "BASEDIR=%~dp0"
@REM Remove trailing backslash to avoid breaking quoted -D arguments
if "%BASEDIR:~-1%"=="\" set "BASEDIR=%BASEDIR:~0,-1%"

if exist "%BASEDIR%\.mvn\wrapper\maven-wrapper.jar" goto init

set "WRAPPER_JAR_URL=%MVNW_REPOURL%/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar"
set "WRAPPER_JAR_PATH=%BASEDIR%\.mvn\wrapper\maven-wrapper.jar"

if not exist "%BASEDIR%\.mvn\wrapper" mkdir "%BASEDIR%\.mvn\wrapper"

echo Downloading Maven Wrapper jar to "%WRAPPER_JAR_PATH%"...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ProgressPreference='SilentlyContinue';" ^
  "Invoke-WebRequest -UseBasicParsing -Uri '%WRAPPER_JAR_URL%' -OutFile '%WRAPPER_JAR_PATH%';"

:init
set "MAVEN_PROJECTBASEDIR=%BASEDIR%"

set "WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain"
set "WRAPPER_JAR=%BASEDIR%\.mvn\wrapper\maven-wrapper.jar"
set "WRAPPER_PROPERTIES=%BASEDIR%\.mvn\wrapper\maven-wrapper.properties"

if not exist "%WRAPPER_JAR%" (
  echo Failed to download Maven Wrapper jar.
  exit /b 1
)

set "JAVA_EXE=java"
if not "%JAVA_HOME%"=="" set "JAVA_EXE=%JAVA_HOME%\bin\java"

"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%" -Dmaven.wrapper.properties="%WRAPPER_PROPERTIES%" %WRAPPER_LAUNCHER% %*

endlocal

