# TPR App Experience Test Script
# Tests for video playback, audio switching, and mini player layout issues

param(
    [string]$PackageName = "com.example.myapp",
    [int]$WaitTime = 2000,
    [switch]$Verbose
)

$script:TestResults = @()
$script:Screenshots = @()
$script:StartTime = Get-Date

function Write-TestLog {
    param([string]$Message, [string]$Level = "INFO")
    $timestamp = Get-Date -Format "HH:mm:ss"
    $color = switch ($Level) {
        "ERROR" { "Red" }
        "SUCCESS" { "Green" }
        "WARN" { "Yellow" }
        "TEST" { "Cyan" }
        default { "White" }
    }
    Write-Host "[$timestamp] [$Level] $Message" -ForegroundColor $color
}

function Wait-ForSeconds {
    param([int]$Milliseconds)
    Start-Sleep -Milliseconds $Milliseconds
}

function Test-DeviceConnected {
    $devices = adb devices 2>&1 | Select-String "device$"
    if ($devices.Count -eq 0) {
        Write-TestLog "No device connected" "ERROR"
        return $false
    }
    Write-TestLog "Device detected: $($devices.Count) device(s)" "SUCCESS"
    return $true
}

function Test-AppInstalled {
    $result = adb shell pm list packages 2>&1 | Select-String $PackageName
    if ($result) {
        Write-TestLog "App $PackageName is installed" "SUCCESS"
        return $true
    } else {
        Write-TestLog "App $PackageName is NOT installed" "ERROR"
        return $false
    }
}

function Start-App {
    Write-TestLog "Starting app..." "INFO"
    adb shell am start -n "$PackageName/.MainActivity" 2>&1 | Out-Null
    Wait-ForSeconds 3000
}

function Stop-App {
    Write-TestLog "Stopping app..." "INFO"
    adb shell am force-stop $PackageName 2>&1 | Out-Null
    Wait-ForSeconds 1000
}

function Invoke-Tap {
    param([int]$X, [int]$Y, [string]$Description = "")
    if ($Description) {
        Write-TestLog "Tap: $Description ($X, $Y)" "INFO"
    }
    adb shell input tap $X $Y 2>&1 | Out-Null
    Wait-ForSeconds $WaitTime
}

function Invoke-Back {
    Write-TestLog "Press Back" "INFO"
    adb shell input keyevent 4 2>&1 | Out-Null
    Wait-ForSeconds $WaitTime
}

function Save-Screenshot {
    param([string]$TestName, [string]$Description = "")
    $timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
    $devicePath = "/sdcard/test_${timestamp}_${TestName}.png"
    $localPath = ".\test_screenshots\test_${timestamp}_${TestName}.png"
    
    adb shell screencap -p $devicePath 2>&1 | Out-Null
    
    if (-not (Test-Path ".\test_screenshots")) {
        New-Item -ItemType Directory -Path ".\test_screenshots" -Force | Out-Null
    }
    
    adb pull $devicePath $localPath 2>&1 | Out-Null
    adb shell rm $devicePath 2>&1 | Out-Null
    
    $script:Screenshots += @{
        TestName = $TestName
        Path = $localPath
        Description = $Description
    }
    
    Write-TestLog "Screenshot saved: $localPath" "INFO"
    return $localPath
}

function Get-ScreenSize {
    $output = adb shell wm size 2>&1
    $matches = [regex]::Match($output, "(\d+)x(\d+)")
    if ($matches.Success) {
        return @{
            Width = [int]$matches.Groups[1].Value
            Height = [int]$matches.Groups[2].Value
        }
    }
    return @{ Width = 1080; Height = 2400 }
}

function Get-CurrentActivity {
    $output = adb shell dumpsys activity activities 2>&1 | Select-String "mResumedActivity"
    return $output.ToString()
}

function Get-AppLogcat {
    param([int]$Lines = 50)
    $logs = adb logcat -d -t $Lines 2>&1
    return $logs
}

