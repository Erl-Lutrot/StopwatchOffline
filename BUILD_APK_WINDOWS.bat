@echo off
setlocal
cd /d "%~dp0"

echo Budowanie APK...
call gradlew.bat assembleDebug
if errorlevel 1 (
  echo.
  echo Budowanie nie powiodlo sie. Otworz projekt w Android Studio i wykonaj Gradle Sync.
  pause
  exit /b 1
)

echo.
echo Gotowe: app\build\outputs\apk\debug\app-debug.apk
start "" "%~dp0app\build\outputs\apk\debug"
pause
