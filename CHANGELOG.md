# Changelog

All notable changes to **YuriMusic** are documented in this file.

## [Unreleased]

### Added
- **Discord Rich Presence (`Listening to YuriMusic`)**:
  - Live Discord Gateway v10 WebSocket integration (`DiscordRpcManager`) displaying `"Listening to YuriMusic"` with track title, artist, album/video info, and live progress bar (`timestamps`).
  - Automatic Discord External Assets proxying for song cover art (`large_image`) and the YuriMusic app icon (`small_image`), plus **`Listen on YuriMusic`** and **`Get YuriMusic`** status buttons.
  - Mandatory warning & verification dialog before enabling (risk acknowledgment checkbox, token format validation, and live Gateway connection test showing the authenticated Discord username).
  - Full Settings controls: enable/disable toggle, online status selector (`Online`, `Idle`, `Do Not Disturb`, `Invisible`), custom app name, optional custom Application ID, progress bar toggle, cover art & icon toggle, status buttons toggle, album/video info toggle, and **auto-hide status when paused** (enabled by default so Discord status disappears cleanly on pause).
- **Offline Downloads**:
  - Download audio tracks into app-private storage (`OfflineDownloadManager`) for offline playback, with optional offline lyrics caching.
  - Added **Downloads** tab and virtual collection (`COLLECTION_DOWNLOADS`) in **Your Library**, offline badges on track rows, quick download button in the Full Player, and download/remove actions in the song options sheet.
  - Settings for enabling offline downloads, Wi-Fi-only downloads, preferring offline playback, saving lyrics offline, download audio quality, offline badges, quick player download button, storage usage summary, and clearing all downloads.
- **Copy Lyrics (Opt-in via Settings)**:
  - Dedicated toggle in **Settings → Lyrics & Copy** (disabled by default; must be turned on in Settings first).
  - Supports **Copy All** (including optional `Title — Artist` header and active translation/Romaji) and copying a **single lyric line** via per-line copy icon, long-press, or the Karaoke mode `"Copy lirik ini"` button.
  - Added **Lyrics font size** selector (`Compact`, `Normal`, `Large`).
- **Spotify-Style Direct Search History**:
  - Recent searches now display directly tapped songs, artists, and playlists with cover art, subtitle (`Song • Artist`, `Artist`, `Playlist`), offline indicators, per-item remove (`✕`), and tap-to-play directly from history.
  - Settings for enabling direct song history, saving search keywords, and selecting maximum history length (`10`, `20`, `30`, or `50` items).
- **Audio & Privacy Extras (All Configurable in Settings)**:
  - **Private Session**: pauses listening history recording, artist play counts, and Discord Rich Presence while active.
  - **Audio Normalizer (Volume Boost)**: powered by Android `LoudnessEnhancer` with `Gentle (+3 dB)`, `Balanced (+6 dB)`, and `Loud (+9 dB)` levels.
  - **Smooth Fade on Play / Pause**: smooth volume ramp when pausing and resuming playback.
  - **Auto-Skip Unavailable Songs**: toggleable automatic skipping if a stream fails to load.
  - **Mini-Player Progress Bar**: toggleable thin progress bar at the bottom of the mini-player.

### Changed
- **Discord RPC Pause Behavior**: Discord status now automatically clears (`hideWhenPaused = true` by default) whenever playback is paused instead of remaining stuck with a `(Paused)` label.
- **Release CI Workflow (`.github/workflows/release.yml`)**: Removed debug APK compilation and upload from GitHub Releases so release builds publish only the release APK.

### Fixed
- **Playback Start Delay & Stream Caching**:
  - Added in-memory stream URL caching (2-hour TTL, 120 entries) with in-flight request deduplication and background prefetching for the next 2 upcoming tracks in the queue (`YouTubeMusicClient`, `MainViewModel`).
  - Reduced ExoPlayer initial playback buffer (`bufferForPlaybackMs` from `2500ms` to `500ms`, `bufferForPlaybackAfterRebufferMs` to `1500ms`), switched to pooled `OkHttpDataSource.Factory` + 256 MB `SimpleCache` (`exo_media_cache`), and enabled `C.WAKE_MODE_NETWORK` (`YuriMediaService`).
  - Fixed duplicate `User-Agent` header handling and added OkHttp connection pooling in `NewPipeDownloader`, skipped extra subtitle fetching during audio-only playback, and respected `AudioQuality` in the `ANDROID_VR` fallback.

---

## Previous Updates

### Video Subtitles, Landscape Navigation & Lyric Sync
- Added YouTube video subtitle track selection and synced subtitle overlay / lyrics integration.
- Added responsive landscape navigation rail and improved lyric sync scrolling.
- Fixed `durationSeconds` type handling in stream playback resolution.

### URL Video Playback & Playlist Import
- Added direct YouTube / YouTube Music / Spotify / Deezer URL playback and playlist import improvements.

### Parametric Equalizer (`Equalizer314`)
- Integrated the 128-band `DynamicsProcessing` parametric equalizer engine adapted from [Equalizer314](https://github.com/bearinmindcat/Equalizer314).
