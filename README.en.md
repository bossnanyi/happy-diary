# Happy Diary · 快乐日记

[中文](README.md)

A **local-first, ad-free, account-free** Android habit tracker and shift-work calendar, built with Kotlin + Jetpack Compose + Material 3. Fresh mint-green design with dark mode and optional Material You dynamic color.

It started as the author's personal tool: daily habit check-ins plus automatic shift calculation on a "four weeks day shift / four weeks night shift" rotation. Current version: **v4.1**. Version 4.0 was a full rewrite inspired by open-source habit apps such as Loop Habit Tracker, Habo, and Grit (design ideas only, no copied code).

## Features

| Screen | Highlights |
| --- | --- |
| **Today** | Week strip for back-filling entries, daily progress ring, check-in streak, current shift and next shift change; count / toggle / note habit cards that save instantly |
| **Calendar** | Swipe between months, shift-colored days, check-in and record markers, monthly summary, full-year shift overview, edit any selected day |
| **Stats** | Current and best streaks, 12-week heatmap, week / month / year trends, 24-hour activity distribution, per-habit completion rate and streaks |
| **Settings** | Theme (system / light / dark), dynamic color, shift start/end date pickers, local backup & restore, JSON / CSV import & export, WebDAV backup |

## Highlights

- **Local-first**: data lives in local JSON files only. No accounts, no ads, no analytics SDKs. The only permission is `INTERNET`, used solely for the WebDAV backup you configure
- **Shift calculation**: anchored to a start date, four weeks of day shifts alternate with four weeks of night shifts, indefinitely in both directions
- **Reliable storage**: atomic writes with backup copies; a corrupted file never silently wipes your data. Restores are validated, confirmed, and snapshotted first
- **WebDAV backup**: works with standard WebDAV services (e.g. Nutstore); the password is encrypted with Android KeyStore AES-GCM
- **Modern UI**: Material 3, adaptive navigation (bottom bar on phones, rail on large screens), large touch targets, accessibility semantics

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Single Activity + single ViewModel + StateFlow
- Local JSON storage (Gson), no database
- minSdk 26 / targetSdk 36 / compileSdk 36
- Unit tests cover the core logic (shift calculation, stats, backup codec)

## Building

Requires JDK 17 and the Android SDK (platform 36, build-tools 36).

```bash
# The Gradle wrapper jar (a binary) is not included in this repo; generate it first:
gradle wrapper --gradle-version 9.1.0
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Or simply open the project in Android Studio.

> Note: the launcher icon in this repo is the vector leaf icon; the illustrated icon from the author's personal build is not included.

## Data & privacy

- Habits, records, and check-ins are stored in the app-private `happy_data/` directory
- WebDAV credentials are encrypted and excluded from Android Auto Backup
- Exports go through the system file picker to a location you choose

## Changelog

- **v4.1** (2026-12-26): Fixed WebDAV backup failing with HTTP 403 (folder creation no longer sends MKCOL to the server's built-in path such as Nutstore's `/dav`; only 401 is treated as a wrong password); fixed release builds (disabled AGP 9 resource optimizations that produced empty APKs on ARM); fixed backup-rules lint errors. Data format fully compatible with earlier versions.
- **v4.0**: Full rewrite — Today screen, dark mode / dynamic color, adaptive navigation, instant saving, habit editing & sorting, stats heatmap, hardened storage, reworked WebDAV with encrypted password, unit tests.

## License

[MIT](LICENSE)
