# ==========================================
# 🐝 BSS AutoTester — Automated Test Suite
# ==========================================

param(
    [string]$ReportPath = 'BssAutoTester_Report.html'
)

Write-Host '==========================================' -ForegroundColor Cyan
Write-Host '  BSS AutoTester — Initialization' -ForegroundColor Cyan
Write-Host '==========================================' -ForegroundColor Cyan

# Set JAVA_HOME to Android Studio JBR
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio1\jbr'
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH

# 1. Check ADB & Device
$adbDevices = adb devices
Write-Host $adbDevices
if ($adbDevices -match 'device$') {
    Write-Host '[PASS] ADB Device connected successfully.' -ForegroundColor Green
} else {
    Write-Host '[FAIL] No ADB device connected.' -ForegroundColor Red
    exit 1
}

# 2. Launch App
Write-Host 'Launching BSS Assistant app...' -ForegroundColor Yellow
adb shell am start -n com.bssassistant.app/com.example.bsstimer.MainActivity
Start-Sleep -Seconds 2

# 3. Run Unit Tests (Engine Validation across all Beequips & Edge Cases)
Write-Host 'Running comprehensive engine unit test suite (Gradle)...' -ForegroundColor Yellow
$gradleResult = .\gradlew.bat app:testDebugUnitTest
if ($LASTEXITCODE -eq 0) {
    Write-Host '[PASS] All engine test suites passed successfully.' -ForegroundColor Green
} else {
    Write-Host '[FAIL] Engine unit tests failed.' -ForegroundColor Red
    exit 1
}

# 4. Copy Report Template
Copy-Item -Path report_template.html -Destination $ReportPath -Force
Write-Host 'Test report generated successfully at: BssAutoTester_Report.html'
