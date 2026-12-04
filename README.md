<div align="center">

# YuriMusic

**An open-source Android music & music-video player powered by YouTube Music InnerTube & Media3 ExoPlayer, styled with a Neo-Brutalist Manga Zine aesthetic.**

*Inspired by "Kininatteru Hito ga Otoko ja Nakatta" (Green Yuri).*

[![Build](https://github.com/myzert/YuriMusic/actions/workflows/ci.yml/badge.svg)](https://github.com/myzert/YuriMusic/actions/workflows/ci.yml)
[![Release](https://github.com/myzert/YuriMusic/actions/workflows/release.yml/badge.svg)](https://github.com/myzert/YuriMusic/actions/workflows/release.yml)
[![Latest Release](https://img.shields.io/github/v/release/myzert/YuriMusic?color=8AE800&label=Release)](https://github.com/myzert/YuriMusic/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-8AE800.svg)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-8AE800.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-7F52FF.svg)](https://kotlinlang.org)

</div>

---

## Overview

**YuriMusic** is a native Android application built with **Jetpack Compose** and **Media3 ExoPlayer** that delivers ad-free YouTube Music streaming, seamless music video switching, real-time synced & translated lyrics, playlist importing, and deep visual customization in a bold Neo-Brutalist Manga Zine UI.

---

## Features

### YouTube Music Engine
- **Personalized Home Feed**: **For You**, **Quick Picks**, **Official Artist Channels**, and **Mood Mixes**.
- **Smart Queue & Autoplay**: Official YouTube Music **Up Next / Autoplay Radio** (`RDAMVM`) queue algorithm.
- **Universal Search**: Search across **All, Songs, Videos, Artists, Playlists, and Albums** with live suggestions.
- **Official Artist Channels**: Full artist profile pages featuring backdrop banner, subscriber count, **All Songs**, **Music Videos**, and **Albums**.

### Audio & Music Video Playback
- **Seamless `MUSIC | VIDEO` Switcher**: Automatically appears when a Music Video is available, with Fullscreen Video mode.
- **3D Spinning Vinyl Disc**: Animated turntable with pivoting tonearm or **Static Album Cover** (configurable in Settings).
- **Quality Controls**: Configurable **Audio Quality** (`High`, `Medium`, `Data Saver`) and **Video Quality** (`1080p`, `720p`, `480p`, `360p`).
- **Audio Effects & Utilities**: **Nightcore / Slowed+Reverb** pitch & speed controls, **A-B Loop**, **5-Band Equalizer + Bass Boost**, and **Sleep Timer**.

### Synced Lyrics & Multi-Language Translation
- **Two Synced Modes**:
  - **Per Minute**: Timestamped lyrics list with Tap-to-Seek.
  - **Karaoke**: Animated live-singing focus with progress bar.
- **In-Place Translate & Romaji**: Full Kanji + Kana **Romaji** conversion and multi-language translation (**ID, EN, JA, KO, ES, ZH, FR, DE, AR, TH**).

### Playlists, Importer & Deep Links
- **Cross-Platform Importer**: Import playlists from **YouTube, YouTube Music, Spotify, and Deezer** (up to 8,000 tracks).
- **Custom Playlists**: Custom cover image (Gallery or URL), in-playlist search filter, and Shuffle Play.
- **Deep Link & Share Sheet**: Open YouTube, YouTube Music, Spotify, and Deezer links directly in YuriMusic.

### Customization & Home Widget
- **Theme Modes**: **Dark Mode** & **Light Manga Zine Mode** with **100% Custom Accent Color** (presets or custom `#RRGGBB` hex).
- **Launcher Icon Switcher**: Switch between app launcher icons directly from Settings.
- **Android Home Screen Widget**: Quick Play/Pause, Next, and Previous controls right from your home screen.

---

## Tech Stack

| Category | Technology |
| :--- | :--- |
| **Language** | Kotlin 1.9.22 (JVM 17) |
| **UI Framework** | Jetpack Compose + Material 3 |
| **Media Engine** | AndroidX Media3 (ExoPlayer, UI, MediaSession) |
| **Stream Extraction** | NewPipeExtractor (`v0.27.1`) |
| **Networking & Images** | OkHttp `4.12.0`, Coil Compose `2.6.0` |
| **Min / Target SDK** | Android 10 (API 29) / Android 16 (API 36) |

---

## Project Structure

```text
app/src/main/java/com/yurimusic/
├── MainActivity.kt
├── YuriMusicApp.kt
├── data/
│   ├── api/            # YouTube Music InnerTube, NewPipeDownloader, Lyrics & Playlist Importer
│   ├── local/          # LocalLibraryStore
│   └── model/          # Data models
├── player/             # YuriMediaService (Media3 background playback)
├── ui/
│   ├── components/     # Neo-Brutalist UI components
│   ├── screens/        # Home, Search, Playlist, ArtistProfile, FullPlayer, Settings, Onboarding
│   ├── theme/          # YuriTheme
│   └── viewmodel/      # MainViewModel
└── widget/             # YuriMusicWidgetProvider (Home screen widget)
```

---

## Building from Source

### Prerequisites
- **JDK 17**
- **Android SDK** (API 36)

### Local Build

```bash
# Clone the repository
git clone https://github.com/myzert/YuriMusic.git
cd YuriMusic

# Build Debug APK
./gradlew assembleDebug

# Build Release APK (unsigned unless release.properties is configured)
./gradlew assembleRelease
```

### Automated Releases (GitHub Actions)

This repository includes automated CI and Release workflows:
- **CI (`.github/workflows/ci.yml`)**: Runs `./gradlew assembleDebug` on every push and pull request to `main`.
- **Auto Release (`.github/workflows/release.yml`)**: Automatically builds the Release APK and publishes a GitHub Release whenever a version tag (e.g., `v1.0.0`) is pushed or triggered manually via **Actions → Build & Release APK → Run workflow**.

> **Optional Signing Secrets**: To sign release APKs in GitHub Actions, add `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in **Settings → Secrets and variables → Actions**. If omitted, the workflow falls back to building an unsigned release APK alongside the debug APK.

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](./LICENSE) file for details.
