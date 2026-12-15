# Day 12 manual emulator verification helper (Windows PowerShell 5.1).
# Run from the repository root while the emulator and backend are running.

$ErrorActionPreference = 'Stop'
$repoRoot = (Get-Location).Path
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$outDir = Join-Path $repoRoot 'Client/docs/e2e/day12'
$resultFile = Join-Path $outDir 'result.txt'
$apiRoot = 'http://localhost:8080/api'
$packageName = 'com.coffeeshop.client.debug'

if (-not (Test-Path -LiteralPath $adb)) { throw "adb.exe not found: $adb" }
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
Set-Content -LiteralPath $resultFile -Value 'Mã | Kết quả | Ghi chú' -Encoding UTF8

function Add-Result([string]$Code, [string]$Status, [string]$Note) {
    $safeNote = ($Note -replace '[\r\n|]+', ' ').Trim()
    Add-Content -LiteralPath $resultFile -Value "$Code | $Status | $safeNote" -Encoding UTF8
}

function Invoke-Adb([string[]]$Arguments) {
    & $adb @Arguments
    if ($LASTEXITCODE -ne 0) { throw "adb failed ($LASTEXITCODE): $($Arguments -join ' ')" }
}

function Wake-Device {
    Invoke-Adb @('shell', 'input', 'keyevent', 'KEYCODE_WAKEUP') | Out-Null
    Invoke-Adb @('shell', 'wm', 'dismiss-keyguard') | Out-Null
    Start-Sleep -Milliseconds 700
}

function Open-App {
    Wake-Device
    Invoke-Adb @('shell', 'monkey', '-p', $packageName, '-c', 'android.intent.category.LAUNCHER', '1') | Out-Null
    Start-Sleep -Seconds 3
}

function Save-Screenshot([string]$Code) {
    Wake-Device
    $path = Join-Path $outDir "$Code.png"
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = New-Object System.Diagnostics.ProcessStartInfo
    $process.StartInfo.FileName = $adb
    $process.StartInfo.Arguments = 'exec-out screencap -p'
    $process.StartInfo.UseShellExecute = $false
    $process.StartInfo.CreateNoWindow = $true
    $process.StartInfo.RedirectStandardOutput = $true
    $process.StartInfo.RedirectStandardError = $true
    [void]$process.Start()
    $file = [System.IO.File]::Open($path, [System.IO.FileMode]::Create, [System.IO.FileAccess]::Write)
    try { $process.StandardOutput.BaseStream.CopyTo($file) }
    finally { $file.Dispose() }
    $stderr = $process.StandardError.ReadToEnd()
    $process.WaitForExit()
    if ($process.ExitCode -ne 0) { throw "Could not capture screenshot ${Code}: $stderr" }
    return $path
}

function Get-OrderCount([string]$Token) {
    $headers = @{ Authorization = "Bearer $Token" }
    $orders = Invoke-RestMethod -Method Get -Uri "$apiRoot/orders/my" -Headers $headers -TimeoutSec 20
    if ($null -eq $orders) { return 0 }
    if ($orders -is [System.Array]) { return $orders.Count }
    if ($orders -is [System.Collections.ICollection]) { return $orders.Count }
    throw 'GET /api/orders/my returned an unexpected JSON shape; count not recorded.'
}

