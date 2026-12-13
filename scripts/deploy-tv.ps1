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
}
if ($failed) { exit 1 }
