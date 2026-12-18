@echo off
cd /d "%~dp0"
where gradle >nul 2>&1
if errorlevel 1 (
 echo Gradle 8.9 tidak ditemukan. Gunakan Android Studio atau pasang Gradle 8.9 dan JDK 17.
 pause
 exit /b 1
)
call gradle --no-daemon :app:assembleDebug :app:lintDebug
if errorlevel 1 (
 echo Build gagal. Periksa log Gradle.
 pause
 exit /b 1
)
echo APK: %CD%\app\build\outputs\apk\debug\app-debug.apk
pause