function Add-TestResult {
    param(
        [string]$TestName,
        [string]$Status,
        [string]$Description,
        [string]$Details = "",
        [string]$Solution = ""
    )
    $script:TestResults += @{
        TestName = $TestName
        Status = $Status
        Description = $Description
        Details = $Details
        Solution = $Solution
        Timestamp = Get-Date -Format "HH:mm:ss"
    }
}

function Test-VideoPlayback {
    Write-TestLog "=== Test Case: Video Playback Black Screen Detection ===" "TEST"
    
    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2
    $centerY = $screen.Height / 2
    
    Stop-App
    Start-App
    Wait-ForSeconds 2000
    
    Save-Screenshot "video_01_app_start" "After app start"
    
    $startButtonY = $screen.Height * 0.65
    Invoke-Tap $centerX $startButtonY "Start Learning button"
    Wait-ForSeconds 2000
    
    Save-Screenshot "video_02_week_list" "Week plan list"
    
    Invoke-Tap $centerX ($centerY - 100) "Select Week 1"
    Wait-ForSeconds 2000
    
    Save-Screenshot "video_03_week_detail" "Week detail"
    
    $dayButtonY = $screen.Height * 0.4
    Invoke-Tap $centerX $dayButtonY "Select Day1"
    Wait-ForSeconds 2000
    
    Save-Screenshot "video_04_day_detail" "Day course detail"
    
    $playButtonY = $screen.Height * 0.7
    Invoke-Tap $centerX $playButtonY "Play video"
    Wait-ForSeconds 3000
    
    Save-Screenshot "video_05_player_start" "Video player start"
    
    $logs = Get-AppLogcat 100
    $hasError = $logs | Select-String "error|Error|ERROR|exception|Exception|black|Black"
    
    Save-Screenshot "video_06_player_state" "Video player state"
    
    Wait-ForSeconds 2000
    Save-Screenshot "video_07_player_after_wait" "Video state after wait"
    
    if ($hasError) {
        $errorDetails = ($hasError | Select-Object -First 5) -join "`n"
        Write-TestLog "Detected player error logs" "WARN"
        Write-TestLog $errorDetails "WARN"
        
        Add-TestResult -TestName "Video Playback Black Screen" -Status "FAIL" `
            -Description "Video playback may have issues" `
            -Details "Error logs detected:`n$errorDetails" `
            -Solution "Check ExoPlayer initialization and video resource loading logic"
    } else {
        Write-TestLog "No obvious playback errors detected" "SUCCESS"
        Add-TestResult -TestName "Video Playback Black Screen" -Status "PASS" `
            -Description "Video playback normal, no black screen errors detected"
    }
    
    Invoke-Back
    Wait-ForSeconds 1000
}

