# Safe deploy to both TVs: installs over the existing app so ALL user settings and data are kept.
# Never uninstalls or clears data. If an install fails (eg signature mismatch), it stops and reports instead.
#   ./scripts/deploy-tv.ps1 -Flavor music   # GigVault
#   ./scripts/deploy-tv.ps1 -Flavor stash   # Stashoid
param([ValidateSet('music', 'stash')][string]$Flavor = 'music')
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$pkg = if ($Flavor -eq 'music') { 'com.github.damontecres.stashapp.music.debug' } else { 'com.github.damontecres.stashapp.debug' }
$apk = Get-ChildItem "$root\app\build\outputs\apk\$Flavor\sideBySide\*-armeabi-v7a.apk" | Sort-Object LastWriteTime | Select-Object -Last 1
if (-not $apk) { throw "No $Flavor sideBySide armeabi-v7a APK found - build :app:assemble$((Get-Culture).TextInfo.ToTitleCase($Flavor))SideBySide first" }
# Refuse to install the wrong flavor's APK (e.g. GigVault over Stashoid)
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { $env:ANDROID_SDK_ROOT }
$aapt = Get-ChildItem "$sdk\build-tools\*\aapt.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
if ($aapt) {
    $badging = & $aapt.FullName dump badging $apk.FullName 2>$null | Select-Object -First 1
    if ($badging -match "^package: name='([^']+)'") {
        $apkPkg = $Matches[1]
        if ($apkPkg -ne $pkg) { throw "APK $($apk.Name) has package $apkPkg but flavor '$Flavor' expects $pkg - refusing to install" }
        Write-Host "APK package: $apkPkg"
    } else {
        throw "Could not read the package id from $($apk.Name)"
    }
} else {
    Write-Warning "aapt not found under $sdk; skipping the APK package id check"
}
adb connect 192.168.1.134:5555 | Out-Null
$targets = @('192.168.1.134:5555') + @(adb devices | Select-String '_adb-tls-connect' | ForEach-Object { ($_ -split '\s+')[0] } | Select-Object -First 1)
$failed = $false
foreach ($t in $targets | Where-Object { $_ }) {
    Write-Host "== $t : $($apk.Name)"
    $out = adb -s $t install -r $apk.FullName 2>&1 | Out-String
    Write-Host $out.Trim()
    if ($out -notmatch 'Success') {
        Write-Warning "Install failed on $t. NOT uninstalling (that would wipe the user's settings). Ask the user first."
        $failed = $true
        continue
    }
    adb -s $t shell am force-stop $pkg
    adb -s $t shell cmd package compile -m speed-profile -f $pkg | Out-Null
    adb -s $t shell "dumpsys package $pkg | grep -m2 -E 'versionName|versionCode'"
}
if ($failed) { exit 1 }
