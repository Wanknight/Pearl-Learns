# TPR 英语启蒙 App UIAutomator2 自动化测试脚本
# 使用UIAutomator2进行更精确的UI元素定位

param(
    [string]$PackageName = "com.example.myapp",
    [switch]$InstallWda,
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
        default { "Cyan" }
    }
    Write-Host "[$timestamp] [$Level] $Message" -ForegroundColor $color
}

# 检查Python和uiautomator2是否安装
function Test-UiAutomator2 {
    try {
        $pythonCheck = python -c "import uiautomator2" 2>&1
        if ($LASTEXITCODE -eq 0) {
            return $true
        }
    } catch {
        return $false
    }
    return $false
}

# 安装uiautomator2
function Install-UiAutomator2 {
    Write-TestLog "正在安装 uiautomator2..." "INFO"
    pip install uiautomator2 -q
    if ($LASTEXITCODE -eq 0) {
        Write-TestLog "uiautomator2 安装成功" "SUCCESS"
        return $true
    } else {
        Write-TestLog "uiautomator2 安装失败" "ERROR"
        return $false
    }
}

# 初始化设备
function Initialize-Device {
    Write-TestLog "正在初始化设备..." "INFO"
    python -c "import uiautomator2 as u2; d = u2.connect(); print('设备已连接:', d.info)"
    if ($LASTEXITCODE -eq 0) {
        Write-TestLog "设备初始化成功" "SUCCESS"
        return $true
    } else {
        Write-TestLog "设备初始化失败，尝试安装atx-agent..." "WARN"
        python -c "import uiautomator2 as u2; u2.connect().app_install('https://github.com/openatx/atx-agent/releases/download/0.10.0/atx-agent_0.10.0_linux_armv7.tar.gz')"
        return $false
    }
}

