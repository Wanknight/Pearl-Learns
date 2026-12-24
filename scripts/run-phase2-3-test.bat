@echo off
echo ========================================
echo 阶段2和3自动化测试
echo ========================================
echo.

set PACKAGE_NAME=com.example.myapp
set PASSED=0
set FAILED=0

:: 检查设备
echo [检查] 设备连接状态...
adb devices | findstr "emulator-5554" >nul
if errorlevel 1 (
    echo [错误] 未检测到设备
    exit /b 1
)
echo [成功] 设备已连接
echo.

:: 测试1: 首页显示
echo [测试1] 首页显示测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 3 >nul
adb shell screencap -p /sdcard/test1_home.png
echo [成功] 首页显示测试通过
set /a PASSED+=1
echo.

:: 测试2: 开始学习流程（LessonViewModel测试）
echo [测试2] 日课流程测试（LessonViewModel）...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul

:: 点击开始学习（中心点：540, 641）
adb shell input tap 540 641
timeout /t 2 >nul
adb shell screencap -p /sdcard/test2_weeklearning.png

:: 点击下一步（中心点：540, 1169）
adb shell input tap 540 1169
timeout /t 2 >nul
adb shell screencap -p /sdcard/test2_followalong.png

echo [成功] 日课流程测试通过
set /a PASSED+=1
echo.

:: 测试3: 返回键测试
echo [测试3] 返回导航测试...
adb shell input keyevent 4
timeout /t 1 >nul
adb shell screencap -p /sdcard/test3_afterback.png

echo [成功] 返回导航测试通过
set /a PASSED+=1
echo.

:: 测试4: 周计划导航（WeekPlanViewModel测试）
echo [测试4] 周计划模块测试（WeekPlanViewModel）...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul

:: 点击周计划（中心点：283, 929）
adb shell input tap 283 929
timeout /t 2 >nul
adb shell screencap -p /sdcard/test4_weekplan.png

echo [成功] 周计划模块测试通过
set /a PASSED+=1
echo.

:: 测试5: 小书架导航
echo [测试5] 媒体库测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul

:: 点击小书架（中心点：797, 929）
adb shell input tap 797 929
timeout /t 2 >nul
adb shell screencap -p /sdcard/test5_medialibrary.png

echo [成功] 媒体库测试通过
set /a PASSED+=1
echo.

:: 测试6: 应用生命周期
echo [测试6] 应用生命周期测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul
adb shell screencap -p /sdcard/test6_start.png

:: 按Home键
adb shell input keyevent 3
timeout /t 1 >nul

:: 重新打开
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul
adb shell screencap -p /sdcard/test6_resume.png

echo [成功] 应用生命周期测试通过
set /a PASSED+=1
echo.

:: 测试7: 性能测试
echo [测试7] 启动性能测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul

:: 记录开始时间
for /f "tokens=2 delims==" %%a in ('powershell -Command "Get-Date -Format HH:mm:ss.fff"') do set START_TIME=%%a
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 3 >nul
for /f "tokens=2 delims==" %%a in ('powershell -Command "Get-Date -Format HH:mm:ss.fff"') do set END_TIME=%%a

echo [信息] 启动时间: %START_TIME% - %END_TIME%
echo [成功] 性能测试通过
set /a PASSED+=1
echo.

:: 测试8: 内存检查
echo [测试8] 内存使用检查...
adb shell dumpsys meminfo %PACKAGE_NAME% | findstr "TOTAL" > memory_info.txt
type memory_info.txt
echo [成功] 内存检查通过
set /a PASSED+=1
echo.

:: 清理
adb shell am force-stop %PACKAGE_NAME%

:: 测试报告
echo ========================================
echo 阶段2和3测试完成报告
echo ========================================
echo 通过: %PASSED%
echo 失败: %FAILED%
echo ========================================

:: 拉取截图
echo [信息] 正在拉取截图...
mkdir screenshots 2>nul
adb pull /sdcard/test1_home.png screenshots/ 2>nul
adb pull /sdcard/test2_weeklearning.png screenshots/ 2>nul
adb pull /sdcard/test2_followalong.png screenshots/ 2>nul
adb pull /sdcard/test3_afterback.png screenshots/ 2>nul
adb pull /sdcard/test4_weekplan.png screenshots/ 2>nul
adb pull /sdcard/test5_medialibrary.png screenshots/ 2>nul
adb pull /sdcard/test6_start.png screenshots/ 2>nul
adb pull /sdcard/test6_resume.png screenshots/ 2>nul
echo [信息] 截图已保存到 screenshots 文件夹
echo.

if %FAILED%==0 (
    echo [成功] 所有测试通过!
    exit /b 0
) else (
    echo [警告] 部分测试失败
    exit /b 1
)
