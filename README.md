# TIGGER का टीवी (`TiggerKaTV`)

![TIGGER का टीवी Home Screen](docs/home_cream.png)

A lightweight, ad-free, Apple TV–smooth native Android TV launcher built specifically for **Amazon Fire TV Stick 4K (1st Gen, `mantis` / Fire OS 6.7.1.1)** — zero telemetry, zero bloat, zero watermarks, zero paywalls.

## Screenshots

| **Frosted Bokeh Scroll (Cream)** | **Dark Theme + Tinted Icons** |
| :---: | :---: |
| ![Frosted Scroll](docs/home_blur.png) | ![Dark Theme](docs/home_dark.png) |

| **Boot Splash Screen** | **Control Center — Appearance** |
| :---: | :---: |
| ![Boot Splash](docs/boot_splash.png) | ![Appearance](docs/settings_appearance.png) |

| **In-App Wi-Fi Scanner & Connect** | **In-App Bluetooth Manager** |
| :---: | :---: |
| ![Wi-Fi](docs/settings_wifi.png) | ![Bluetooth](docs/settings_bluetooth.png) |

| **Live Display & Motion Toggles** |
| :---: |
| ![Display & FX](docs/settings_display.png) |

## Features
- **Custom bilingual header:** `TIGGER` in **Monocraft** + `का टीवी` in **Noto Sans Devanagari Bold**
- **13 custom studio pixel-art TV banners** bundled directly inside the APK (`Prime Video`, `Netflix`, `YouTube`, `JioHotstar`, `Apple TV`, `Disney+`, `Spotify`, `JioCinema`, `SonyLIV`, `ZEE5`, `Plex`, `aha`, `Sun NXT`)
- **4 borderless archival pixel wallpapers** switchable live (`CREAM`, `DARK`, `MONO BLK`, `MONO WHT`) with per-theme icon color tints & gentle frosted bokeh scroll blur
- **7-tab full-screen Control Center** (zero popups, focus preserved on every toggle):
  - `APPEARANCE` · `DISPLAY & FX` · `NETWORK` (live scan + inline password connect) · `BLUETOOTH` (auto-heal protected ON for Fire TV Remote) · `APPS` · `SYSTEM` · `POWER` (OLED black standby)
- **Fire TV Remote shortcuts:** Menu (cycle theme), Play/Pause (Control Center), Rewind (Sleep), Fast Forward (Power), Search/Info (Apps)
- **Tiny footprint** — `3.7 MB` signed APK, zero external libraries, zero ads

## Build from source
Requires JDK 17 + Android SDK `platforms;android-25` and `build-tools;30.0.3`:

```bash
bash build_apk.sh
```

## Install via ADB (USB or Wi-Fi)
```bash
adb install -r TiggerKaTV.apk
adb shell pm grant com.ryan.tiggerkatv android.permission.ACCESS_COARSE_LOCATION
```
