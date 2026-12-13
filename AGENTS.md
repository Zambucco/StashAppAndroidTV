# StashAppAndroidTV (Stashoid) — Workspace Instructions

## 1. Build & APK Rules
- **Two separate app flavors** share the same codebase and engines (`flavorDimensions += "edition"`):
  - **Stashoid** (`stash` flavor, `com.github.damontecres.stashapp.debug`): build `:app:assembleStashSideBySide` → `app/build/outputs/apk/stash/sideBySide/Stashoid-sideBySide-*.apk`
  - **GigVault** (`music` flavor, `com.github.damontecres.stashapp.music.debug`, Music & Events mode ON by default): build `:app:assembleMusicSideBySide` → `app/build/outputs/apk/music/sideBySide/GigVault-sideBySide-*.apk`
- **Never** install `assemble*Debug` on the TVs (debug builds skip R8/Compose optimization and feel sluggish on TV hardware).
- Run `./gradlew.bat :app:testStashDebugUnitTest` before/after code changes to verify unit tests pass.

## 2. Target Devices & ADB Push Workflow
> **NEVER wipe the user's settings.** Do not run `adb uninstall`, `pm uninstall`, `pm clear`, `install` without `-r`, or anything else that deletes app data, and never change, reset or "migrate" a user setting (e.g. Playback finished behavior) unless the task is specifically about that setting. If `install -r` fails (signature mismatch, downgrade, etc.), STOP and ask the user — do not uninstall to work around it. Prefer `./scripts/deploy-tv.ps1 -Flavor music|stash`, which enforces this.

Push to **both** devices whenever deploying an APK, without asking for device/package/port info:

1. **Homatics Box R 4K Plus** (Amlogic S905X4-K, 4 GB RAM, hardware AV1 + HEVC 10-bit 4K@60)
   - ADB target: `192.168.1.134:5555` (`adb connect 192.168.1.134:5555`)
   - **ABI note**: despite the 64-bit SoC, this box reports `ro.product.cpu.abilist = armeabi-v7a,armeabi`, so `arm64-v8a`-only APKs fail with `INSTALL_FAILED_NO_MATCHING_ABIS`. Install the universal/`armeabi-v7a` side-by-side APK.
2. **Chromecast with Google TV 4K** (`armeabi-v7a` 32-bit OS, Amlogic S905D3, no hardware AV1 decode)
   - IP: `192.168.1.38`
   - Uses Wireless Debugging (dynamic TLS port). Use `adb mdns services` / `adb devices` to get its active target (e.g. `adb-08151HFDD06SWM-kqouEp._adb-tls-connect._tcp`).

**Standard deploy commands per device** (`$pkg = "com.github.damontecres.stashapp.debug"`):
```powershell
adb -s <target> install -r <sideBySide-apk>
adb -s <target> shell am force-stop com.github.damontecres.stashapp.debug
adb -s <target> shell cmd package compile -m speed-profile -f com.github.damontecres.stashapp.debug
adb -s <target> shell "dumpsys package com.github.damontecres.stashapp.debug | grep -m2 -E 'versionCode|lastUpdateTime'"
```

## 3. Stash Servers (Tower Unraid NAS — `192.168.1.172`)
- **Stash 1 (Main / Adult Library)**
  - URL: `http://192.168.1.172:9999`
  - Auth: API key (from Stash 1 → Settings → Security; do not commit keys to git)
  - Staging paths: `/data/videos/(NEW)`, `/data/galleries/(NEW)`
  - `Music & Events mode`: **OFF**
- **Stash 2 (Music, Gigs & Festivals Library)**
  - URL: `http://192.168.1.172:10000`
  - Auth: **None** (no credentials, no API key)
  - `Music & Events mode`: **ON** (**Settings → Server & Security → Library mode → Music & Events mode**), PIN skipped
  - **Strict rule**: When `Music & Events mode` is on (`LocalMusicEventsMode.current` / `serverPreferences.musicEventsMode`), **no adult/porn/JAV/StashDB/PornDB/TheNude sources or tools** may appear. Tagging/scraping must only use music, gig, and festival sources (e.g., MusicBrainz, Setlist.fm, Discogs, Bandcamp, Last.fm, Spotify, AllMusic, TMDB, Wikipedia, YouTube/yt-dlp).
   - **Band features** (no schema changes; a band is a normal `Performer`):
     - `util/BandLineup.kt` derives a band's line-up from the performers it is co-credited with (at least 50% of up to 300 sampled performances, at least 2 appearances) and caches it only in `PerformerDetailsViewModel.lineup` — it never writes to the server.
     - `util/BandTags.kt` plus the per-server pref `serverPreferences.bandTagName` (`StashPreference.BandTag`, blank = disabled) power the opt-in **Bands** drawer tab (`DrawerPage.BandPage`, `SidebarTab.BANDS`), visible only in Music & Events mode with a band tag configured.
     - Stash 2 currently has no `Band` tag (all 38 performers *are* bands), so the Bands tab is disabled there unless a tag is created and its name entered in Settings.

