# TPR 英语启蒙 App ADB 自动化测试脚本
# 用于验证核心功能流程

param(
    [string]$PackageName = "com.example.myapp",
    [int]$WaitTime = 2000,
    [switch]$Verbose
)

# 日志函数
function Write-TestLog {
    param([string]$Message, [string]$Level = "INFO")
    $timestamp = Get-Date -Format "HH:mm:ss"
    $color = switch ($Level) {
        "ERROR" { "Red" }
        "SUCCESS" { "Green" }
        "WARN" { "Yellow" }
        default { "White" }
    }
    Write-Host "[$timestamp] [$Level] $Message" -ForegroundColor $color
}

# 等待函数
function Wait-ForSeconds {
    param([int]$Milliseconds)
    if ($Verbose) {
        Write-TestLog "等待 ${Milliseconds}ms..." "INFO"
    }
    Start-Sleep -Milliseconds $Milliseconds
}

# 检查设备连接
function Test-DeviceConnected {
    $devices = adb devices | Select-String "device$"
    if ($devices.Count -eq 0) {
        Write-TestLog "没有检测到连接的设备" "ERROR"
        return $false
    }
    Write-TestLog "检测到 $($devices.Count) 个设备" "SUCCESS"
    return $true
}

# 检查应用是否安装
function Test-AppInstalled {
    $result = adb shell pm list packages | Select-String $PackageName
    if ($result) {
        Write-TestLog "应用 $PackageName 已安装" "SUCCESS"
        return $true
    } else {
        Write-TestLog "应用 $PackageName 未安装" "ERROR"
        return $false
    }
}

# 启动应用
function Start-App {
    Write-TestLog "启动应用..." "INFO"
    adb shell am start -n "$PackageName/.MainActivity"
    Wait-ForSeconds 3000
}

# 停止应用
function Stop-App {
    Write-TestLog "停止应用..." "INFO"
    adb shell am force-stop $PackageName
    Wait-ForSeconds 1000
}

# 点击屏幕坐标
function Invoke-Tap {
    param([int]$X, [int]$Y, [string]$Description = "")
    if ($Description) {
        Write-TestLog "点击: $Description ($X, $Y)" "INFO"
    }
    adb shell input tap $X $Y
    Wait-ForSeconds $WaitTime
}

# 输入文本
function Invoke-TextInput {
    param([string]$Text)
    Write-TestLog "输入文本: $Text" "INFO"
    adb shell input text "$Text"
    Wait-ForSeconds $WaitTime
}

# 按返回键
function Invoke-Back {
    Write-TestLog "按返回键" "INFO"
    adb shell input keyevent 4
    Wait-ForSeconds $WaitTime
}

# 按Home键
function Invoke-Home {
    Write-TestLog "按Home键" "INFO"
    adb shell input keyevent 3
    Wait-ForSeconds $WaitTime
}

# 截图
function Save-Screenshot {
    param([string]$FileName)
    $timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
    $path = "/sdcard/screenshot_${timestamp}_$FileName.png"
    adb shell screencap -p $path
    Write-TestLog "截图已保存: $path" "INFO"
}

# 获取屏幕尺寸
function Get-ScreenSize {
    $output = adb shell wm size
    $matches = [regex]::Match($output, "(\d+)x(\d+)")
    if ($matches.Success) {
        return @{
            Width = [int]$matches.Groups[1].Value
            Height = [int]$matches.Groups[2].Value
        }
    }
    return @{ Width = 1080; Height = 2400 }
}

# 测试用例 1: 首页显示测试
function Test-HomeScreenDisplay {
    Write-TestLog "=== 测试用例 1: 首页显示 ===" "INFO"
    Start-App
    Wait-ForSeconds 2000
    Save-Screenshot "home_screen"
    Write-TestLog "首页显示测试完成" "SUCCESS"
}

# 测试用例 2: 开始学习流程
function Test-StartLearningFlow {
    Write-TestLog "=== 测试用例 2: 开始学习流程 ===" "INFO"
    Start-App
    Wait-ForSeconds 2000

    # 获取屏幕尺寸，计算按钮位置（假设按钮在屏幕中央偏下）
    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2
    $centerY = $screen.Height / 2 + 200

    # 点击"开始学习"按钮
    Invoke-Tap $centerX $centerY "开始学习按钮"
    Save-Screenshot "week_plan_list"

    # 点击第一周
    Invoke-Tap $centerX ($centerY - 100) "第一周"
    Save-Screenshot "week_detail"

    Write-TestLog "开始学习流程测试完成" "SUCCESS"
}

# 测试用例 3: 周计划导航
function Test-WeekPlanNavigation {
    Write-TestLog "=== 测试用例 3: 周计划导航 ===" "INFO"
    Start-App
    Wait-ForSeconds 2000

    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2

    # 向下滑动浏览周计划列表
    for ($i = 0; $i -lt 3; $i++) {
        adb shell input swipe $centerX 800 $centerX 400 300
        Wait-ForSeconds 500
    }

    Save-Screenshot "week_plan_scroll"
    Write-TestLog "周计划导航测试完成" "SUCCESS"
}

