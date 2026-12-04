package com.yurimusic.ui.screens

import android.content.Intent
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.yurimusic.data.api.LyricsDisplayMode
import com.yurimusic.data.api.LyricsTranslator
import com.yurimusic.data.api.TargetLanguage
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.EqualizerPreset
import com.yurimusic.data.model.LyricLine
import com.yurimusic.data.model.PlayerMode
import com.yurimusic.data.model.RepeatMode
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.BrutalistVisualizerBars
import com.yurimusic.ui.components.GreenYuriMangaBackground
import com.yurimusic.ui.components.SpinningVinyl3D
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

private enum class PlayerPanelTab(val label: String) {
    NONE("PLAYER"),
    QUEUE("UP NEXT"),
    LYRICS("LYRICS")
}

private enum class PlayerPopupType {
    NONE, MIXER, MODES_QUALITY
}

private enum class LyricsViewType(val label: String) {
    PER_MINUTE("PER MINUTE"),
    KARAOKE("KARAOKE")
}

@OptIn(UnstableApi::class)
@Composable
fun FullPlayerSheet(
    track: YuriTrack,
    queue: List<YuriTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    playerMode: PlayerMode,
    useStaticCover: Boolean,
    hasVideoAvailable: Boolean,
    audioQuality: AudioQuality,
    videoQuality: VideoQuality,
    repeatMode: RepeatMode,
    isShuffle: Boolean,
    isAutoplay: Boolean,
    playbackSpeed: Float,
    playbackPitch: Float,
    abLoopStartMs: Long?,
    abLoopEndMs: Long?,
    eqPreset: EqualizerPreset,
    sleepTimerMinutes: Int?,
    sleepEndOfTrack: Boolean,
    syncedLyrics: List<LyricLine>,
    lyricsText: String?,
    isLyricsLoading: Boolean,
    isLiked: Boolean,
    exoPlayer: ExoPlayer?,
    onCollapse: () -> Unit,
    onToggleMode: () -> Unit,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onSelectVideoQuality: (VideoQuality) -> Unit,
    onOpenArtist: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onSelectEq: (EqualizerPreset) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectSpeedAndPitch: (Float, Float) -> Unit,
    onSetAbLoopA: () -> Unit,
    onSetAbLoopB: () -> Unit,
    onClearAbLoop: () -> Unit,
    onSetSleepTimer: (Int?, Boolean) -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    var activePanel by remember { mutableStateOf(PlayerPanelTab.NONE) }
    var showTopMenu by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf(PlayerPopupType.NONE) }
    var isVideoFullscreen by remember { mutableStateOf(false) }
    val p = LocalYuriPalette.current
    val context = LocalContext.current

    fun shareCurrentTrack() {
        val shareUrl = "https://music.youtube.com/watch?v=${track.id}"
        val text = "🎵 *${track.title}* — ${track.artist}\nListen on YuriMusic:\n$shareUrl"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share ${track.title}"))
    }

    if (isVideoFullscreen && playerMode == PlayerMode.VIDEO && exoPlayer != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { isVideoFullscreen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(14.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .border(1.5.dp, p.accent, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.FullscreenExit,
                    contentDescription = "Exit Fullscreen",
                    tint = Color.White
                )
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GreenYuriMangaBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Bar: Collapse + MUSIC/VIDEO Switcher + Top-Right Popup Menu (Quality / Mixer / Modes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = p.accent,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // MUSIC | VIDEO Switcher (shown only when track has a Music Video)
                if (hasVideoAvailable) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .border(2.dp, p.accent, RoundedCornerShape(6.dp))
                            .background(YuriColors.PureBlack)
                    ) {
                        listOf(PlayerMode.AUDIO to "MUSIC", PlayerMode.VIDEO to "VIDEO").forEach { (mode, label) ->
                            val selected = playerMode == mode
                            Box(
                                modifier = Modifier
                                    .background(if (selected) p.accent else YuriColors.PureBlack)
                                    .clickable { if (!selected) onToggleMode() }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) p.onAccent else Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                } else {
                    BrutalistSticker(text = if (isBuffering) "LOADING..." else "NOW PLAYING")
                }

                // Top-right popup menu for Resolution/Quality, Mixer (EQ), & Modes (Speed/Timer)
                Box {
                    IconButton(onClick = { showTopMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Quality, Mixer & Modes",
                            tint = p.ink
                        )
                    }
                    DropdownMenu(
                        expanded = showTopMenu,
                        onDismissRequest = { showTopMenu = false },
                        modifier = Modifier
                            .background(p.surface)
                            .border(1.5.dp, p.border)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Quality & Modes (${audioQuality.label.substringBefore(" ")})",
                                    color = p.ink,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Tune, null, tint = p.accent)
                            },
                            onClick = {
                                showTopMenu = false
                                activePopup = PlayerPopupType.MODES_QUALITY
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Mixer & EQ (${eqPreset.label})",
                                    color = p.ink,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.GraphicEq, null, tint = p.accent)
                            },
                            onClick = {
                                showTopMenu = false
                                activePopup = PlayerPopupType.MIXER
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text("Share to WhatsApp / Apps", color = p.ink, fontWeight = FontWeight.Bold)
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Share, null, tint = p.accent)
                            },
                            onClick = {
                                showTopMenu = false
                                shareCurrentTrack()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (activePanel == PlayerPanelTab.NONE) {
                // Center Artwork / Video / 3D Disc
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (playerMode == PlayerMode.VIDEO && exoPlayer != null) {
                        BrutalistBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
                            backgroundColor = YuriColors.PureBlack,
                            borderColor = p.accent,
                            shadowColor = p.shadow,
                            shadowOffset = 5.dp
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            player = exoPlayer
                                            useController = false
                                        }
                                    },
                                    update = { view ->
                                        if (view.player !== exoPlayer) {
                                            view.player = exoPlayer
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { isVideoFullscreen = true },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .size(34.dp)
                                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                        .border(1.5.dp, p.accent, RoundedCornerShape(6.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = "Fullscreen Video",
                                        tint = p.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else if (useStaticCover) {
                        BrutalistBox(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .aspectRatio(1f),
                            backgroundColor = YuriColors.PureBlack,
                            borderColor = p.border,
                            shadowColor = p.shadow,
                            borderWidth = 3.dp,
                            shadowOffset = 6.dp,
                            cornerRadius = 10.dp
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = track.highResThumbnail,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .background(YuriColors.PureBlack.copy(alpha = 0.85f))
                                        .border(1.5.dp, p.accent)
                                        .padding(6.dp)
                                ) {
                                    BrutalistVisualizerBars(isPlaying = isPlaying)
                                }
                            }
                        }
                    } else {
                        SpinningVinyl3D(
                            artworkUrl = track.highResThumbnail,
                            isPlaying = isPlaying,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .aspectRatio(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title + Artist + Like + Add + Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = p.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.artist}  ›",
                            color = p.accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenArtist(track.artist) }
                        )
                    }
                    IconButton(onClick = onToggleLike, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) p.accent else p.ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = "Add to Playlist",
                            tint = p.ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = ::shareCurrentTrack, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = p.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Seekbar
                val safeDuration = durationMs.coerceAtLeast(1L)
                val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                Slider(
                    value = progress,
                    onValueChange = { frac -> onSeek((frac * safeDuration).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = p.accent,
                        activeTrackColor = p.accent,
                        inactiveTrackColor = p.border.copy(alpha = 0.25f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMs(positionMs),
                        color = p.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                    Text(
                        text = formatMs(durationMs),
                        color = p.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (isShuffle) p.accent else p.muted
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = p.ink,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    BrutalistBox(
                        modifier = Modifier.size(66.dp),
                        backgroundColor = p.accent,
                        borderColor = YuriColors.PureBlack,
                        shadowColor = p.shadow,
                        shadowOffset = 4.dp,
                        cornerRadius = 12.dp,
                        onClick = onTogglePlayPause
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    color = p.onAccent,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = p.onAccent,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = p.ink,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repeatMode != RepeatMode.OFF) p.accent else p.muted
                        )
                    }
                }

                // Generous breathing room above bottom UP NEXT / LYRICS dock
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                // Sub-panel content (UP NEXT or LYRICS)
                Box(modifier = Modifier.weight(1f)) {
                    when (activePanel) {
                        PlayerPanelTab.QUEUE -> QueuePanel(
                            queue = queue,
                            currentIndex = currentIndex,
                            isAutoplay = isAutoplay,
                            onToggleAutoplay = onToggleAutoplay,
                            onSelectIndex = onPlayQueueIndex,
                            onRemoveIndex = onRemoveFromQueue
                        )
                        PlayerPanelTab.LYRICS -> LyricsPanel(
                            syncedLyrics = syncedLyrics,
                            plainLyrics = lyricsText,
                            positionMs = positionMs,
                            isLoading = isLyricsLoading,
                            onSeek = onSeek
                        )
                        PlayerPanelTab.NONE -> Unit
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Clean Bottom Dock: UP NEXT | LYRICS (with crisp icons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(2.dp, p.border, RoundedCornerShape(10.dp))
                    .background(p.surface)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PlayerPanelTab.QUEUE to Icons.Default.QueueMusic,
                    PlayerPanelTab.LYRICS to Icons.Default.Lyrics
                ).forEach { (tab, icon) ->
                    val selected = activePanel == tab
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) p.accent else p.surface)
                            .clickable {
                                activePanel = if (selected) PlayerPanelTab.NONE else tab
                            }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = if (selected) p.onAccent else p.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            color = if (selected) p.onAccent else p.ink,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    // Top-Right Popup Dialogs for Mixer (EQ) and Modes/Quality
    if (activePopup == PlayerPopupType.MIXER) {
        AlertDialog(
            onDismissRequest = { activePopup = PlayerPopupType.NONE },
            containerColor = p.surface,
            title = {
                Text(
                    "MIXER // EQ & BASS",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                EqualizerPanel(selectedPreset = eqPreset, onSelectPreset = onSelectEq)
            },
            confirmButton = {
                TextButton(onClick = { activePopup = PlayerPopupType.NONE }) {
                    Text("DONE", color = p.accent, fontWeight = FontWeight.Black)
                }
            }
        )
    }

    if (activePopup == PlayerPopupType.MODES_QUALITY) {
        AlertDialog(
            onDismissRequest = { activePopup = PlayerPopupType.NONE },
            containerColor = p.surface,
            title = {
                Text(
                    "QUALITY & MODES",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Box(modifier = Modifier.height(340.dp)) {
                    ModesPanel(
                        audioQuality = audioQuality,
                        videoQuality = videoQuality,
                        hasVideoAvailable = hasVideoAvailable,
                        playbackSpeed = playbackSpeed,
                        playbackPitch = playbackPitch,
                        abLoopStartMs = abLoopStartMs,
                        abLoopEndMs = abLoopEndMs,
                        sleepTimerMinutes = sleepTimerMinutes,
                        sleepEndOfTrack = sleepEndOfTrack,
                        onSelectAudioQuality = onSelectAudioQuality,
                        onSelectVideoQuality = onSelectVideoQuality,
                        onSelectSpeed = onSelectSpeed,
                        onSelectSpeedAndPitch = onSelectSpeedAndPitch,
                        onSetAbLoopA = onSetAbLoopA,
                        onSetAbLoopB = onSetAbLoopB,
                        onClearAbLoop = onClearAbLoop,
                        onSetSleepTimer = onSetSleepTimer
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activePopup = PlayerPopupType.NONE }) {
                    Text("DONE", color = p.accent, fontWeight = FontWeight.Black)
                }
            }
        )
    }
}

@Composable
private fun QueuePanel(
    queue: List<YuriTrack>,
    currentIndex: Int,
    isAutoplay: Boolean,
    onToggleAutoplay: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit
) {
    val p = LocalYuriPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        BrutalistBox(
            backgroundColor = p.surface,
            borderColor = p.border
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YT MUSIC AUTOPLAY RADIO",
                        color = p.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Follows official YT Music Next Song algorithm",
                        color = p.muted,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = isAutoplay,
                    onCheckedChange = { onToggleAutoplay() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = p.onAccent,
                        checkedTrackColor = p.accent
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(queue, key = { idx, t -> "q_${idx}_${t.id}" }) { index, item ->
                val isCurrent = index == currentIndex
                BrutalistBox(
                    backgroundColor = if (isCurrent) p.surfaceElevated else p.surface,
                    borderColor = if (isCurrent) p.accent else p.border.copy(alpha = 0.4f),
                    shadowOffset = 2.dp,
                    onClick = { onSelectIndex(index) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format("%02d", index + 1),
                            color = if (isCurrent) p.accent else p.muted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (isCurrent && !p.isLight) p.accent else p.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
                                color = p.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isCurrent) {
                            IconButton(
                                onClick = { onRemoveIndex(index) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = p.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            BrutalistSticker(text = "NOW")
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricsPanel(
    syncedLyrics: List<LyricLine>,
    plainLyrics: String?,
    positionMs: Long,
    isLoading: Boolean,
    onSeek: (Long) -> Unit
) {
    val p = LocalYuriPalette.current
    val listState = rememberLazyListState()
    var viewType by remember { mutableStateOf(LyricsViewType.PER_MINUTE) }
    var displayMode by remember { mutableStateOf(LyricsDisplayMode.ORIGINAL) }
    var targetLang by remember { mutableStateOf(TargetLanguage.INDONESIAN) }
    var showTranslateMenu by remember { mutableStateOf(false) }

    var translatedLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var romajiLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var isTranslating by remember { mutableStateOf(false) }

    val baseTexts = remember(syncedLyrics, plainLyrics) {
        if (syncedLyrics.isNotEmpty()) syncedLyrics.map { it.text }
        else plainLyrics?.lines()?.filter { it.isNotBlank() } ?: emptyList()
    }

    LaunchedEffect(displayMode, targetLang, baseTexts) {
        if (baseTexts.isEmpty()) return@LaunchedEffect
        when (displayMode) {
            LyricsDisplayMode.TRANSLATE -> {
                isTranslating = true
                translatedLines = LyricsTranslator.translateLines(baseTexts, targetLang.code)
                isTranslating = false
            }
            LyricsDisplayMode.ROMAJI -> {
                isTranslating = true
                romajiLines = LyricsTranslator.romajiLines(baseTexts)
                isTranslating = false
            }
            LyricsDisplayMode.ORIGINAL -> Unit
        }
    }

    val activeIdx = remember(syncedLyrics, positionMs) {
        if (syncedLyrics.isEmpty()) -1
        else syncedLyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    LaunchedEffect(activeIdx, viewType) {
        if (viewType == LyricsViewType.PER_MINUTE && activeIdx >= 0 && syncedLyrics.isNotEmpty()) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Lyrics Header: 2 Lyrics Types (PER MINUTE | KARAOKE) + Translate Icon Menu (in-place!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LyricsViewType.entries.forEach { type ->
                    val sel = viewType == type
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) p.accent else p.surface)
                            .border(1.5.dp, p.border, RoundedCornerShape(6.dp))
                            .clickable { viewType = type }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = type.label,
                            color = if (sel) p.onAccent else p.ink,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // In-place Translate / Romaji Menu Button with Translate Icon
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (displayMode != LyricsDisplayMode.ORIGINAL) p.accent else p.surface)
                        .border(1.5.dp, p.border, RoundedCornerShape(6.dp))
                        .clickable { showTranslateMenu = !showTranslateMenu }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Translate & Romaji",
                        tint = if (displayMode != LyricsDisplayMode.ORIGINAL) p.onAccent else p.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (displayMode == LyricsDisplayMode.TRANSLATE) targetLang.code.uppercase() else displayMode.label,
                        color = if (displayMode != LyricsDisplayMode.ORIGINAL) p.onAccent else p.ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                }
            }
        }

        if (showTranslateMenu) {
            BrutalistBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                backgroundColor = p.surfaceElevated,
                borderColor = p.accent,
                shadowOffset = 2.dp
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "LYRICS TRANSLATION & ROMAJI",
                        color = p.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LyricsDisplayMode.entries.forEach { mode ->
                            BrutalistChip(
                                label = mode.label,
                                selected = displayMode == mode,
                                onClick = {
                                    displayMode = mode
                                    if (mode != LyricsDisplayMode.TRANSLATE) showTranslateMenu = false
                                }
                            )
                        }
                    }
                    if (displayMode == LyricsDisplayMode.TRANSLATE) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TargetLanguage.entries.forEach { lang ->
                                BrutalistChip(
                                    label = lang.label,
                                    selected = targetLang == lang,
                                    onClick = {
                                        targetLang = lang
                                        showTranslateMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        BrutalistBox(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            backgroundColor = p.surface,
            borderColor = p.border
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                if (isLoading || isTranslating) {
                    CircularProgressIndicator(
                        color = p.accent,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (baseTexts.isEmpty()) {
                    Text(
                        text = "NO LYRICS AVAILABLE FOR THIS TRACK.",
                        color = p.muted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (viewType == LyricsViewType.KARAOKE) {
                    // TYPE 2: Animated Karaoke Focus Mode (slide + fade + singing progress bar)
                    val curIdx = if (activeIdx >= 0) activeIdx else 0
                    val curStart = syncedLyrics.getOrNull(curIdx)?.timeMs ?: 0L
                    val nextStart = syncedLyrics.getOrNull(curIdx + 1)?.timeMs ?: (curStart + 4000L)
                    val lineDuration = (nextStart - curStart).coerceAtLeast(500L)
                    val targetLineProgress = if (syncedLyrics.isNotEmpty()) {
                        ((positionMs - curStart).toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)
                    } else 0.5f
                    val animatedProgress by animateFloatAsState(
                        targetValue = targetLineProgress,
                        animationSpec = tween(durationMillis = 250),
                        label = "karaoke_progress"
                    )

                    AnimatedContent(
                        targetState = curIdx,
                        transitionSpec = {
                            (slideInVertically(animationSpec = tween(280)) { it / 3 } + fadeIn(tween(280)))
                                .togetherWith(slideOutVertically(animationSpec = tween(220)) { -it / 3 } + fadeOut(tween(220)))
                        },
                        label = "karaoke_line"
                    ) { idx ->
                        val curOrig = baseTexts.getOrNull(idx).orEmpty()
                        val curSec = when (displayMode) {
                            LyricsDisplayMode.ORIGINAL -> null
                            LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
                            LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
                        }
                        val nextOrig = baseTexts.getOrNull(idx + 1).orEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BrutalistSticker(text = "SINGING NOW")
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = curOrig,
                                color = p.accent,
                                fontWeight = FontWeight.Black,
                                fontSize = 23.sp,
                                lineHeight = 30.sp,
                                textAlign = TextAlign.Center
                            )
                            if (!curSec.isNullOrBlank() && curSec != curOrig) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = curSec,
                                    color = p.ink,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = p.accent,
                                trackColor = p.border.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                            if (nextOrig.isNotBlank()) {
                                Spacer(modifier = Modifier.height(22.dp))
                                Text(
                                    text = "NEXT: $nextOrig",
                                    color = p.muted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // TYPE 1: Per Minute Synced List with smooth color highlight
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(baseTexts) { idx, origLine ->
                            val isActive = syncedLyrics.isNotEmpty() && idx == activeIdx
                            val rowBg by animateColorAsState(
                                targetValue = if (isActive) p.accent else p.surface,
                                animationSpec = tween(240),
                                label = "lyric_bg"
                            )
                            val secondaryText = when (displayMode) {
                                LyricsDisplayMode.ORIGINAL -> null
                                LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
                                LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(rowBg)
                                    .clickable {
                                        syncedLyrics.getOrNull(idx)?.let { onSeek(it.timeMs) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (syncedLyrics.isNotEmpty()) {
                                    Text(
                                        text = formatMs(syncedLyrics[idx].timeMs),
                                        color = if (isActive) p.onAccent.copy(alpha = 0.75f) else p.muted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        modifier = Modifier.width(42.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = origLine,
                                        color = if (isActive) p.onAccent else p.ink.copy(alpha = 0.85f),
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold,
                                        fontSize = if (isActive) 15.sp else 13.sp
                                    )
                                    if (!secondaryText.isNullOrBlank() && secondaryText != origLine) {
                                        Text(
                                            text = secondaryText,
                                            color = if (isActive) p.onAccent.copy(alpha = 0.9f) else p.accent,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqualizerPanel(
    selectedPreset: EqualizerPreset,
    onSelectPreset: (EqualizerPreset) -> Unit
) {
    val p = LocalYuriPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "EQUALIZER & BASS BOOST",
            color = p.muted,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EqualizerPreset.entries.forEach { preset ->
                BrutalistChip(
                    label = preset.label,
                    selected = selectedPreset == preset,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModesPanel(
    audioQuality: AudioQuality,
    videoQuality: VideoQuality,
    hasVideoAvailable: Boolean,
    playbackSpeed: Float,
    playbackPitch: Float,
    abLoopStartMs: Long?,
    abLoopEndMs: Long?,
    sleepTimerMinutes: Int?,
    sleepEndOfTrack: Boolean,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onSelectVideoQuality: (VideoQuality) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectSpeedAndPitch: (Float, Float) -> Unit,
    onSetAbLoopA: () -> Unit,
    onSetAbLoopB: () -> Unit,
    onClearAbLoop: () -> Unit,
    onSetSleepTimer: (Int?, Boolean) -> Unit
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "VIBE MODES (PITCH & SPEED)",
            color = p.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalistChip(
                label = "Normal",
                selected = playbackSpeed == 1.0f && playbackPitch == 1.0f,
                onClick = { onSelectSpeedAndPitch(1.0f, 1.0f) }
            )
            BrutalistChip(
                label = "Nightcore",
                selected = playbackSpeed == 1.25f && playbackPitch == 1.2f,
                onClick = { onSelectSpeedAndPitch(1.25f, 1.2f) }
            )
            BrutalistChip(
                label = "Slowed",
                selected = playbackSpeed == 0.85f && playbackPitch == 0.9f,
                onClick = { onSelectSpeedAndPitch(0.85f, 0.9f) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "A-B LOOP (SOLO / CHORUS)",
            color = p.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalistChip(
                label = if (abLoopStartMs != null) "A: ${formatMs(abLoopStartMs)}" else "SET A",
                selected = abLoopStartMs != null,
                onClick = onSetAbLoopA
            )
            BrutalistChip(
                label = if (abLoopEndMs != null) "B: ${formatMs(abLoopEndMs)}" else "SET B",
                selected = abLoopEndMs != null,
                onClick = onSetAbLoopB
            )
            if (abLoopStartMs != null || abLoopEndMs != null) {
                BrutalistChip(
                    label = "CLEAR",
                    selected = false,
                    onClick = onClearAbLoop
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "AUDIO QUALITY",
            color = p.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AudioQuality.entries.forEach { q ->
                BrutalistChip(
                    label = q.label,
                    selected = audioQuality == q,
                    onClick = { onSelectAudioQuality(q) }
                )
            }
        }

        if (hasVideoAvailable) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "VIDEO QUALITY",
                color = p.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoQuality.entries.forEach { vq ->
                    BrutalistChip(
                        label = vq.label,
                        selected = videoQuality == vq,
                        onClick = { onSelectVideoQuality(vq) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "PLAYBACK SPEED",
            color = p.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                BrutalistChip(
                    label = "${speed}x",
                    selected = playbackSpeed == speed,
                    onClick = { onSelectSpeed(speed) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "SLEEP TIMER",
            color = p.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalistChip(
                label = "OFF",
                selected = sleepTimerMinutes == null && !sleepEndOfTrack,
                onClick = { onSetSleepTimer(null, false) }
            )
            listOf(15, 30, 45, 60).forEach { min ->
                BrutalistChip(
                    label = "${min}M",
                    selected = sleepTimerMinutes == min,
                    onClick = { onSetSleepTimer(min, false) }
                )
            }
            BrutalistChip(
                label = "END OF TRACK",
                selected = sleepEndOfTrack,
                onClick = { onSetSleepTimer(null, true) }
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%d:%02d", min, sec)
}
