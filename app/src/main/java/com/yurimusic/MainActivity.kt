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

package com.yurimusic

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.yurimusic.data.model.SearchHistoryType
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.GreenYuriMangaBackground
import com.yurimusic.ui.screens.ArtistProfileScreen
import com.yurimusic.ui.screens.FullPlayerSheet
import com.yurimusic.ui.screens.HomeScreen
import com.yurimusic.ui.screens.OnboardingScreen
import com.yurimusic.ui.screens.PlaylistScreen
import com.yurimusic.ui.screens.SearchScreen
import com.yurimusic.ui.screens.SettingsScreen
import com.yurimusic.ui.screens.VideosScreen
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors
import com.yurimusic.ui.theme.YuriMusicTheme
import com.yurimusic.ui.viewmodel.MainViewModel

private enum class MainTab(val label: String, val railLabel: String = label) {
    HOME("Home"),
    SEARCH("Search"),
    PLAYLIST("Your Library", "Library")
}

class MainActivity : ComponentActivity() {

    private val notifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val pendingDeepLink = mutableStateOf<String?>(null)
    /** Set when the "update available" notification is tapped. */
    private val pendingOpenUpdate = mutableStateOf(false)
    /** Set when the home-screen widget play button cold-opens the app. */
    private val pendingWidgetResume = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        extractDeepLink(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val vm: MainViewModel = viewModel()
            val isMangaLight by vm.isMangaLight.collectAsState()
            val accentColorArgb by vm.accentColorArgb.collectAsState()

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    window.statusBarColor = AndroidColor.TRANSPARENT
                    window.navigationBarColor = AndroidColor.TRANSPARENT
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = isMangaLight
                    controller.isAppearanceLightNavigationBars = isMangaLight
                }
            }

            YuriMusicTheme(
                isMangaLight = isMangaLight,
                accentColorArgb = accentColorArgb
            ) {
                val isPlayingNow by vm.isPlaying.collectAsState()
                androidx.compose.runtime.CompositionLocalProvider(
                    com.yurimusic.ui.components.LocalIsPlaying provides isPlayingNow
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier.fillMaxSize()
                    ) {
                        // App loads underneath while the opening animation plays
                        YuriMusicRoot(
                            vm = vm,
                            pendingLink = pendingDeepLink.value,
                            onConsumeLink = { pendingDeepLink.value = null },
                            openUpdate = pendingOpenUpdate.value,
                            onConsumeOpenUpdate = { pendingOpenUpdate.value = false },
                            widgetResume = pendingWidgetResume.value,
                            onConsumeWidgetResume = { pendingWidgetResume.value = false }
                        )
                        var showSplash by remember { mutableStateOf(!splashShown) }
                        if (showSplash) {
                            com.yurimusic.ui.screens.SplashScreen(onFinished = {
                                splashShown = true
                                showSplash = false
                            })
                        }
                    }
                }
            }
        }
    }

    companion object {
        /** The opening animation plays once per app launch, not on every return from background. */
        private var splashShown = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(com.yurimusic.widget.YuriMusicWidgetProvider.EXTRA_WIDGET_RESUME_PLAY, false)) {
            intent.removeExtra(com.yurimusic.widget.YuriMusicWidgetProvider.EXTRA_WIDGET_RESUME_PLAY)
            pendingWidgetResume.value = true
            return
        }
        if (intent.getBooleanExtra(com.yurimusic.update.UpdateManager.EXTRA_OPEN_UPDATE, false)) {
            intent.removeExtra(com.yurimusic.update.UpdateManager.EXTRA_OPEN_UPDATE)
            pendingOpenUpdate.value = true
            return
        }
        val url = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { txt ->
                Regex("https?://\\S+").find(txt)?.value ?: txt
            }
            else -> null
        }
        if (!url.isNullOrBlank()) {
            pendingDeepLink.value = url
        }
    }
}

