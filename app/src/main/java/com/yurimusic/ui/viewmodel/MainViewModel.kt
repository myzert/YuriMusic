/*
 * YuriMusic - an Android music player for YouTube Music
 * Copyright (C) 2026 myzert
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.yurimusic.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.yurimusic.data.api.PlaylistImporterAndLyrics
import com.yurimusic.data.api.YouTubeMusicClient
import com.yurimusic.data.local.LocalLibraryStore
import com.yurimusic.data.local.OfflineDownloadManager
import com.yurimusic.data.model.AudioNormalizerLevel
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.DiscordOnlineStatus
import com.yurimusic.data.model.DownloadedTrackEntry
import com.yurimusic.data.model.EqualizerPreset
import com.yurimusic.data.model.HomeShelf
import com.yurimusic.data.model.LibrarySortOption
import com.yurimusic.data.model.LyricLine
import com.yurimusic.data.model.LyricsFontScale
import com.yurimusic.data.model.MoodPreset
import com.yurimusic.data.model.PlayerMode
import com.yurimusic.data.model.RepeatMode
import com.yurimusic.data.model.SearchFilter
import com.yurimusic.data.model.SearchHistoryEntry
import com.yurimusic.data.model.SearchHistoryType
import com.yurimusic.data.model.SearchResults
import com.yurimusic.data.model.StreamResult
import com.yurimusic.data.model.SubtitleCue
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.data.model.VideoSubtitleTrack
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.discord.DiscordRpcConfig
import com.yurimusic.discord.DiscordRpcConnectionState
import com.yurimusic.discord.DiscordRpcManager
import com.yurimusic.player.YuriMediaService
import com.yurimusic.widget.YuriMusicWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = LocalLibraryStore(application)
    private val offlineManager = OfflineDownloadManager(application, store)

    // --- Discord Rich Presence ("Listening to YuriMusic") ---
    private val _discordRpcEnabled = MutableStateFlow(store.getFlag("discord_rpc_enabled", false))
    val discordRpcEnabled: StateFlow<Boolean> = _discordRpcEnabled.asStateFlow()

    private val _discordRpcWarningAccepted = MutableStateFlow(store.getFlag("discord_rpc_warning_accepted", false))
    val discordRpcWarningAccepted: StateFlow<Boolean> = _discordRpcWarningAccepted.asStateFlow()

    private val _discordToken = MutableStateFlow(store.getPrefString("discord_token").orEmpty())
    val discordToken: StateFlow<String> = _discordToken.asStateFlow()

    private val _discordOnlineStatus = MutableStateFlow(store.getDiscordOnlineStatus())
    val discordOnlineStatus: StateFlow<DiscordOnlineStatus> = _discordOnlineStatus.asStateFlow()

    private val _discordAppName = MutableStateFlow(store.getPrefString("discord_app_name") ?: "YuriMusic")
    val discordAppName: StateFlow<String> = _discordAppName.asStateFlow()

    private val _discordApplicationId = MutableStateFlow(store.getPrefString("discord_app_id").orEmpty())
    val discordApplicationId: StateFlow<String> = _discordApplicationId.asStateFlow()

    private val _discordShowTimestamps = MutableStateFlow(store.getFlag("discord_show_timestamps", true))
    val discordShowTimestamps: StateFlow<Boolean> = _discordShowTimestamps.asStateFlow()

    private val _discordHideWhenPaused = MutableStateFlow(store.getFlag("discord_hide_when_paused_v2", true))
    val discordHideWhenPaused: StateFlow<Boolean> = _discordHideWhenPaused.asStateFlow()

    private val _discordShowAlbum = MutableStateFlow(store.getFlag("discord_show_album", true))
    val discordShowAlbum: StateFlow<Boolean> = _discordShowAlbum.asStateFlow()

    private val _discordShowCoverAndIcon = MutableStateFlow(store.getFlag("discord_show_cover_icon", true))
    val discordShowCoverAndIcon: StateFlow<Boolean> = _discordShowCoverAndIcon.asStateFlow()

    private val _discordShowGetYuriButton = MutableStateFlow(store.getFlag("discord_show_get_yuri_button", true))
    val discordShowGetYuriButton: StateFlow<Boolean> = _discordShowGetYuriButton.asStateFlow()

    val discordRpcConnectionState: StateFlow<DiscordRpcConnectionState> = DiscordRpcManager.connectionState

    // --- Lyrics Copy & Display Settings ---
    private val _enableLyricsCopy = MutableStateFlow(store.getFlag("enable_lyrics_copy", false))
    val enableLyricsCopy: StateFlow<Boolean> = _enableLyricsCopy.asStateFlow()

    private val _lyricsCopyIncludeHeader = MutableStateFlow(store.getFlag("lyrics_copy_include_header", true))
    val lyricsCopyIncludeHeader: StateFlow<Boolean> = _lyricsCopyIncludeHeader.asStateFlow()

    private val _lyricsTapLineToCopy = MutableStateFlow(store.getFlag("lyrics_tap_line_copy", true))
    val lyricsTapLineToCopy: StateFlow<Boolean> = _lyricsTapLineToCopy.asStateFlow()

    private val _lyricsFontScale = MutableStateFlow(store.getLyricsFontScale())
    val lyricsFontScale: StateFlow<LyricsFontScale> = _lyricsFontScale.asStateFlow()

    // --- Offline Downloads Settings & State ---
    private val _enableOfflineDownloads = MutableStateFlow(store.getFlag("enable_offline_downloads", true))
    val enableOfflineDownloads: StateFlow<Boolean> = _enableOfflineDownloads.asStateFlow()

    private val _wifiOnlyDownload = MutableStateFlow(store.getFlag("wifi_only_download", false))
    val wifiOnlyDownload: StateFlow<Boolean> = _wifiOnlyDownload.asStateFlow()

    private val _preferOfflinePlayback = MutableStateFlow(store.getFlag("prefer_offline_playback", true))
    val preferOfflinePlayback: StateFlow<Boolean> = _preferOfflinePlayback.asStateFlow()

    private val _saveOfflineLyrics = MutableStateFlow(store.getFlag("save_offline_lyrics", true))
    val saveOfflineLyrics: StateFlow<Boolean> = _saveOfflineLyrics.asStateFlow()

    private val _downloadAudioQuality = MutableStateFlow(store.getDownloadAudioQuality())
    val downloadAudioQuality: StateFlow<AudioQuality> = _downloadAudioQuality.asStateFlow()

    private val _showOfflineBadge = MutableStateFlow(store.getFlag("show_offline_badge", true))
    val showOfflineBadge: StateFlow<Boolean> = _showOfflineBadge.asStateFlow()

    private val _showQuickDownloadInPlayer = MutableStateFlow(store.getFlag("show_quick_download_player", true))
    val showQuickDownloadInPlayer: StateFlow<Boolean> = _showQuickDownloadInPlayer.asStateFlow()

    val downloadedTracks: StateFlow<List<DownloadedTrackEntry>> = offlineManager.downloads
    val downloadProgress: StateFlow<Map<String, Float>> = offlineManager.activeProgress

    // --- Spotify-style Direct Search History Settings ---
    private val _enableDirectSearchHistory = MutableStateFlow(store.getFlag("enable_direct_search_history", true))
    val enableDirectSearchHistory: StateFlow<Boolean> = _enableDirectSearchHistory.asStateFlow()

    private val _enableQuerySearchHistory = MutableStateFlow(store.getFlag("enable_query_search_history", true))
    val enableQuerySearchHistory: StateFlow<Boolean> = _enableQuerySearchHistory.asStateFlow()

    private val _searchHistoryLimit = MutableStateFlow(store.getInt("search_history_limit", 20))
    val searchHistoryLimit: StateFlow<Int> = _searchHistoryLimit.asStateFlow()

    private val _directSearchHistory = MutableStateFlow(store.getDirectSearchHistory())
    val directSearchHistory: StateFlow<List<SearchHistoryEntry>> = _directSearchHistory.asStateFlow()

    // --- Audio & Privacy Extras ---
    private val _privateSession = MutableStateFlow(store.getFlag("private_session", false))
    val privateSession: StateFlow<Boolean> = _privateSession.asStateFlow()

    private val _audioNormalizerEnabled = MutableStateFlow(store.getFlag("audio_normalizer", false))
    val audioNormalizerEnabled: StateFlow<Boolean> = _audioNormalizerEnabled.asStateFlow()

    private val _audioNormalizerLevel = MutableStateFlow(store.getAudioNormalizerLevel())
    val audioNormalizerLevel: StateFlow<AudioNormalizerLevel> = _audioNormalizerLevel.asStateFlow()

    private val _smoothFadeEnabled = MutableStateFlow(store.getFlag("smooth_fade_play_pause", true))
    val smoothFadeEnabled: StateFlow<Boolean> = _smoothFadeEnabled.asStateFlow()

    private val _autoSkipErrorEnabled = MutableStateFlow(store.getFlag("auto_skip_error", true))
    val autoSkipErrorEnabled: StateFlow<Boolean> = _autoSkipErrorEnabled.asStateFlow()

    private val _showMiniPlayerProgress = MutableStateFlow(store.getFlag("show_mini_player_progress", true))
    val showMiniPlayerProgress: StateFlow<Boolean> = _showMiniPlayerProgress.asStateFlow()

    private var fadeJob: Job? = null

    // --- Onboarding & Taste State ---
    private val _showOnboarding = MutableStateFlow(!store.isOnboardingDone())
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    // --- Artist Profile State ---
    private val _openedArtist = MutableStateFlow<YuriArtist?>(null)
    val openedArtist: StateFlow<YuriArtist?> = _openedArtist.asStateFlow()

    private val _isArtistLoading = MutableStateFlow(false)
    val isArtistLoading: StateFlow<Boolean> = _isArtistLoading.asStateFlow()

    private val _followedArtists = MutableStateFlow(store.getFollowedArtists())
    val followedArtists: StateFlow<List<YuriArtist>> = _followedArtists.asStateFlow()

    private val _isImportingPlaylist = MutableStateFlow(false)
    val isImportingPlaylist: StateFlow<Boolean> = _isImportingPlaylist.asStateFlow()

    // --- Theme & Appearance Settings ---
    private val _isMangaLight = MutableStateFlow(store.isMangaLight())
    val isMangaLight: StateFlow<Boolean> = _isMangaLight.asStateFlow()

    private val _accentColorArgb = MutableStateFlow(store.getAccentColorArgb())
    val accentColorArgb: StateFlow<Long> = _accentColorArgb.asStateFlow()

    // --- Extra settings (persisted) ---
    private val _skipSilence = MutableStateFlow(store.getFlag("skip_silence", false))
    val skipSilence: StateFlow<Boolean> = _skipSilence.asStateFlow()

    private val _pauseOnDisconnect = MutableStateFlow(store.getFlag("pause_on_disconnect", true))
    val pauseOnDisconnect: StateFlow<Boolean> = _pauseOnDisconnect.asStateFlow()

    private val _pauseForOtherApps = MutableStateFlow(store.getFlag("audio_focus", true))
    val pauseForOtherApps: StateFlow<Boolean> = _pauseForOtherApps.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(store.getFlag("keep_screen_on", false))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _showDailyMix = MutableStateFlow(store.getFlag("show_daily_mix", true))
    val showDailyMix: StateFlow<Boolean> = _showDailyMix.asStateFlow()

    private val _artworkBackground = MutableStateFlow(store.getFlag("artwork_bg", true))
    /** Player background: colour from the artwork (true) or plain theme colour (false). */
    val artworkBackground: StateFlow<Boolean> = _artworkBackground.asStateFlow()

    private val _phoneEffects = MutableStateFlow(store.getFlag("phone_effects", true))
    /** Let vivo DeepField / Dolby / other phone sound effects process YuriMusic audio. */
    val phoneEffects: StateFlow<Boolean> = _phoneEffects.asStateFlow()

    // --- Music & Video features + Resume settings ---
    private val _enableMusicVideos = MutableStateFlow(store.getFlag("enable_music_videos", false))
    val enableMusicVideos: StateFlow<Boolean> = _enableMusicVideos.asStateFlow()

    private val _enableGeneralYtVideo = MutableStateFlow(store.getFlag("enable_general_yt_video", false))
    val enableGeneralYtVideo: StateFlow<Boolean> = _enableGeneralYtVideo.asStateFlow()

    private val _autoVideoForMv = MutableStateFlow(store.getFlag("auto_video_for_mv", true))
    val autoVideoForMv: StateFlow<Boolean> = _autoVideoForMv.asStateFlow()

    private val _separateVideoHistory = MutableStateFlow(store.getFlag("separate_video_history", true))
    val separateVideoHistory: StateFlow<Boolean> = _separateVideoHistory.asStateFlow()

    private val _autoResumeOnLaunch = MutableStateFlow(store.getFlag("auto_resume_on_launch", false))
    val autoResumeOnLaunch: StateFlow<Boolean> = _autoResumeOnLaunch.asStateFlow()

    fun setPhoneEffects(v: Boolean) {
        _phoneEffects.value = v
        store.setFlag("phone_effects", v)
        YuriMediaService.setPhoneEffectsEnabled(v)
    }

    fun setEnableMusicVideos(v: Boolean) {
        _enableMusicVideos.value = v
        store.setFlag("enable_music_videos", v)
        if (!v && _searchFilter.value == SearchFilter.VIDEOS) {
            setSearchFilter(SearchFilter.ALL)
        }
        if (!v && !_enableGeneralYtVideo.value && _playerMode.value == PlayerMode.VIDEO) {
            togglePlayerMode()
        }
        loadHome()
    }

    fun setEnableGeneralYtVideo(v: Boolean) {
        _enableGeneralYtVideo.value = v
        store.setFlag("enable_general_yt_video", v)
        if (!v && _searchFilter.value == SearchFilter.YT_VIDEOS) {
            setSearchFilter(if (_enableMusicVideos.value) SearchFilter.VIDEOS else SearchFilter.ALL)
        }
        if (!v && _videoSearchMode.value == SearchFilter.YT_VIDEOS) {
            _videoSearchMode.value = SearchFilter.VIDEOS
        }
        if (!v && !_enableMusicVideos.value && _playerMode.value == PlayerMode.VIDEO) {
            togglePlayerMode()
        }
    }

    fun setAutoVideoForMv(v: Boolean) {
        _autoVideoForMv.value = v
        store.setFlag("auto_video_for_mv", v)
    }

    fun setSeparateVideoHistory(v: Boolean) {
        _separateVideoHistory.value = v
        store.setFlag("separate_video_history", v)
    }

    fun setAutoResumeOnLaunch(v: Boolean) {
        _autoResumeOnLaunch.value = v
        store.setFlag("auto_resume_on_launch", v)
    }

    fun setSkipSilence(v: Boolean) { _skipSilence.value = v; store.setFlag("skip_silence", v); applyPlayerPrefs() }
    fun setPauseOnDisconnect(v: Boolean) { _pauseOnDisconnect.value = v; store.setFlag("pause_on_disconnect", v); applyPlayerPrefs() }
    fun setPauseForOtherApps(v: Boolean) { _pauseForOtherApps.value = v; store.setFlag("audio_focus", v); applyPlayerPrefs() }
    fun setKeepScreenOn(v: Boolean) { _keepScreenOn.value = v; store.setFlag("keep_screen_on", v) }
    fun setShowDailyMix(v: Boolean) { _showDailyMix.value = v; store.setFlag("show_daily_mix", v) }
    fun setArtworkBackground(v: Boolean) { _artworkBackground.value = v; store.setFlag("artwork_bg", v) }

    private fun applyPlayerPrefs() {
        val player = YuriMediaService.sharedPlayer ?: return
        runCatching {
            player.skipSilenceEnabled = _skipSilence.value
            player.setHandleAudioBecomingNoisy(_pauseOnDisconnect.value)
            player.setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                _pauseForOtherApps.value
            )
        }
    }

    fun removeSearchHistoryItem(query: String) {
        _searchHistory.value = store.removeSearchQuery(query)
        _directSearchHistory.value = store.removeDirectSearchHistory("q_${query.trim().lowercase()}")
    }

    fun removeDirectSearchHistoryEntry(key: String) {
        _directSearchHistory.value = store.removeDirectSearchHistory(key)
        if (key.startsWith("q_")) {
            val q = key.removePrefix("q_")
            _searchHistory.value = store.removeSearchQuery(q)
        }
    }

    fun clearSearchHistory() {
        store.clearAllSearchHistory()
        _searchHistory.value = emptyList()
        _directSearchHistory.value = emptyList()
    }

    // --- Discord RPC Controls ---
    private fun pushDiscordConfig() {
        DiscordRpcManager.applyConfig(
            DiscordRpcConfig(
                enabled = _discordRpcEnabled.value,
                token = _discordToken.value,
                onlineStatus = _discordOnlineStatus.value,
                appName = _discordAppName.value,
                applicationId = _discordApplicationId.value,
                showTimestamps = _discordShowTimestamps.value,
                hideWhenPaused = _discordHideWhenPaused.value,
                showAlbumAndMode = _discordShowAlbum.value,
                showCoverAndIcon = _discordShowCoverAndIcon.value,
                showGetYuriButton = _discordShowGetYuriButton.value
            )
        )
    }

    private fun syncDiscordPlayback() {
        val pos = mediaController?.currentPosition?.takeIf { it >= 0L } ?: _positionMs.value
        val dur = mediaController?.duration?.takeIf { it > 0L } ?: _durationMs.value
        DiscordRpcManager.updatePlayback(
            track = _currentTrack.value,
            playing = _isPlaying.value,
            posMs = pos,
            durMs = dur,
            isPrivateSession = _privateSession.value
        )
    }

    suspend fun testDiscordTokenConnection(token: String): Result<String> =
        DiscordRpcManager.verifyConnection(token)

    fun enableDiscordRpc(token: String, acceptWarning: Boolean) {
        val clean = token.trim().removeSurrounding("\"")
        _discordToken.value = clean
        store.setPrefString("discord_token", clean)
        if (acceptWarning) {
            _discordRpcWarningAccepted.value = true
            store.setFlag("discord_rpc_warning_accepted", true)
        }
        _discordRpcEnabled.value = true
        store.setFlag("discord_rpc_enabled", true)
        pushDiscordConfig()
        syncDiscordPlayback()
    }

    fun disableDiscordRpc() {
        _discordRpcEnabled.value = false
        store.setFlag("discord_rpc_enabled", false)
        pushDiscordConfig()
    }

    fun updateDiscordToken(token: String) {
        val clean = token.trim().removeSurrounding("\"")
        _discordToken.value = clean
        store.setPrefString("discord_token", clean)
        pushDiscordConfig()
    }

    fun setDiscordOnlineStatus(status: DiscordOnlineStatus) {
        _discordOnlineStatus.value = status
        store.setDiscordOnlineStatus(status)
        pushDiscordConfig()
    }

    fun setDiscordAppName(name: String) {
        val clean = name.trim().ifBlank { "YuriMusic" }
        _discordAppName.value = clean
        store.setPrefString("discord_app_name", clean)
        pushDiscordConfig()
    }

    fun setDiscordShowTimestamps(v: Boolean) {
        _discordShowTimestamps.value = v
        store.setFlag("discord_show_timestamps", v)
        pushDiscordConfig()
    }

    fun setDiscordHideWhenPaused(v: Boolean) {
        _discordHideWhenPaused.value = v
        store.setFlag("discord_hide_when_paused_v2", v)
        pushDiscordConfig()
    }

    fun setDiscordShowAlbum(v: Boolean) {
        _discordShowAlbum.value = v
        store.setFlag("discord_show_album", v)
        pushDiscordConfig()
    }

    fun setDiscordApplicationId(appId: String) {
        val clean = appId.trim()
        _discordApplicationId.value = clean
        store.setPrefString("discord_app_id", clean.takeIf { it.isNotBlank() })
        pushDiscordConfig()
    }

    fun setDiscordShowCoverAndIcon(v: Boolean) {
        _discordShowCoverAndIcon.value = v
        store.setFlag("discord_show_cover_icon", v)
        pushDiscordConfig()
    }

    fun setDiscordShowGetYuriButton(v: Boolean) {
        _discordShowGetYuriButton.value = v
        store.setFlag("discord_show_get_yuri_button", v)
        pushDiscordConfig()
    }

    // --- Lyrics Copy & Display Settings ---
    fun setEnableLyricsCopy(v: Boolean) {
        _enableLyricsCopy.value = v
        store.setFlag("enable_lyrics_copy", v)
    }

    fun setLyricsCopyIncludeHeader(v: Boolean) {
        _lyricsCopyIncludeHeader.value = v
        store.setFlag("lyrics_copy_include_header", v)
    }

    fun setLyricsTapLineToCopy(v: Boolean) {
        _lyricsTapLineToCopy.value = v
        store.setFlag("lyrics_tap_line_copy", v)
    }

    fun setLyricsFontScale(scale: LyricsFontScale) {
        _lyricsFontScale.value = scale
        store.setLyricsFontScale(scale)
    }

    // --- Offline Downloads Controls ---
    fun setEnableOfflineDownloads(v: Boolean) {
        _enableOfflineDownloads.value = v
        store.setFlag("enable_offline_downloads", v)
    }

    fun setWifiOnlyDownload(v: Boolean) {
        _wifiOnlyDownload.value = v
        store.setFlag("wifi_only_download", v)
    }

    fun setPreferOfflinePlayback(v: Boolean) {
        _preferOfflinePlayback.value = v
        store.setFlag("prefer_offline_playback", v)
    }

    fun setSaveOfflineLyrics(v: Boolean) {
        _saveOfflineLyrics.value = v
        store.setFlag("save_offline_lyrics", v)
    }

    fun setDownloadAudioQuality(q: AudioQuality) {
        _downloadAudioQuality.value = q
        store.setDownloadAudioQuality(q)
    }

    fun setShowOfflineBadge(v: Boolean) {
        _showOfflineBadge.value = v
        store.setFlag("show_offline_badge", v)
    }

    fun setShowQuickDownloadInPlayer(v: Boolean) {
        _showQuickDownloadInPlayer.value = v
        store.setFlag("show_quick_download_player", v)
    }

    fun getOfflineStorageBytes(): Long = offlineManager.totalStorageBytes()

    fun isTrackDownloaded(trackId: String): Boolean = offlineManager.getOfflineFile(trackId) != null

    fun downloadTrack(track: YuriTrack, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (!_enableOfflineDownloads.value) {
            onResult(false, "Aktifkan fitur Download Offline di Pengaturan terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            val res = offlineManager.downloadTrack(
                track = track,
                quality = _downloadAudioQuality.value,
                wifiOnly = _wifiOnlyDownload.value,
                saveLyrics = _saveOfflineLyrics.value
            )
            res.onSuccess {
                onResult(true, "\"${track.title}\" tersimpan untuk offline")
            }.onFailure { err ->
                val msg = err.message ?: "Gagal mengunduh lagu"
                _errorBanner.value = msg
                onResult(false, msg)
            }
        }
    }

    fun removeOfflineTrack(trackId: String) {
        offlineManager.removeDownload(trackId)
    }

    fun clearAllOfflineDownloads() {
        offlineManager.clearAllDownloads()
    }

    // --- Search History Settings Controls ---
    fun setEnableDirectSearchHistory(v: Boolean) {
        _enableDirectSearchHistory.value = v
        store.setFlag("enable_direct_search_history", v)
    }

    fun setEnableQuerySearchHistory(v: Boolean) {
        _enableQuerySearchHistory.value = v
        store.setFlag("enable_query_search_history", v)
    }

    fun setSearchHistoryLimit(limit: Int) {
        val safe = limit.coerceIn(5, 60)
        _searchHistoryLimit.value = safe
        store.setInt("search_history_limit", safe)
    }

    // --- Audio & Privacy Extra Settings ---
    fun setPrivateSession(v: Boolean) {
        _privateSession.value = v
        store.setFlag("private_session", v)
        syncDiscordPlayback()
    }

    fun setAudioNormalizerEnabled(v: Boolean) {
        _audioNormalizerEnabled.value = v
        store.setFlag("audio_normalizer", v)
        com.yurimusic.audio.YuriEqEngine.setNormalizer(v, _audioNormalizerLevel.value.gainMb)
    }

    fun setAudioNormalizerLevel(level: AudioNormalizerLevel) {
        _audioNormalizerLevel.value = level
        store.setAudioNormalizerLevel(level)
        com.yurimusic.audio.YuriEqEngine.setNormalizer(_audioNormalizerEnabled.value, level.gainMb)
    }

    fun setSmoothFadeEnabled(v: Boolean) {
        _smoothFadeEnabled.value = v
        store.setFlag("smooth_fade_play_pause", v)
    }

    fun setAutoSkipErrorEnabled(v: Boolean) {
        _autoSkipErrorEnabled.value = v
        store.setFlag("auto_skip_error", v)
    }

    fun setShowMiniPlayerProgress(v: Boolean) {
        _showMiniPlayerProgress.value = v
        store.setFlag("show_mini_player_progress", v)
    }

    fun clearListeningHistory() {
        store.clearHistory()
        _historyTracks.value = emptyList()
    }

    fun clearVideoHistory() {
        store.clearVideoHistory()
        _videoHistoryTracks.value = emptyList()
    }

    // Daily Mix card: hidden for the rest of the day once dismissed, back tomorrow.
    private val _dailyMixDismissedDay = MutableStateFlow(store.getDailyMixDismissedDay())
    val dailyMixDismissedDay: StateFlow<Long> = _dailyMixDismissedDay.asStateFlow()

    fun dismissDailyMix() {
        val today = java.time.LocalDate.now().toEpochDay()
        _dailyMixDismissedDay.value = today
        store.setDailyMixDismissedDay(today)
    }

    private val _useStaticCover = MutableStateFlow(store.isStaticCover())
    val useStaticCover: StateFlow<Boolean> = _useStaticCover.asStateFlow()

    // --- Home State ---
    private val _homeShelves = MutableStateFlow<List<HomeShelf>>(emptyList())
    val homeShelves: StateFlow<List<HomeShelf>> = _homeShelves.asStateFlow()

    private val _isHomeLoading = MutableStateFlow(false)
    val isHomeLoading: StateFlow<Boolean> = _isHomeLoading.asStateFlow()

    private val _selectedMood = MutableStateFlow<MoodPreset?>(null)
    val selectedMood: StateFlow<MoodPreset?> = _selectedMood.asStateFlow()

    private var homeRefreshSeed = 0

    // --- Video Hub State ---
    private val _videoShelves = MutableStateFlow<List<HomeShelf>>(emptyList())
    val videoShelves: StateFlow<List<HomeShelf>> = _videoShelves.asStateFlow()

    private val _isVideoHomeLoading = MutableStateFlow(false)
    val isVideoHomeLoading: StateFlow<Boolean> = _isVideoHomeLoading.asStateFlow()

    private val _videoQuery = MutableStateFlow("")
    val videoQuery: StateFlow<String> = _videoQuery.asStateFlow()

    private val _videoSearchMode = MutableStateFlow(
        if (store.getFlag("enable_general_yt_video", false)) SearchFilter.YT_VIDEOS else SearchFilter.VIDEOS
    )
    val videoSearchMode: StateFlow<SearchFilter> = _videoSearchMode.asStateFlow()

    private val _videoSearchResults = MutableStateFlow<List<YuriTrack>>(emptyList())
    val videoSearchResults: StateFlow<List<YuriTrack>> = _videoSearchResults.asStateFlow()

    private val _isVideoSearching = MutableStateFlow(false)
    val isVideoSearching: StateFlow<Boolean> = _isVideoSearching.asStateFlow()

    // --- Search State ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _searchResults = MutableStateFlow(SearchResults())
    val searchResults: StateFlow<SearchResults> = _searchResults.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _searchHistory = MutableStateFlow(store.getSearchHistory())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    // --- Library & Playlist State ---
    private val _likedTracks = MutableStateFlow(store.getLikedTracks())
    val likedTracks: StateFlow<List<YuriTrack>> = _likedTracks.asStateFlow()

    private val _historyTracks = MutableStateFlow(store.getHistory())
    val historyTracks: StateFlow<List<YuriTrack>> = _historyTracks.asStateFlow()

    private val _videoHistoryTracks = MutableStateFlow(store.getVideoHistory())
    val videoHistoryTracks: StateFlow<List<YuriTrack>> = _videoHistoryTracks.asStateFlow()

    private val _recentUrls = MutableStateFlow(store.getRecentUrls())
    val recentUrls: StateFlow<List<String>> = _recentUrls.asStateFlow()

    private val _localPlaylists = MutableStateFlow(store.getPlaylists())
    val localPlaylists: StateFlow<List<YuriPlaylist>> = _localPlaylists.asStateFlow()

    private val _openedPlaylist = MutableStateFlow<YuriPlaylist?>(null)
    val openedPlaylist: StateFlow<YuriPlaylist?> = _openedPlaylist.asStateFlow()

    private val _isPlaylistLoading = MutableStateFlow(false)
    val isPlaylistLoading: StateFlow<Boolean> = _isPlaylistLoading.asStateFlow()

    private val _libraryGridMode = MutableStateFlow(store.getFlag("library_grid_mode", false))
    val libraryGridMode: StateFlow<Boolean> = _libraryGridMode.asStateFlow()

    private val _librarySort = MutableStateFlow(LibrarySortOption.RECENTS)
    val librarySort: StateFlow<LibrarySortOption> = _librarySort.asStateFlow()

    private val _isEnhancingPlaylist = MutableStateFlow(false)
    val isEnhancingPlaylist: StateFlow<Boolean> = _isEnhancingPlaylist.asStateFlow()

    // --- Player & Queue State ---
    private val _currentTrack = MutableStateFlow<YuriTrack?>(null)
    val currentTrack: StateFlow<YuriTrack?> = _currentTrack.asStateFlow()

    private val _queue = MutableStateFlow<List<YuriTrack>>(emptyList())
    val queue: StateFlow<List<YuriTrack>> = _queue.asStateFlow()

    private val _playSourceLabel = MutableStateFlow("PLAYING FROM QUEUE")
    val playSourceLabel: StateFlow<String> = _playSourceLabel.asStateFlow()

    private val _playSourceSubtitle = MutableStateFlow("")
    val playSourceSubtitle: StateFlow<String> = _playSourceSubtitle.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playerMode = MutableStateFlow(PlayerMode.AUDIO)
    val playerMode: StateFlow<PlayerMode> = _playerMode.asStateFlow()

    private val _hasVideoAvailable = MutableStateFlow(false)
    val hasVideoAvailable: StateFlow<Boolean> = _hasVideoAvailable.asStateFlow()

    private val _audioQuality = MutableStateFlow(store.getAudioQuality())
    val audioQuality: StateFlow<AudioQuality> = _audioQuality.asStateFlow()

    private val _videoQuality = MutableStateFlow(store.getVideoQuality())
    val videoQuality: StateFlow<VideoQuality> = _videoQuality.asStateFlow()

    private val _syncedLyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val syncedLyrics: StateFlow<List<LyricLine>> = _syncedLyrics.asStateFlow()

    private val _repeatMode = MutableStateFlow(store.getRepeatMode())
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _isShuffle = MutableStateFlow(store.isShuffle())
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _isAutoplay = MutableStateFlow(store.getFlag("autoplay", true))
    val isAutoplay: StateFlow<Boolean> = _isAutoplay.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _playbackPitch = MutableStateFlow(1.0f)
    val playbackPitch: StateFlow<Float> = _playbackPitch.asStateFlow()

    private val _abLoopStartMs = MutableStateFlow<Long?>(null)
    val abLoopStartMs: StateFlow<Long?> = _abLoopStartMs.asStateFlow()

    private val _abLoopEndMs = MutableStateFlow<Long?>(null)
    val abLoopEndMs: StateFlow<Long?> = _abLoopEndMs.asStateFlow()

    private val _eqPreset = MutableStateFlow(EqualizerPreset.FLAT)
    val eqPreset: StateFlow<EqualizerPreset> = _eqPreset.asStateFlow()

    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()

    private val _sleepEndOfTrack = MutableStateFlow(false)
    val sleepEndOfTrack: StateFlow<Boolean> = _sleepEndOfTrack.asStateFlow()

    private val _lyricsText = MutableStateFlow<String?>(null)
    val lyricsText: StateFlow<String?> = _lyricsText.asStateFlow()

    private val _isLyricsLoading = MutableStateFlow(false)
    val isLyricsLoading: StateFlow<Boolean> = _isLyricsLoading.asStateFlow()

    private val _videoSubtitles = MutableStateFlow<List<VideoSubtitleTrack>>(emptyList())
    val videoSubtitles: StateFlow<List<VideoSubtitleTrack>> = _videoSubtitles.asStateFlow()

    private val _selectedSubtitleTrack = MutableStateFlow<VideoSubtitleTrack?>(null)
    val selectedSubtitleTrack: StateFlow<VideoSubtitleTrack?> = _selectedSubtitleTrack.asStateFlow()

    private val _subtitleCues = MutableStateFlow<List<SubtitleCue>>(emptyList())
    val subtitleCues: StateFlow<List<SubtitleCue>> = _subtitleCues.asStateFlow()

    private val _isSubtitlesLoading = MutableStateFlow(false)
    val isSubtitlesLoading: StateFlow<Boolean> = _isSubtitlesLoading.asStateFlow()

    private var preferredSubtitleLang: String? = store.getPrefString("preferred_subtitle_lang")

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private var mediaController: MediaController? = null
    private var currentStreamResult: StreamResult? = null
    private var isUsingMergedVideo = false
    private var playJob: Job? = null
    private var prefetchJob: Job? = null
    private var subtitleJob: Job? = null
    private var videoSearchJob: Job? = null
    private var pendingAutoResumePositionMs: Long? = null

    /** True while we look up the next song's stream (before the player has anything to load). */
    @Volatile private var resolvingStream = false

    /**
     * Spinner = "we're finding the stream" OR "the player is really buffering".
     * Recomputed from the player's live state (also by the progress ticker), so it can never
     * stay stuck when the player skips the BUFFERING → READY callbacks on a quick song change.
     */
    private fun refreshBuffering() {
        val c = mediaController
        val playerBuffering = c != null && c.playWhenReady && c.playbackState == Player.STATE_BUFFERING
        val value = resolvingStream || playerBuffering
        if (_isBuffering.value != value) _isBuffering.value = value
    }

    // --- Endless playback helpers ---
    private val shufflePlayed = mutableSetOf<String>()
    private var isExtendingQueue = false
    private var consecutiveFailures = 0
    private var errorRetryTrackId: String? = null
    private var sleepJob: Job? = null
    private var suggestionJob: Job? = null
    private var searchJob: Job? = null

    // --- In-app updates (GitHub Releases) ---
    private val _updateState = MutableStateFlow<com.yurimusic.update.UpdateState>(com.yurimusic.update.UpdateState.Idle)
    val updateState: StateFlow<com.yurimusic.update.UpdateState> = _updateState.asStateFlow()
    private val _showUpdatePopup = MutableStateFlow(false)
    val showUpdatePopup: StateFlow<Boolean> = _showUpdatePopup.asStateFlow()
    private val _autoCheckUpdates = MutableStateFlow(com.yurimusic.update.UpdateManager.isAutoCheck(application))
    val autoCheckUpdates: StateFlow<Boolean> = _autoCheckUpdates.asStateFlow()
    private val _updateNotifications = MutableStateFlow(com.yurimusic.update.UpdateManager.isNotifyEnabled(application))
    val updateNotifications: StateFlow<Boolean> = _updateNotifications.asStateFlow()
    private var updateJob: Job? = null

    /** Manual = from Settings ("Check for updates"); automatic = on app start, at most every 3 h. */
    fun checkForUpdates(manual: Boolean = true) {
        val app = getApplication<Application>()
        val um = com.yurimusic.update.UpdateManager
        if (!manual && !um.shouldAutoCheck(app)) return
        val s = _updateState.value
        if (s is com.yurimusic.update.UpdateState.Checking || s is com.yurimusic.update.UpdateState.Downloading) return
        updateJob = viewModelScope.launch {
            _updateState.value = com.yurimusic.update.UpdateState.Checking
            val info = runCatching { um.fetchUpdate(app) }
            info.onFailure {
                _updateState.value = if (manual) com.yurimusic.update.UpdateState.Error("Couldn't check for updates. Check your connection.")
                else com.yurimusic.update.UpdateState.Idle
            }
            info.onSuccess { found ->
                if (found == null) {
                    _updateState.value = com.yurimusic.update.UpdateState.UpToDate
                    return@onSuccess
                }
                val ready = um.downloadedFile(app, found)
                _updateState.value = if (ready != null) com.yurimusic.update.UpdateState.Ready(found, ready)
                else com.yurimusic.update.UpdateState.Available(found)
                if (manual) {
                    _showUpdatePopup.value = true
                } else if (!um.isSkipped(app, found.version)) {
                    um.notifyIfNeeded(app, found)
                    // Spotify-style promo popup when the app opens (max once a day per version)
                    if (um.shouldShowPopup(app, found.version)) {
                        um.markPopupShown(app, found.version)
                        _showUpdatePopup.value = true
                    }
                }
            }
        }
    }

    /** Opened from the update notification. */
    fun openUpdatePopup() {
        when (_updateState.value) {
            is com.yurimusic.update.UpdateState.Available,
            is com.yurimusic.update.UpdateState.Downloading,
            is com.yurimusic.update.UpdateState.Ready -> _showUpdatePopup.value = true
            else -> checkForUpdates(manual = true)
        }
    }

    fun dismissUpdatePopup() { _showUpdatePopup.value = false }

    fun skipThisUpdate() {
        val info = currentUpdateInfo() ?: return
        com.yurimusic.update.UpdateManager.skipVersion(getApplication(), info.version)
        com.yurimusic.update.UpdateManager.cancelNotification(getApplication())
        _showUpdatePopup.value = false
    }

    private fun currentUpdateInfo(): com.yurimusic.update.UpdateInfo? = when (val s = _updateState.value) {
        is com.yurimusic.update.UpdateState.Available -> s.info
        is com.yurimusic.update.UpdateState.Downloading -> s.info
        is com.yurimusic.update.UpdateState.Ready -> s.info
        is com.yurimusic.update.UpdateState.Error -> s.info
        else -> null
    }

    /** Download (with progress) then hand the APK to Android's installer. */
    fun startUpdate() {
        val app = getApplication<Application>()
        val um = com.yurimusic.update.UpdateManager
        val state = _updateState.value
        if (state is com.yurimusic.update.UpdateState.Ready) { installUpdate(); return }
        if (state is com.yurimusic.update.UpdateState.Downloading) return
        val info = currentUpdateInfo() ?: return
        updateJob = viewModelScope.launch {
            _updateState.value = com.yurimusic.update.UpdateState.Downloading(info, 0f, 0L, info.apkSize)
            runCatching {
                um.download(app, info) { f, done, total ->
                    _updateState.value = com.yurimusic.update.UpdateState.Downloading(info, f, done, total)
                }
            }.onSuccess { file ->
                _updateState.value = com.yurimusic.update.UpdateState.Ready(info, file)
                um.cancelNotification(app)
                installUpdate()
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) {
                    _updateState.value = com.yurimusic.update.UpdateState.Available(info)
                } else {
                    _updateState.value = com.yurimusic.update.UpdateState.Error("Download failed. Try again.", info)
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateJob?.cancel()
        currentUpdateInfo()?.let { _updateState.value = com.yurimusic.update.UpdateState.Available(it) }
    }

    fun installUpdate() {
        val app = getApplication<Application>()
        val um = com.yurimusic.update.UpdateManager
        val ready = _updateState.value as? com.yurimusic.update.UpdateState.Ready ?: return
        if (!um.canInstall(app)) {
            // First time: Android asks the user to allow installs from YuriMusic
            um.openInstallPermission(app)
            return
        }
        runCatching { um.install(app, ready.file) }
            .onFailure { _updateState.value = com.yurimusic.update.UpdateState.Error("Couldn't open the installer.", ready.info) }
    }

    fun setAutoCheckUpdates(v: Boolean) {
        _autoCheckUpdates.value = v
        com.yurimusic.update.UpdateManager.setAutoCheck(getApplication(), v)
    }

    fun setUpdateNotifications(v: Boolean) {
        _updateNotifications.value = v
        com.yurimusic.update.UpdateManager.setNotifyEnabled(getApplication(), v)
    }

    init {
        restoreLastPlaybackIfNeeded()
        connectMediaService()
        pushDiscordConfig()
        syncDiscordPlayback()
        loadHome()
        startProgressTicker()
        // Look for a new version a few seconds after start-up (doesn't slow the launch)
        viewModelScope.launch {
            delay(4000)
            checkForUpdates(manual = false)
        }
        YuriMediaService.actionDelegate = object : YuriMediaService.NotificationActionDelegate {
            override fun onNotificationNext() {
                playNext()
            }

            override fun onNotificationPrevious() {
                playPrevious()
            }

            override fun onNotificationToggleShuffle(): Boolean {
                toggleShuffle()
                return _isShuffle.value
            }

            override fun onNotificationCycleRepeat(): Int {
                cycleRepeatMode()
                return _repeatMode.value.ordinal
            }

            override fun onNotificationToggleLike(): Boolean {
                val t = _currentTrack.value ?: return false
                toggleLike(t)
                return isTrackLiked(t.id)
            }
        }
        // Notification ♥ follows the current song and the Liked Songs list
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(_currentTrack, _likedTracks) { t, liked ->
                t != null && liked.any { it.id == t.id }
            }.collect {
                YuriMediaService.syncLiked(it)
                YuriMusicWidgetProvider.setLiked(getApplication(), it)
            }
        }
    }

    private fun restoreLastPlaybackIfNeeded() {
        val activePlayer = YuriMediaService.sharedPlayer
        if (activePlayer != null && activePlayer.mediaItemCount > 0 && _currentTrack.value != null) {
            return
        }
        val saved = store.getLastPlaybackState() ?: return
        _currentTrack.value = saved.track
        _queue.value = saved.queue
        _currentIndex.value = saved.currentIndex
        _positionMs.value = saved.positionMs
        _durationMs.value = saved.durationMs
        _playerMode.value = saved.playerMode
        _hasVideoAvailable.value = saved.track.isVideo
        _playSourceLabel.value = "LAST PLAYED"
        _playSourceSubtitle.value = saved.track.artist
        YuriMusicWidgetProvider.refreshAll(
            getApplication(),
            saved.track.title,
            saved.track.artist,
            false,
            artUrl = saved.track.highResThumbnail
        )
        if (_autoResumeOnLaunch.value) {
            pendingAutoResumePositionMs = saved.positionMs
        }
    }

    fun persistPlaybackSnapshot() {
        val track = _currentTrack.value ?: return
        val livePos = mediaController?.currentPosition?.takeIf { it > 0L } ?: _positionMs.value
        val liveDur = mediaController?.duration?.takeIf { it > 0L } ?: _durationMs.value
        store.saveLastPlaybackState(
            track = track,
            queue = _queue.value,
            currentIndex = _currentIndex.value,
            positionMs = livePos,
            durationMs = liveDur,
            playerMode = _playerMode.value
        )
    }

    private fun connectMediaService() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, YuriMediaService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                YuriMediaService.syncLiked(_currentTrack.value?.let { t -> isTrackLiked(t.id) } == true)
                YuriMediaService.syncModes(_isShuffle.value, _repeatMode.value.ordinal)
                applyPlayerPrefs()
                // UI "playing" follows the user's intent (playWhenReady), like Spotify:
                // the pause icon shows immediately, even while the song is still buffering.
                fun syncPlayingState() {
                    val playing = controller.playWhenReady &&
                        controller.playbackState != Player.STATE_ENDED &&
                        controller.playbackState != Player.STATE_IDLE
                    if (_isPlaying.value != playing) {
                        _isPlaying.value = playing
                        _currentTrack.value?.let { t ->
                            YuriMusicWidgetProvider.refreshAll(getApplication(), t.title, t.artist, playing)
                        }
                        syncDiscordPlayback()
                    }
                }
                syncPlayingState()
                pendingAutoResumePositionMs?.let { resumePos ->
                    pendingAutoResumePositionMs = null
                    val t = _currentTrack.value
                    if (t != null && controller.mediaItemCount == 0) {
                        startPlayingTrack(
                            track = t,
                            fetchUpNext = _queue.value.size <= 1,
                            playlistId = t.playlistId,
                            resumePositionMs = resumePos
                        )
                    }
                }
                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        syncPlayingState()
                        refreshBuffering()
                    }

                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = syncPlayingState()

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        syncPlayingState()
                        refreshBuffering()
                        if (playbackState == Player.STATE_READY) {
                            val d = controller.duration
                            if (d > 0) _durationMs.value = d
                            consecutiveFailures = 0
                            syncDiscordPlayback()
                            ensureEndlessQueue()
                        } else if (playbackState == Player.STATE_ENDED) {
                            handleTrackEnded()
                        }
                    }

                    // Stream links expire / networks drop: retry once at the same spot, then skip
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        recoverFromPlaybackError()
                    }
                })
            } catch (_: Exception) {
            }
        }, MoreExecutors.directExecutor())
    }

    fun getExoPlayer(): ExoPlayer? = YuriMediaService.sharedPlayer

    private fun startProgressTicker() {
        viewModelScope.launch {
            var tickCount = 0
            while (true) {
                delay(150)
                refreshBuffering() // self-heal if a state callback was missed
                val player = mediaController
                if (player != null && player.isPlaying) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    _positionMs.value = pos
                    if (player.duration > 0) {
                        _durationMs.value = player.duration
                    }
                    val loopA = _abLoopStartMs.value
                    val loopB = _abLoopEndMs.value
                    if (loopA != null && loopB != null && loopB > loopA && pos >= loopB) {
                        player.seekTo(loopA)
                        _positionMs.value = loopA
                    }
                    tickCount++
                    if (tickCount % 25 == 0) {
                        persistPlaybackSnapshot()
                    }
                }
            }
        }
    }

    // --- Onboarding & Artist Profile ---
    fun completeOnboarding(
        selectedChannels: List<YuriArtist>,
        artistNames: List<String>,
        genres: List<String>
    ) {
        if (selectedChannels.isNotEmpty()) {
            _followedArtists.value = store.saveFollowedArtists(selectedChannels)
        }
        store.saveOnboardingPreferences(artistNames, genres)
        _showOnboarding.value = false
        loadHome()
    }

    fun reopenOnboarding() {
        _showOnboarding.value = true
    }

    fun getPreferredArtists(): List<String> = store.getSelectedArtists()

    fun getPreferredGenres(): List<String> = store.getSelectedGenres()

    private var artistJob: Job? = null
    private var artistRequestId = 0

    fun openArtistProfile(artistName: String, browseId: String? = null) {
        artistJob?.cancel()
        val reqId = ++artistRequestId
        val placeholder = YuriArtist(
            id = browseId ?: artistName,
            name = artistName,
            browseId = browseId
        )
        _openedArtist.value = placeholder
        _isArtistLoading.value = true
        artistJob = viewModelScope.launch {
            try {
                val loaded = runCatching {
                    YouTubeMusicClient.getArtistProfile(artistName, browseId)
                }.getOrNull()
                // Only apply if the user is still looking at this same channel.
                if (reqId == artistRequestId && _openedArtist.value === placeholder) {
                    if (loaded != null) {
                        _openedArtist.value = loaded
                    } else {
                        _errorBanner.value = "Couldn't load channel. Check your connection."
                    }
                }
            } finally {
                if (reqId == artistRequestId) _isArtistLoading.value = false
            }
        }
    }

    fun setMangaLight(enabled: Boolean) {
        _isMangaLight.value = enabled
        store.setMangaLight(enabled)
    }

    fun setAccentColorArgb(argb: Long) {
        _accentColorArgb.value = argb
        store.setAccentColorArgb(argb)
    }

    fun setStaticCover(staticCover: Boolean) {
        _useStaticCover.value = staticCover
        store.setStaticCover(staticCover)
    }

    fun updatePlaylistMetadata(
        playlistId: String,
        title: String,
        thumbnailUrl: String,
        subtitle: String? = null
    ) {
        _localPlaylists.value = store.updatePlaylistMetadata(playlistId, title, thumbnailUrl, subtitle)
        if (_openedPlaylist.value?.id == playlistId) {
            _openedPlaylist.value = _localPlaylists.value.find { it.id == playlistId }
        }
    }

    fun loadAllArtistSongs(artist: YuriArtist) {
        artistJob?.cancel()
        val reqId = ++artistRequestId
        _isArtistLoading.value = true
        artistJob = viewModelScope.launch {
            try {
                val more = runCatching {
                    YouTubeMusicClient.search(artist.name, SearchFilter.SONGS).tracks
                }.getOrDefault(emptyList()).filter {
                    it.artist.contains(artist.name, ignoreCase = true) ||
                        it.title.contains(artist.name, ignoreCase = true)
                }
                val current = _openedArtist.value
                if (reqId == artistRequestId && current != null && current.id == artist.id) {
                    _openedArtist.value = current.copy(
                        topTracks = (current.topTracks + more).distinctBy { it.id }
                    )
                }
            } finally {
                if (reqId == artistRequestId) _isArtistLoading.value = false
            }
        }
    }

    fun closeArtistProfile() {
        artistJob?.cancel()
        artistRequestId++
        artistJob = null
        _isArtistLoading.value = false
        _openedArtist.value = null
    }

    fun toggleFollowArtist(artist: YuriArtist) {
        _followedArtists.value = store.toggleFollowArtist(artist)
    }

    fun handleIncomingLink(rawUrl: String, onOpenLibrary: () -> Unit) {
        val url = YouTubeMusicClient.extractFirstUrl(rawUrl) ?: rawUrl.trim()
        if (url.isBlank()) return

        viewModelScope.launch {
            // 1. Playlist or album links (YouTube, YT Music, Spotify, Deezer)
            if (url.contains("list=", ignoreCase = true) ||
                url.contains("/playlist/", ignoreCase = true) ||
                url.contains("/album/", ignoreCase = true) ||
                url.contains("/browse/MPRE", ignoreCase = true)
            ) {
                _isImportingPlaylist.value = true
                val imported = PlaylistImporterAndLyrics.importFromUrl(url)
                _isImportingPlaylist.value = false
                if (imported != null && imported.tracks.isNotEmpty()) {
                    _recentUrls.value = store.addRecentUrl(url)
                    _localPlaylists.value = store.saveImportedPlaylist(imported)
                    _openedPlaylist.value = imported
                    onOpenLibrary()
                    playTrack(imported.tracks.first(), imported.tracks)
                } else {
                    _errorBanner.value = "Could not import playlist or album link"
                }
                return@launch
            }

            // 2. YouTube / YT Music track or video links
            val ytId = YouTubeMusicClient.extractYouTubeVideoId(url)
            if (!ytId.isNullOrBlank()) {
                _recentUrls.value = store.addRecentUrl(url)
                val isYtMusic = url.contains("music.youtube.com", ignoreCase = true)
                val quickTrack = YuriTrack(
                    id = ytId,
                    title = if (isYtMusic) "Loading YT Music..." else "Loading YouTube...",
                    artist = if (isYtMusic) "YouTube Music" else "YouTube",
                    thumbnailUrl = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                    isVideo = !isYtMusic,
                    isGeneralVideo = !isYtMusic
                )
                playTrack(quickTrack)
                // Enrich metadata from Up Next when it's music
                if (isYtMusic) {
                    val upNext = YouTubeMusicClient.getUpNextQueue(ytId)
                    upNext.tracks.firstOrNull { it.id == ytId }?.let { resolved ->
                        _currentTrack.value = resolved
                        persistPlaybackSnapshot()
                    }
                }
                return@launch
            }

            // 3. Spotify or Deezer track/artist links -> search & play or open artist
            val cleanQuery = url.substringAfterLast("/").substringBefore("?").replace("-", " ")
            if (url.contains("/artist/", ignoreCase = true) && cleanQuery.isNotBlank()) {
                openArtistProfile(cleanQuery)
            } else if (url.contains("spotify.com", ignoreCase = true) || url.contains("deezer.com", ignoreCase = true)) {
                _recentUrls.value = store.addRecentUrl(url)
                val track = YouTubeMusicClient.search(cleanQuery, SearchFilter.SONGS).tracks.firstOrNull()
                if (track != null) {
                    playTrack(track)
                } else {
                    _errorBanner.value = "Could not find track from link"
                }
            }
        }
    }

    fun importPlaylistFromUrl(url: String, onDone: (Boolean, String) -> Unit) {
        val cleanUrl = YouTubeMusicClient.extractFirstUrl(url) ?: url.trim()
        viewModelScope.launch {
            _isImportingPlaylist.value = true
            val imported = PlaylistImporterAndLyrics.importFromUrl(cleanUrl)
            _isImportingPlaylist.value = false
            if (imported != null && imported.tracks.isNotEmpty()) {
                _recentUrls.value = store.addRecentUrl(cleanUrl)
                _localPlaylists.value = store.saveImportedPlaylist(imported)
                onDone(true, "Imported \"${imported.title}\" (${imported.tracks.size} tracks)")
            } else {
                onDone(false, "Could not import playlist or album. Check the YouTube, Spotify, or Deezer link.")
            }
        }
    }

    /**
     * Play a video or audio track from a URL (YouTube, YT Shorts, YT Music, or direct media URL).
     */
    fun playVideoFromUrl(
        rawUrl: String,
        preferVideo: Boolean = true,
        onDone: (Boolean, String) -> Unit
    ) {
        val extracted = YouTubeMusicClient.extractFirstUrl(rawUrl) ?: rawUrl.trim()
        if (extracted.isBlank() || (!extracted.startsWith("http://", ignoreCase = true) && !extracted.startsWith("https://", ignoreCase = true))) {
            onDone(false, "URL is required. Paste a valid YouTube or direct media URL.")
            return
        }

        val ytId = YouTubeMusicClient.extractYouTubeVideoId(extracted)
        if (!ytId.isNullOrBlank()) {
            _recentUrls.value = store.addRecentUrl(extracted)
            val isYtMusic = extracted.contains("music.youtube.com", ignoreCase = true)
            val videoTrack = YuriTrack(
                id = ytId,
                title = "Loading video...",
                artist = if (isYtMusic) "YouTube Music" else "YouTube",
                thumbnailUrl = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                isVideo = preferVideo,
                isGeneralVideo = !isYtMusic
            )
            playTrack(
                track = videoTrack,
                fromPlaylist = null,
                forcePlayerMode = if (preferVideo) PlayerMode.VIDEO else PlayerMode.AUDIO
            )
            onDone(true, if (preferVideo) "Playing video" else "Playing audio")
            return
        }

        val lower = extracted.substringBefore("?").lowercase()
        val isDirectMedia = lower.endsWith(".mp4") || lower.endsWith(".m3u8") ||
            lower.endsWith(".webm") || lower.endsWith(".mkv") ||
            lower.endsWith(".mp3") || lower.endsWith(".m4a") ||
            lower.endsWith(".ogg") || lower.endsWith(".wav")
        if (isDirectMedia) {
            _recentUrls.value = store.addRecentUrl(extracted)
            val cleanName = extracted.substringAfterLast("/").substringBefore("?").ifBlank { "Video Stream" }
            val isAudioOnlyExt = lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".ogg") || lower.endsWith(".wav")
            val directTrack = YuriTrack(
                id = extracted,
                title = cleanName,
                artist = "Direct URL",
                isVideo = preferVideo && !isAudioOnlyExt,
                isGeneralVideo = preferVideo && !isAudioOnlyExt
            )
            playTrack(
                track = directTrack,
                fromPlaylist = listOf(directTrack),
                forcePlayerMode = if (preferVideo && !isAudioOnlyExt) PlayerMode.VIDEO else PlayerMode.AUDIO
            )
            onDone(true, "Playing media stream")
            return
        }

        onDone(false, "Invalid URL. Use a YouTube link (youtube.com / youtu.be) or direct .mp4/.m3u8/.mp3 URL.")
    }

    // --- Home & Moods ---
    fun loadHome() {
        viewModelScope.launch {
            _isHomeLoading.value = true
            _selectedMood.value = null
            val seed = homeRefreshSeed++
            val shelves = YouTubeMusicClient.fetchHome(
                favoriteChannels = _followedArtists.value,
                preferredArtists = store.getSelectedArtists(),
                preferredGenres = store.getSelectedGenres(),
                recentTracks = _historyTracks.value,
                likedTracks = _likedTracks.value,
                artistPlayCounts = store.getArtistPlayCounts(),
                separateMusicAndVideo = true,
                includeMusicVideos = _enableMusicVideos.value,
                refreshSeed = seed
            )
            _homeShelves.value = shelves
            _isHomeLoading.value = false
        }
    }

    // --- Dedicated Video Hub ---
    fun loadVideoHome() {
        viewModelScope.launch {
            _isVideoHomeLoading.value = true
            val shelves = YouTubeMusicClient.fetchVideoHome(
                favoriteChannels = _followedArtists.value,
                preferredArtists = store.getSelectedArtists(),
                enableGeneralYtVideo = _enableGeneralYtVideo.value
            )
            _videoShelves.value = shelves
            _isVideoHomeLoading.value = false
        }
    }

    fun updateVideoQuery(q: String) {
        _videoQuery.value = q
        videoSearchJob?.cancel()
        if (q.isBlank()) {
            _isVideoSearching.value = false
            _videoSearchResults.value = emptyList()
            return
        }
        videoSearchJob = viewModelScope.launch {
            delay(450)
            runVideoSearch(q.trim())
        }
    }

    fun setVideoSearchMode(mode: SearchFilter) {
        val effective = if (mode == SearchFilter.YT_VIDEOS && !_enableGeneralYtVideo.value) {
            SearchFilter.VIDEOS
        } else mode
        _videoSearchMode.value = effective
        val q = _videoQuery.value.trim()
        if (q.isNotBlank()) {
            videoSearchJob?.cancel()
            videoSearchJob = viewModelScope.launch { runVideoSearch(q) }
        }
    }

    fun performVideoSearch(query: String = _videoQuery.value) {
        val clean = query.trim()
        if (clean.isBlank()) return
        _videoQuery.value = clean
        videoSearchJob?.cancel()
        videoSearchJob = viewModelScope.launch { runVideoSearch(clean) }
    }

    private suspend fun runVideoSearch(clean: String) {
        if (clean.isBlank()) return
        _isVideoSearching.value = true
        try {
            val mode = if (_videoSearchMode.value == SearchFilter.YT_VIDEOS && !_enableGeneralYtVideo.value) {
                SearchFilter.VIDEOS
            } else _videoSearchMode.value
            val tracks = YouTubeMusicClient.search(clean, mode).tracks
            if (_videoQuery.value.trim() == clean) {
                _videoSearchResults.value = tracks.map {
                    it.copy(isVideo = true, isGeneralVideo = mode == SearchFilter.YT_VIDEOS)
                }
            }
        } finally {
            if (_videoQuery.value.trim() == clean) _isVideoSearching.value = false
        }
    }

    fun selectMood(mood: MoodPreset?) {
        if (mood == null || mood == _selectedMood.value) {
            loadHome()
            return
        }
        _selectedMood.value = mood
        viewModelScope.launch {
            _isHomeLoading.value = true
            val songRes = YouTubeMusicClient.search(mood.query, SearchFilter.SONGS)
            val videoRes = if (_enableMusicVideos.value) {
                YouTubeMusicClient.search("${mood.query} mv", SearchFilter.VIDEOS)
            } else {
                SearchResults()
            }
            val plRes = YouTubeMusicClient.search(mood.query, SearchFilter.PLAYLISTS)
            _homeShelves.value = listOfNotNull(
                if (songRes.tracks.isNotEmpty()) HomeShelf(
                    title = "${mood.label} songs",
                    subtitle = "Picked for you",
                    badge = mood.tag,
                    items = songRes.tracks
                ) else null,
                if (_enableMusicVideos.value && videoRes.tracks.isNotEmpty()) HomeShelf(
                    title = "${mood.label} music videos",
                    subtitle = "Watch and listen",
                    badge = "MV",
                    items = videoRes.tracks
                ) else null,
                if (plRes.playlists.isNotEmpty()) HomeShelf(
                    title = "${mood.label} playlists",
                    subtitle = "Playlists and albums",
                    badge = "LIST",
                    playlists = plRes.playlists
                ) else null
            )
            _isHomeLoading.value = false
        }
    }

    // --- Search ---
    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
        suggestionJob?.cancel()
        if (q.isBlank()) {
            searchJob?.cancel()
            _isSearching.value = false
            _searchResults.value = SearchResults()
            _searchSuggestions.value = emptyList()
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(250)
            _searchSuggestions.value = YouTubeMusicClient.getSearchSuggestions(q)
        }
        // Spotify-style: results update while typing (debounced); history is only
        // saved when the user actually opens or plays something.
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(450)
            runSearch(q.trim())
        }
    }

    private suspend fun runSearch(clean: String) {
        if (clean.isBlank()) return
        _isSearching.value = true
        try {
            val res = YouTubeMusicClient.search(clean, _searchFilter.value)
            // Ignore stale answers if the text changed meanwhile
            if (_searchQuery.value.trim() == clean) _searchResults.value = res
        } finally {
            if (_searchQuery.value.trim() == clean) _isSearching.value = false
        }
    }

    /** Save the current query to Recent searches (called when a result is used). */
    fun rememberSearchQuery() {
        val q = _searchQuery.value.trim()
        if (q.isNotBlank() && _enableQuerySearchHistory.value) {
            _searchHistory.value = store.addSearchQuery(q)
            if (_enableDirectSearchHistory.value) {
                _directSearchHistory.value = store.addDirectSearchHistory(
                    SearchHistoryEntry(
                        key = "q_${q.lowercase()}",
                        type = SearchHistoryType.QUERY,
                        title = q,
                        query = q
                    ),
                    maxItems = _searchHistoryLimit.value
                )
            }
        }
    }

    fun recordSearchTrack(track: YuriTrack) {
        if (!_enableDirectSearchHistory.value) {
            rememberSearchQuery()
            return
        }
        _directSearchHistory.value = store.addDirectSearchHistory(
            SearchHistoryEntry(
                key = "tr_${track.id}",
                type = SearchHistoryType.TRACK,
                title = track.title,
                subtitle = if (track.isVideo) "Video • ${track.artist}" else "Song • ${track.artist}",
                thumbnailUrl = track.highResThumbnail,
                track = track
            ),
            maxItems = _searchHistoryLimit.value
        )
    }

    fun recordSearchArtist(artist: YuriArtist) {
        if (!_enableDirectSearchHistory.value) {
            rememberSearchQuery()
            return
        }
        val aid = artist.browseId?.takeIf { it.isNotBlank() } ?: artist.name.lowercase()
        _directSearchHistory.value = store.addDirectSearchHistory(
            SearchHistoryEntry(
                key = "art_$aid",
                type = SearchHistoryType.ARTIST,
                title = artist.name,
                subtitle = "Artist",
                thumbnailUrl = artist.thumbnailUrl,
                artist = artist
            ),
            maxItems = _searchHistoryLimit.value
        )
    }

    fun recordSearchPlaylist(playlist: YuriPlaylist) {
        if (!_enableDirectSearchHistory.value) {
            rememberSearchQuery()
            return
        }
        _directSearchHistory.value = store.addDirectSearchHistory(
            SearchHistoryEntry(
                key = "pl_${playlist.id}",
                type = SearchHistoryType.PLAYLIST,
                title = playlist.title,
                subtitle = playlist.subtitle.ifBlank { "Playlist" },
                thumbnailUrl = playlist.thumbnailUrl,
                playlist = playlist
            ),
            maxItems = _searchHistoryLimit.value
        )
    }

    fun setSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
        val q = _searchQuery.value.trim()
        if (q.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch { runSearch(q) }
        }
    }

    fun performSearch(query: String = _searchQuery.value) {
        val clean = query.trim()
        if (clean.isBlank()) return
        _searchQuery.value = clean
        _searchSuggestions.value = emptyList()
        if (_enableQuerySearchHistory.value) {
            _searchHistory.value = store.addSearchQuery(clean)
            if (_enableDirectSearchHistory.value) {
                _directSearchHistory.value = store.addDirectSearchHistory(
                    SearchHistoryEntry(
                        key = "q_${clean.lowercase()}",
                        type = SearchHistoryType.QUERY,
                        title = clean,
                        query = clean
                    ),
                    maxItems = _searchHistoryLimit.value
                )
            }
        }

        suggestionJob?.cancel()
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(clean) }
    }

    // --- Playlists & Library ---
    fun openPlaylist(playlist: YuriPlaylist) {
        if (playlist.isLocal) {
            _openedPlaylist.value = _localPlaylists.value.find { it.id == playlist.id } ?: playlist
            return
        }
        _openedPlaylist.value = playlist
        viewModelScope.launch {
            _isPlaylistLoading.value = true
            val fetched = YouTubeMusicClient.getPlaylistTracks(playlist.browseId)
            if (fetched != null) {
                _openedPlaylist.value = fetched
            }
            _isPlaylistLoading.value = false
        }
    }

    fun closeOpenedPlaylist() {
        _openedPlaylist.value = null
    }

    fun createPlaylist(title: String, subtitle: String = "Playlist") {
        _localPlaylists.value = store.createPlaylist(title, subtitle)
    }

    fun toggleLibraryGridMode() {
        val next = !_libraryGridMode.value
        _libraryGridMode.value = next
        store.setFlag("library_grid_mode", next)
    }

    fun setLibrarySort(option: LibrarySortOption) {
        _librarySort.value = option
    }

    fun togglePinPlaylist(playlistId: String) {
        _localPlaylists.value = store.togglePinPlaylist(playlistId)
        if (_openedPlaylist.value?.id == playlistId) {
            _openedPlaylist.value = _localPlaylists.value.find { it.id == playlistId }
        }
    }

    fun duplicatePlaylist(playlistId: String) {
        _localPlaylists.value = store.duplicatePlaylist(playlistId)
    }

    fun enhancePlaylist(playlistId: String, onDone: (Int) -> Unit = {}) {
        val pl = _localPlaylists.value.find { it.id == playlistId } ?: return
        if (_isEnhancingPlaylist.value) return
        viewModelScope.launch {
            _isEnhancingPlaylist.value = true
            try {
                val existingIds = pl.tracks.map { it.id }.toSet()
                val seed = pl.tracks.shuffled().firstOrNull()
                val candidates = if (seed != null) {
                    runCatching { YouTubeMusicClient.getUpNextQueue(seed.id, seed.playlistId).tracks }
                        .getOrDefault(emptyList())
                } else {
                    val q = pl.title.ifBlank { store.getSelectedArtists().firstOrNull() ?: "japanese rock" }
                    runCatching { YouTubeMusicClient.search(q, SearchFilter.SONGS).tracks }
                        .getOrDefault(emptyList())
                }
                val fresh = candidates.filter { it.id !in existingIds && !it.isGeneralVideo }.distinctBy { it.id }.take(5)
                if (fresh.isNotEmpty()) {
                    _localPlaylists.value = store.addTracksToPlaylist(playlistId, fresh)
                    if (_openedPlaylist.value?.id == playlistId) {
                        _openedPlaylist.value = _localPlaylists.value.find { it.id == playlistId }
                    }
                }
                onDone(fresh.size)
            } finally {
                _isEnhancingPlaylist.value = false
            }
        }
    }

    fun generateSmartPlaylist(prompt: String, onDone: (Boolean, String) -> Unit) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            onDone(false, "Enter a vibe or artist name")
            return
        }
        viewModelScope.launch {
            _isImportingPlaylist.value = true
            try {
                val found = runCatching {
                    YouTubeMusicClient.search(clean, SearchFilter.SONGS).tracks
                }.getOrDefault(emptyList()).distinctBy { it.id }.take(18)
                if (found.isEmpty()) {
                    onDone(false, "Couldn't find songs for \"$clean\"")
                } else {
                    val title = clean.replaceFirstChar { it.uppercase() }
                    _localPlaylists.value = store.createPlaylistWithTracks(
                        title = title,
                        subtitle = "Smart Mix • $clean",
                        tracks = found
                    )
                    _localPlaylists.value.firstOrNull()?.let { _openedPlaylist.value = it }
                    onDone(true, "Created \"$title\" (${found.size} songs)")
                }
            } finally {
                _isImportingPlaylist.value = false
            }
        }
    }

    suspend fun quickSearchSongs(query: String): List<YuriTrack> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return runCatching { YouTubeMusicClient.search(clean, SearchFilter.SONGS).tracks }
            .getOrDefault(emptyList())
    }

    fun startSongRadio(track: YuriTrack) {
        viewModelScope.launch {
            resolvingStream = true
            _isBuffering.value = true
            val radioTracks = runCatching {
                YouTubeMusicClient.getUpNextQueue(track.id, "RDAMVM${track.id}").tracks
            }.getOrDefault(emptyList())
            val list = (listOf(track) + radioTracks.filterNot { it.id == track.id }).distinctBy { it.id }
            playTrack(
                track,
                fromPlaylist = list,
                playlistId = "RDAMVM${track.id}",
                sourceLabel = "PLAYING FROM SONG RADIO",
                sourceSubtitle = "${track.title} Radio"
            )
        }
    }

    /** "New playlist" from a song's menu: create it and put the song in it. */
    fun createPlaylistWithTrack(title: String, track: YuriTrack) {
        val before = _localPlaylists.value.map { it.id }.toSet()
        val updated = store.createPlaylist(title)
        _localPlaylists.value = updated
        updated.firstOrNull { it.id !in before }?.let { addTrackToPlaylist(it.id, track) }
    }

    fun deletePlaylist(playlistId: String) {
        _localPlaylists.value = store.deletePlaylist(playlistId)
        if (_openedPlaylist.value?.id == playlistId) {
            _openedPlaylist.value = null
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: YuriTrack) {
        _localPlaylists.value = store.addTrackToPlaylist(playlistId, track)
        if (_openedPlaylist.value?.id == playlistId) {
            _openedPlaylist.value = _localPlaylists.value.find { it.id == playlistId }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        _localPlaylists.value = store.removeTrackFromPlaylist(playlistId, trackId)
        if (_openedPlaylist.value?.id == playlistId) {
            _openedPlaylist.value = _localPlaylists.value.find { it.id == playlistId }
        }
    }

    fun toggleLike(track: YuriTrack) {
        _likedTracks.value = store.toggleLike(track)
    }

    fun isTrackLiked(trackId: String): Boolean = _likedTracks.value.any { it.id == trackId }

    // --- Playback & YT Music Queue Algorithm ---
    fun playTrack(
        track: YuriTrack,
        fromPlaylist: List<YuriTrack>? = null,
        playlistId: String? = track.playlistId,
        forcePlayerMode: PlayerMode? = null,
        sourceLabel: String? = null,
        sourceSubtitle: String? = null
    ) {
        if (fromPlaylist != null && fromPlaylist.isNotEmpty()) {
            _queue.value = fromPlaylist
            _currentIndex.value = fromPlaylist.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        } else {
            val existingIdx = _queue.value.indexOfFirst { it.id == track.id }
            if (existingIdx >= 0) {
                _currentIndex.value = existingIdx
            } else {
                _queue.value = listOf(track)
                _currentIndex.value = 0
            }
        }

        _playSourceLabel.value = when {
            !sourceLabel.isNullOrBlank() -> sourceLabel
            track.isGeneralVideo -> "PLAYING FROM YOUTUBE"
            playlistId?.startsWith("RD") == true -> "PLAYING FROM SONG RADIO"
            fromPlaylist == null && _queue.value.size > 1 -> _playSourceLabel.value
            else -> "PLAYING FROM QUEUE"
        }
        _playSourceSubtitle.value = when {
            !sourceSubtitle.isNullOrBlank() -> sourceSubtitle
            !sourceLabel.isNullOrBlank() -> track.artist
            fromPlaylist == null && _queue.value.size > 1 && _playSourceSubtitle.value.isNotBlank() -> _playSourceSubtitle.value
            else -> track.artist
        }

        val videoFeaturesEnabled = _enableMusicVideos.value || _enableGeneralYtVideo.value
        val targetMode = when {
            !videoFeaturesEnabled -> PlayerMode.AUDIO
            forcePlayerMode != null -> forcePlayerMode
            track.isGeneralVideo && _enableGeneralYtVideo.value -> PlayerMode.VIDEO
            track.isVideo && _enableMusicVideos.value && _autoVideoForMv.value -> PlayerMode.VIDEO
            else -> PlayerMode.AUDIO
        }
        _playerMode.value = targetMode

        startPlayingTrack(track, fetchUpNext = fromPlaylist == null, playlistId = playlistId, resumePositionMs = 0L)
    }

    /** Switch to or find the official Music Video (MV) for any track and play it in Video mode. */
    fun playAsVideo(track: YuriTrack) {
        if (!_enableMusicVideos.value && !_enableGeneralYtVideo.value) return
        if (_currentTrack.value?.id == track.id && _hasVideoAvailable.value) {
            if (_playerMode.value != PlayerMode.VIDEO) togglePlayerMode()
            return
        }
        if (track.isVideo) {
            playTrack(track, forcePlayerMode = PlayerMode.VIDEO)
            return
        }
        viewModelScope.launch {
            val mvMatch = runCatching {
                YouTubeMusicClient.search("${track.title} ${track.artist} official mv", SearchFilter.VIDEOS)
                    .tracks.firstOrNull()
            }.getOrNull()
            val target = mvMatch ?: track.copy(isVideo = true)
            playTrack(target, forcePlayerMode = PlayerMode.VIDEO)
        }
    }

    private fun recordTrackPlayed(track: YuriTrack) {
        if (_privateSession.value || track.title.startsWith("Loading")) return
        val toVideoHistory = track.isGeneralVideo || (track.isVideo && _separateVideoHistory.value)
        if (toVideoHistory) {
            _videoHistoryTracks.value = store.recordVideoHistory(track)
        } else {
            _historyTracks.value = store.recordHistory(track)
            store.incrementArtistPlayCount(track.artist)
        }
    }

    private fun startPlayingTrack(
        track: YuriTrack,
        fetchUpNext: Boolean,
        playlistId: String? = track.playlistId,
        resumePositionMs: Long = 0L
    ) {
        playJob?.cancel()
        _currentTrack.value = track
        resolvingStream = true
        _isBuffering.value = true
        // Like Spotify: the old song stops right away instead of playing on while the new one loads.
        mediaController?.pause()
        _positionMs.value = resumePositionMs.coerceAtLeast(0L)
        _durationMs.value = track.durationSeconds * 1000L
        _syncedLyrics.value = emptyList()
        _lyricsText.value = null
        subtitleJob?.cancel()
        _videoSubtitles.value = emptyList()
        _selectedSubtitleTrack.value = null
        _subtitleCues.value = emptyList()
        _isSubtitlesLoading.value = false
        _hasVideoAvailable.value = track.isVideo
        _errorBanner.value = null
        recordTrackPlayed(track)
        persistPlaybackSnapshot()
        syncDiscordPlayback()

        playJob = viewModelScope.launch {
            val offlineFile = offlineManager.getOfflineFile(track.id)
            val cachedLyrics = offlineManager.getOfflineLyrics(track.id)
            if (cachedLyrics != null) {
                _syncedLyrics.value = cachedLyrics.first
                _lyricsText.value = cachedLyrics.second
            }

            if (offlineFile != null && (_preferOfflinePlayback.value || !offlineManager.isNetworkAvailable())) {
                _hasVideoAvailable.value = false
                if (_playerMode.value == PlayerMode.VIDEO) {
                    _playerMode.value = PlayerMode.AUDIO
                }
                playUrlOnController(Uri.fromFile(offlineFile).toString(), track, startPositionMs = resumePositionMs)
                if (offlineManager.isNetworkAvailable()) {
                    launch {
                        val upNext = runCatching { YouTubeMusicClient.getUpNextQueue(track.id, playlistId) }.getOrNull()
                        if (fetchUpNext && upNext != null && upNext.tracks.isNotEmpty()) {
                            val merged = (listOf(track) + upNext.tracks.filterNot { it.id == track.id })
                            _queue.value = merged
                            _currentIndex.value = 0
                            persistPlaybackSnapshot()
                            prefetchNextInQueue(track.id)
                        }
                        if (cachedLyrics == null && upNext != null && !track.isGeneralVideo) {
                            _isLyricsLoading.value = true
                            val (lrcLines, plainText) = PlaylistImporterAndLyrics.getSyncedLyrics(
                                title = track.title,
                                artist = track.artist,
                                lyricsBrowseId = upNext.lyricsBrowseId
                            )
                            _syncedLyrics.value = lrcLines
                            _lyricsText.value = plainText
                            _isLyricsLoading.value = false
                        }
                    }
                }
                return@launch
            }

            // Fetch Up Next queue + Synced LRC / YT Music Lyrics in parallel
            launch {
                if (track.isGeneralVideo) {
                    if (fetchUpNext) {
                        val related = YouTubeMusicClient.getRelatedYouTubeVideos(track.id)
                        if (related.isNotEmpty()) {
                            _queue.value = listOf(track) + related.filterNot { it.id == track.id }
                            _currentIndex.value = 0
                            persistPlaybackSnapshot()
                        }
                    }
                } else {
                    val upNext = YouTubeMusicClient.getUpNextQueue(track.id, playlistId)
                    if (fetchUpNext && upNext.tracks.isNotEmpty()) {
                        val merged = (listOf(track) + upNext.tracks.filterNot { it.id == track.id })
                        _queue.value = merged
                        _currentIndex.value = 0
                        persistPlaybackSnapshot()
                        prefetchNextInQueue(track.id)
                    }
                    _isLyricsLoading.value = true
                    val (lrcLines, plainText) = PlaylistImporterAndLyrics.getSyncedLyrics(
                        title = track.title,
                        artist = track.artist,
                        lyricsBrowseId = upNext.lyricsBrowseId
                    )
                    _syncedLyrics.value = lrcLines
                    _lyricsText.value = plainText
                    _isLyricsLoading.value = false
                }
            }

            // Resolve playable Audio & Video stream URLs with selected quality
            val streams = YouTubeMusicClient.resolveStreams(
                videoId = track.id,
                audioQuality = _audioQuality.value,
                videoQuality = _videoQuality.value,
                preferSubtitles = track.isGeneralVideo
            )
            if (streams == null) {
                resolvingStream = false
                _isBuffering.value = false
                skipUnplayable(track)
                return@launch
            }
            currentStreamResult = streams
            val resolvedTrack = if (track.title.startsWith("Loading") && streams.title.isNotBlank()) {
                track.copy(
                    title = streams.title,
                    artist = streams.artist.ifBlank { track.artist },
                    thumbnailUrl = streams.thumbnailUrl.ifBlank { track.thumbnailUrl },
                    durationSeconds = (streams.durationMs / 1000L).coerceAtLeast(track.durationSeconds)
                ).also { updated ->
                    _currentTrack.value = updated
                    _queue.value = _queue.value.map { if (it.id == updated.id) updated else it }
                    recordTrackPlayed(updated)
                }
            } else {
                track
            }
            _hasVideoAvailable.value = streams.hasVideo
            if (!streams.hasVideo && _playerMode.value == PlayerMode.VIDEO) {
                _playerMode.value = PlayerMode.AUDIO
            }
            if (streams.durationMs > 0) {
                _durationMs.value = streams.durationMs
            }
            _videoSubtitles.value = streams.subtitles
            autoSelectSubtitleIfNeeded(resolvedTrack, streams.subtitles)

            playResolvedStream(streams, resolvedTrack, startPositionMs = resumePositionMs)
            prefetchNextInQueue(resolvedTrack.id)
        }
    }

    private fun prefetchNextInQueue(currentTrackId: String) {
        val q = _queue.value
        val curIdx = _currentIndex.value
        if (q.isEmpty() || curIdx !in q.indices) return
        val upcoming = q.drop(curIdx + 1)
            .filter { it.id != currentTrackId && offlineManager.getOfflineFile(it.id) == null }
            .take(2)
        if (upcoming.isEmpty()) return

        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch(Dispatchers.IO) {
            for (nextTrack in upcoming) {
                if (_currentTrack.value?.id != currentTrackId) break
                YouTubeMusicClient.prefetchStream(
                    videoId = nextTrack.id,
                    audioQuality = _audioQuality.value,
                    videoQuality = _videoQuality.value
                )
            }
        }
    }

    private fun autoSelectSubtitleIfNeeded(
        track: YuriTrack,
        subtitles: List<VideoSubtitleTrack>
    ) {
        if (subtitles.isNotEmpty() && preferredSubtitleLang != "" && _selectedSubtitleTrack.value == null) {
            val shouldAutoEnable = track.isGeneralVideo || !preferredSubtitleLang.isNullOrBlank()
            if (shouldAutoEnable) {
                pickDefaultSubtitle(subtitles, preferredSubtitleLang)?.let { picked ->
                    selectVideoSubtitle(picked, persistChoice = false)
                }
            }
        }
    }

    private fun pickDefaultSubtitle(
        tracks: List<VideoSubtitleTrack>,
        preferredLang: String?
    ): VideoSubtitleTrack? {
        if (tracks.isEmpty()) return null
        val deviceLang = java.util.Locale.getDefault().language.lowercase()
        val candidates = listOfNotNull(
            preferredLang?.takeIf { it.isNotBlank() }?.lowercase(),
            deviceLang.takeIf { it.isNotBlank() },
            "id",
            "en"
        ).distinct()
        for (lang in candidates) {
            tracks.firstOrNull { !it.isAutoGenerated && it.languageCode.lowercase().startsWith(lang) }?.let { return it }
            tracks.firstOrNull { it.languageCode.lowercase().startsWith(lang) }?.let { return it }
        }
        return tracks.firstOrNull { !it.isAutoGenerated } ?: tracks.first()
    }

    fun selectVideoSubtitle(track: VideoSubtitleTrack?, persistChoice: Boolean = true) {
        subtitleJob?.cancel()
        _selectedSubtitleTrack.value = track
        if (persistChoice) {
            preferredSubtitleLang = track?.languageCode ?: ""
            store.setPrefString("preferred_subtitle_lang", preferredSubtitleLang)
        }
        if (track == null) {
            _subtitleCues.value = emptyList()
            _isSubtitlesLoading.value = false
            if (_currentTrack.value?.isGeneralVideo == true) {
                _syncedLyrics.value = emptyList()
            }
            return
        }
        subtitleJob = viewModelScope.launch {
            _isSubtitlesLoading.value = true
            val cues = YouTubeMusicClient.fetchVideoSubtitles(track.url)
            if (_selectedSubtitleTrack.value?.url == track.url) {
                _subtitleCues.value = cues
                _isSubtitlesLoading.value = false
                if (_currentTrack.value?.isGeneralVideo == true) {
                    _syncedLyrics.value = cues.map { LyricLine(it.startMs, it.text) }
                }
            }
        }
    }

    private fun playResolvedStream(
        streams: StreamResult,
        track: YuriTrack,
        startPositionMs: Long,
        allowMerged: Boolean = true
    ) {
        val wantVideo = _playerMode.value == PlayerMode.VIDEO && streams.hasVideo
        if (wantVideo && allowMerged &&
            _videoQuality.value.maxHeight >= 720 &&
            !streams.videoOnlyUrl.isNullOrBlank() &&
            !streams.audioUrl.isNullOrBlank()
        ) {
            val metadata = buildMediaMetadata(track)
            val videoItem = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(streams.videoOnlyUrl)
                .setMediaMetadata(metadata)
                .build()
            if (YuriMediaService.playMergedMedia(videoItem, streams.audioUrl, startPositionMs)) {
                isUsingMergedVideo = true
                mediaController?.playbackParameters = PlaybackParameters(_playbackSpeed.value, _playbackPitch.value)
                resolvingStream = false
                refreshBuffering()
                YuriMusicWidgetProvider.refreshAll(
                    getApplication(), track.title, track.artist, true, artUrl = track.highResThumbnail
                )
                persistPlaybackSnapshot()
                return
            }
        }

        isUsingMergedVideo = false
        val urlToPlay = if (wantVideo) {
            streams.videoUrl ?: streams.audioUrl
        } else {
            streams.audioUrl ?: streams.videoUrl
        }

        if (urlToPlay.isNullOrBlank()) {
            resolvingStream = false
            _isBuffering.value = false
            skipUnplayable(track)
            return
        }

        playUrlOnController(urlToPlay, track, startPositionMs = startPositionMs)
    }

    private fun buildMediaMetadata(track: YuriTrack): MediaMetadata =
        MediaMetadata.Builder()
            .setTitle(track.title)
            .setDisplayTitle(track.title)
            .setArtist(track.artist)
            .setSubtitle(track.artist)
            .setArtworkUri(Uri.parse(track.highResThumbnail))
            .build()

    private fun playUrlOnController(url: String, track: YuriTrack, startPositionMs: Long) {
        val controller = mediaController ?: run {
            resolvingStream = false
            _isBuffering.value = false
            return
        }
        val metadata = buildMediaMetadata(track)

        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(url)
            .setMediaMetadata(metadata)
            .build()

        // Replace the item in one step. stop() + clearMediaItems() first left the media session
        // empty for a moment, and the notification / lock screen could keep the first song's
        // title and cover instead of switching to the new one.
        controller.setMediaItem(mediaItem, startPositionMs)
        controller.playbackParameters = PlaybackParameters(_playbackSpeed.value, _playbackPitch.value)
        controller.prepare()
        controller.play()
        resolvingStream = false
        refreshBuffering()
        YuriMusicWidgetProvider.refreshAll(
            getApplication(), track.title, track.artist, true, artUrl = track.highResThumbnail
        )
        persistPlaybackSnapshot()
    }

    fun resumeFromWidget() {
        if (_currentTrack.value == null) {
            restoreLastPlaybackIfNeeded()
        }
        val curTrack = _currentTrack.value ?: return
        val controller = mediaController
        if (controller == null) {
            pendingAutoResumePositionMs = _positionMs.value
            return
        }
        if (controller.mediaItemCount == 0 || controller.currentMediaItem?.mediaId != curTrack.id) {
            startPlayingTrack(
                track = curTrack,
                fetchUpNext = _queue.value.size <= 1,
                playlistId = curTrack.playlistId,
                resumePositionMs = _positionMs.value
            )
        } else if (!controller.playWhenReady) {
            controller.play()
            _isPlaying.value = true
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        val curTrack = _currentTrack.value
        // If restored from a cold launch (no media loaded in ExoPlayer yet), resolve and resume!
        if (curTrack != null && (controller.mediaItemCount == 0 || controller.currentMediaItem?.mediaId != curTrack.id)) {
            startPlayingTrack(
                track = curTrack,
                fetchUpNext = _queue.value.size <= 1,
                playlistId = curTrack.playlistId,
                resumePositionMs = _positionMs.value
            )
            return
        }
        // Use playWhenReady, not isPlaying: isPlaying is false while buffering,
        // which made "pause" during loading call play() again (nothing happened).
        fadeJob?.cancel()
        if (controller.playWhenReady && controller.playbackState != Player.STATE_ENDED) {
            if (_smoothFadeEnabled.value) {
                fadeJob = viewModelScope.launch {
                    val steps = 6
                    for (i in steps - 1 downTo 0) {
                        controller.volume = i.toFloat() / steps
                        delay(25)
                    }
                    controller.pause()
                    controller.volume = 1f
                    _isPlaying.value = false
                    persistPlaybackSnapshot()
                    syncDiscordPlayback()
                }
            } else {
                controller.pause()
                _isPlaying.value = false
                persistPlaybackSnapshot()
                syncDiscordPlayback()
            }
        } else {
            if (controller.playbackState == Player.STATE_ENDED) controller.seekTo(0L)
            if (_smoothFadeEnabled.value) {
                controller.volume = 0f
                controller.play()
                _isPlaying.value = true
                syncDiscordPlayback()
                fadeJob = viewModelScope.launch {
                    val steps = 6
                    for (i in 1..steps) {
                        controller.volume = i.toFloat() / steps
                        delay(25)
                    }
                }
            } else {
                controller.volume = 1f
                controller.play()
                _isPlaying.value = true
                syncDiscordPlayback()
            }
        }
    }

    fun seekTo(ms: Long) {
        mediaController?.seekTo(ms.coerceAtLeast(0L))
        _positionMs.value = ms.coerceAtLeast(0L)
        persistPlaybackSnapshot()
        syncDiscordPlayback()
    }

    fun togglePlayerMode() {
        if (_playerMode.value == PlayerMode.AUDIO) {
            if (!_hasVideoAvailable.value || (!_enableMusicVideos.value && !_enableGeneralYtVideo.value)) return
        }
        val newMode = if (_playerMode.value == PlayerMode.AUDIO) PlayerMode.VIDEO else PlayerMode.AUDIO
        _playerMode.value = newMode
        val track = _currentTrack.value ?: return
        val streams = currentStreamResult ?: return
        val currentPos = mediaController?.currentPosition ?: _positionMs.value
        playResolvedStream(streams, track, startPositionMs = currentPos)
    }

    fun setAudioQuality(quality: AudioQuality) {
        _audioQuality.value = quality
        store.setAudioQuality(quality)
        reloadCurrentWithQuality()
    }

    fun setVideoQuality(quality: VideoQuality) {
        _videoQuality.value = quality
        store.setVideoQuality(quality)
        reloadCurrentWithQuality()
    }

    private fun reloadCurrentWithQuality() {
        val track = _currentTrack.value ?: return
        val currentPos = mediaController?.currentPosition ?: _positionMs.value
        viewModelScope.launch {
            val streams = YouTubeMusicClient.resolveStreams(
                videoId = track.id,
                audioQuality = _audioQuality.value,
                videoQuality = _videoQuality.value,
                preferSubtitles = track.isGeneralVideo
            ) ?: return@launch
            currentStreamResult = streams
            _hasVideoAvailable.value = streams.hasVideo
            if (streams.subtitles.isNotEmpty()) {
                _videoSubtitles.value = streams.subtitles
                autoSelectSubtitleIfNeeded(track, streams.subtitles)
            }
            playResolvedStream(streams, track, startPositionMs = currentPos)
        }
    }

    fun playNext() {
        val q = _queue.value
        if (q.isEmpty()) return

        if (_isShuffle.value && q.size > 1) {
            // Prefer songs not played yet this session; when all are played, autoplay adds more
            val fresh = q.indices.filter { it != _currentIndex.value && q[it].id !in shufflePlayed }
            val pool = fresh.ifEmpty { q.indices.filter { it != _currentIndex.value } }
            val nextIdx = pool.random()
            _currentIndex.value = nextIdx
            shufflePlayed += q[nextIdx].id
            startPlayingTrack(q[nextIdx], fetchUpNext = false)
            ensureEndlessQueue()
            return
        }

        val nextIdx = _currentIndex.value + 1
        if (nextIdx < q.size) {
            _currentIndex.value = nextIdx
            startPlayingTrack(q[nextIdx], fetchUpNext = false)
            ensureEndlessQueue()
        } else if (_repeatMode.value == RepeatMode.ALL) {
            _currentIndex.value = 0
            startPlayingTrack(q[0], fetchUpNext = false)
        } else if (_isAutoplay.value) {
            // Endless ("live") playback: never stop, keep finding songs (retrying if offline)
            viewModelScope.launch {
                resolvingStream = true
                _isBuffering.value = true
                var more: List<YuriTrack> = emptyList()
                for (attempt in 0 until 6) {
                    more = findMoreTracks(_queue.value)
                    if (more.isNotEmpty()) break
                    delay(2000L * (attempt + 1))
                }
                resolvingStream = false
                _isBuffering.value = false
                if (more.isEmpty()) {
                    _errorBanner.value = "Couldn't find more songs. Check your connection."
                    return@launch
                }
                val base = _queue.value
                _queue.value = base + more
                _currentIndex.value = base.size
                startPlayingTrack(_queue.value[base.size], fetchUpNext = false)
            }
        }
    }


    /** Keep at least a few songs ahead in the queue while Autoplay is on. */
    private fun ensureEndlessQueue() {
        if (!_isAutoplay.value || isExtendingQueue) return
        val q = _queue.value
        if (q.isEmpty()) return
        val ahead = if (_isShuffle.value) q.count { it.id !in shufflePlayed } else q.size - 1 - _currentIndex.value
        if (ahead > 3) return
        isExtendingQueue = true
        viewModelScope.launch {
            try {
                val more = findMoreTracks(_queue.value)
                if (more.isNotEmpty()) {
                    val ids = _queue.value.map { it.id }.toSet()
                    _queue.value = _queue.value + more.filter { it.id !in ids }
                }
            } finally {
                isExtendingQueue = false
            }
        }
    }

    /**
     * Find new tracks: for general YouTube videos, fetch related YT videos; for music,
     * use YT Music "up next", then artist radio, then Home recommendations.
     */
    private suspend fun findMoreTracks(queue: List<YuriTrack>): List<YuriTrack> {
        val ids = queue.map { it.id }.toSet()
        val current = _currentTrack.value ?: queue.lastOrNull()
        if (current?.isGeneralVideo == true) {
            val relatedYt = runCatching { YouTubeMusicClient.getRelatedYouTubeVideos(current.id) }
                .getOrDefault(emptyList())
                .filter { it.id !in ids }
            if (relatedYt.isNotEmpty()) return relatedYt
        }

        val seeds = (listOfNotNull(_currentTrack.value, queue.lastOrNull()) + queue.takeLast(12).shuffled())
            .distinctBy { it.id }
            .take(4)
        for (seed in seeds) {
            val related = runCatching { YouTubeMusicClient.getUpNextQueue(seed.id, seed.playlistId).tracks }
                .getOrDefault(emptyList())
                .filter { it.id !in ids && !it.isGeneralVideo }
                .distinctBy { it.id }
            if (related.size >= 3) return related
        }
        val artist = current?.artist.orEmpty()
        if (artist.isNotBlank()) {
            val radio = runCatching { YouTubeMusicClient.search("$artist radio", SearchFilter.SONGS).tracks }
                .getOrDefault(emptyList())
                .filter { it.id !in ids }
            if (radio.isNotEmpty()) return radio.shuffled().take(20)
        }
        return _homeShelves.value.flatMap { it.items }
            .filter { it.id !in ids && !it.isGeneralVideo }
            .distinctBy { it.id }
            .shuffled()
            .take(20)
    }

    /** A song couldn't be loaded: skip it automatically (Spotify-style), but don't loop forever. */
    private fun skipUnplayable(track: YuriTrack) {
        if (!_autoSkipErrorEnabled.value) {
            _errorBanner.value = "Gagal memutar \"${track.title}\". Periksa koneksi atau unduh untuk offline."
            return
        }
        consecutiveFailures++
        if (consecutiveFailures >= 5) {
            consecutiveFailures = 0
            _errorBanner.value = "Several songs failed to load. Check your connection."
            return
        }
        _errorBanner.value = "Skipped \"${track.title}\" (unavailable)"
        viewModelScope.launch {
            delay(1200)
            if (_currentTrack.value?.id == track.id) playNext()
        }
    }

    private fun recoverFromPlaybackError() {
        val track = _currentTrack.value ?: return
        val resumeAt = mediaController?.currentPosition ?: _positionMs.value
        val existingStreams = currentStreamResult
        if (isUsingMergedVideo && existingStreams != null) {
            // Fall back from merged adaptive stream to muxed progressive stream cleanly
            isUsingMergedVideo = false
            playResolvedStream(existingStreams, track, startPositionMs = resumeAt, allowMerged = false)
            return
        }
        if (errorRetryTrackId != track.id) {
            // First error for this song: fresh stream link, continue from the same position
            errorRetryTrackId = track.id
            YouTubeMusicClient.invalidateStreamCache(track.id)
            viewModelScope.launch {
                val streams = runCatching {
                    YouTubeMusicClient.resolveStreams(track.id, _audioQuality.value, _videoQuality.value)
                }.getOrNull()
                if (streams == null) {
                    skipUnplayable(track)
                } else {
                    currentStreamResult = streams
                    playResolvedStream(streams, track, startPositionMs = resumeAt, allowMerged = false)
                }
            }
        } else {
            skipUnplayable(track)
        }
    }

    fun playPrevious() {
        val pos = mediaController?.currentPosition ?: 0L
        if (pos > 3000L) {
            seekTo(0L)
            return
        }
        val q = _queue.value
        if (q.isEmpty()) return
        val prevIdx = _currentIndex.value - 1
        if (prevIdx >= 0) {
            _currentIndex.value = prevIdx
            startPlayingTrack(q[prevIdx], fetchUpNext = false)
        } else if (_repeatMode.value == RepeatMode.ALL) {
            _currentIndex.value = q.lastIndex
            startPlayingTrack(q.last(), fetchUpNext = false)
        } else {
            seekTo(0L)
        }
    }

    private fun handleTrackEnded() {
        if (_sleepEndOfTrack.value) {
            _sleepEndOfTrack.value = false
            _sleepTimerMinutes.value = null
            mediaController?.pause()
            return
        }
        if (_repeatMode.value == RepeatMode.ONE) {
            seekTo(0L)
            mediaController?.play()
            return
        }
        playNext()
    }

    private fun extendQueueFromYTMusic(seedTrack: YuriTrack) {
        viewModelScope.launch {
            val upNext = YouTubeMusicClient.getUpNextQueue(seedTrack.id, seedTrack.playlistId)
            val currentIds = _queue.value.map { it.id }.toSet()
            val fresh = upNext.tracks.filterNot { it.id in currentIds }
            if (fresh.isNotEmpty()) {
                _queue.value = _queue.value + fresh
            }
        }
    }

    // --- Queue Controls ---
    fun addToQueue(track: YuriTrack) {
        if (_queue.value.none { it.id == track.id }) {
            _queue.value = _queue.value + track
            persistPlaybackSnapshot()
        }
    }

    fun playNextInQueue(track: YuriTrack) {
        val current = _queue.value.filterNot { it.id == track.id }.toMutableList()
        val insertAt = (_currentIndex.value + 1).coerceIn(0, current.size)
        current.add(insertAt, track)
        _queue.value = current
        persistPlaybackSnapshot()
    }

    fun removeFromQueue(index: Int) {
        val q = _queue.value.toMutableList()
        if (index !in q.indices || index == _currentIndex.value) return
        q.removeAt(index)
        if (index < _currentIndex.value) {
            _currentIndex.value = (_currentIndex.value - 1).coerceAtLeast(0)
        }
        _queue.value = q
        persistPlaybackSnapshot()
    }

    fun shuffleUpcomingQueue() {
        val q = _queue.value
        val cur = _currentIndex.value
        if (cur !in q.indices || cur >= q.lastIndex) return
        val beforeAndCurrent = q.subList(0, cur + 1)
        val upcoming = q.subList(cur + 1, q.size).shuffled()
        _queue.value = beforeAndCurrent + upcoming
        persistPlaybackSnapshot()
    }

    fun clearUpcomingQueue() {
        val q = _queue.value
        val cur = _currentIndex.value
        if (cur !in q.indices) return
        _queue.value = q.subList(0, cur + 1)
        persistPlaybackSnapshot()
    }

    fun playQueueIndex(index: Int) {
        val q = _queue.value
        if (index !in q.indices) return
        _currentIndex.value = index
        startPlayingTrack(q[index], fetchUpNext = false)
    }

    // --- Modes & Audio Effects ---
    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
        store.setShuffle(_isShuffle.value)
        YuriMediaService.syncModes(_isShuffle.value, _repeatMode.value.ordinal)
    }

    fun cycleRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        store.setRepeatMode(_repeatMode.value)
        YuriMediaService.syncModes(_isShuffle.value, _repeatMode.value.ordinal)
    }

    fun toggleAutoplay() {
        _isAutoplay.value = !_isAutoplay.value
        store.setFlag("autoplay", _isAutoplay.value)
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        mediaController?.playbackParameters = PlaybackParameters(speed, _playbackPitch.value)
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        _playbackSpeed.value = speed
        _playbackPitch.value = pitch
        mediaController?.playbackParameters = PlaybackParameters(speed, pitch)
    }

    fun setAbLoopA() {
        _abLoopStartMs.value = mediaController?.currentPosition ?: _positionMs.value
    }

    fun setAbLoopB() {
        _abLoopEndMs.value = mediaController?.currentPosition ?: _positionMs.value
    }

    fun clearAbLoop() {
        _abLoopStartMs.value = null
        _abLoopEndMs.value = null
    }

    @OptIn(UnstableApi::class)
    /** Presets load into the parametric EQ (Equalizer314 engine). */
    fun applyEqualizer(preset: EqualizerPreset) {
        _eqPreset.value = preset
        val engine = com.yurimusic.audio.YuriEqEngine
        engine.init(getApplication())
        engine.loadPreset(preset.label, engine.bandsFromGains(preset.bandLevels.map { it / 100f }))
    }

    fun setSleepTimer(minutes: Int?, endOfTrack: Boolean = false) {
        sleepJob?.cancel()
        _sleepEndOfTrack.value = endOfTrack
        _sleepTimerMinutes.value = minutes
        if (minutes != null && minutes > 0) {
            sleepJob = viewModelScope.launch {
                var remaining = minutes
                while (remaining > 0) {
                    delay(60_000L)
                    remaining--
                    _sleepTimerMinutes.value = remaining
                }
                _sleepTimerMinutes.value = null
                mediaController?.pause()
            }
        }
    }

    fun clearError() {
        _errorBanner.value = null
    }

    override fun onCleared() {
        persistPlaybackSnapshot()
        DiscordRpcManager.shutdown()
        mediaController?.release()
        super.onCleared()
    }
}
