# Deen Space

![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-1F2937?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Release](https://img.shields.io/github/v/release/linux070/deen-space-app-?style=flat-square&color=8A661C)

A lightweight, ad-free Android app for reading the Holy Qur'an, streaming and caching Surah audio offline, tracking daily adhkar, reading categorized duas, and counting tasbih.

Built with Kotlin, Jetpack Compose, and Material 3. No ads, no user accounts, no analytics SDKs, and no location tracking.

---

## Download

Get the latest APK from [**GitHub Releases**](https://github.com/linux070/deen-space-app-/releases/latest):

1. Open [**Releases**](https://github.com/linux070/deen-space-app-/releases/latest) on your Android device (Android 7.0 or newer).
2. Download **`Deen-Space-v*.apk`** from **Assets**.
3. Open the downloaded file and confirm installation if prompted.

### In-App Updates

When you're online, Deen Space automatically checks for newer releases:

- If a new update is out, a small card appears on the Home screen with **Update Now** and **Later**.
- Tapping **Later** hides the card for that version, and you can still update anytime under **Settings → Check for updates**.
- Tapping **Check for updates** opens a simple pop-up inside the app where you can see what's new, download the update with live progress, and save the APK to install.

---

## Features

| Module | Highlights |
| --- | --- |
| **Qur'an Reader** | All 114 Surahs, Meccan/Medinan filters, Mushaf view toggle, ayah bookmarks, translation & transliteration toggles, and **automatic last-read tracking**. |
| **Recitation Audio** | Full-screen player & collapsible mini-player, multiple reciters, fallback CDN sources, and persistent per-Surah or full-Qur'an offline caching. |
| **Daily Guidance** | Daily prayer & adhkar checklist with haptic feedback and date-scoped progress. |
| **Duas** | Categorized supplications, swipeable card pager & list views, favorites, copy/share, and per-dua repetition counters with reset and persistence. |
| **Tasbih** | Minimal haptic counter with target laps, totals, and custom dhikr presets. |
| **Reference** | 99 Names of Allah (*Asma ul-Husna*) and a Hijri calendar with `-2` to `+2` day moon-sighting correction. |
| **Appearance** | Light, Sepia, and Dark themes, 5 UI fonts, 3 Arabic scripts, and adjustable sizes and line spacing. |

---

## Permissions & Security

Deen Space requests only two install-time permissions:

- `INTERNET` — For streaming and caching Surah audio and checking for app updates.
- `VIBRATE` — For optional haptic feedback when counting Tasbih and Duas.

All connections use secure HTTPS only, updates only come from this GitHub repository, and downloaded audio stays private on your device. See [**SECURITY.md**](./SECURITY.md) to report a security issue.

---

## Issues & Contributions

Bug reports, translation fixes, and device display issues are welcome via [**GitHub Issues**](https://github.com/linux070/deen-space-app-/issues). Please include your Android version, phone model, and steps to reproduce.
