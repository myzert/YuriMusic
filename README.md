<div align="center">

<img src="app/src/main/res/drawable-nodpi/art_manga_duo.webp" alt="YuriMusic" width="220" />

# YuriMusic

**A clean, open-source Android music player for YouTube Music, built with Jetpack Compose and Media3.**

Manga black & white with a lime accent, inspired by *The Guy She Was Interested in Wasn't a Guy at All*.

[![Build](https://github.com/myzert/YuriMusic/actions/workflows/ci.yml/badge.svg)](https://github.com/myzert/YuriMusic/actions/workflows/ci.yml)
[![Release](https://github.com/myzert/YuriMusic/actions/workflows/release.yml/badge.svg)](https://github.com/myzert/YuriMusic/actions/workflows/release.yml)
[![Latest release](https://img.shields.io/github/v/release/myzert/YuriMusic?color=A6FA04&label=release)](https://github.com/myzert/YuriMusic/releases/latest)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-A6FA04.svg)](./LICENSE)
[![Android 10+](https://img.shields.io/badge/Android-10%2B%20(API%2029)-A6FA04.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-7F52FF.svg)](https://kotlinlang.org)

[Download](https://github.com/myzert/YuriMusic/releases/latest) · [Features](#features) · [Changelog](./CHANGELOG.md) · [Warnings](./WARNINGS.md) · [Build from source](#building-from-source) · [Contributing](#contributing)

</div>

---

## Overview

YuriMusic streams music and music videos from YouTube Music without ads, with a familiar, Spotify-style interface: a personalised home, fast search, a full-screen player with synced lyrics, a library with Liked Songs, and a home-screen widget. Playback runs in the background through a Media3 `MediaSessionService`, so it works with the notification, the lock screen, Bluetooth controls and Android Auto-style media controls.

## Features

### Discover
- **Home feed**: time-of-day greeting, mood chips, Quick picks, shelves from YouTube Music and a **Daily Mix** card you can dismiss for the day.
- **Search & Spotify-style history**: one-word or full queries with live suggestions, a **Top result** card, filters for Songs, Music Videos, YT Videos, Artists, Albums and Playlists, browse-all genre tiles, and **direct song/artist/playlist search history** with cover art and one-tap playback.
- **Artist pages**: full-bleed header, Follow, Popular songs (expandable), music videos, discography and about.

### Listen
- **Full player**: cover-colour background, seek bar, shuffle / repeat, heart, device output picker, quick offline download shortcut, and a song ↔ music-video switch.
- **Endless playback**: with Autoplay on, the queue keeps refilling with related songs, unavailable songs can be skipped automatically, and expired streams resume where they stopped.
- **Synced lyrics & Copy Lyrics**: Spotify-style lyrics card with tap-to-seek and auto-scroll, karaoke mode, Romaji and translation into ten languages, adjustable font size, and opt-in **Copy Lyrics** (Copy All or copy a single lyric line).
- **Parametric equaliser & Audio Normalizer** powered by [Equalizer314](https://github.com/bearinmindcat/Equalizer314): drag bands on a live response curve (bell / low shelf / high shelf, frequency, gain, Q), preamp and presets rendered through Android's 128-band DynamicsProcessing, plus an optional `LoudnessEnhancer` **Audio Normalizer** (`+3 dB`, `+6 dB`, `+9 dB`) and **Smooth Fade Play/Pause**.
- **Audio tools**: Nightcore / Slowed + Reverb, A-B loop, sleep timer, skip silence, audio and video quality settings.
- **Phone audio effects**: opens an audio-effect session so system effects such as **vivo DeepField** and Dolby Atmos can apply.

### Offline & Library
- **Offline Downloads**: download tracks to app-private storage (with optional Wi-Fi-only mode, quality selector, offline lyrics caching, offline badges, and storage management) and listen without an internet connection from **Your Library → Downloads**.
- **Your Library**: Liked Songs, Downloads, Recently played, followed artists, and your playlists in one place, with sorting, grid/list toggle, and search filters.
- **Playlists**: create, rename, set a cover, Smart Mix generator, Enhance recommendations, pin, duplicate, search inside, shuffle and delete with confirmation.
- **Import**: bring playlists from YouTube, YouTube Music, Spotify and Deezer links; share-sheet and deep-link support.

### Discord Rich Presence & Privacy
- **Discord Status (`Listening to YuriMusic`)**: optional Gateway v10 Rich Presence integration showing the active song, artist, album/video mode, progress bar, song cover art, YuriMusic app icon, and **`Listen on YuriMusic`** / **`Get YuriMusic`** buttons. Automatically clears when paused by default and requires a warning acknowledgment + live token verification before enabling.
- **Private Session**: pauses listening history recording and temporarily disconnects Discord Rich Presence while active.

### Personalise
- Dark mode and a light "manga paper" mode, preset or custom (`#RRGGBB`) accent colours, alternate launcher icons, optional vinyl cover.
- **Home-screen widget** with cover art, title, artist and previous / play-pause / next controls; it remembers the last song after a reboot.
- Background-playback helper for phones with aggressive battery savers (vivo, Xiaomi and others).

### Stay up to date
- **In-app updates** from GitHub Releases: a poster notification and an in-app popup announce new versions, with release notes, download progress and one-tap install.
- **Settings → Updates**: check for updates, automatic checks, update notifications, and release notes.

## Tech stack

| Area | Technology |
| :--- | :--- |
| Language | Kotlin 1.9.22, JVM 17 |
| UI | Jetpack Compose (BOM 2024.02.02), Material 3 |
| Playback | AndroidX Media3 1.3.1: ExoPlayer, MediaSession |
| Data source | YouTube Music InnerTube API, NewPipeExtractor v0.27.1 |
| Networking & images | OkHttp 4.12.0, Coil 2.6.0 |
| SDK | min 29 (Android 10), target / compile 36 |

## Project structure

```text
app/src/main/java/com/yurimusic/
├── MainActivity.kt          # Navigation, mini player, splash
├── audio/                   # Parametric EQ (Equalizer314) & LoudnessEnhancer normalizer
├── data/
│   ├── api/                 # InnerTube client, stream resolver, lyrics & playlist importer
│   ├── local/               # LocalLibraryStore & OfflineDownloadManager
│   └── model/               # Data models
├── discord/                 # DiscordRpcManager (Gateway v10 Rich Presence & external assets)
├── player/                  # YuriMediaService: background playback, notification, audio effects
├── ui/
│   ├── components/          # Shared Compose components, artwork colour extraction
│   ├── screens/             # Home, Search, Library, Artist, Player, Settings, Onboarding, Splash
│   ├── theme/               # Colours, typography, palettes
│   └── viewmodel/           # MainViewModel
├── update/                  # GitHub Releases in-app updater
├── util/                    # Device helpers (output switcher, battery, equaliser)
└── widget/                  # Home-screen widget
```

## Building from source

**Requirements:** JDK 17 and the Android SDK (API 36).

```bash
git clone https://github.com/myzert/YuriMusic.git
cd YuriMusic

./gradlew assembleDebug      # debug APK
./gradlew assembleRelease    # release APK (signed if release.properties is present)
```

APKs are written to `app/build/outputs/apk/`.

### Release signing

Signing details are read from `release.properties` and a keystore, both of which are git-ignored and must never be committed.

### Continuous integration

| Workflow | Trigger | Result |
| :--- | :--- | :--- |
| [`ci.yml`](.github/workflows/ci.yml) | Push or pull request to `main` | Builds a debug APK |
| [`release.yml`](.github/workflows/release.yml) | A `v*` tag, or run manually | Builds only the release APK and publishes a GitHub Release |

To sign APKs in GitHub Actions, add these repository secrets under **Settings → Secrets and variables → Actions**: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without them the workflow builds an unsigned release APK.

The release workflow sets the app's `versionName` from the tag (`v1.2.0` → `1.2.0`) and a growing `versionCode`, which the in-app updater uses to detect new versions. Installed apps update to the APK signed with the same key: release builds to `-release.apk`, debug builds to `-debug.apk`.

To publish a release:

```bash
git tag v1.1.0
git push origin v1.1.0
```

## Contributing

Issues and pull requests are welcome.

1. Fork the repository and create a branch from `main`.
2. Keep changes focused and follow the existing Kotlin / Compose style.
3. Make sure `./gradlew assembleDebug` passes.
4. Open a pull request describing what changed and why, with screenshots for UI changes.

## Warnings & Disclaimer

> **Important:** Please read [WARNINGS.md](./WARNINGS.md) before enabling **Discord Rich Presence** or using high-gain **Audio Normalizer** levels.
> - Discord Gateway user-token presence violates Discord's Terms of Service and is used strictly at your own risk; never share your token.
> - Every new feature in YuriMusic (Discord RPC, Copy Lyrics, Offline Downloads, Spotify-style Direct Search History, Audio Normalizer, Smooth Fade, Private Session) can be toggled and configured individually in **Settings**.

YuriMusic is an independent project. It is not affiliated with, endorsed by or sponsored by YouTube, Google, Spotify, Deezer or Discord. All trademarks belong to their owners. Use it in line with the terms of the services you access, and support artists by using official platforms.

See [CHANGELOG.md](./CHANGELOG.md) for the full update log.

## License

```text
YuriMusic
Copyright (C) 2026 myzert

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
GNU General Public License for more details.
```

YuriMusic is licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`); the full text is in [LICENSE](./LICENSE). In short: you may use, study, modify and share this app, but any distributed version, including forks and modified APKs, must also be released under GPL-3.0 with its source code available.

YuriMusic uses [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor), which is licensed under GPL-3.0.

## Credits

- **[Equalizer314](https://github.com/bearinmindcat/Equalizer314)** by **bearinmindcat** (GPL-3.0): YuriMusic's equaliser runs on its parametric EQ engine. `BiquadFilter`, `ParametricEqualizer` and `ParametricToDpConverter` in `app/src/main/java/com/yurimusic/audio/eq314/` come from Equalizer314 unchanged (apart from the package name), and `YuriEqEngine` adapts its DynamicsProcessing setup. Huge thanks for making a free, open-source parametric EQ for Android! If you want the full experience (AutoEQ headphone profiles, compressor, limiter, system-wide EQ), install Equalizer314 itself.
- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** by Team NewPipe (GPL-3.0): stream extraction.
