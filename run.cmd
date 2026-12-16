@echo off
rem Starts the Wyntrix Library web server and opens it in the default browser.
rem Java comes from .\jre (packaged build), JAVA_HOME, or PATH.
setlocal
cd /d "%~dp0"

set "JAR="
for %%f in ("app\*.jar" "target\*.jar" "*.jar") do (
    if not defined JAR if exist "%%~ff" set "JAR=%%~ff"
)

if not defined JAR (
    echo No application jar found in this folder.
    echo Build it first with: mvnw.cmd package
    pause
    exit /b 1
)

set "JAVA_BIN="
if exist "jre\bin\java.exe" set "JAVA_BIN=%CD%\jre\bin\java.exe"
if not defined JAVA_BIN if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
if not defined JAVA_BIN for %%j in (java.exe) do set "JAVA_BIN=%%~$PATH:j"

if not defined JAVA_BIN (
    echo Java 17 or newer is required and none was found.
    echo Install a JRE, or use the download that ships its own runtime.
    pause
    exit /b 1
)

if not exist "data" mkdir "data"
if not defined LIBRARY_PORT set "LIBRARY_PORT=8080"
set "SCHEME=http"
if defined LIBRARY_SSL_KEYSTORE set "SCHEME=https"

echo Starting Wyntrix Library at %SCHEME%://localhost:%LIBRARY_PORT%
echo Keep this window open while you use the app. Press Ctrl+C to stop the server.
start "" /b powershell -NoProfile -WindowStyle Hidden -Command "Start-Sleep -Seconds 5; Start-Process '%SCHEME%://localhost:%LIBRARY_PORT%'"

"%JAVA_BIN%" %JAVA_OPTS% -jar "%JAR%"
if errorlevel 1 pause
