@echo off
REM Android Project Clean Script
REM Simple version for Trae environment

REM Check Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java not found
    exit /b 1
)

REM Check Android SDK
adb version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Android SDK not found
    exit /b 1
)

REM Set Gradle command
echo Checking Gradle...
set GRADLE_CMD=

REM First check if gradlew.bat exists
if exist gradlew.bat (
    set GRADLE_CMD=gradlew.bat
    echo Using gradlew.bat
) else (
    REM Check if gradle is in system PATH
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
)

REM Run clean command
echo Running %GRADLE_CMD% clean...
%GRADLE_CMD% clean
if %errorlevel% neq 0 (
    echo ERROR: Clean failed
    exit /b 1
)

echo CLEAN SUCCESSFUL