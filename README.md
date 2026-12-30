# TIGGER का टीवी (`TiggerKaTV`)

A lightweight, ad-free, Apple TV–smooth native Android TV launcher built specifically for **Amazon Fire TV Stick 4K (1st Gen, `mantis` / Fire OS 6.7.1.1)** — zero telemetry, zero bloat, zero watermarks, zero paywalls.

## Features
- **Custom bilingual header:** `TIGGER` in **Monocraft** + `का टीवी` in **Noto Sans Devanagari Bold**
- **13 custom studio pixel-art TV banners** bundled directly inside the APK (`Prime Video`, `Netflix`, `YouTube`, `JioHotstar`, `Apple TV`, `Disney+`, `Spotify`, `JioCinema`, `SonyLIV`, `ZEE5`, `Plex`, `aha`, `Sun NXT`)
- **4 borderless archival pixel wallpapers** switchable live with the **`BG:`** pill or the remote **Menu** button (`CREAM`, `DARK`, `MONO BLK`, `MONO WHT`)
- **Smooth Apple TV–style focus zoom** (`1.11×` scale, `170ms` decelerate interpolator)
- **Auto-discovers extra TV & sideloaded apps** (e.g. `EPIC ON`, `TikTok`, `Downloader`) in the **More Apps** grid
- **Tiny footprint** — zero external libraries, zero network permissions, zero ads

## Build from source
Requires JDK 17 + Android SDK `platforms;android-25` and `build-tools;30.0.3` (configured automatically via `build_apk.sh`):

```bash
bash build_apk.sh
```

## Install via ADB (USB or Wi-Fi)
```bash
adb install -r TiggerKaTV.apk
```