function Test-AudioAutoSwitch {
    Write-TestLog "=== Test Case: Audio Auto Switch Test ===" "TEST"
    
    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2
    $centerY = $screen.Height / 2
    
    Stop-App
    Start-App
    Wait-ForSeconds 2000
    
    Save-Screenshot "audio_01_app_start" "After app start"
    
    $startButtonY = $screen.Height * 0.65
    Invoke-Tap $centerX $startButtonY "Start Learning button"
    Wait-ForSeconds 2000
    
    Invoke-Tap $centerX ($centerY - 100) "Select Week 1"
    Wait-ForSeconds 2000
    
    Invoke-Tap $centerX $centerY "Select Day2 or Day4 (audio course)"
    Wait-ForSeconds 2000
    
    Save-Screenshot "audio_02_day_detail" "Audio course detail"
    
    $playButtonY = $screen.Height * 0.7
    Invoke-Tap $centerX $playButtonY "Play audio"
    Wait-ForSeconds 3000
    
    Save-Screenshot "audio_03_player_start" "Audio player start"
    
    Write-TestLog "Testing seek to end..." "INFO"
    
    $seekForwardX = $screen.Width * 0.85
    $seekForwardY = $screen.Height * 0.85
    
    for ($i = 0; $i -lt 10; $i++) {
        Invoke-Tap $seekForwardX $seekForwardY "Seek forward"
    }
    
    Wait-ForSeconds 5000
    
    Save-Screenshot "audio_04_after_seek" "State after seek"
    
    $logs = Get-AppLogcat 100
    $endedLog = $logs | Select-String "ENDED|ended"
    $nextLog = $logs | Select-String "playNext|next"
    
    if ($endedLog) {
        Write-TestLog "Detected playback ended event" "INFO"
        if ($nextLog) {
            Write-TestLog "Detected auto switch to next track" "SUCCESS"
            Add-TestResult -TestName "Audio Auto Switch" -Status "PASS" `
                -Description "Audio successfully switched to next track after ending"
        } else {
            Write-TestLog "Did not detect auto switch to next track" "WARN"
            Add-TestResult -TestName "Audio Auto Switch" -Status "FAIL" `
                -Description "Audio did not auto switch to next track after ending" `
                -Details "Detected playback ended event but no switch to next track" `
                -Solution "Check MediaPlayerViewModel.kt playNext(auto=true) logic, ensure proper handling of ENDED state"
        }
    } else {
        Write-TestLog "Did not detect playback ended event, audio may be too long" "WARN"
        Add-TestResult -TestName "Audio Auto Switch" -Status "WARN" `
            -Description "Could not verify auto switch (audio too long)" `
            -Details "Recommend using shorter test audio for verification"
    }
    
    Invoke-Back
    Wait-ForSeconds 1000
}

function Test-MiniPlayerLayout {
    Write-TestLog "=== Test Case: Mini Player Layout Test ===" "TEST"
    
    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2
    $centerY = $screen.Height / 2
    
    Stop-App
    Start-App
    Wait-ForSeconds 2000
    
    $startButtonY = $screen.Height * 0.65
    Invoke-Tap $centerX $startButtonY "Start Learning button"
    Wait-ForSeconds 2000
    
    Invoke-Tap $centerX ($centerY - 100) "Select Week 1"
    Wait-ForSeconds 2000
    
    Invoke-Tap $centerX $centerY "Select course"
    Wait-ForSeconds 2000
    
    $playButtonY = $screen.Height * 0.7
    Invoke-Tap $centerX $playButtonY "Play"
    Wait-ForSeconds 2000
    
    Save-Screenshot "mini_01_player_active" "Player active"
    
    Invoke-Back
    Wait-ForSeconds 1000
    
    Save-Screenshot "mini_02_mini_player_visible" "Mini player visible after back"
    
    Write-TestLog "Testing mini player position..." "INFO"
    
    $topAreaY = 100
    
    Invoke-Tap $centerX $topAreaY "Tap top area"
    Wait-ForSeconds 500
    
    Save-Screenshot "mini_03_top_area_click" "After tapping top area"
    
    $activity = Get-CurrentActivity
    Write-TestLog "Current Activity: $activity" "INFO"
    
    if ($activity -match "MainActivity") {
        Write-TestLog "Still on main screen, top tap may be blocked" "WARN"
        Add-TestResult -TestName "Mini Player Layout" -Status "FAIL" `
            -Description "Mini player may be blocking page content" `
            -Details "Still on main screen after tapping top area, possible blocking issue" `
            -Solution "Check MiniPlayerBar.kt layout positioning, ensure it does not block top content"
    } else {
        Write-TestLog "Top tap responded normally" "SUCCESS"
        Add-TestResult -TestName "Mini Player Layout" -Status "PASS" `
            -Description "Mini player layout normal, not blocking page content"
    }
    
    $bottomAreaY = $screen.Height - 200
    Invoke-Tap $centerX $bottomAreaY "Tap mini player"
    Wait-ForSeconds 1000
    
    Save-Screenshot "mini_04_expanded_player" "Expanded player"
}

