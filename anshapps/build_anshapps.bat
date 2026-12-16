@echo off
setlocal enabledelayedexpansion

cd /d "%~dp0\.."

if not exist "debug.keystore" (
  if exist "debug.keystore.base64" (
    echo Decoding debug.keystore from debug.keystore.base64...
    certutil -decode "debug.keystore.base64" "debug.keystore" >nul
  )
)

echo Building all 4 AnshApps APKs...
if exist "gradlew.bat" (
  call gradlew.bat buildAnshApps
) else (
  gradle buildAnshApps
)

if errorlevel 1 (
  echo Build failed! Make sure JDK 17 and Android SDK are installed.
  pause
  exit /b 1
)

echo.
echo Done! 4 APK files are ready inside anshapps\ and src\:
dir /b anshapps\*.apk
pause
