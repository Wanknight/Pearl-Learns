@echo off
REM Android Project Run Script
REM Simple version for Trae environment

REM Check Java
echo Checking Java...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java not found
    exit /b 1
)
echo Java OK

REM Check Android SDK
echo.
echo Checking Android SDK...
adb version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Android SDK not found
    exit /b 1
)
echo Android SDK OK

REM Check APK file
echo.
echo Checking APK file...
if not exist app\build\outputs\apk\debug\app-debug.apk (
    echo ERROR: APK not found. Build first with build_android.bat
    exit /b 1
)
echo APK found: app\build\outputs\apk\debug\app-debug.apk

REM Check device connection
echo.
echo Checking device connection...
adb devices
if %errorlevel% neq 0 (
    echo ERROR: ADB command failed
    exit /b 1
)

REM Check if any device is connected
echo.
echo Looking for connected devices...
set DEVICE_ID=
for /f "skip=1 tokens=1" %%i in ('adb devices') do (
    set DEVICE_ID=%%i
    goto found
)
:found

if "%DEVICE_ID%" == "" (
    echo ERROR: No devices connected
    exit /b 1
)

echo Found device: %DEVICE_ID%

REM Install APK
echo.
echo Installing APK...
adb install -r app\build\outputs\apk\debug\app-debug.apk
if %errorlevel% neq 0 (
    echo ERROR: APK install failed
    exit /b 1
)
echo APK installed successfully

REM Start app
echo.
echo Starting app...
adb shell am start -n com.example.myapp/.MainActivity
if %errorlevel% neq 0 (
    echo WARNING: Failed to start app via command line
    echo App is installed. Please start manually.
) else (
    echo App started successfully
)

echo.
echo RUN COMPLETE