function Test-OverallExperience {
    Write-TestLog "=== Test Case: Overall Experience Test ===" "TEST"
    
    $screen = Get-ScreenSize
    $centerX = $screen.Width / 2
    $centerY = $screen.Height / 2
    
    $issues = @()
    
    Write-TestLog "Testing app launch performance..." "INFO"
    Stop-App
    $startTime = Get-Date
    Start-App
    Wait-ForSeconds 2000
    $endTime = Get-Date
    $launchTime = ($endTime - $startTime).TotalMilliseconds
    
    Save-Screenshot "overall_01_app_launch" "App launch"
    
    $launchTimeStr = "Launch time: $launchTime ms"
    if ($launchTime -gt 5000) {
        Write-TestLog "Launch time is long: $launchTime ms" "WARN"
        $issues += "Long launch time ($launchTime ms)"
    } else {
        Write-TestLog "Launch time is normal: $launchTime ms" "SUCCESS"
    }
    
    Write-TestLog "Testing page navigation..." "INFO"
    $startButtonY = $screen.Height * 0.65
    Invoke-Tap $centerX $startButtonY "Start Learning"
    Wait-ForSeconds 1000
    
    Save-Screenshot "overall_02_navigation" "Page navigation"
    
    Invoke-Tap $centerX ($centerY - 100) "Select week"
    Wait-ForSeconds 1000
    
    Save-Screenshot "overall_03_week_detail" "Week detail"
    
    Invoke-Back
    Wait-ForSeconds 500
    
    Save-Screenshot "overall_04_back_navigation" "Back navigation"
    
    Invoke-Back
    Wait-ForSeconds 500
    
    Save-Screenshot "overall_05_home" "Back to home"
    
    Write-TestLog "Testing back button handling..." "INFO"
    Invoke-Back
    Wait-ForSeconds 500
    
    $activity = Get-CurrentActivity
    if ($activity -match "MainActivity") {
        Write-TestLog "Back button handling correct" "SUCCESS"
    } else {
        Write-TestLog "Back button handling may have issues" "WARN"
        $issues += "Back button handling abnormal"
    }
    
    Save-Screenshot "overall_06_final_state" "Final state"
    
    Write-TestLog "Checking memory usage..." "INFO"
    $memInfo = adb shell dumpsys meminfo $PackageName 2>&1 | Select-String "TOTAL"
    Write-TestLog "Memory usage: $memInfo" "INFO"
    
    if ($issues.Count -eq 0) {
        Add-TestResult -TestName "Overall Experience" -Status "PASS" `
            -Description "Overall experience test passed, no obvious issues found"
    } else {
        Add-TestResult -TestName "Overall Experience" -Status "WARN" `
            -Description "Overall experience test found some issues" `
            -Details ($issues -join "`n")
    }
}