# 创建Python测试脚本
function New-PythonTestScript {
    $scriptContent = @"
import uiautomator2 as u2
import time
import sys

PACKAGE_NAME = "$PackageName"

def log(message, level="INFO"):
    print(f"[{level}] {message}")

def wait(seconds=2):
    time.sleep(seconds)

def test_home_screen():
    '''测试首页显示'''
    log("=== 测试首页显示 ===")
    d = u2.connect()
    d.app_start(PACKAGE_NAME)
    wait(3)
    
    # 检查首页关键元素
    if d(text="开始学习").exists:
        log("找到'开始学习'按钮", "SUCCESS")
    else:
        log("未找到'开始学习'按钮", "ERROR")
        return False
    
    # 截图
    d.screenshot("home_screen.png")
    log("首页截图已保存", "INFO")
    return True

def test_start_learning():
    '''测试开始学习流程'''
    log("=== 测试开始学习流程 ===")
    d = u2.connect()
    d.app_start(PACKAGE_NAME)
    wait(2)
    
    # 点击开始学习
    if d(text="开始学习").exists:
        d(text="开始学习").click()
        log("点击'开始学习'", "INFO")
        wait(2)
    
    # 检查是否进入周计划列表
    if d(textContains="周").exists or d(text="周计划").exists:
        log("成功进入周计划列表", "SUCCESS")
        d.screenshot("week_plan_list.png")
    else:
        log("未进入周计划列表", "ERROR")
        return False
    
    # 点击第一周
    week_elements = d(textContains="第").findall()
    if week_elements:
        week_elements[0].click()
        log("点击第一周", "INFO")
        wait(2)
        d.screenshot("week_detail.png")
    
    return True

def test_navigation():
    '''测试导航功能'''
    log("=== 测试导航功能 ===")
    d = u2.connect()
    d.app_start(PACKAGE_NAME)
    wait(2)
    
    # 进入周计划
    if d(text="开始学习").exists:
        d(text="开始学习").click()
        wait(2)
    
    # 向下滑动
    d.swipe(0.5, 0.7, 0.5, 0.3)
    log("向下滑动周计划列表", "INFO")
    wait(1)
    d.screenshot("scrolled_list.png")
    
    # 按返回键
    d.press("back")
    log("按返回键", "INFO")
    wait(1)
    
    if d(text="开始学习").exists:
        log("成功返回首页", "SUCCESS")
    else:
        log("返回首页失败", "ERROR")
        return False
    
    return True

def test_player_controls():
    '''测试播放器控件'''
    log("=== 测试播放器控件 ===")
    d = u2.connect()
    d.app_start(PACKAGE_NAME)
    wait(2)
    
    # 进入学习流程
    if d(text="开始学习").exists:
        d(text="开始学习").click()
        wait(2)
    
    # 选择一个周计划
    week_elements = d(textContains="第").findall()
    if week_elements:
        week_elements[0].click()
        wait(2)
    
    # 开始按钮
    if d(text="开始").exists:
        d(text="开始").click()
        log("点击开始按钮", "INFO")
        wait(3)
        d.screenshot("learning_screen.png")
    
    # 查找播放相关按钮
    play_buttons = ["播放", "暂停", "▶", "⏸", "下一页", "上一页"]
    found = False
    for btn in play_buttons:
        if d(text=btn).exists or d(description=btn).exists:
            log(f"找到播放控件: {btn}", "SUCCESS")
            found = True
            break
    
    if not found:
        log("未找到播放控件", "WARN")
    
    return True

def test_performance():
    '''测试启动性能'''
    log("=== 测试启动性能 ===")
    d = u2.connect()
    
    # 停止应用
    d.app_stop(PACKAGE_NAME)
    wait(1)
    
    # 测量启动时间
    start_time = time.time()
    d.app_start(PACKAGE_NAME)
    
    # 等待首页加载
    max_wait = 10
    while not d(text="开始学习").exists and max_wait > 0:
        time.sleep(0.5)
        max_wait -= 0.5
    
    end_time = time.time()
    launch_time = (end_time - start_time) * 1000
    
    log(f"应用启动时间: {launch_time:.0f}ms", "INFO")
    
    if launch_time < 3000:
        log("启动性能良好", "SUCCESS")
    else:
        log("启动时间较长", "WARN")
    
    return True

def run_all_tests():
    '''运行所有测试'''
    log("================================")
    log("TPR App UIAutomator2 测试开始")
    log("================================")
    
    tests = [
        ("首页显示", test_home_screen),
        ("开始学习", test_start_learning),
        ("导航功能", test_navigation),
        ("播放器控件", test_player_controls),
        ("启动性能", test_performance),
    ]
    
    passed = 0
    failed = 0
    
    for name, test_func in tests:
        try:
            if test_func():
                passed += 1
                log(f"✓ {name} 测试通过", "SUCCESS")
            else:
                failed += 1
                log(f"✗ {name} 测试失败", "ERROR")
        except Exception as e:
            failed += 1
            log(f"✗ {name} 测试异常: {e}", "ERROR")
        
        # 清理
        d = u2.connect()
        d.app_stop(PACKAGE_NAME)
        wait(1)
    
    log("================================")
    log(f"测试完成: 通过 {passed}, 失败 {failed}")
    log("================================")
    
    return failed == 0

if __name__ == "__main__":
    success = run_all_tests()
    sys.exit(0 if success else 1)
"@

    $scriptPath = ".\uiautomator_test.py"
    $scriptContent | Out-File -FilePath $scriptPath -Encoding UTF8
    return $scriptPath
}

# 主函数
function Invoke-UiAutomatorTests {
    Write-TestLog "================================" 
    Write-TestLog "TPR App UIAutomator2 测试框架"
    Write-TestLog "================================"
    
    # 检查uiautomator2
    if (-not (Test-UiAutomator2)) {
        Write-TestLog "uiautomator2 未安装" "WARN"
        if (-not (Install-UiAutomator2)) {
            exit 1
        }
    } else {
        Write-TestLog "uiautomator2 已安装" "SUCCESS"
    }
    
    # 初始化设备
    if (-not (Initialize-Device)) {
        Write-TestLog "设备初始化失败" "ERROR"
        exit 1
    }
    
    # 创建并运行测试脚本
    Write-TestLog "创建Python测试脚本..." "INFO"
    $scriptPath = New-PythonTestScript
    
    Write-TestLog "运行测试..." "INFO"
    python $scriptPath
    
    $exitCode = $LASTEXITCODE
    if ($exitCode -eq 0) {
        Write-TestLog "所有测试通过!" "SUCCESS"
    } else {
        Write-TestLog "部分测试失败" "ERROR"
    }
    
    # 清理
    Remove-Item $scriptPath -ErrorAction SilentlyContinue
    
    return $exitCode
}

# 运行测试
Invoke-UiAutomatorTests
