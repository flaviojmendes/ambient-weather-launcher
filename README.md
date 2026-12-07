# Ambient Weather Launcher

An atmospheric Android home screen launcher and live wallpaper powered by real-time weather telemetry, AI scenic backdrops, spatial glass parallax, and built-in GitHub Releases OTA updates.

## Highlights

- **Dynamic Atmosphere & Time-Scrub Sky**: Real-time weather particle canvas (rain, snow, storms, starfields, sun glare) with interactive 24-hour sky time scrubbing and hybrid AI scenic backdrops.
- **Spatial Glass Parallax & Raindrops**: Landscape-remapped, dual-baselined tilt parallax with GPU-phase depth separation and animated glass raindrops during rain.
- **Universal Spotlight & Smart Drawer**: Instant app, widget, math, and clipboard search plus a customizable spatial app drawer and macOS-style floating dock.
- **Live Activities Capsule & Widgets**: Custom top status bar with live media/timer/calendar capsules, interactive weather & calendar widgets, Gmail inbox widget, hardware sensor mini-widgets, and theme-matched Android AppWidgets.
- **Battery-First Architecture**: Adaptive GPU frame pacing (0 fps when idle/covered/paused), lifecycle-gated sensors and network polling, and minute-aligned clock ticking.
- **In-App OTA Updates**: Checks GitHub Releases directly from **Settings → App Updates (OTA)**, downloads signed APKs into app-private cache, verifies archive integrity, and triggers Android's native installer.

## Download & Install

1. Download the latest `ambient-weather-launcher-v*-release.apk` from [GitHub Releases](https://github.com/flaviojmendes/ambient-weather-launcher/releases/latest).
2. Install it on your Android phone or tablet (Android 8.0+ / API 26+).
3. Open **Settings** inside the launcher to optionally add your own **OpenWeatherMap** and/or **OpenAI** API keys (stored locally on-device via DataStore and preserved across OTA updates).

## OTA Updates

- Inside the launcher, open **Settings → App Updates (OTA)** to check for new versions, view release notes, and install updates in place.
- To publish a new OTA release automatically via GitHub Actions:
  ```bash
  git tag v1.0.1
  git push origin v1.0.1
  ```
  The `.github/workflows/release-apk.yml` workflow runs unit tests, builds and signs the release APK with your configured release keystore secrets, and attaches it to the new GitHub Release—making it immediately available in-app via OTA.

## Local Development

Create a gitignored `local.properties` file in the project root:

```properties
sdk.dir=/path/to/Android/sdk
OPENWEATHER_API_KEY=your_optional_dev_key
OPENAI_API_KEY=your_optional_dev_key
```

> Release builds never embed keys from `local.properties` into `BuildConfig`.

Run unit tests and build:

```bash
./gradlew testDebugUnitTest assembleDebug
```
