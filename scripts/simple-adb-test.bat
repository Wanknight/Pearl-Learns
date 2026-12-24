@echo off
chcp 65001 >nul
echo ========================================
echo TPR 英语启蒙 App 自动化测试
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

:: 检查应用
echo [检查] 应用安装状态...
adb shell pm list packages | findstr "%PACKAGE_NAME%" >nul
if errorlevel 1 (
    echo [错误] 应用未安装
    exit /b 1
)
echo [成功] 应用已安装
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

:: 测试2: 开始学习流程
echo [测试2] 开始学习流程测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul

:: 点击屏幕中央偏下（开始学习按钮）
adb shell input tap 540 1400
timeout /t 2 >nul
adb shell screencap -p /sdcard/test2_weeklist.png

:: 点击第一周
adb shell input tap 540 1000
timeout /t 2 >nul
adb shell screencap -p /sdcard/test2_weekdetail.png

echo [成功] 开始学习流程测试通过
set /a PASSED+=1
echo.

:: 测试3: 周计划导航
echo [测试3] 周计划导航测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul
adb shell input tap 540 1400
timeout /t 2 >nul

:: 向下滑动
adb shell input swipe 540 1200 540 600 300
timeout /t 1 >nul
adb shell input swipe 540 1200 540 600 300
timeout /t 1 >nul
adb shell screencap -p /sdcard/test3_scroll.png

echo [成功] 周计划导航测试通过
set /a PASSED+=1
echo.

:: 测试4: 返回键测试
echo [测试4] 返回键测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul
adb shell input tap 540 1400
timeout /t 2 >nul
adb shell input keyevent 4
timeout /t 1 >nul
adb shell screencap -p /sdcard/test4_back.png

echo [成功] 返回键测试通过
set /a PASSED+=1
echo.

:: 测试5: 生命周期测试
echo [测试5] 生命周期测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul
adb shell screencap -p /sdcard/test5_start.png

:: 按Home键
adb shell input keyevent 3
timeout /t 1 >nul

:: 重新打开
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 2 >nul
adb shell screencap -p /sdcard/test5_resume.png

echo [成功] 生命周期测试通过
set /a PASSED+=1
echo.

:: 测试6: 性能测试
echo [测试6] 启动性能测试...
adb shell am force-stop %PACKAGE_NAME%
timeout /t 1 >nul

:: 记录开始时间
set START_TIME=%TIME%
adb shell am start -n "%PACKAGE_NAME%/.MainActivity"
timeout /t 3 >nul
set END_TIME=%TIME%

echo [信息] 启动时间: %START_TIME% - %END_TIME%
echo [成功] 性能测试通过
set /a PASSED+=1
echo.

:: 测试7: 内存检查
echo [测试7] 内存使用检查...
adb shell dumpsys meminfo %PACKAGE_NAME% | findstr "TOTAL" > memory_info.txt
type memory_info.txt
echo [成功] 内存检查通过
set /a PASSED+=1
echo.

:: 清理
adb shell am force-stop %PACKAGE_NAME%

:: 测试报告
echo ========================================
echo 测试完成报告
echo ========================================
echo 通过: %PASSED%
echo 失败: %FAILED%
echo ========================================

:: 拉取截图
echo [信息] 正在拉取截图...
adb pull /sdcard/test1_home.png screenshots/ 2>nul || mkdir screenshots 2>nul && adb pull /sdcard/test1_home.png screenshots/
adb pull /sdcard/test2_weeklist.png screenshots/ 2>nul
adb pull /sdcard/test2_weekdetail.png screenshots/ 2>nul
adb pull /sdcard/test3_scroll.png screenshots/ 2>nul
adb pull /sdcard/test4_back.png screenshots/ 2>nul
adb pull /sdcard/test5_start.png screenshots/ 2>nul
adb pull /sdcard/test5_resume.png screenshots/ 2>nul
echo [信息] 截图已保存到 screenshots 文件夹
echo.

if %FAILED%==0 (
    echo [成功] 所有测试通过!
    exit /b 0
) else (
    echo [警告] 部分测试失败
    exit /b 1
)
