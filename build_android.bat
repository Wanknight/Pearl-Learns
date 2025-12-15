@echo off
REM Android Project Build Script
REM Simple version for Trae environment

REM Check Java
echo Checking Java...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java not found
    exit /b 1
)
java -version
echo Java OK

REM Check Android SDK
echo.
echo Checking Android SDK...
adb version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Android SDK not found
    exit /b 1
)
adb version
echo Android SDK OK

REM Set Gradle command
echo.
echo Checking Gradle...
set GRADLE_CMD=

REM Force use system gradle (workaround for missing gradle-wrapper.jar)
REM Check if gradle is in system PATH
set GRADLE_CMD=
echo Checking system gradle...
gradle --version >nul 2>&1
if %errorlevel% equ 0 (
    set GRADLE_CMD=gradle
    echo Using system gradle
) else (
    echo ERROR: Gradle not found in system PATH
    echo Please install Gradle or use Android Studio
    exit /b 1
)

REM Build project
echo.
echo Building project...
%GRADLE_CMD% assembleDebug
if %errorlevel% neq 0 (
    echo ERROR: Build failed
    exit /b 1
)

echo.
echo BUILD SUCCESSFUL
echo APK: app\build\outputs\apk\debug\app-debug.apk