function Write-TestReport {
    $endTime = Get-Date
    $duration = ($endTime - $script:StartTime).TotalSeconds
    
    Write-Host ""
    Write-Host "================================" -ForegroundColor Cyan
    Write-Host "TPR App Experience Test Report" -ForegroundColor Cyan
    Write-Host "================================" -ForegroundColor Cyan
    Write-Host "Test Time: $($script:StartTime.ToString('yyyy-MM-dd HH:mm:ss'))" -ForegroundColor White
    Write-Host "Duration: $([math]::Round($duration, 2)) seconds" -ForegroundColor White
    Write-Host ""
    
    $passed = ($script:TestResults | Where-Object { $_.Status -eq "PASS" }).Count
    $failed = ($script:TestResults | Where-Object { $_.Status -eq "FAIL" }).Count
    $warned = ($script:TestResults | Where-Object { $_.Status -eq "WARN" }).Count
    $errored = ($script:TestResults | Where-Object { $_.Status -eq "ERROR" }).Count
    
    Write-Host "[Test Summary]" -ForegroundColor Yellow
    Write-Host "  Passed: $passed" -ForegroundColor Green
    Write-Host "  Failed: $failed" -ForegroundColor Red
    Write-Host "  Warnings: $warned" -ForegroundColor Yellow
    Write-Host "  Errors: $errored" -ForegroundColor Red
    Write-Host ""
    
    Write-Host "[Detailed Results]" -ForegroundColor Yellow
    foreach ($result in $script:TestResults) {
        $statusColor = switch ($result.Status) {
            "PASS" { "Green" }
            "FAIL" { "Red" }
            "WARN" { "Yellow" }
            "ERROR" { "Red" }
            default { "White" }
        }
        
        Write-Host "  [$($result.Status)] $($result.TestName)" -ForegroundColor $statusColor
        Write-Host "    Description: $($result.Description)" -ForegroundColor Gray
        if ($result.Details) {
            Write-Host "    Details: $($result.Details)" -ForegroundColor Gray
        }
        if ($result.Solution) {
            Write-Host "    Solution: $($result.Solution)" -ForegroundColor Cyan
        }
        Write-Host ""
    }
    
    Write-Host "[Screenshots]" -ForegroundColor Yellow
    foreach ($screenshot in $script:Screenshots) {
        Write-Host "  $($screenshot.TestName): $($screenshot.Path)" -ForegroundColor Gray
    }
    
    Write-Host ""
    Write-Host "================================" -ForegroundColor Cyan
    
    $reportPath = ".\test_screenshots\experience_test_report_$(Get-Date -Format 'yyyyMMdd_HHmmss').txt"
    $reportContent = "TPR App Experience Test Report`n==================`n"
    $reportContent += "Test Time: $($script:StartTime.ToString('yyyy-MM-dd HH:mm:ss'))`n"
    $reportContent += "Duration: $([math]::Round($duration, 2)) seconds`n`n"
    $reportContent += "[Test Summary]`nPassed: $passed`nFailed: $failed`nWarnings: $warned`nErrors: $errored`n`n"
    $reportContent += "[Detailed Results]`n"
    
    foreach ($result in $script:TestResults) {
        $reportContent += "`n[$($result.Status)] $($result.TestName)`n"
        $reportContent += "  Description: $($result.Description)`n"
        if ($result.Details) {
            $reportContent += "  Details: $($result.Details)`n"
        }
        if ($result.Solution) {
            $reportContent += "  Solution: $($result.Solution)`n"
        }
    }
    
    $reportContent += "`n[Screenshots]`n"
    foreach ($screenshot in $script:Screenshots) {
        $reportContent += "  $($screenshot.TestName): $($screenshot.Path)`n"
    }
    
    $reportContent | Out-File -FilePath $reportPath -Encoding UTF8
    Write-TestLog "Test report saved: $reportPath" "INFO"
    
    return @{
        Passed = $passed
        Failed = $failed
        Warned = $warned
        Errored = $errored
        TotalTests = $script:TestResults.Count
    }
}

function Invoke-ExperienceTests {
    Write-TestLog "================================" "TEST"
    Write-TestLog "TPR App Experience Test Started" "TEST"
    Write-TestLog "================================" "TEST"
    
    if (-not (Test-DeviceConnected)) {
        return @{ Success = $false; Message = "Device not connected" }
    }
    
    if (-not (Test-AppInstalled)) {
        return @{ Success = $false; Message = "App not installed" }
    }
    
    Test-VideoPlayback
    Stop-App
    Wait-ForSeconds 1000
    
    Test-AudioAutoSwitch
    Stop-App
    Wait-ForSeconds 1000
    
    Test-MiniPlayerLayout
    Stop-App
    Wait-ForSeconds 1000
    
    Test-OverallExperience
    Stop-App
    
    $summary = Write-TestReport
    
    return @{
        Success = ($summary.Failed -eq 0)
        Summary = $summary
    }
}

$result = Invoke-ExperienceTests

if ($result.Success) {
    Write-TestLog "All tests passed!" "SUCCESS"
    exit 0
} else {
    Write-TestLog "Some tests failed or have issues" "WARN"
    exit 1
}
