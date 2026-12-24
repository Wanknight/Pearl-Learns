@echo off
chcp 65001 >nul
echo ========================================
echo TPR 英语启蒙 App 自动化测试工具
echo ========================================
echo.

:: 检查ADB是否安装
adb version >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到ADB，请确保Android SDK已安装并添加到PATH
    exit /b 1
)

echo [信息] ADB已检测到
echo.

:: 检查设备连接
echo [信息] 检查设备连接...
adb devices | findstr /C:"device" | findstr /V "List" >nul
if errorlevel 1 (
    echo [错误] 没有检测到连接的设备
    echo [提示] 请连接设备或启动模拟器后重试
    exit /b 1
)

echo [信息] 设备已连接
echo.

:: 显示菜单
:menu
echo 请选择测试类型:
echo   1. 基础ADB测试 (坐标点击)
echo   2. UIAutomator2测试 (UI元素识别)
echo   3. 仅检查设备状态
echo   4. 退出
echo.

set /p choice="请输入选项 (1-4): "

if "%choice%"=="1" goto basic_test
if "%choice%"=="2" goto uiautomator_test
if "%choice%"=="3" goto device_status
if "%choice%"=="4" goto end

echo [错误] 无效选项
goto menu

:basic_test
echo.
echo [信息] 运行基础ADB测试...
echo.
powershell -ExecutionPolicy Bypass -File "%~dp0adb-automation-test.ps1"
pause
goto menu

:uiautomator_test
echo.
echo [信息] 运行UIAutomator2测试...
echo [提示] 这将使用Python和uiautomator2库进行更精确的UI测试
echo.
powershell -ExecutionPolicy Bypass -File "%~dp0adb-uiautomator-test.ps1"
pause
goto menu

:device_status
echo.
echo ========================================
echo [设备状态]
echo ========================================
echo.
echo 已连接设备:
adb devices
echo.
echo 设备信息:
adb shell getprop ro.product.model 2>nul
echo 屏幕分辨率:
adb shell wm size
echo.
echo 电池状态:
adb shell dumpsys battery | findstr /C:"level" /C:"status"
echo.
pause
goto menu

:end
echo.
echo 感谢使用!
pause
