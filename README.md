# Stocks TV

A lightweight, OLED-friendly stock watchlist and charting app built natively for **Google TV / Android TV** using Kotlin and Jetpack Compose for TV (`androidx.tv:tv-material`).

No accounts, no API keys, no wake locks — just fast 10-foot D-pad navigation over live Yahoo Finance data.

![Stocks TV Dashboard](screenshots/dashboard.png)

## Features

- **Watchlist Dashboard:** 4-column card grid with current price, dollar & percentage change, and live 1D mini sparklines, paired with a top market indices strip (`S&P 500`, `Dow`, `Nasdaq`, `Russell`). Auto-refreshes every 60 seconds while in the foreground.
- **D-Pad Stock Search:** Look up stocks, ETFs, and indices by company name or ticker symbol via Yahoo Finance search, view quotes, or add/remove them from your persistent local watchlist (stored with Jetpack DataStore).
- **Interactive Detail View:** Custom Compose `Canvas` price history chart with D-pad-selectable time ranges (`1D`, `5D`, `1M`, `6M`, `YTD`, `1Y`, `5Y`), Day and 52-Week range bars, Open, Prev Close, and Volume.
- **OLED-Safe Design:** Pure `#000000` black canvas, muted dark-gray surfaces, low-saturation green/red accents, high-contrast D-pad focus rings, and native Android TV sleep/screensaver behavior.

<p float="left">
  <img src="screenshots/detail-1d.png" width="49%" alt="Stock Detail 1D Chart" />
  <img src="screenshots/detail-1m.png" width="49%" alt="Stock Detail 1M Chart" />
</p>

## Requirements

- Android SDK (`compileSdk 36`, `minSdk 24`)
- JDK 17+ (tested on JDK 25 with Gradle 9.9.2)
- An Android TV / Google TV device (or TV emulator) with ADB debugging enabled

## Build & Install

### Install a Prebuilt Release APK

Download the latest `stocks-tv-v*.apk` from [GitHub Releases](https://github.com/NiltonVolpato/stocks-tv/releases) and sideload it over ADB:

```bash
adb install -r stocks-tv-v1.0.0.apk
```

### Build from Source

```bash
# Build debug APK and run unit tests
./gradlew assembleDebug testDebugUnitTest

# Build signed release APK (requires keystore.properties or RELEASE_KEYSTORE_* env vars)
./gradlew assembleRelease

# Install on a connected Google TV / Android TV device
adb install -r app/build/outputs/apk/release/app-release.apk

# Launch directly from ADB
adb shell am start -n to.volpa.stockstv/.MainActivity
```

### Publishing a GitHub Release

Pushing a version tag triggers [release.yml](.github/workflows/release.yml), which runs unit tests, builds a signed R8-minified APK, and attaches the APK + SHA-256 checksum to a GitHub Release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Once installed, **Stocks TV** appears natively in the Google TV apps launcher via `LEANBACK_LAUNCHER`.

## Project Structure

- `to.volpa.stockstv.data.remote` — OkHttp + Kotlinx Serialization client for Yahoo Finance search and chart endpoints with `query1` → `query2` fallback and null-safe parsing.
- `to.volpa.stockstv.data.local` — Jetpack DataStore Preferences persistence for the user's ordered watchlist.
- `to.volpa.stockstv.ui` — OLED theme, custom `Canvas` sparkline/history charts, and Dashboard, Search, and Detail screens.
