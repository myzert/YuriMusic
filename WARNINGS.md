# Important Warnings & Safety Notices

Please read these warnings carefully before using optional integrations and advanced audio features in **YuriMusic**.

---

## 1. Discord Rich Presence (`Listening to YuriMusic`)

> **WARNING — Terms of Service & Account Risk**
>
> YuriMusic connects directly to the Discord Gateway (`wss://gateway.discord.gg`) using your personal Discord user token in order to display `"Listening to YuriMusic"` on your profile without requiring a desktop PC.
>
> - **Automating a user account via Gateway (selfbot presence) violates Discord's Terms of Service.** Depending on Discord's enforcement policies, this may carry a risk of account warnings, forced password resets, or account suspension. Use this feature **strictly at your own risk**.
> - **Token Security:** Your Discord token grants full access to your Discord account.
>   - **Never share, screenshot, or paste your token** in public chats, GitHub issues, or untrusted tools.
>   - YuriMusic stores your token only in local app-private `SharedPreferences` (`MODE_PRIVATE`) and sends it solely to Discord's official API (`discord.com`) and Gateway (`gateway.discord.gg`).
>   - If you suspect your token was ever exposed, **immediately change your Discord account password** (or enable/reconfigure 2FA) to invalidate the old token.
> - **In-App Verification:** Before enabling Discord RPC, YuriMusic shows a warning prompt requiring explicit risk acknowledgment, checks token format validity, and verifies authentication directly against Discord Gateway.
> - **Auto-Hide & Privacy:** By default, YuriMusic clears your Discord status as soon as playback is paused, and enabling **Private Session** in Settings pauses Discord RPC immediately.

---

## 2. Audio Normalizer & Volume Boost

> **CAUTION — Hearing & Speaker Protection**
>
> - The **Audio Normalizer** uses Android's `LoudnessEnhancer` (`+3 dB`, `+6 dB`, `+9 dB`) to boost quiet tracks.
> - High gain levels combined with high system volume or boosted Equalizer preamp settings can cause audio clipping/distortion or uncomfortable volume spikes on headphones and speakers. Start with **Gentle (+3 dB)** or **Balanced (+6 dB)** and adjust your device volume carefully.

---

## 3. Offline Downloads

> **NOTE — Storage & Personal Use**
>
> - Offline tracks and cached lyrics are stored inside YuriMusic's app-private directory (`filesDir/offline_audio` and `filesDir/offline_lyrics`) so no external storage permission is required on Android 10+.
> - Uninstalling YuriMusic will remove all downloaded offline tracks.
> - Use **Download over Wi-Fi only** in **Settings → Offline Downloads** if you want to prevent mobile data usage.
> - Downloaded audio is intended strictly for personal offline listening in accordance with applicable copyright laws and platform terms.

---

## 4. Third-Party Services & Unofficial APIs

> **DISCLAIMER**
>
> - YuriMusic is an independent open-source project and is **not** affiliated with, endorsed by, or sponsored by YouTube, Google, Spotify, Deezer, or Discord.
> - Stream availability, lyrics, subtitles, and metadata depend on upstream third-party services and may change or break without notice.
