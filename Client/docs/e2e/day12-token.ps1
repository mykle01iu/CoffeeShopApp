param([string]$Package = 'com.coffeeshop.client.debug')
# Day 12 - V12-03 token expiry check (Windows PowerShell 5.1). Run from repo root.
# For release APK: .\Client\docs\e2e\day12-token.ps1 -Package com.coffeeshop.client
# Script tu bam tren emulator; ban chi khoi dong lai backend va dang nhap app.
$ErrorActionPreference = 'Stop'
$repoRoot   = (Get-Location).Path
$adb        = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$outDir     = Join-Path $repoRoot 'Client\docs\e2e\day12'
$resultFile = Join-Path $outDir 'result.txt'
$uiLocal    = Join-Path $env:TEMP 'coffeeshop_ui.xml'
$TXT_ORDERS = 'Đơn hàng'

New-Item -ItemType Directory -Force -Path $outDir | Out-Null
if (-not (Test-Path -LiteralPath $resultFile)) { Set-Content -LiteralPath $resultFile -Value 'Ma | Ket qua | Ghi chu' -Encoding UTF8 }

function Add-Result([string]$Code, [string]$Status, [string]$Note) {
    $n = ($Note -replace '[\r\n|]+', ' ').Trim()
    Add-Content -LiteralPath $resultFile -Value "$Code | $Status | $n" -Encoding UTF8
    Write-Host "  -> $Code : $Status  ($n)"
}

function Adb([string[]]$Args2) {
    $oldPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $out = & $adb @Args2 2>&1
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $oldPreference
    }
    if ($exitCode -ne 0) { throw "adb failed ($exitCode): $($Args2 -join ' ')" }
    return ($out -join "`n")
}

function Wake { Adb @('shell','input','keyevent','KEYCODE_WAKEUP') | Out-Null; Adb @('shell','wm','dismiss-keyguard') | Out-Null; Start-Sleep -Milliseconds 600 }

function Shot([string]$Name) {
    Wake
    $path = Join-Path $outDir "$Name.png"
    $p = New-Object System.Diagnostics.Process
    $p.StartInfo.FileName = $adb
    $p.StartInfo.Arguments = 'exec-out screencap -p'
    $p.StartInfo.UseShellExecute = $false
    $p.StartInfo.CreateNoWindow = $true
    $p.StartInfo.RedirectStandardOutput = $true
    [void]$p.Start()
    $f = [System.IO.File]::Open($path, [System.IO.FileMode]::Create)
    try { $p.StandardOutput.BaseStream.CopyTo($f) } finally { $f.Dispose() }
    $p.WaitForExit()
    return $path
}

function Get-UiNodes {
    for ($i = 0; $i -lt 4; $i++) {
        Adb @('shell','uiautomator','dump','/sdcard/coffeeshop_ui.xml') | Out-Null
        Adb @('pull','/sdcard/coffeeshop_ui.xml',$uiLocal) | Out-Null
        if (Test-Path -LiteralPath $uiLocal) {
            try {
                [xml]$x = [System.IO.File]::ReadAllText($uiLocal, [System.Text.Encoding]::UTF8)
                return $x.SelectNodes('//node')
            } catch { }
        }
        Start-Sleep -Seconds 1
    }
    return @()
}

function Tap-Node($node) {
    if ($node.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
        $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
        $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
        Adb @('shell','input','tap',"$x","$y") | Out-Null
        return $true
    }
    return $false
}

function Tap-Text([string]$Text) {
    foreach ($n in (Get-UiNodes)) {
        if (([string]$n.text).Trim() -eq $Text -or ([string]$n.'content-desc').Trim() -eq $Text) { return (Tap-Node $n) }
    }
    return $false
}

function Tap-FirstOrder {
    foreach ($n in (Get-UiNodes)) {
        if (([string]$n.text).Trim() -match '^#0\d+') { return (Tap-Node $n) }
    }
    return $false
}

function Tap-Cart {
    foreach ($n in (Get-UiNodes)) {
        if ($n.'resource-id' -match '(?i)cart' -and $n.clickable -eq 'true') { return (Tap-Node $n) }
    }
    return $false
}

function Get-ActivityDump { return (Adb @('shell','dumpsys','activity','activities')) }

function Get-TopActivity {
    $d = Get-ActivityDump
    foreach ($line in ($d -split "`n")) {
        if ($line -match '(topResumedActivity|mResumedActivity|ResumedActivity)\S*[:=].*?\{[^}]*\s(\S+/\S+)') { return $Matches[2] }
    }
    return 'UNKNOWN'
}

function Count-Login {
    $d = Get-ActivityDump
    $ids = @{}
    foreach ($m in [regex]::Matches($d, 'ActivityRecord\{([0-9a-f]+) [^}]*' + [regex]::Escape($Package) + '/[^\s}]*LoginActivity')) { $ids[$m.Groups[1].Value] = 1 }
    return $ids.Count
}

function Countdown([int]$Seconds, [string]$Label) {
    for ($s = $Seconds; $s -gt 0; $s -= 5) { Write-Host ("  {0}: con {1} giay..." -f $Label, $s); Start-Sleep -Seconds ([Math]::Min(5, $s)) }
}

function Go-Orders {
    for ($i = 0; $i -lt 4; $i++) {
        Wake
        if (Tap-Text $TXT_ORDERS) { return $true }
        Adb @('shell','input','keyevent','KEYCODE_BACK') | Out-Null
        Start-Sleep -Seconds 1
    }
    return $false
}

