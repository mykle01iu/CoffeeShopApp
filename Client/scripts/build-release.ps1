param(
    [string]$BaseUrl = 'http://10.0.2.2:8080/api/',
    [switch]$SkipTests
)
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$clientDir = Join-Path $repoRoot 'Client'
$gradle = Join-Path $repoRoot 'gradlew.bat'
$releaseVars = @('MOCMIEN_KEYSTORE','MOCMIEN_KEYSTORE_PASSWORD','MOCMIEN_KEY_ALIAS','MOCMIEN_KEY_PASSWORD')
$missing = @($releaseVars | Where-Object { -not [Environment]::GetEnvironmentVariable($_) })
if ($missing.Count -gt 0 -or -not (Test-Path -LiteralPath $env:MOCMIEN_KEYSTORE -PathType Leaf)) {
    Write-Error "Release signing setup is missing. Set all MOCMIEN_* variables and verify the keystore path; see Client/docs/RELEASE.md."
}
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio4\jbr' }
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
if (-not (Test-Path -LiteralPath $java)) { throw "java.exe not found: $java" }
if (-not (Test-Path -LiteralPath $gradle)) { throw "gradlew.bat not found: $gradle" }
$versionLine = Select-String -Path (Join-Path $clientDir 'build.gradle') -Pattern "versionName\s+'([^']+)'" | Select-Object -First 1
if ($versionLine -notmatch "versionName\s+'([^']+)'") { throw 'Could not read versionName from Client/build.gradle' }
$version = $matches[1]
$tasks = @(); if (-not $SkipTests) { $tasks += ':client:testDebugUnitTest' }; $tasks += ':client:assembleDebug'; $tasks += ':client:assembleRelease'
$gradleArgs = @($tasks) + @("-PclientBaseUrl=$BaseUrl")
Push-Location $repoRoot
try {
    & $gradle @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed with exit code $LASTEXITCODE" }
} finally { Pop-Location }
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$signer = Get-ChildItem -Path (Join-Path $sdk 'build-tools') -Filter apksigner.bat -Recurse -ErrorAction SilentlyContinue | Sort-Object { [version]$_.Directory.Name } -Descending | Select-Object -First 1
if (-not $signer) { throw 'apksigner.bat not found in Android SDK build-tools.' }
$releaseApk = Join-Path $clientDir 'build\outputs\apk\release\client-release.apk'
if (-not (Test-Path -LiteralPath $releaseApk)) { throw "Release APK not found: $releaseApk" }
& $signer.FullName verify --print-certs $releaseApk
if ($LASTEXITCODE -ne 0) { throw 'apksigner verification failed.' }
$dist = Join-Path $clientDir 'dist'; New-Item -ItemType Directory -Force -Path $dist | Out-Null
$debugOut = Join-Path $dist "MocMien-Client-$version-debug.apk"
$releaseOut = Join-Path $dist "MocMien-Client-$version-release.apk"
Copy-Item (Join-Path $clientDir 'build\outputs\apk\debug\client-debug.apk') $debugOut -Force
Copy-Item $releaseApk $releaseOut -Force
$aapt = Get-ChildItem -Path (Join-Path $sdk 'build-tools') -Filter aapt.exe -Recurse -ErrorAction SilentlyContinue | Sort-Object { [version]$_.Directory.Name } -Descending | Select-Object -First 1
function Get-Package([string]$apk) { if ($aapt) { $line = & $aapt.FullName dump badging $apk | Select-String '^package:' | Select-Object -First 1; if ($line -match "name='([^']+)'") { return $matches[1] } }; return 'unknown' }
$commit = (& git -C $repoRoot rev-parse --short HEAD).Trim(); if ($LASTEXITCODE -ne 0) { $commit = 'unknown' }
$items = @($debugOut,$releaseOut) | ForEach-Object { $f=Get-Item $_; $hash=(Get-FileHash -LiteralPath $_ -Algorithm SHA256).Hash; "$($f.Name): package=$(Get-Package $_); size=$($f.Length) bytes; SHA-256=$hash" }
$info = @("Build time: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')", "Commit: $commit", "Version: $version (code 1)", "BASE_URL: $BaseUrl") + $items
Set-Content -LiteralPath (Join-Path $dist 'BUILD_INFO.txt') -Value $info -Encoding UTF8
Write-Host "DEBUG APK: $debugOut`nRELEASE APK: $releaseOut`nBASE_URL: $BaseUrl"
