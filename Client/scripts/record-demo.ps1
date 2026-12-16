[CmdletBinding()]
param(
    [string]$DemoScript = (Join-Path $PSScriptRoot '..\docs\DEMO_SCRIPT.md'),
    [string]$OutputDir = (Join-Path $PSScriptRoot '..\artifacts\demo-recordings'),
    [int]$DurationSec = 120,
    [switch]$ListSteps,
    [string]$Serial
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function ParseFile([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) {
        throw "Không tìm thấy file kịch bản: $Path"
    }

    $steps = @()
    foreach ($line in Get-Content -LiteralPath $Path -Encoding utf8) {
        if ($line -match '^\|\s*(\d+)\s*\|\s*(.*?)\s*\|\s*(.*?)\s*\|\s*$') {
            $steps += [pscustomobject]@{
                Number = [int]$Matches[1]
                Action = $Matches[2]
                Expected = $Matches[3]
            }
        }
    }
    return $steps
}

$steps = @(ParseFile -Path $DemoScript)
if ($steps.Count -eq 0) {
    throw "Không tìm thấy bảng bước demo trong $DemoScript"
}

if ($ListSteps) {
    foreach ($step in $steps) {
        Write-Host ("{0}. {1}`n   Đạt khi: {2}" -f $step.Number, $step.Action, $step.Expected)
    }
    exit 0
}

if ($DurationSec -lt 1 -or $DurationSec -gt 180) {
    throw 'DurationSec phải trong khoảng 1–180 giây (giới hạn screenrecord của Android).'
}

$adbCommand = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adbCommand) {
    throw 'Không tìm thấy adb trong PATH. Mở Android Studio/SDK platform-tools rồi thử lại.'
}

$adbArgs = @()
if ($Serial) { $adbArgs += @('-s', $Serial) }
$deviceLines = & $adbCommand.Source devices
$onlineDevices = @($deviceLines | Where-Object { $_ -match '^\S+\s+device$' })
if ($LASTEXITCODE -ne 0 -or $onlineDevices.Count -eq 0) {
    throw 'Không có emulator/thiết bị ADB ở trạng thái device.'
}
if ($Serial -and -not ($onlineDevices | Where-Object { $_ -match ("^{0}\s+device$" -f [regex]::Escape($Serial)) })) {
    throw "Thiết bị '$Serial' không ở trạng thái device."
}

New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$fileName = "demo-$stamp.mp4"
$remotePath = "/sdcard/$fileName"
$localPath = Join-Path $OutputDir $fileName

Write-Host "Các bước kịch bản: $($steps.Count). Bắt đầu ghi trong 3 giây; mở sẵn app ở màn đầu demo."
Start-Sleep -Seconds 3
& $adbCommand.Source @adbArgs shell screenrecord --time-limit $DurationSec $remotePath
if ($LASTEXITCODE -ne 0) {
    throw 'ADB screenrecord không hoàn tất; kiểm tra thiết bị và dung lượng.'
}
& $adbCommand.Source @adbArgs pull $remotePath $localPath
if ($LASTEXITCODE -ne 0) {
    throw "Không tải được video từ thiết bị. File tạm ở $remotePath"
}
& $adbCommand.Source @adbArgs shell rm $remotePath
Write-Host "Đã lưu video: $localPath"
