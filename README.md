# Deen Space

![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-1F2937?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Release](https://img.shields.io/github/v/release/linux070/deen-space-app?style=flat-square&color=8A661C)

A lightweight, ad-free Android app for reading the Holy Qur'an, streaming and caching Surah audio offline, tracking daily adhkar, reading categorized duas, and counting tasbih.

Built with Kotlin, Jetpack Compose, and Material 3. No ads, no user accounts, no analytics SDKs, and no location tracking.

---

## Download

Get the latest signed APK from [**GitHub Releases**](https://github.com/linux070/deen-space-app/releases/latest):

1. Open [**Releases**](https://github.com/linux070/deen-space-app/releases/latest) on your Android device (Android 7.0 / API 24 or newer).
2. Download **`Deen-Space-v*.apk`** from **Assets**.
3. Open the file and confirm installation if prompted.

### In-App Updates
When online, Deen Space queries the public GitHub Releases API for newer versions:
- If a newer tag is published, a dismissible card appears on the Home screen with **Update Now** and **Later**.
- Tapping **Later** suppresses the Home prompt for that version while keeping the update badge available under **Settings → Check for updates**.
- APK updates stream over HTTPS directly inside the app with live progress and automatic **SHA-256 verification** against the release checksum before saving to device storage.

---

## Features

| Module | Highlights |
| --- | --- |
| **Qur'an Reader** | All 114 Surahs, Meccan/Medinan filters, Mushaf view toggle, ayah bookmarks, translation & transliteration toggles, and automatic last-read tracking. |
| **Recitation Audio** | Full-screen player & collapsible mini-player, multiple reciters, fallback CDN sources, and persistent per-Surah or full-Qur'an offline caching. |
| **Daily Guidance** | Daily prayer & adhkar checklist with haptic feedback and date-scoped progress. |
| **Duas** | Categorized supplications, swipeable card pager & list views, favorites, copy/share, and per-dua repetition counters with reset and persistence. |
| **Tasbih** | Minimal haptic counter with target laps, totals, and custom dhikr presets. |
| **Reference** | 99 Names of Allah (*Asma ul-Husna*) and a Hijri calendar with `-2` to `+2` day moon-sighting correction. |
| **Appearance** | Light, Sepia, and Dark themes, 5 UI fonts, 3 Arabic scripts (*Amiri*, *Scheherazade*, *Noto Naskh*), and adjustable sizes & line spacing. |

---

## Architecture & Tech Stack

- **Pattern:** MVVM (`ViewModel` + `StateFlow` / unidirectional state flow) with repository abstraction.
- **UI:** Jetpack Compose, Material 3, custom `DeenTheme` design tokens (`Light` / `Sepia` / `Dark`), bundled Google Fonts (no runtime font fetching).
- **Concurrency & Networking:** Kotlin Coroutines, OkHttp (HTTPS-only audio caching & GitHub Releases updater), Retrofit/Moshi.
- **Persistence:** `SharedPreferences` for lightweight preferences/progress (`deen_space_prefs.xml`) and app-private file storage (`filesDir/offline_audio/`) for cached audio.
- **CI/CD:** GitHub Actions (`.github/workflows/build-apk.yml`) builds, checksums (`SHA-256`), archives, and publishes each APK release automatically on push to `main`.

### Project Layout

```text
app/src/main/java/com/example/
├── audio/           # Verse-level and full-Surah audio streaming & offline caching
├── data/
│   ├── model/       # Immutable domain models (Surah, Dua, AllahName, TasbihPreset)
│   ├── repository/  # Bundled datasets & user preferences persistence
│   ├── update/      # GitHub Releases updater with host allowlist & SHA-256 verification
│   └── util/        # Hijri calendar conversion helpers
├── ui/
│   ├── components/  # Shared Compose components, top bars, cards & update sheet
│   ├── screens/     # Home, Qur'an, Player, NowPlaying, Duas, Tasbih, Calendar, Settings
│   ├── theme/       # Color palettes, bundled typography & DeenSpaceTheme
│   └── viewmodel/   # Central app state and navigation backstack (DeenViewModel)
└── MainActivity.kt  # Edge-to-edge host, splash & onboarding flow
```

---

## Build from Source

**Prerequisites:** JDK 21 (JDK 17 minimum), Android SDK 37 (`platforms;android-37.0`, `build-tools;37.0.0`).

```bash
git clone https://github.com/linux070/deen-space-app.git
cd deen-space-app

# Prepare debug keystore if not already present
tr -d ' \t\r\n' < debug.keystore.base64 | base64 -d > debug.keystore

# Build debug APK
./gradlew :app:assembleDebug

# Run JVM / Robolectric test suite
./gradlew :app:testDebugUnitTest
```

Output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Permissions & Security

Deen Space requests only two install-time permissions:

- `INTERNET` — Surah/ayah audio streaming, offline caching, and GitHub Releases update checks.
- `VIBRATE` — Optional haptic feedback for Tasbih and Dua counting.

All network traffic enforces HTTPS via `network_security_config.xml` (`usesCleartextTraffic="false"`), update downloads are restricted to trusted GitHub HTTPS hosts with path confinement and SHA-256 verification, and cloud backups exclude cached update binaries and downloaded audio. See [**SECURITY.md**](./SECURITY.md) for reporting vulnerabilities.

---

## Verify Release Integrity

Each release publishes a `SHA-256` digest in its notes. Compare a downloaded APK locally with:

```bash
sha256sum Deen-Space-v*.apk
```

---

## Versioning

- `versionName` follows semantic versioning displayed to users (`1.1`, `1.2`, ...).
- `versionCode` increments monotonically on every release so upgrades install cleanly over previous builds.

## Issues & Contributions

Bug reports, translation fixes, and device-specific display reports are welcome via [**GitHub Issues**](https://github.com/linux070/deen-space-app/issues). Please include your Android version, device model, and steps to reproduce.
