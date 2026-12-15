param(
    [string]$Apk,
    [string]$Serial,
    [string]$DeviceLabel = 'emulator',
    [switch]$NoScreens
)
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$clientDir = Join-Path $repoRoot 'Client'
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
$tempXml = Join-Path $env:TEMP 'mocmien-ui.xml'
$screensDir = Join-Path $clientDir 'docs\screenshots'
$releaseDir = Join-Path $clientDir 'docs\release'
$checklist = @(
    'Cài lần đầu → Splash', 'Chọn Đăng nhập/Đăng ký', 'Đăng ký', 'Đăng nhập', 'Home tải món và ảnh',
    'Menu lọc/tìm', 'Chi tiết món và tuỳ chọn', 'Thêm giỏ', 'Giỏ: tích chọn, sửa số lượng, xoá có xác nhận',
    'Checkout', 'Đặt hàng thành công', 'Lịch sử đơn và kéo làm mới', 'Chi tiết đơn', 'Profile sửa tên',
    'Đăng xuất', 'Tắt mạng: báo lỗi, không crash', 'Xoay màn ở Giỏ/Checkout không mất dữ liệu', 'Không crash trong adb logcat -b crash'
)
function Invoke-Adb([string[]]$Arguments) {
    $old = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { $output = & $script:adb -s $script:selectedSerial @Arguments 2>&1; $code = $LASTEXITCODE }
    finally { $ErrorActionPreference = $old }
    if ($code -ne 0) { throw "adb failed ($code): $($Arguments -join ' '); $output" }
    return $output
}
function Save-Screenshot([string]$Path) {
    $proc = New-Object Diagnostics.Process
    $proc.StartInfo = New-Object Diagnostics.ProcessStartInfo
    $proc.StartInfo.FileName = $script:adb
    $proc.StartInfo.Arguments = "-s `"$script:selectedSerial`" exec-out screencap -p"
    $proc.StartInfo.UseShellExecute = $false; $proc.StartInfo.CreateNoWindow = $true; $proc.StartInfo.RedirectStandardOutput = $true; $proc.StartInfo.RedirectStandardError = $true
    [void]$proc.Start(); $stream = [IO.File]::Open($Path,[IO.FileMode]::Create,[IO.FileAccess]::Write)
    try { $proc.StandardOutput.BaseStream.CopyTo($stream) } finally { $stream.Dispose() }
    $err = $proc.StandardError.ReadToEnd(); $proc.WaitForExit(); if ($proc.ExitCode -ne 0) { throw "Screenshot failed: $err" }
    if ((Get-Item $Path).Length -gt 800KB) { Write-Host "CANH BAO: anh lon hon 800 KB: $Path" }
}
try {
    if (-not (Test-Path -LiteralPath $adb)) { throw "adb.exe not found: $adb" }
    if (-not $Apk) { $Apk = Get-ChildItem (Join-Path $clientDir 'dist') -Filter '*-release.apk' -File -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1 -ExpandProperty FullName }
    if (-not $Apk -or -not (Test-Path -LiteralPath $Apk)) { throw 'APK not found; pass -Apk or build one into Client/dist.' }
    $devices = @( & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '^\S+\s+device$' } | ForEach-Object { ($_ -split '\s+')[0] } )
    if ($devices.Count -eq 0) { throw 'Khong co thiet bi adb. Bat USB debugging va kiem tra cap ket noi.' }
    if ($Serial) { if ($devices -notcontains $Serial) { throw "Serial khong nam trong danh sach device: $Serial. Devices: $($devices -join ', ')" }; $selectedSerial=$Serial }
    elseif ($devices.Count -gt 1) { throw "Co nhieu thiet bi; chon -Serial. Danh sach: $($devices -join ', ')" }
    else { $selectedSerial=$devices[0] }
    $script:selectedSerial=$selectedSerial
    $package=''; $sdk=Join-Path $env:LOCALAPPDATA 'Android\Sdk'; $aapt=Get-ChildItem (Join-Path $sdk 'build-tools') -Filter aapt.exe -Recurse -ErrorAction SilentlyContinue | Sort-Object { [version]$_.Directory.Name } -Descending | Select-Object -First 1
    if ($aapt) { $line=& $aapt.FullName dump badging $Apk | Select-String '^package:' | Select-Object -First 1; if ($line -match "name='([^']+)'") { $package=$matches[1] } }
    if (-not $package) { if ($Apk -match '-release\.apk$') { $package='com.coffeeshop.client' } elseif ($Apk -match '-debug\.apk$') { $package='com.coffeeshop.client.debug' } else { throw 'Cannot determine APK package from aapt or filename.' } }
    Invoke-Adb @('install','-r',$Apk) | Out-Null
    Invoke-Adb @('shell','settings','put','global','always_finish_activities','0') | Out-Null
    Invoke-Adb @('shell','monkey','-p',$package,'-c','android.intent.category.LAUNCHER','1') | Out-Null
    if (-not $NoScreens) {
        New-Item -ItemType Directory -Force -Path $screensDir | Out-Null
        $names=@('01_splash','02_auth_choice','03_register','04_login','05_home','06_menu','07_product_detail','08_cart','09_checkout','10_order_success','11_orders','12_order_detail','13_profile','14_offline_error')
        foreach ($name in $names) { Write-Host "Mo man $name tren thiet bi, nhan Enter de chup (go s de bo qua)."; $answer=Read-Host; if ($answer -ne 's') { Save-Screenshot (Join-Path $screensDir "$DeviceLabel-$name.png") } }
    }
    New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null
    $model=(Invoke-Adb @('shell','getprop','ro.product.model') | Out-String).Trim(); $android=(Invoke-Adb @('shell','getprop','ro.build.version.release') | Out-String).Trim()
    $version='unknown'; $apktool=Get-ChildItem (Join-Path $sdk 'build-tools') -Filter aapt.exe -Recurse -ErrorAction SilentlyContinue | Sort-Object { [version]$_.Directory.Name } -Descending | Select-Object -First 1
    if ($apktool) { $badging=& $apktool.FullName dump badging $Apk; $vline=$badging | Select-String '^package:' | Select-Object -First 1; if ($vline -match "versionName='([^']+)'") { $version=$matches[1] } }
    $rows=@(); foreach ($item in $checklist) { $ans=Read-Host "$item (y=Dat, n=Khong dat; ghi chu sau dau |)"; $parts=$ans -split '\|',2; $status=if($parts[0].Trim() -eq 'y'){'Đạt'}elseif($parts[0].Trim() -eq 'n'){'Không đạt'}else{'Chưa ghi'}; $note=if($parts.Count -gt 1){$parts[1].Trim()}else{''}; $rows += "| $item | $status | $note |" }
    $crashes=Invoke-Adb @('logcat','-b','crash','-d'); $crashCount=@($crashes | Where-Object { $_ -match [regex]::Escape($package) }).Count
    $report=@("# Smoke test - $DeviceLabel",'',"- Thiet bi: $model", "- Android: $android", "- Package: $package", "- Version: $version", "- Thoi gian: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')",'', '| Mục | Kết quả | Ghi chú |','|---|---|---|') + $rows + @('',"Crash log lines for package: $crashCount")
    Set-Content -LiteralPath (Join-Path $releaseDir "smoke-$DeviceLabel.md") -Value $report -Encoding UTF8
} finally {
    try { if ($selectedSerial) { Invoke-Adb @('shell','settings','put','global','always_finish_activities','0') | Out-Null; Invoke-Adb @('shell','rm','-f','/sdcard/ui.xml','/sdcard/screen.png') | Out-Null } } catch { }
    Remove-Item -LiteralPath $tempXml -Force -ErrorAction SilentlyContinue
}