try {
    $devices = (& $adb devices) -join "`n"
    if ($LASTEXITCODE -ne 0 -or -not ($devices -match '(?m)^emulator-\d+\s+device\s*$')) {
        throw 'Expected emulator-5554 in adb devices. Check adb connection before continuing.'
    }

    Add-Result 'V12-00' 'PASS' 'ConnectedAndroidTest 10/10 PASS, failures=0, skipped=0 (reported by tester for current commit).'

    $email = Read-Host 'Email tài khoản test dùng để đếm đơn'
    $securePassword = Read-Host 'Mật khẩu tài khoản test (SecureString)' -AsSecureString
    $passwordPtr = [IntPtr]::Zero
    $token = $null
    try {
        $passwordPtr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
        $plainPassword = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPtr)
        $loginBody = @{ email = $email; password = $plainPassword } | ConvertTo-Json -Compress
        $loginResponse = Invoke-RestMethod -Method Post -Uri "$apiRoot/auth/login" -ContentType 'application/json; charset=utf-8' -Body $loginBody -TimeoutSec 20
        $token = [string]$loginResponse.token
        if ([string]::IsNullOrWhiteSpace($token)) { throw 'Login API response did not contain a token.' }
    }
    finally {
        if ($passwordPtr -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPtr) }
        $plainPassword = $null
        $loginBody = $null
        $securePassword.Dispose()
    }

    $beforeCount = Get-OrderCount $token
    Add-Result 'V12-01' 'CẦN XEM' "Orders before=$beforeCount. Screenshot review is required to confirm no Checkout/Đặt hàng button remains."
    Invoke-Adb @('shell', 'settings', 'put', 'global', 'always_finish_activities', '1') | Out-Null
    Open-App
    Write-Host 'V12-01: Vào Thanh toán, bấm Đặt hàng rồi Enter ngay. Script sẽ gửi HOME, chờ 5 giây, mở app và chụp ảnh.'
    [void](Read-Host 'Nhấn Enter ngay sau khi bấm Đặt hàng')
    Wake-Device
    Invoke-Adb @('shell', 'input', 'keyevent', 'KEYCODE_HOME') | Out-Null
    Start-Sleep -Seconds 5
    Open-App
    $shot = Save-Screenshot 'V12-01'
    $afterCount = Get-OrderCount $token
    $delta = $afterCount - $beforeCount
    if ($delta -ne 1) {
        Add-Result 'V12-01' 'FAIL' "Order count before=$beforeCount after=$afterCount delta=$delta; screenshot=$shot"
    } else {
        Add-Result 'V12-01' 'CẦN XEM' "Order count PASS: before=$beforeCount after=$afterCount delta=1; inspect $shot for OrderSuccess/Orders and absence of Checkout/Đặt hàng."
    }
    $token = $null
    Invoke-Adb @('shell', 'settings', 'put', 'global', 'always_finish_activities', '0') | Out-Null

    Invoke-Adb @('shell', 'settings', 'put', 'global', 'always_finish_activities', '1') | Out-Null
    $checks = @(
        @{ Code='V12-02-LOGIN'; Prompt='Login: bắt đầu gõ email, để nguyên màn; Enter để script đưa về Home rồi mở lại app.' },
        @{ Code='V12-02-REGISTER'; Prompt='Register: mở form, tick điều khoản, để nguyên màn; Enter để script đưa về Home rồi mở lại app.' },
        @{ Code='V12-02-ORDERS'; Prompt='Orders: mở Đơn hàng, chọn một chip lọc; Enter để script đưa về Home rồi mở lại app.' },
        @{ Code='V12-02-CHECKOUT'; Prompt='Checkout: chọn địa chỉ và phương thức thanh toán; Enter để script đưa về Home rồi mở lại app.' }
    )
    foreach ($check in $checks) {
        Open-App
        Write-Host $check.Prompt
        [void](Read-Host 'Sau thao tác ở màn hình nêu trên, nhấn Enter')
        Wake-Device
        Invoke-Adb @('shell', 'input', 'keyevent', 'KEYCODE_HOME') | Out-Null
        Start-Sleep -Seconds 2
        Open-App
        $shot = Save-Screenshot $check.Code
        Add-Result $check.Code 'CẦN XEM' "Review ${shot}: verify entered email, agreement selection, selected Orders chip, or chosen Checkout address/payment is retained after return."
    }
    Invoke-Adb @('shell', 'settings', 'put', 'global', 'always_finish_activities', '0') | Out-Null

    Write-Host "V12-03: Khởi động lại backend với `$env:JWT_EXPIRATION='60000', đăng nhập app, thêm 1 món vào giỏ, rồi Enter."
    [void](Read-Host 'Khi backend đã chạy và app đã đăng nhập/có món trong giỏ, nhấn Enter')
    Write-Host 'Đang chờ 70 giây để token hết hạn...'
    Start-Sleep -Seconds 70
    Write-Host 'Mở tab Đơn hàng rồi Enter.'
    [void](Read-Host 'Sau khi mở Đơn hàng và app điều hướng xong, nhấn Enter')
    $expiredShot = Save-Screenshot 'V12-03-expired'
    $activities = (& $adb shell dumpsys activity activities) -join "`n"
    if ($LASTEXITCODE -ne 0) { throw 'Could not read activity back stack from dumpsys.' }
    $loginLines = @($activities -split "`r?`n" | Where-Object { $_ -match '(?i)Hist #\d+:.*LoginActivity|ActivityRecord\{.*LoginActivity' })
    if ($loginLines.Count -eq 1) {
        Add-Result 'V12-03-LOGIN' 'PASS' "Exactly one LoginActivity entry in dumpsys; screenshot=$expiredShot"
    } elseif ($loginLines.Count -eq 0) {
        Add-Result 'V12-03-LOGIN' 'FAIL' "No LoginActivity entry found in dumpsys; screenshot=$expiredShot"
    } else {
        Add-Result 'V12-03-LOGIN' 'FAIL' "Found $($loginLines.Count) LoginActivity entries in dumpsys; screenshot=$expiredShot"
    }
    Write-Host 'Đăng nhập lại rồi Enter.'
    [void](Read-Host 'Sau khi đăng nhập lại xong và quay về Đơn hàng, nhấn Enter')
    $returnShot = Save-Screenshot 'V12-03-return'
    Add-Result 'V12-03-RETURN' 'CẦN XEM' "Review ${returnShot}: confirm app returned to Orders and the existing cart still contains its item."

    Write-Host 'Chờ 70 giây để token mới hết hạn, sau đó mở Chi tiết đơn để hai API nhận 401; khi Login xuất hiện, nhấn Enter.'
    Start-Sleep -Seconds 70
    [void](Read-Host 'Sau khi mở Chi tiết đơn, được chuyển về Login và chờ ổn định, nhấn Enter')
    $detailShot = Save-Screenshot 'V12-03-detail-401'
    $detailActivities = (& $adb shell dumpsys activity activities) -join "`n"
    if ($LASTEXITCODE -ne 0) { throw 'Could not read activity back stack after OrderDetail 401 responses.' }
    $detailLoginLines = @($detailActivities -split "`r?`n" | Where-Object { $_ -match '(?i)Hist #\d+:.*LoginActivity|ActivityRecord\{.*LoginActivity' })
    if ($detailLoginLines.Count -eq 1) {
        Add-Result 'V12-03-DETAIL' 'PASS' "Exactly one LoginActivity entry after OrderDetail 401 responses; screenshot=$detailShot"
    } elseif ($detailLoginLines.Count -eq 0) {
        Add-Result 'V12-03-DETAIL' 'FAIL' "No LoginActivity entry after OrderDetail 401 responses; screenshot=$detailShot"
    } else {
        Add-Result 'V12-03-DETAIL' 'FAIL' "Found $($detailLoginLines.Count) LoginActivity entries after OrderDetail 401 responses; screenshot=$detailShot"
    }
    Write-Host 'Nhắc: Remove-Item Env:JWT_EXPIRATION và khởi động lại backend.'
}
catch {
    Add-Result 'SCRIPT' 'FAIL' $_.Exception.Message
    throw
}
finally {
    try { Invoke-Adb @('shell', 'settings', 'put', 'global', 'always_finish_activities', '0') | Out-Null } catch { }
    try { Invoke-Adb @('shell', 'settings', 'put', 'global', 'window_animation_scale', '1.0') | Out-Null } catch { }
    try { Invoke-Adb @('shell', 'settings', 'put', 'global', 'transition_animation_scale', '1.0') | Out-Null } catch { }
    try { Invoke-Adb @('shell', 'settings', 'put', 'global', 'animator_duration_scale', '1.0') | Out-Null } catch { }
    try { Invoke-Adb @('shell', 'svc', 'power', 'stayon', 'false') | Out-Null } catch { }
}