# 测试用例 4: 播放器功能
function Test-PlayerFunctionality {
    Write-TestLog "=== 测试用例 4: 播放器功能 ===" "INFO"
    Start-App
    Wait-ForSeconds 2000

    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2
    $centerY = $screen.Height / 2

    # 进入学习流程并测试播放器
    Invoke-Tap $centerX ($centerY + 200) "开始学习"
    Wait-ForSeconds 2000

    # 测试播放/暂停（假设播放按钮在底部中央）
    Invoke-Tap $centerX ($screen.Height - 200) "播放/暂停按钮"
    Wait-ForSeconds 2000

    Save-Screenshot "player_screen"
    Write-TestLog "播放器功能测试完成" "SUCCESS"
}

# 测试用例 5: 返回键处理
function Test-BackButtonHandling {
    Write-TestLog "=== 测试用例 5: 返回键处理 ===" "INFO"
    Start-App
    Wait-ForSeconds 2000

    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2

    # 进入深层页面
    Invoke-Tap $centerX 600 "开始学习"
    Wait-ForSeconds 2000

    # 按返回键
    Invoke-Back
    Save-Screenshot "after_back_press"

    # 再次按返回键
    Invoke-Back
    Save-Screenshot "home_after_back"

    Write-TestLog "返回键处理测试完成" "SUCCESS"
}

# 测试用例 6: 应用生命周期
function Test-AppLifecycle {
    Write-TestLog "=== 测试用例 6: 应用生命周期 ===" "INFO"

    # 启动应用
    Start-App
    Wait-ForSeconds 2000
    Save-Screenshot "lifecycle_start"

    # 按Home键
    Invoke-Home
    Wait-ForSeconds 1000

    # 重新打开应用
    Start-App
    Wait-ForSeconds 2000
    Save-Screenshot "lifecycle_resume"

    Write-TestLog "应用生命周期测试完成" "SUCCESS"
}

# 测试用例 7: 性能测试 - 启动时间
function Test-LaunchPerformance {
    Write-TestLog "=== 测试用例 7: 启动性能测试 ===" "INFO"

    Stop-App

    $startTime = Get-Date
    Start-App
    Wait-ForSeconds 2000
    $endTime = Get-Date

    $launchTime = ($endTime - $startTime).TotalMilliseconds
    Write-TestLog "应用启动时间: $launchTime ms" "INFO"

    if ($launchTime -lt 3000) {
        Write-TestLog "启动性能良好" "SUCCESS"
    } else {
        Write-TestLog "启动时间较长，建议优化" "WARN"
    }
}

# 测试用例 8: 内存检查
function Test-MemoryUsage {
    Write-TestLog "=== 测试用例 8: 内存使用检查 ===" "INFO"
    Start-App
    Wait-ForSeconds 3000

    $memInfo = adb shell dumpsys meminfo $PackageName | Select-String "TOTAL"
    Write-TestLog "内存使用信息:" "INFO"
    $memInfo | ForEach-Object { Write-TestLog $_ "INFO" }
}

# 主测试流程
function Invoke-FullTestSuite {
    Write-TestLog "================================" "INFO"
    Write-TestLog "TPR 英语启蒙 App 自动化测试开始" "INFO"
    Write-TestLog "================================" "INFO"

    # 前置检查
    if (-not (Test-DeviceConnected)) {
        exit 1
    }

    if (-not (Test-AppInstalled)) {
        Write-TestLog "请先安装应用后再运行测试" "ERROR"
        exit 1
    }

    # 运行所有测试用例
    $testCases = @(
        ${function:Test-HomeScreenDisplay}
        ${function:Test-StartLearningFlow}
        ${function:Test-WeekPlanNavigation}
        ${function:Test-PlayerFunctionality}
        ${function:Test-BackButtonHandling}
        ${function:Test-AppLifecycle}
        ${function:Test-LaunchPerformance}
        ${function:Test-MemoryUsage}
    )

    $passed = 0
    $failed = 0

    foreach ($testCase in $testCases) {
        try {
            & $testCase
            $passed++
        } catch {
            Write-TestLog "测试失败: $_" "ERROR"
            $failed++
        }

        # 每个测试用例后清理
        Stop-App
        Wait-ForSeconds 1000
    }

    # 测试报告
    Write-TestLog "================================" "INFO"
    Write-TestLog "测试完成报告" "INFO"
    Write-TestLog "通过: $passed" "SUCCESS"
    if ($failed -gt 0) {
        Write-TestLog "失败: $failed" "ERROR"
    } else {
        Write-TestLog "失败: $failed" "SUCCESS"
    }
    Write-TestLog "================================" "INFO"

    return $failed -eq 0
}

# 运行测试
Invoke-FullTestSuite