try {
    $dev = Adb @('devices')
    if (-not ($dev -match '(?m)^emulator-\d+\s+device\s*$')) { throw 'Khong thay emulator trong adb devices.' }
    Adb @('shell','settings','put','global','always_finish_activities','0') | Out-Null
    Adb @('shell','svc','power','stayon','true') | Out-Null

    Add-Result 'V12-03-OLD' 'KHONG HOP LE' 'Lan chay truoc chup o Trang chu vi chua mo tab Don hang kip; chay lai bang day12-token.ps1.'

    Write-Host ''
    Write-Host 'BUOC 1: Khoi dong lai backend voi  $env:JWT_EXPIRATION = "60000"  (cho thay Started BackendApplication).'
    Write-Host 'BUOC 2: Tren emulator: mo app, DANG NHAP, them 1 mon vao gio, de app o Trang chu.'
    [void](Read-Host 'Xong 2 buoc tren thi nhan Enter (tu luc nay KHONG bam gi trong app)')

    Countdown 75 'Cho token het han'

    # V12-03a: mo Don hang khi token het han
    if (-not (Go-Orders)) { Add-Result 'V12-03a' 'FAIL' 'Khong tim thay tab Don hang de bam.'; throw 'Dung: khong bam duoc tab Don hang.' }
    Start-Sleep -Seconds 6
    $shotA = Shot 'V12-03a-orders-expired'
    $topA = Get-TopActivity; $cntA = Count-Login
    if ($topA -match 'LoginActivity' -and $cntA -eq 1) { Add-Result 'V12-03a' 'PASS' "Het han -> ve Login dung 1 lan (top=$topA). Anh: $shotA" }
    else { Add-Result 'V12-03a' 'FAIL' "top=$topA, so LoginActivity=$cntA. Anh: $shotA" }

    # V12-03b: dang nhap lai -> quay ve Don hang, gio con mon
    Write-Host ''
    [void](Read-Host 'Dang nhap lai trong app (KHONG bam them gi sau khi dang nhap), roi nhan Enter')
    Start-Sleep -Seconds 4
    $shotB = Shot 'V12-03b-return'
    $topB = Get-TopActivity
    if ($topB -match 'OrdersActivity') { Add-Result 'V12-03b' 'PASS' "Dang nhap lai -> quay ve Don hang (top=$topB). Anh: $shotB" }
    else { Add-Result 'V12-03b' 'FAIL' "Sau dang nhap lai top=$topB (mong doi OrdersActivity). Anh: $shotB" }

    Adb @('shell','input','keyevent','KEYCODE_BACK') | Out-Null; Start-Sleep -Seconds 2
    if (Tap-Cart) { Start-Sleep -Seconds 3; $shotC = Shot 'V12-03c-cart'; Add-Result 'V12-03c' 'CAN XEM' "Kiem anh gio con mon: $shotC" }
    else { $shotC = Shot 'V12-03c-cart-notfound'; Add-Result 'V12-03c' 'CAN XEM' "Khong tu mo duoc gio; tu mo gio kiem tay. Anh: $shotC" }

    # V12-03d: Chi tiet don khi token het han (2 API cung 401)
    Adb @('shell','input','keyevent','KEYCODE_BACK') | Out-Null; Start-Sleep -Seconds 1
    if (-not (Go-Orders)) { Add-Result 'V12-03d' 'FAIL' 'Khong mo lai duoc Don hang.'; throw 'Dung o V12-03d.' }
    Start-Sleep -Seconds 4
    Countdown 75 'Cho token moi het han'
    Wake
    if (-not (Tap-FirstOrder)) { $s = Shot 'V12-03d-noorder'; Add-Result 'V12-03d' 'FAIL' "Khong thay dong don (#0...) de bam. Anh: $s"; throw 'Dung o V12-03d.' }
    Start-Sleep -Seconds 6
    $shotD = Shot 'V12-03d-detail-expired'
    $topD = Get-TopActivity; $cntD = Count-Login
    if ($topD -match 'LoginActivity' -and $cntD -eq 1) { Add-Result 'V12-03d' 'PASS' "Chi tiet don het han -> chi 1 Login (top=$topD). Anh: $shotD" }
    elseif ($cntD -gt 1) { Add-Result 'V12-03d' 'FAIL' "Mo $cntD man Login chong nhau. Anh: $shotD" }
    else { Add-Result 'V12-03d' 'FAIL' "top=$topD, so LoginActivity=$cntD. Anh: $shotD" }

    Write-Host ''
    Write-Host 'XONG. Nho: Ctrl+C o cua so backend, chay  Remove-Item Env:JWT_EXPIRATION  roi .\mvnw.cmd spring-boot:run'
}
catch {
    Add-Result 'TOKEN-SCRIPT' 'FAIL' $_.Exception.Message
    Write-Host "LOI: $($_.Exception.Message)"
}
finally {
    try { Adb @('shell','settings','put','global','always_finish_activities','0') | Out-Null } catch { }
    try { Adb @('shell','svc','power','stayon','false') | Out-Null } catch { }
    try { Adb @('shell','rm','-f','/sdcard/coffeeshop_ui.xml') | Out-Null } catch { }
    if (Test-Path -LiteralPath $uiLocal) { Remove-Item -LiteralPath $uiLocal -Force }
}
