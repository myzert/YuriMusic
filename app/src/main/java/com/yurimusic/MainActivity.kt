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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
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
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors
import com.yurimusic.ui.theme.YuriMusicTheme
import com.yurimusic.ui.viewmodel.MainViewModel

private enum class MainTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    PLAYLIST("Library")
}

class MainActivity : ComponentActivity() {

    private val notifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val pendingDeepLink = mutableStateOf<String?>(null)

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
                YuriMusicRoot(
                    vm = vm,
                    pendingLink = pendingDeepLink.value,
                    onConsumeLink = { pendingDeepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?) {
        if (intent == null) return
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
    onConsumeLink: () -> Unit
) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<YuriTrack?>(null) }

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

    val currentTrack by vm.currentTrack.collectAsState()
    val queue by vm.queue.collectAsState()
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
    val errorBanner by vm.errorBanner.collectAsState()

    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

    if (showOnboarding) {
        OnboardingScreen(
            initialChannels = followedArtists,
            initialArtists = vm.getPreferredArtists(),
            initialGenres = vm.getPreferredGenres(),
            onFinish = vm::completeOnboarding
        )
        return
    }

    BackHandler(enabled = isPlayerExpanded || showSettings || openedArtist != null) {
        when {
            isPlayerExpanded -> isPlayerExpanded = false
            showSettings -> showSettings = false
            openedArtist != null -> vm.closeArtistProfile()
        }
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
            onAddToPlaylist = { optionsTrack = track }
        )
    } else {
        Scaffold(
            containerColor = p.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.surface)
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
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "DISMISS",
                                color = YuriColors.PureBlack,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                    }

                    currentTrack?.let { track ->
                        MiniPlayerBar(
                            track = track,
                            isPlaying = isPlaying,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            modeLabel = playerMode.label,
                            onExpand = { isPlayerExpanded = true },
                            onTogglePlayPause = vm::togglePlayPause,
                            onNext = vm::playNext
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(p.border)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.surface)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            MainTab.HOME to Icons.Default.Home,
                            MainTab.SEARCH to Icons.Default.Search,
                            MainTab.PLAYLIST to Icons.Default.LibraryMusic
                        ).forEach { (tab, icon) ->
                            val selected = activeTab == tab && openedArtist == null && !showSettings
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        // Clicking Home/Search/Library always exits Artist Profile & Settings immediately!
                                        vm.closeArtistProfile()
                                        showSettings = false
                                        activeTab = tab
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) p.accent else p.surface)
                                        .border(
                                            width = if (selected) 1.8.dp else 0.dp,
                                            color = if (selected) YuriColors.PureBlack else p.surface,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 18.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) p.onAccent else p.muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    color = if (selected) p.ink else p.muted,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                    fontSize = 11.sp
                                )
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
                    .statusBarsPadding()
            ) {
                GreenYuriMangaBackground()

                val artistProfile = openedArtist
                if (showSettings) {
                    SettingsScreen(
                        isMangaLight = isMangaLight,
                        accentColorArgb = accentColorArgb,
                        useStaticCover = useStaticCover,
                        audioQuality = audioQuality,
                        videoQuality = videoQuality,
                        isAutoplay = isAutoplay,
                        onBack = { showSettings = false },
                        onSetMangaLight = vm::setMangaLight,
                        onSetAccentColor = vm::setAccentColorArgb,
                        onSetStaticCover = vm::setStaticCover,
                        onEditTaste = {
                            showSettings = false
                            vm.reopenOnboarding()
                        },
                        onSelectAudioQuality = vm::setAudioQuality,
                        onSelectVideoQuality = vm::setVideoQuality,
                        onToggleAutoplay = vm::toggleAutoplay
                    )
                } else if (artistProfile != null) {
                    ArtistProfileScreen(
                        artist = artistProfile,
                        isLoading = isArtistLoading,
                        isFollowed = followedArtists.any {
                            it.id == artistProfile.id || it.name.equals(artistProfile.name, ignoreCase = true)
                        },
                        currentTrack = currentTrack,
                        likedIds = likedIds,
                        onBack = vm::closeArtistProfile,
                        onToggleFollow = { vm.toggleFollowArtist(artistProfile) },
                        onLoadAllSongs = { vm.loadAllArtistSongs(artistProfile) },
                        onPlayTrack = { track, list -> vm.playTrack(track, list) },
                        onOpenPlaylist = { pl ->
                            vm.closeArtistProfile()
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
                            onPlayTrack = { track, list -> vm.playTrack(track, list) },
                            onOpenPlaylist = { pl ->
                                vm.openPlaylist(pl)
                                activeTab = MainTab.PLAYLIST
                            },
                            onOpenArtist = { art -> vm.openArtistProfile(art.name, art.browseId) },
                            onToggleLike = vm::toggleLike,
                            onTrackOptions = { optionsTrack = it }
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
                            onPlayTrack = { track -> vm.playTrack(track) },
                            onOpenPlaylist = { pl ->
                                vm.openPlaylist(pl)
                                activeTab = MainTab.PLAYLIST
                            },
                            onOpenArtist = { art -> vm.openArtistProfile(art.name, art.browseId) },
                            onToggleLike = vm::toggleLike,
                            onTrackOptions = { optionsTrack = it }
                        )

                        MainTab.PLAYLIST -> PlaylistScreen(
                            localPlaylists = localPlaylists,
                            likedTracks = likedTracks,
                            historyTracks = historyTracks,
                            openedPlaylist = openedPlaylist,
                            isPlaylistLoading = isPlaylistLoading,
                            isImportingPlaylist = isImportingPlaylist,
                            currentTrack = currentTrack,
                            likedIds = likedIds,
                            onCreatePlaylist = vm::createPlaylist,
                            onUpdatePlaylistMetadata = vm::updatePlaylistMetadata,
                            onImportPlaylistUrl = vm::importPlaylistFromUrl,
                            onDeletePlaylist = vm::deletePlaylist,
                            onOpenSettings = { showSettings = true },
                            onOpenPlaylist = vm::openPlaylist,
                            onClosePlaylist = vm::closeOpenedPlaylist,
                            onPlayTrack = { track, list -> vm.playTrack(track, list) },
                            onToggleLike = vm::toggleLike,
                            onTrackOptions = { optionsTrack = it }
                        )
                    }
                }
            }
        }
    }

    // Track Options Dialog
    optionsTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { optionsTrack = null },
            containerColor = p.surface,
            title = {
                Text(
                    text = track.title,
                    color = p.ink,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionRow(icon = Icons.Default.Queue, label = "PLAY NEXT IN QUEUE") {
                        vm.playNextInQueue(track)
                        optionsTrack = null
                    }
                    OptionRow(icon = Icons.Default.PlaylistAdd, label = "ADD TO QUEUE") {
                        vm.addToQueue(track)
                        optionsTrack = null
                    }
                    OptionRow(icon = Icons.Default.Share, label = "SHARE LINK (WA / APPS)") {
                        val shareUrl = "https://music.youtube.com/watch?v=${track.id}"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "🎵 *${track.title}* — ${track.artist}\nListen on YuriMusic:\n$shareUrl"
                            )
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share ${track.title}"))
                        optionsTrack = null
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ADD TO MIXTAPE:",
                        color = p.muted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    localPlaylists.forEach { pl ->
                        OptionRow(icon = Icons.Default.LibraryMusic, label = pl.title) {
                            vm.addTrackToPlaylist(pl.id, track)
                            optionsTrack = null
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { optionsTrack = null }) {
                    Text("CLOSE", color = p.accent, fontWeight = FontWeight.Black)
                }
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
    BrutalistBox(
        backgroundColor = p.surfaceElevated,
        borderColor = p.border.copy(alpha = 0.6f),
        shadowOffset = 2.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = p.ink,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniPlayerBar(
    track: YuriTrack,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    modeLabel: String,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val p = LocalYuriPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        BrutalistBox(
            backgroundColor = p.surfaceElevated,
            borderColor = p.border,
            shadowColor = p.shadow,
            borderWidth = 2.dp,
            shadowOffset = 3.dp,
            cornerRadius = 8.dp,
            onClick = onExpand
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = track.highResThumbnail,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.5.dp, YuriColors.PureBlack, RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrutalistSticker(text = modeLabel, modifier = Modifier.padding(end = 6.dp))
                            Text(
                                text = track.title,
                                color = p.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = track.artist,
                            color = p.muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = p.ink
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = p.ink
                        )
                    }
                }
                val progress = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = p.accent,
                    trackColor = p.border.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }
    }
}