@Composable
private fun YuriMusicRoot(
    vm: MainViewModel,
    pendingLink: String?,
    onConsumeLink: () -> Unit,
    openUpdate: Boolean = false,
    onConsumeOpenUpdate: () -> Unit = {},
    widgetResume: Boolean = false,
    onConsumeWidgetResume: () -> Unit = {}
) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    val updateState by vm.updateState.collectAsState()
    val autoCheckUpdates by vm.autoCheckUpdates.collectAsState()
    val updateNotifications by vm.updateNotifications.collectAsState()
    val showUpdatePopup by vm.showUpdatePopup.collectAsState()
    LaunchedEffect(openUpdate) {
        if (openUpdate) {
            vm.openUpdatePopup()
            onConsumeOpenUpdate()
        }
    }
    LaunchedEffect(widgetResume) {
        if (widgetResume) {
            vm.resumeFromWidget()
            onConsumeWidgetResume()
        }
    }
    if (showUpdatePopup) {
        com.yurimusic.ui.components.UpdatePopup(
            state = updateState,
            currentVersion = com.yurimusic.update.UpdateManager.installedVersion(context),
            onUpdate = vm::startUpdate,
            onCancelDownload = vm::cancelUpdateDownload,
            onLater = vm::dismissUpdatePopup,
            onSkip = vm::skipThisUpdate,
            onOpenReleasePage = { url -> com.yurimusic.update.UpdateManager.openReleasePage(context, url) }
        )
    }
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<YuriTrack?>(null) }
    var openQueueSignal by remember { mutableStateOf(0) }
    // Reset once the player closes, so opening it normally doesn't jump to the queue
    LaunchedEffect(isPlayerExpanded) { if (!isPlayerExpanded) openQueueSignal = 0 }
    // Liked Songs / Recently played opened from Home or Library
    var libraryCollection by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingLink) {
        if (!pendingLink.isNullOrBlank()) {
            vm.handleIncomingLink(pendingLink) {
                activeTab = MainTab.PLAYLIST
            }
            onConsumeLink()
        }
    }

    val isMangaLight by vm.isMangaLight.collectAsState()
    val accentColorArgb by vm.accentColorArgb.collectAsState()
    val useStaticCover by vm.useStaticCover.collectAsState()

    val showOnboarding by vm.showOnboarding.collectAsState()
    val openedArtist by vm.openedArtist.collectAsState()
    val isArtistLoading by vm.isArtistLoading.collectAsState()
    val followedArtists by vm.followedArtists.collectAsState()
    val isImportingPlaylist by vm.isImportingPlaylist.collectAsState()

    val homeShelves by vm.homeShelves.collectAsState()
    val isHomeLoading by vm.isHomeLoading.collectAsState()
    val selectedMood by vm.selectedMood.collectAsState()
    val dailyMixDismissedDay by vm.dailyMixDismissedDay.collectAsState()
    val showDailyMix by vm.showDailyMix.collectAsState()
    val artworkBackground by vm.artworkBackground.collectAsState()
    val skipSilence by vm.skipSilence.collectAsState()
    val pauseOnDisconnect by vm.pauseOnDisconnect.collectAsState()
    val pauseForOtherApps by vm.pauseForOtherApps.collectAsState()
    val keepScreenOn by vm.keepScreenOn.collectAsState()
    val phoneEffects by vm.phoneEffects.collectAsState()
    val enableMusicVideos by vm.enableMusicVideos.collectAsState()
    val enableGeneralYtVideo by vm.enableGeneralYtVideo.collectAsState()
    val autoVideoForMv by vm.autoVideoForMv.collectAsState()
    val separateVideoHistory by vm.separateVideoHistory.collectAsState()
    val autoResumeOnLaunch by vm.autoResumeOnLaunch.collectAsState()
    val recentUrls by vm.recentUrls.collectAsState()

    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                vm.persistPlaybackSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val searchQuery by vm.searchQuery.collectAsState()
    val searchFilter by vm.searchFilter.collectAsState()
    val searchResults by vm.searchResults.collectAsState()
    val searchSuggestions by vm.searchSuggestions.collectAsState()
    val searchHistory by vm.searchHistory.collectAsState()
    val isSearching by vm.isSearching.collectAsState()

    val localPlaylists by vm.localPlaylists.collectAsState()
    val likedTracks by vm.likedTracks.collectAsState()
    val historyTracks by vm.historyTracks.collectAsState()
    val openedPlaylist by vm.openedPlaylist.collectAsState()
    val isPlaylistLoading by vm.isPlaylistLoading.collectAsState()
    val isEnhancingPlaylist by vm.isEnhancingPlaylist.collectAsState()
    val libraryGridMode by vm.libraryGridMode.collectAsState()
    val librarySort by vm.librarySort.collectAsState()

    val currentTrack by vm.currentTrack.collectAsState()
    val queue by vm.queue.collectAsState()
    val playSourceLabel by vm.playSourceLabel.collectAsState()
    val playSourceSubtitle by vm.playSourceSubtitle.collectAsState()
    val currentIndex by vm.currentIndex.collectAsState()
    val isPlaying by vm.isPlaying.collectAsState()
    val isBuffering by vm.isBuffering.collectAsState()
    val positionMs by vm.positionMs.collectAsState()
    val durationMs by vm.durationMs.collectAsState()
    val playerMode by vm.playerMode.collectAsState()
    val hasVideoAvailable by vm.hasVideoAvailable.collectAsState()
    val audioQuality by vm.audioQuality.collectAsState()
    val videoQuality by vm.videoQuality.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()
    val isShuffle by vm.isShuffle.collectAsState()
    val isAutoplay by vm.isAutoplay.collectAsState()
    val playbackSpeed by vm.playbackSpeed.collectAsState()
    val playbackPitch by vm.playbackPitch.collectAsState()
    val abLoopStartMs by vm.abLoopStartMs.collectAsState()
    val abLoopEndMs by vm.abLoopEndMs.collectAsState()
    val eqPreset by vm.eqPreset.collectAsState()
    val sleepTimerMinutes by vm.sleepTimerMinutes.collectAsState()
    val sleepEndOfTrack by vm.sleepEndOfTrack.collectAsState()
    val syncedLyrics by vm.syncedLyrics.collectAsState()
    val lyricsText by vm.lyricsText.collectAsState()
    val isLyricsLoading by vm.isLyricsLoading.collectAsState()
    val videoSubtitles by vm.videoSubtitles.collectAsState()
    val selectedSubtitleTrack by vm.selectedSubtitleTrack.collectAsState()
    val subtitleCues by vm.subtitleCues.collectAsState()
    val isSubtitlesLoading by vm.isSubtitlesLoading.collectAsState()
    val errorBanner by vm.errorBanner.collectAsState()

    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

    val discordRpcEnabled by vm.discordRpcEnabled.collectAsState()
    val discordRpcWarningAccepted by vm.discordRpcWarningAccepted.collectAsState()
    val discordToken by vm.discordToken.collectAsState()
    val discordOnlineStatus by vm.discordOnlineStatus.collectAsState()
    val discordAppName by vm.discordAppName.collectAsState()
    val discordApplicationId by vm.discordApplicationId.collectAsState()
    val discordShowTimestamps by vm.discordShowTimestamps.collectAsState()
    val discordHideWhenPaused by vm.discordHideWhenPaused.collectAsState()
    val discordShowAlbum by vm.discordShowAlbum.collectAsState()
    val discordShowCoverAndIcon by vm.discordShowCoverAndIcon.collectAsState()
    val discordShowGetYuriButton by vm.discordShowGetYuriButton.collectAsState()
    val discordRpcConnectionState by vm.discordRpcConnectionState.collectAsState()

    val enableLyricsCopy by vm.enableLyricsCopy.collectAsState()
    val lyricsCopyIncludeHeader by vm.lyricsCopyIncludeHeader.collectAsState()
    val lyricsTapLineToCopy by vm.lyricsTapLineToCopy.collectAsState()
    val lyricsFontScale by vm.lyricsFontScale.collectAsState()

    val enableOfflineDownloads by vm.enableOfflineDownloads.collectAsState()
    val wifiOnlyDownload by vm.wifiOnlyDownload.collectAsState()
    val preferOfflinePlayback by vm.preferOfflinePlayback.collectAsState()
    val saveOfflineLyrics by vm.saveOfflineLyrics.collectAsState()
    val downloadAudioQuality by vm.downloadAudioQuality.collectAsState()
    val downloadedTracks by vm.downloadedTracks.collectAsState()
    val downloadProgressMap by vm.downloadProgress.collectAsState()
    val showOfflineBadge by vm.showOfflineBadge.collectAsState()
    val showQuickDownloadInPlayer by vm.showQuickDownloadInPlayer.collectAsState()

    val enableDirectSearchHistory by vm.enableDirectSearchHistory.collectAsState()
    val enableQuerySearchHistory by vm.enableQuerySearchHistory.collectAsState()
    val searchHistoryLimit by vm.searchHistoryLimit.collectAsState()
    val directSearchHistory by vm.directSearchHistory.collectAsState()

    val privateSession by vm.privateSession.collectAsState()
    val audioNormalizerEnabled by vm.audioNormalizerEnabled.collectAsState()
    val audioNormalizerLevel by vm.audioNormalizerLevel.collectAsState()
    val smoothFadeEnabled by vm.smoothFadeEnabled.collectAsState()
    val autoSkipErrorEnabled by vm.autoSkipErrorEnabled.collectAsState()
    val showMiniPlayerProgress by vm.showMiniPlayerProgress.collectAsState()

    val downloadedIds = remember(downloadedTracks) { downloadedTracks.map { it.track.id }.toSet() }
    val downloadedTrackList = remember(downloadedTracks) { downloadedTracks.map { it.track } }
    val offlineStorageBytes = remember(downloadedTracks) { vm.getOfflineStorageBytes() }

    if (showOnboarding) {
        OnboardingScreen(
            initialChannels = followedArtists,
            initialArtists = vm.getPreferredArtists(),
            initialGenres = vm.getPreferredGenres(),
            onFinish = vm::completeOnboarding
        )
        return
    }

    val onLibraryDetail = activeTab == MainTab.PLAYLIST && (openedPlaylist != null || libraryCollection != null)
    BackHandler(
        enabled = isPlayerExpanded || showSettings || openedArtist != null ||
            onLibraryDetail || activeTab != MainTab.HOME
    ) {
        when {
            isPlayerExpanded -> isPlayerExpanded = false
            showSettings -> showSettings = false
            openedArtist != null -> vm.closeArtistProfile()
            libraryCollection != null -> libraryCollection = null
            openedPlaylist != null && activeTab == MainTab.PLAYLIST -> vm.closeOpenedPlaylist()
            else -> activeTab = MainTab.HOME // like Spotify: Back goes Home before exiting
        }
    }

    // Refresh the "listening on" device name whenever the player opens or the song changes
    var outputName by remember { mutableStateOf("") }
    // In-app "Connect to a device" sheet (the system panel is see-through on some skins, issue #3)
    var showDevicePicker by remember { mutableStateOf(false) }
    LaunchedEffect(isPlayerExpanded, currentTrack?.id, isPlaying) {
        outputName = com.yurimusic.util.DeviceSupport.currentOutputName(context)
    }

    if (isPlayerExpanded && currentTrack != null) {
        val track = currentTrack!!
        FullPlayerSheet(
            track = track,
            queue = queue,
            currentIndex = currentIndex,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            positionMs = positionMs,
            durationMs = durationMs,
            playerMode = playerMode,
            useStaticCover = useStaticCover,
            hasVideoAvailable = hasVideoAvailable,
            audioQuality = audioQuality,
            videoQuality = videoQuality,
            repeatMode = repeatMode,
            isShuffle = isShuffle,
            isAutoplay = isAutoplay,
            playbackSpeed = playbackSpeed,
            playbackPitch = playbackPitch,
            abLoopStartMs = abLoopStartMs,
            abLoopEndMs = abLoopEndMs,
            eqPreset = eqPreset,
            sleepTimerMinutes = sleepTimerMinutes,
            sleepEndOfTrack = sleepEndOfTrack,
            syncedLyrics = syncedLyrics,
            lyricsText = lyricsText,
            isLyricsLoading = isLyricsLoading,
            videoSubtitles = videoSubtitles,
            selectedSubtitleTrack = selectedSubtitleTrack,
            subtitleCues = subtitleCues,
            isSubtitlesLoading = isSubtitlesLoading,
            onSelectSubtitleTrack = vm::selectVideoSubtitle,
            isLiked = track.id in likedIds,
            exoPlayer = vm.getExoPlayer(),
            onCollapse = { isPlayerExpanded = false },
            onToggleMode = vm::togglePlayerMode,
            onSelectAudioQuality = vm::setAudioQuality,
            onSelectVideoQuality = vm::setVideoQuality,
            onOpenArtist = { artistName ->
                isPlayerExpanded = false
                vm.openArtistProfile(artistName, track.artistBrowseId)
            },
            onTogglePlayPause = vm::togglePlayPause,
            onSeek = vm::seekTo,
            onNext = vm::playNext,
            onPrevious = vm::playPrevious,
            onToggleShuffle = vm::toggleShuffle,
            onCycleRepeat = vm::cycleRepeatMode,
            onToggleAutoplay = vm::toggleAutoplay,
            onPlayQueueIndex = vm::playQueueIndex,
            onRemoveFromQueue = vm::removeFromQueue,
            onSelectEq = vm::applyEqualizer,
            onSelectSpeed = vm::setPlaybackSpeed,
            onSelectSpeedAndPitch = vm::setSpeedAndPitch,
            onSetAbLoopA = vm::setAbLoopA,
            onSetAbLoopB = vm::setAbLoopB,
            onClearAbLoop = vm::clearAbLoop,
            onSetSleepTimer = vm::setSleepTimer,
            onToggleLike = { vm.toggleLike(track) },
            onAddToPlaylist = { optionsTrack = track },
            artworkBackground = artworkBackground,
            keepScreenOn = keepScreenOn,
            onOpenDevices = { showDevicePicker = true },
            outputName = outputName,
            openQueueSignal = openQueueSignal,
            onShuffleQueue = vm::shuffleUpcomingQueue,
            onClearQueue = vm::clearUpcomingQueue,
            allowVideoSwitch = enableMusicVideos || enableGeneralYtVideo,
            playSourceLabel = playSourceLabel,
            playSourceSubtitle = playSourceSubtitle,
            enableLyricsCopy = enableLyricsCopy,
            lyricsCopyIncludeHeader = lyricsCopyIncludeHeader,
            lyricsTapLineToCopy = lyricsTapLineToCopy,
            lyricsFontScale = lyricsFontScale,
            enableOfflineDownloads = enableOfflineDownloads,
            showQuickDownloadButton = showQuickDownloadInPlayer,
            isTrackDownloaded = track.id in downloadedIds,
            downloadProgress = downloadProgressMap[track.id],
            onDownloadTrack = {
                vm.downloadTrack(track) { _, msg ->
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onRemoveDownload = {
                vm.removeOfflineTrack(track.id)
                android.widget.Toast.makeText(context, "Removed from offline downloads", android.widget.Toast.LENGTH_SHORT).show()
            }
        )
        if (showDevicePicker) {
            com.yurimusic.ui.components.DevicePickerSheet(
                onDismiss = { showDevicePicker = false },
                onChanged = { outputName = com.yurimusic.util.DeviceSupport.currentOutputName(context) }
            )
        }
    } else {
        val navTabs = remember {
            listOf(
                Triple(MainTab.HOME, R.drawable.ic_sp_home, R.drawable.ic_sp_home_active),
                Triple(MainTab.SEARCH, R.drawable.ic_sp_search, R.drawable.ic_sp_search_active),
                Triple(MainTab.PLAYLIST, R.drawable.ic_sp_library, R.drawable.ic_sp_library_active)
            )
        }
        val onSelectNavTab: (MainTab) -> Unit = { tab ->
            vm.closeArtistProfile()
            showSettings = false
            if (tab == MainTab.PLAYLIST && activeTab == MainTab.PLAYLIST) {
                libraryCollection = null
                vm.closeOpenedPlaylist()
            }
            activeTab = tab
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight
            val useNavRail = maxWidth >= 600.dp || (isLandscape && maxWidth >= 480.dp)
            val isCompactHeight = maxHeight < 480.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .background(p.surface.copy(alpha = 0.96f))
                            .windowInsetsPadding(
                                WindowInsets.systemBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom)
                            )
                            .width(if (isCompactHeight) 74.dp else 84.dp)
                            .padding(
                                vertical = if (isCompactHeight) 8.dp else 14.dp,
                                horizontal = 6.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 10.dp)
                        ) {
                            navTabs.forEach { (tab, iconRes, activeIconRes) ->
                                val selected = activeTab == tab && openedArtist == null && !showSettings
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) p.accent.copy(alpha = if (p.isLight) 0.22f else 0.16f)
                                            else androidx.compose.ui.graphics.Color.Transparent
                                        )
                                        .clickable { onSelectNavTab(tab) }
                                        .padding(
                                            vertical = if (isCompactHeight) 6.dp else 10.dp,
                                            horizontal = 4.dp
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        painter = painterResource(if (selected) activeIconRes else iconRes),
                                        contentDescription = tab.label,
                                        tint = if (selected) (if (p.isLight) p.ink else p.accent) else p.muted,
                                        modifier = Modifier.size(if (isCompactHeight) 20.dp else 22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 4.dp))
                                    Text(
                                        text = tab.railLabel,
                                        color = if (selected) p.ink else p.muted,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (showSettings) p.accent.copy(alpha = if (p.isLight) 0.22f else 0.16f)
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .clickable { showSettings = !showSettings }
                                .padding(
                                    vertical = if (isCompactHeight) 6.dp else 10.dp,
                                    horizontal = 4.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = if (showSettings) (if (p.isLight) p.ink else p.accent) else p.muted,
                                modifier = Modifier.size(if (isCompactHeight) 20.dp else 22.dp)
                            )
                            Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 4.dp))
                            Text(
                                text = "Settings",
                                color = if (showSettings) p.ink else p.muted,
                                fontWeight = if (showSettings) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(p.border)
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = p.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (useNavRail) {
                                        Modifier
                                            .windowInsetsPadding(
                                                WindowInsets.navigationBars
                                                    .union(WindowInsets.displayCutout)
                                                    .only(WindowInsetsSides.End + WindowInsetsSides.Bottom)
                                            )
                                            .then(
                                                if (currentTrack != null || errorBanner != null) {
                                                    Modifier.padding(bottom = 4.dp)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    } else {
                                        Modifier.windowInsetsPadding(
                                            WindowInsets.navigationBars
                                                .union(WindowInsets.displayCutout)
                                                .only(WindowInsetsSides.Horizontal)
                                        )
                                    }
                                )
                                .background(if (useNavRail) androidx.compose.ui.graphics.Color.Transparent else p.background),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (errorBanner != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(p.alertRed)
                                        .clickable { vm.clearError() }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = errorBanner ?: "",
                                        color = YuriColors.PureBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "Dismiss",
                                        color = YuriColors.PureBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            currentTrack?.let { track ->
                                Box(
                                    modifier = if (useNavRail) Modifier.widthIn(max = 760.dp) else Modifier.fillMaxWidth()
                                ) {
                                    MiniPlayerBar(
                                        track = track,
                                        isPlaying = isPlaying,
                                        isBuffering = isBuffering,
                                        isLiked = track.id in likedIds,
                                        positionMs = positionMs,
                                        durationMs = durationMs,
                                        modeLabel = playerMode.label,
                                        showProgressBar = showMiniPlayerProgress,
                                        onExpand = { isPlayerExpanded = true },
                                        onToggleLike = { vm.toggleLike(track) },
                                        onTogglePlayPause = vm::togglePlayPause,
                                        onNext = vm::playNext,
                                        onPrevious = vm::playPrevious
                                    )
                                }
                            }

                            if (!useNavRail) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(p.background.copy(alpha = 0.97f))
                                        .windowInsetsPadding(
                                            WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                                        )
                                        .padding(top = 6.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    navTabs.forEach { (tab, iconRes, activeIconRes) ->
                                        val selected = activeTab == tab && openedArtist == null && !showSettings
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onSelectNavTab(tab) }
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                painter = painterResource(if (selected) activeIconRes else iconRes),
                                                contentDescription = tab.label,
                                                tint = if (selected) (if (p.isLight) p.ink else p.accent) else p.muted,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = tab.label,
                                                color = if (selected) p.ink else p.muted,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(if (useNavRail) WindowInsetsSides.End else WindowInsetsSides.Horizontal)
                    )
                    // Channel header draws edge-to-edge behind the status bar (Spotify-style)
                    .then(
                        if (showSettings || openedArtist == null) Modifier.statusBarsPadding()
                        else Modifier
                    )
            ) {
                GreenYuriMangaBackground()

                val artistProfile = openedArtist
                if (showSettings) {
                    SettingsScreen(
                        state = com.yurimusic.ui.screens.SettingsState(
                            isMangaLight = isMangaLight,
                            accentColorArgb = accentColorArgb,
                            useStaticCover = useStaticCover,
                            artworkBackground = artworkBackground,
                            showDailyMix = showDailyMix,
                            audioQuality = audioQuality,
                            videoQuality = videoQuality,
                            isAutoplay = isAutoplay,
                            skipSilence = skipSilence,
                            pauseOnDisconnect = pauseOnDisconnect,
                            pauseForOtherApps = pauseForOtherApps,
                            keepScreenOn = keepScreenOn,
                            phoneEffects = phoneEffects,
                            enableMusicVideos = enableMusicVideos,
                            enableGeneralYtVideo = enableGeneralYtVideo,
                            autoVideoForMv = autoVideoForMv,
                            separateVideoHistory = separateVideoHistory,
                            autoResumeOnLaunch = autoResumeOnLaunch,
                            updateState = updateState,
                            autoCheckUpdates = autoCheckUpdates,
                            updateNotifications = updateNotifications,
                            discordRpcEnabled = discordRpcEnabled,
                            discordRpcWarningAccepted = discordRpcWarningAccepted,
                            discordToken = discordToken,
                            discordOnlineStatus = discordOnlineStatus,
                            discordAppName = discordAppName,
                            discordApplicationId = discordApplicationId,
                            discordShowTimestamps = discordShowTimestamps,
                            discordHideWhenPaused = discordHideWhenPaused,
                            discordShowAlbum = discordShowAlbum,
                            discordShowCoverAndIcon = discordShowCoverAndIcon,
                            discordShowGetYuriButton = discordShowGetYuriButton,
                            discordRpcConnectionState = discordRpcConnectionState,
                            enableLyricsCopy = enableLyricsCopy,
                            lyricsCopyIncludeHeader = lyricsCopyIncludeHeader,
                            lyricsTapLineToCopy = lyricsTapLineToCopy,
                            lyricsFontScale = lyricsFontScale,
                            enableOfflineDownloads = enableOfflineDownloads,
                            wifiOnlyDownload = wifiOnlyDownload,
                            preferOfflinePlayback = preferOfflinePlayback,
                            saveOfflineLyrics = saveOfflineLyrics,
                            downloadAudioQuality = downloadAudioQuality,
                            downloadedTrackCount = downloadedTracks.size,
                            offlineStorageBytes = offlineStorageBytes,
                            showOfflineBadge = showOfflineBadge,
                            showQuickDownloadInPlayer = showQuickDownloadInPlayer,
                            enableDirectSearchHistory = enableDirectSearchHistory,
                            enableQuerySearchHistory = enableQuerySearchHistory,
                            searchHistoryLimit = searchHistoryLimit,
                            privateSession = privateSession,
                            audioNormalizerEnabled = audioNormalizerEnabled,
                            audioNormalizerLevel = audioNormalizerLevel,
                            smoothFadeEnabled = smoothFadeEnabled,
                            autoSkipErrorEnabled = autoSkipErrorEnabled,
                            showMiniPlayerProgress = showMiniPlayerProgress
                        ),
                        actions = com.yurimusic.ui.screens.SettingsActions(
                            onBack = { showSettings = false },
                            onSetMangaLight = vm::setMangaLight,
                            onSetAccentColor = vm::setAccentColorArgb,
                            onSetStaticCover = vm::setStaticCover,
                            onSetArtworkBackground = vm::setArtworkBackground,
                            onSetShowDailyMix = vm::setShowDailyMix,
                            onEditTaste = {
                                showSettings = false
                                vm.reopenOnboarding()
                            },
                            onSelectAudioQuality = vm::setAudioQuality,
                            onSelectVideoQuality = vm::setVideoQuality,
                            onToggleAutoplay = vm::toggleAutoplay,
                            onSetSkipSilence = vm::setSkipSilence,
                            onSetPauseOnDisconnect = vm::setPauseOnDisconnect,
                            onSetPauseForOtherApps = vm::setPauseForOtherApps,
                            onSetKeepScreenOn = vm::setKeepScreenOn,
                            onClearSearchHistory = vm::clearSearchHistory,
                            onClearListeningHistory = vm::clearListeningHistory,
                            audioSessionId = { vm.getExoPlayer()?.audioSessionId },
                            onSetPhoneEffects = vm::setPhoneEffects,
                            onSetEnableMusicVideos = vm::setEnableMusicVideos,
                            onSetEnableGeneralYtVideo = vm::setEnableGeneralYtVideo,
                            onSetAutoVideoForMv = vm::setAutoVideoForMv,
                            onSetSeparateVideoHistory = vm::setSeparateVideoHistory,
                            onSetAutoResumeOnLaunch = vm::setAutoResumeOnLaunch,
                            onClearVideoHistory = vm::clearVideoHistory,
                            onCheckForUpdates = { vm.checkForUpdates(manual = true) },
                            onOpenUpdate = vm::openUpdatePopup,
                            onSetAutoCheckUpdates = vm::setAutoCheckUpdates,
                            onSetUpdateNotifications = vm::setUpdateNotifications,
                            onTestDiscordToken = vm::testDiscordTokenConnection,
                            onEnableDiscordRpc = vm::enableDiscordRpc,
                            onDisableDiscordRpc = vm::disableDiscordRpc,
                            onUpdateDiscordToken = vm::updateDiscordToken,
                            onSetDiscordOnlineStatus = vm::setDiscordOnlineStatus,
                            onSetDiscordAppName = vm::setDiscordAppName,
                            onSetDiscordApplicationId = vm::setDiscordApplicationId,
                            onSetDiscordShowTimestamps = vm::setDiscordShowTimestamps,
                            onSetDiscordHideWhenPaused = vm::setDiscordHideWhenPaused,
                            onSetDiscordShowAlbum = vm::setDiscordShowAlbum,
                            onSetDiscordShowCoverAndIcon = vm::setDiscordShowCoverAndIcon,
                            onSetDiscordShowGetYuriButton = vm::setDiscordShowGetYuriButton,
                            onSetEnableLyricsCopy = vm::setEnableLyricsCopy,
                            onSetLyricsCopyIncludeHeader = vm::setLyricsCopyIncludeHeader,
                            onSetLyricsTapLineToCopy = vm::setLyricsTapLineToCopy,
                            onSetLyricsFontScale = vm::setLyricsFontScale,
                            onSetEnableOfflineDownloads = vm::setEnableOfflineDownloads,
                            onSetWifiOnlyDownload = vm::setWifiOnlyDownload,
                            onSetPreferOfflinePlayback = vm::setPreferOfflinePlayback,
                            onSetSaveOfflineLyrics = vm::setSaveOfflineLyrics,
                            onSetDownloadAudioQuality = vm::setDownloadAudioQuality,
                            onClearOfflineDownloads = vm::clearAllOfflineDownloads,
                            onSetShowOfflineBadge = vm::setShowOfflineBadge,
                            onSetShowQuickDownloadInPlayer = vm::setShowQuickDownloadInPlayer,
                            onSetEnableDirectSearchHistory = vm::setEnableDirectSearchHistory,
                            onSetEnableQuerySearchHistory = vm::setEnableQuerySearchHistory,
                            onSetSearchHistoryLimit = vm::setSearchHistoryLimit,
                            onSetPrivateSession = vm::setPrivateSession,
                            onSetAudioNormalizerEnabled = vm::setAudioNormalizerEnabled,
                            onSetAudioNormalizerLevel = vm::setAudioNormalizerLevel,
                            onSetSmoothFadeEnabled = vm::setSmoothFadeEnabled,
                            onSetAutoSkipErrorEnabled = vm::setAutoSkipErrorEnabled,
                            onSetShowMiniPlayerProgress = vm::setShowMiniPlayerProgress
                        )
                    )
                } else if (artistProfile != null) {
                    ArtistProfileScreen(
                        artist = artistProfile,
                        isLoading = isArtistLoading,
                        isFollowed = followedArtists.any {
                            val a = it.browseId?.takeIf { id -> id.isNotBlank() }
                            val b = artistProfile.browseId?.takeIf { id -> id.isNotBlank() }
                            if (a != null && b != null) a == b
                            else it.id == artistProfile.id || it.name.equals(artistProfile.name, ignoreCase = true)
                        },
                        currentTrack = currentTrack,
                        likedIds = likedIds,
                        onBack = vm::closeArtistProfile,
                        onToggleFollow = { vm.toggleFollowArtist(artistProfile) },
                        onLoadAllSongs = { vm.loadAllArtistSongs(artistProfile) },
                        onPlayTrack = { track, list ->
                            vm.playTrack(
                                track,
                                list,
                                sourceLabel = "PLAYING FROM ARTIST",
                                sourceSubtitle = artistProfile.name
                            )
                        },
                        onOpenPlaylist = { pl ->
                            vm.closeArtistProfile()
                            libraryCollection = null
                            vm.openPlaylist(pl)
                            activeTab = MainTab.PLAYLIST
                        },
                        onToggleLike = vm::toggleLike,
                        onTrackOptions = { optionsTrack = it }
                    )
                } else {
                    when (activeTab) {
                        MainTab.HOME -> HomeScreen(
                            shelves = homeShelves,
                            isLoading = isHomeLoading,
                            selectedMood = selectedMood,
                            currentTrack = currentTrack,
                            isPlaying = isPlaying,
                            likedIds = likedIds,
                            onSelectMood = vm::selectMood,
                            onRefresh = vm::loadHome,
                            onPlayTrack = { track, list ->
                                vm.playTrack(
                                    track,
                                    list,
                                    sourceLabel = if (selectedMood != null) {
                                        "PLAYING FROM ${selectedMood!!.label.uppercase()}"
                                    } else {
                                        "PLAYING FROM HOME"
                                    },
                                    sourceSubtitle = track.artist
                                )
                            },
                            onOpenPlaylist = { pl ->
                                libraryCollection = null
                                vm.openPlaylist(pl)
                                activeTab = MainTab.PLAYLIST
                            },
                            onOpenArtist = { art -> vm.openArtistProfile(art.name, art.browseId) },
                            onToggleLike = vm::toggleLike,
                            onTrackOptions = { optionsTrack = it },
                            dailyMixDismissedDay = dailyMixDismissedDay,
                            onDismissDailyMix = vm::dismissDailyMix,
                            showDailyMix = showDailyMix,
                            likedCount = likedTracks.size,
                            onOpenLiked = {
                                vm.closeOpenedPlaylist()
                                libraryCollection = com.yurimusic.ui.screens.COLLECTION_LIKED
                                activeTab = MainTab.PLAYLIST
                            },
                            onTogglePlayPause = vm::togglePlayPause
                        )

                        MainTab.SEARCH -> SearchScreen(
                            query = searchQuery,
                            filter = searchFilter,
                            results = searchResults,
                            suggestions = searchSuggestions,
                            history = searchHistory,
                            isSearching = isSearching,
                            currentTrack = currentTrack,
                            likedIds = likedIds,
                            onQueryChange = vm::updateSearchQuery,
                            onSearch = { vm.performSearch(it) },
                            onSelectFilter = vm::setSearchFilter,
                            onPlayTrack = { track ->
                                vm.rememberSearchQuery()
                                vm.recordSearchTrack(track)
                                vm.playTrack(
                                    track,
                                    sourceLabel = "PLAYING FROM SEARCH",
                                    sourceSubtitle = searchQuery.trim().ifBlank { track.artist }
                                )
                            },
                            onOpenPlaylist = { pl ->
                                vm.rememberSearchQuery()
                                vm.recordSearchPlaylist(pl)
                                libraryCollection = null
                                vm.openPlaylist(pl)
                                activeTab = MainTab.PLAYLIST
                            },
                            onOpenArtist = { art ->
                                vm.rememberSearchQuery()
                                vm.recordSearchArtist(art)
                                vm.openArtistProfile(art.name, art.browseId)
                            },
                            onToggleLike = vm::toggleLike,
                            onTrackOptions = { optionsTrack = it },
                            isPlaying = isPlaying,
                            onRemoveHistory = vm::removeSearchHistoryItem,
                            onClearHistory = vm::clearSearchHistory,
                            directHistory = directSearchHistory,
                            enableDirectHistory = enableDirectSearchHistory,
                            downloadedIds = downloadedIds,
                            showOfflineBadge = showOfflineBadge,
                            onOpenDirectHistory = { entry ->
                                when (entry.type) {
                                    SearchHistoryType.TRACK -> entry.track?.let { t ->
                                        vm.recordSearchTrack(t)
                                        vm.playTrack(
                                            t,
                                            sourceLabel = "PLAYING FROM RECENT SEARCH",
                                            sourceSubtitle = t.artist
                                        )
                                    }
                                    SearchHistoryType.ARTIST -> entry.artist?.let { a ->
                                        vm.recordSearchArtist(a)
                                        vm.openArtistProfile(a.name, a.browseId)
                                    }
                                    SearchHistoryType.PLAYLIST -> entry.playlist?.let { pl ->
                                        vm.recordSearchPlaylist(pl)
                                        libraryCollection = null
                                        vm.openPlaylist(pl)
                                        activeTab = MainTab.PLAYLIST
                                    }
                                    SearchHistoryType.QUERY -> {
                                        val q = entry.query ?: entry.title
                                        vm.performSearch(q)
                                    }
                                }
                            },
                            onRemoveDirectHistory = vm::removeDirectSearchHistoryEntry,
                            enableMusicVideos = enableMusicVideos,
                            enableGeneralYtVideo = enableGeneralYtVideo,
                            recentUrls = recentUrls,
                            onOpenOrImportUrl = { url ->
                                vm.handleIncomingLink(url) { activeTab = MainTab.PLAYLIST }
                            },
                            onPlayVideoUrl = { url, preferVideo, onDone ->
                                vm.playVideoFromUrl(url, preferVideo = preferVideo) { ok, msg ->
                                    if (ok && preferVideo) isPlayerExpanded = true
                                    onDone(ok, msg)
                                }
                            }
                        )

                        MainTab.PLAYLIST -> PlaylistScreen(
                            localPlaylists = localPlaylists,
                            likedTracks = likedTracks,
                            historyTracks = historyTracks,
                            followedArtists = followedArtists,
                            openedPlaylist = openedPlaylist,
                            isPlaylistLoading = isPlaylistLoading,
                            isImportingPlaylist = isImportingPlaylist,
                            isEnhancingPlaylist = isEnhancingPlaylist,
                            libraryGridMode = libraryGridMode,
                            librarySort = librarySort,
                            currentTrack = currentTrack,
                            likedIds = likedIds,
                            onCreatePlaylist = vm::createPlaylist,
                            onUpdatePlaylistMetadata = vm::updatePlaylistMetadata,
                            onImportPlaylistUrl = vm::importPlaylistFromUrl,
                            onGenerateSmartPlaylist = vm::generateSmartPlaylist,
                            onDeletePlaylist = vm::deletePlaylist,
                            onTogglePinPlaylist = vm::togglePinPlaylist,
                            onDuplicatePlaylist = vm::duplicatePlaylist,
                            onEnhancePlaylist = vm::enhancePlaylist,
                            onAddTrackToPlaylist = vm::addTrackToPlaylist,
                            onRemoveTrackFromPlaylist = vm::removeTrackFromPlaylist,
                            onQuickSearchSongs = vm::quickSearchSongs,
                            onToggleGridMode = vm::toggleLibraryGridMode,
                            onSelectLibrarySort = vm::setLibrarySort,
                            onOpenArtist = { art -> vm.openArtistProfile(art.name, art.browseId) },
                            onOpenSettings = { showSettings = true },
                            onOpenPlaylist = {
                                libraryCollection = null
                                vm.openPlaylist(it)
                            },
                            onClosePlaylist = vm::closeOpenedPlaylist,
                            onPlayTrack = { track, list ->
                                val srcLabel = when {
                                    openedPlaylist != null -> "PLAYING FROM PLAYLIST"
                                    libraryCollection == com.yurimusic.ui.screens.COLLECTION_LIKED -> "PLAYING FROM LIKED SONGS"
                                    libraryCollection == com.yurimusic.ui.screens.COLLECTION_DOWNLOADS -> "PLAYING FROM DOWNLOADS"
                                    libraryCollection == com.yurimusic.ui.screens.COLLECTION_HISTORY -> "PLAYING FROM RECENTS"
                                    else -> "PLAYING FROM YOUR LIBRARY"
                                }
                                val srcSub = when {
                                    openedPlaylist != null -> openedPlaylist!!.title
                                    libraryCollection == com.yurimusic.ui.screens.COLLECTION_LIKED -> "Liked Songs"
                                    libraryCollection == com.yurimusic.ui.screens.COLLECTION_DOWNLOADS -> "Offline Downloads"
                                    libraryCollection == com.yurimusic.ui.screens.COLLECTION_HISTORY -> "Recently Played"
                                    else -> track.artist
                                }
                                vm.playTrack(track, list, sourceLabel = srcLabel, sourceSubtitle = srcSub)
                            },
                            onToggleLike = vm::toggleLike,
                            onTrackOptions = { optionsTrack = it },
                            isPlaying = isPlaying,
                            onTogglePlayPause = vm::togglePlayPause,
                            openCollection = libraryCollection,
                            onOpenCollection = { libraryCollection = it },
                            downloadedTracks = downloadedTrackList,
                            downloadedIds = downloadedIds,
                            showOfflineBadge = showOfflineBadge
                        )
                    }
                }
            }
        }
            }
        }
    }

    // Track Options Dialog
    optionsTrack?.let { track ->
        com.yurimusic.ui.components.SongOptionsSheet(
            track = track,
            isLiked = track.id in likedIds,
            playlists = localPlaylists,
            canOpenQueue = currentTrack != null,
            onDismiss = { optionsTrack = null },
            onToggleLike = { vm.toggleLike(track) },
            onAddToPlaylist = { pl ->
                vm.addTrackToPlaylist(pl.id, track)
                android.widget.Toast.makeText(context, "Added to ${pl.title}", android.widget.Toast.LENGTH_SHORT).show()
            },
            onCreatePlaylistWithSong = { name ->
                vm.createPlaylistWithTrack(name, track)
                android.widget.Toast.makeText(context, "Added to $name", android.widget.Toast.LENGTH_SHORT).show()
            },
            onAddToQueue = {
                vm.addToQueue(track)
                android.widget.Toast.makeText(context, "Added to queue", android.widget.Toast.LENGTH_SHORT).show()
            },
            onPlayNext = {
                vm.playNextInQueue(track)
                android.widget.Toast.makeText(context, "Playing next", android.widget.Toast.LENGTH_SHORT).show()
            },
            onOpenQueue = {
                isPlayerExpanded = true
                openQueueSignal++
            },
            onGoToArtist = {
                isPlayerExpanded = false
                vm.openArtistProfile(track.artist, track.artistBrowseId)
            },
            onPlayAsVideo = if (enableMusicVideos || enableGeneralYtVideo) {
                {
                    vm.playAsVideo(track)
                    isPlayerExpanded = true
                }
            } else null,
            onStartRadio = {
                vm.startSongRadio(track)
                android.widget.Toast.makeText(context, "Starting song radio", android.widget.Toast.LENGTH_SHORT).show()
            },
            onCopyLink = {
                val shareUrl = when {
                    track.id.startsWith("http://", true) || track.id.startsWith("https://", true) -> track.id
                    track.isGeneralVideo || track.isVideo -> "https://www.youtube.com/watch?v=${track.id}"
                    else -> "https://music.youtube.com/watch?v=${track.id}"
                }
                clipboard.setText(AnnotatedString(shareUrl))
                android.widget.Toast.makeText(context, "Link copied", android.widget.Toast.LENGTH_SHORT).show()
            },
            isDownloaded = track.id in downloadedIds,
            downloadProgress = downloadProgressMap[track.id],
            onDownload = if (enableOfflineDownloads) {
                {
                    vm.downloadTrack(track) { _, msg ->
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            } else null,
            onRemoveDownload = if (enableOfflineDownloads) {
                {
                    vm.removeOfflineTrack(track.id)
                    android.widget.Toast.makeText(context, "Removed from offline downloads", android.widget.Toast.LENGTH_SHORT).show()
                }
            } else null,
            onShare = {
                val shareUrl = when {
                    track.id.startsWith("http://", true) || track.id.startsWith("https://", true) -> track.id
                    track.isGeneralVideo || track.isVideo -> "https://www.youtube.com/watch?v=${track.id}"
                    else -> "https://music.youtube.com/watch?v=${track.id}"
                }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${track.title} - ${track.artist}\n$shareUrl")
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share ${track.title}"))
            }
        )
    }
}

@Composable
private fun OptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = p.muted, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = p.ink,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniPlayerBar(
    track: YuriTrack,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    modeLabel: String,
    showProgressBar: Boolean = true,
    onExpand: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    val p = LocalYuriPalette.current
    val progress = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val cardColor = com.yurimusic.ui.components.rememberArtworkColor(
        url = track.highResThumbnail,
        fallback = p.surfaceElevated,
        isLight = p.isLight
    )
    var dragAccumulator by remember(track.id) { mutableStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(cardColor)
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                    onDragEnd = {
                        if (dragAccumulator < -90f) onNext()
                        else if (dragAccumulator > 90f) onPrevious()
                        dragAccumulator = 0f
                    },
                    onDragCancel = { dragAccumulator = 0f }
                )
            }
            .clickable { onExpand() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    AsyncImage(
                        model = track.highResThumbnail,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isPlaying) {
                        com.yurimusic.ui.components.NowPlayingOverlay(Modifier.matchParentSize())
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.isGeneralVideo) append(" • YT VIDEO")
                            else if (modeLabel.isNotBlank()) append(" • $modeLabel")
                        },
                        color = p.muted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painter = painterResource(if (isLiked) R.drawable.ic_sp_check_circle else R.drawable.ic_sp_plus_circle),
                        contentDescription = if (isLiked) "Liked" else "Save",
                        tint = if (isLiked) p.accent else p.ink.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                    if (isBuffering) {
                        CircularProgressIndicator(color = p.ink, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(
                            painter = painterResource(if (isPlaying) R.drawable.ic_sp_pause else R.drawable.ic_sp_play),
                            contentDescription = "Play/Pause",
                            tint = p.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sp_skip_next),
                        contentDescription = "Next",
                        tint = p.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (showProgressBar) {
                if (isBuffering) {
                    LinearProgressIndicator(
                        color = if (p.isLight) p.ink else p.accent,
                        trackColor = p.ink.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (p.isLight) p.ink else p.accent,
                        trackColor = p.ink.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
