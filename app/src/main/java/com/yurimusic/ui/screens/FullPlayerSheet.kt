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

package com.yurimusic.ui.screens

import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import android.content.Intent
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.gestures.animateScrollBy
import kotlinx.coroutines.delay
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlin.math.pow
import kotlin.math.roundToInt
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.filled.ClosedCaption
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import com.yurimusic.R
import com.yurimusic.data.api.LyricsDisplayMode
import com.yurimusic.data.api.LyricsTranslator
import com.yurimusic.data.api.TargetLanguage
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.EqualizerPreset
import com.yurimusic.data.model.LyricLine
import com.yurimusic.data.model.LyricsFontScale
import com.yurimusic.data.model.PlayerMode
import com.yurimusic.data.model.RepeatMode
import com.yurimusic.data.model.SubtitleCue
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.data.model.VideoSubtitleTrack
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.BrutalistVisualizerBars
import com.yurimusic.ui.components.GreenYuriMangaBackground
import com.yurimusic.ui.components.SpinningVinyl3D
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors
import com.yurimusic.util.ShareLinks

private enum class PlayerPanelTab(val label: String) {
    NONE("Player"),
    QUEUE("Up next"),
    LYRICS("Lyrics")
}

private enum class PlayerPopupType {
    NONE, MIXER, MODES_QUALITY
}

private enum class LyricsViewType(val label: String) {
    PER_MINUTE("Lines"),
    KARAOKE("Karaoke")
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
    videoSubtitles: List<VideoSubtitleTrack> = emptyList(),
    selectedSubtitleTrack: VideoSubtitleTrack? = null,
    subtitleCues: List<SubtitleCue> = emptyList(),
    isSubtitlesLoading: Boolean = false,
    onSelectSubtitleTrack: (VideoSubtitleTrack?) -> Unit = {},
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
    onAddToPlaylist: () -> Unit,
    artworkBackground: Boolean = true,
    keepScreenOn: Boolean = false,
    onOpenDevices: () -> Unit = {},
    outputName: String = "",
    openQueueSignal: Int = 0,
    onShuffleQueue: () -> Unit = {},
    onClearQueue: () -> Unit = {},
    allowVideoSwitch: Boolean = false,
    playSourceLabel: String = "PLAYING FROM QUEUE",
    playSourceSubtitle: String = "",
    enableLyricsCopy: Boolean = false,
    lyricsCopyIncludeHeader: Boolean = true,
    lyricsTapLineToCopy: Boolean = true,
    lyricsFontScale: LyricsFontScale = LyricsFontScale.NORMAL,
    enableOfflineDownloads: Boolean = true,
    showQuickDownloadButton: Boolean = true,
    isTrackDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    onDownloadTrack: () -> Unit = {},
    onRemoveDownload: () -> Unit = {}
) {
    val hostView = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(keepScreenOn) {
        hostView.keepScreenOn = keepScreenOn
        onDispose { hostView.keepScreenOn = false }
    }
    var activePanel by remember { mutableStateOf(PlayerPanelTab.NONE) }
    // "Go to queue" from a song menu opens the queue directly
    androidx.compose.runtime.LaunchedEffect(openQueueSignal) {
        if (openQueueSignal > 0) activePanel = PlayerPanelTab.QUEUE
    }
    var showTopMenu by remember { mutableStateOf(false) }
    var showSubtitlePicker by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf(PlayerPopupType.NONE) }
    var isVideoFullscreen by remember { mutableStateOf(false) }
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    val activeSubtitleCue = remember(subtitleCues, positionMs, selectedSubtitleTrack) {
        if (selectedSubtitleTrack == null || subtitleCues.isEmpty()) null
        else findActiveSubtitleCue(subtitleCues, positionMs)
    }

    fun shareCurrentTrack() {
        val shareUrl = ShareLinks.track(track.id)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareUrl)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share link"))
    }

    if (isVideoFullscreen && playerMode == PlayerMode.VIDEO && exoPlayer != null) {
        // Like Spotify / YouTube: fullscreen video turns landscape and hides the system bars.
        androidx.activity.compose.BackHandler { isVideoFullscreen = false }
        androidx.compose.runtime.DisposableEffect(Unit) {
            var c: android.content.Context? = context
            while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
            val activity = c as? android.app.Activity
            val previous = activity?.requestedOrientation
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            val bars = activity?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
            bars?.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            onDispose {
                activity?.requestedOrientation =
                    previous ?: android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                bars?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
        var fsControlsVisible by remember { mutableStateOf(true) }
        var fsSeekOverlayText by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(fsControlsVisible, isPlaying) {
            if (fsControlsVisible && isPlaying) {
                delay(3500)
                fsControlsVisible = false
            }
        }
        LaunchedEffect(fsSeekOverlayText) {
            if (fsSeekOverlayText != null) {
                delay(750)
                fsSeekOverlayText = null
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(positionMs, durationMs) {
                    detectTapGestures(
                        onTap = { fsControlsVisible = !fsControlsVisible },
                        onDoubleTap = { offset ->
                            val forward = offset.x > size.width / 2f
                            val delta = if (forward) 10_000L else -10_000L
                            val target = (positionMs + delta).coerceIn(0L, durationMs.coerceAtLeast(1L))
                            onSeek(target)
                            fsSeekOverlayText = if (forward) "+10s ▶▶" else "◀◀ -10s"
                        }
                    )
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = !allowVideoSwitch
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    if (view.useController != !allowVideoSwitch) view.useController = !allowVideoSwitch
                },
                modifier = Modifier.fillMaxSize()
            )
            activeSubtitleCue?.let { cue ->
                SubtitleOverlay(
                    text = cue.text,
                    isFullscreen = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 24.dp, vertical = if (allowVideoSwitch && fsControlsVisible) 68.dp else 28.dp)
                )
            }
            fsSeekOverlayText?.let { msg ->
                Text(
                    text = msg,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
            if (allowVideoSwitch && fsControlsVisible) {
                // Top gradient scrim + title/artist & actions
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(end = 180.dp)
                    ) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (videoSubtitles.isNotEmpty()) {
                            SubtitleTogglePill(
                                selectedTrack = selectedSubtitleTrack,
                                isLoading = isSubtitlesLoading,
                                accentColor = p.accent,
                                onClick = { showSubtitlePicker = true }
                            )
                        }
                        IconButton(onClick = { shareCurrentTrack() }) {
                            Icon(Icons.Default.Share, "Share", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = onToggleLike) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.CheckCircle else Icons.Default.FavoriteBorder,
                                contentDescription = if (isLiked) "Liked" else "Like",
                                tint = if (isLiked) Color(0xFF1DB954) else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { isVideoFullscreen = false; activePopup = PlayerPopupType.MODES_QUALITY }) {
                            Icon(Icons.Default.Settings, "Video settings", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                // Centered Spotify-style transport controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }

                // Bottom gradient scrim + slim seekbar + time + exit fullscreen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = (positionMs.coerceIn(0L, safeDuration)).toFloat(),
                        onValueChange = { onSeek(it.toLong()) },
                        valueRange = 0f..safeDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth().height(20.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatMs(positionMs),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = formatMs(durationMs),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            IconButton(
                                onClick = { isVideoFullscreen = false },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FullscreenExit,
                                    contentDescription = "Exit Fullscreen",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showSubtitlePicker) {
            SubtitlePickerDialog(
                tracks = videoSubtitles,
                selectedTrack = selectedSubtitleTrack,
                isLoading = isSubtitlesLoading,
                onSelect = {
                    onSelectSubtitleTrack(it)
                    showSubtitlePicker = false
                },
                onDismiss = { showSubtitlePicker = false }
            )
        }
        return
    }

    // Spotify-style backdrop colour picked from the cover art
    val artColor = com.yurimusic.ui.components.rememberArtworkColor(
        url = if (artworkBackground) track.highResThumbnail else "",
        fallback = p.surfaceElevated,
        isLight = p.isLight
    )
    // Spotify's main button is white with a dark icon (dark theme) / black on light theme
    val playBg = if (p.isLight) Color(0xFF111111) else Color.White
    val playFg = if (p.isLight) Color.White else Color.Black
    val syncPos = remember(syncedLyrics, subtitleCues, track.isGeneralVideo, positionMs) {
        computeSyncPosition(
            syncedLyrics = syncedLyrics,
            subtitleCues = subtitleCues,
            isGeneralVideo = track.isGeneralVideo,
            positionMs = positionMs
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        val pageHeight = maxHeight
        val pageWidth = maxWidth
        val isLargeScreen = maxWidth >= 600.dp
        val isLandscapeWide = maxWidth >= 560.dp && maxWidth > maxHeight
        val isCompactHeight = maxHeight < 500.dp
        val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars
            .asPaddingValues().calculateBottomPadding()
        // Spotify: the player is a bit shorter than the screen, so the top of the lyrics
        // card peeks in below the controls and invites you to scroll down.
        val lyricsPeek = if (isCompactHeight) 0.dp else if (isLandscapeWide) 32.dp else 56.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to artColor,
                        0.55f to artColor.copy(alpha = 0.45f).compositeOver(p.background),
                        1f to p.background
                    )
                )
        )
        // Protective dark scrim on dark themes so bright album art never washes out white controls/text
        if (!p.isLight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.20f),
                            0.65f to Color.Black.copy(alpha = 0.36f),
                            1f to p.background.copy(alpha = 0.85f)
                        )
                    )
            )
        }

        val artworkOrVideoContent: @Composable (Modifier) -> Unit = { boxMod ->
            BoxWithConstraints(
                modifier = boxMod,
                contentAlignment = Alignment.Center
            ) {
                val squareSide = minOf(maxWidth, maxHeight).coerceAtMost(460.dp)
                val videoWidth = minOf(maxWidth, maxHeight * (16f / 9f))
                if (playerMode == PlayerMode.VIDEO && exoPlayer != null) {
                    var seekOverlayText by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(seekOverlayText) {
                        if (seekOverlayText != null) {
                            delay(750)
                            seekOverlayText = null
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(videoWidth)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                            .pointerInput(positionMs, durationMs) {
                                detectTapGestures(
                                    onDoubleTap = { offset ->
                                        val forward = offset.x > size.width / 2f
                                        val delta = if (forward) 10_000L else -10_000L
                                        val target = (positionMs + delta).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                        onSeek(target)
                                        seekOverlayText = if (forward) "+10s ▶▶" else "◀◀ -10s"
                                    }
                                )
                            }
                    ) {
                        AndroidView(
                            factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer; useController = false } },
                            update = { view -> if (view.player !== exoPlayer) view.player = exoPlayer },
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (videoSubtitles.isNotEmpty()) {
                                SubtitleTogglePill(
                                    selectedTrack = selectedSubtitleTrack,
                                    isLoading = isSubtitlesLoading,
                                    accentColor = p.accent,
                                    onClick = { showSubtitlePicker = true }
                                )
                            }
                            IconButton(
                                onClick = { activePopup = PlayerPopupType.MODES_QUALITY },
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color.Black.copy(alpha = 0.50f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Video settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        activeSubtitleCue?.let { cue ->
                            SubtitleOverlay(
                                text = cue.text,
                                isFullscreen = false,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(start = 10.dp, end = 48.dp, bottom = 8.dp)
                            )
                        }
                        seekOverlayText?.let { msg ->
                            Text(
                                text = msg,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        IconButton(
                            onClick = { isVideoFullscreen = true },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(34.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(Icons.Default.Fullscreen, "Fullscreen video", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                } else if (useStaticCover) {
                    AsyncImage(
                        model = track.highResThumbnail,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(squareSide)
                            .shadow(16.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.surfaceElevated)
                    )
                } else {
                    SpinningVinyl3D(
                        artworkUrl = track.highResThumbnail,
                        isPlaying = isPlaying,
                        modifier = Modifier.size(squareSide)
                    )
                }
            }
        }

        val trackControlsContent: @Composable (Modifier) -> Unit = { colMod ->
            Column(modifier = colMod, verticalArrangement = Arrangement.Center) {
                // ---------- Title / artist / like ----------
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.title,
                            color = p.ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompactHeight) 19.sp else if (isLandscapeWide) 24.sp else 22.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.artist,
                            color = p.ink.copy(alpha = 0.75f),
                            fontSize = if (isCompactHeight) 13.sp else 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenArtist(track.artist) }
                        )
                    }
                    // Spotify: ⊕ to save, green ✓ when saved
                    IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(if (isLiked) R.drawable.ic_sp_check_circle else R.drawable.ic_sp_plus_circle),
                            contentDescription = if (isLiked) "Remove from Liked Songs" else "Save to Liked Songs",
                            tint = if (isLiked) p.accent else p.ink,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else if (isLandscapeWide) 18.dp else 14.dp))

                // ---------- Thin Spotify seek bar ----------
                SpotifySeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    color = p.ink
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 6.dp))

                // ---------- Transport ----------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToggleIconRes(R.drawable.ic_sp_shuffle, "Shuffle", isShuffle, onToggleShuffle)
                    IconButton(onClick = onPrevious, modifier = Modifier.size(if (isCompactHeight) 44.dp else 56.dp)) {
                        Icon(painterResource(R.drawable.ic_sp_skip_back), "Previous", tint = p.ink, modifier = Modifier.size(if (isCompactHeight) 28.dp else 34.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(if (isCompactHeight) 52.dp else 64.dp)
                            .clip(CircleShape)
                            .background(playBg)
                            .clickable { onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(color = playFg, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                        } else {
                            Icon(
                                painter = painterResource(if (isPlaying) R.drawable.ic_sp_pause else R.drawable.ic_sp_play),
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = playFg,
                                modifier = Modifier.size(if (isCompactHeight) 24.dp else 28.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(if (isCompactHeight) 44.dp else 56.dp)) {
                        Icon(painterResource(R.drawable.ic_sp_skip_next), "Next", tint = p.ink, modifier = Modifier.size(if (isCompactHeight) 28.dp else 34.dp))
                    }
                    ToggleIconRes(
                        if (repeatMode == RepeatMode.ONE) R.drawable.ic_sp_repeat_one else R.drawable.ic_sp_repeat,
                        "Repeat",
                        repeatMode != RepeatMode.OFF,
                        onCycleRepeat
                    )
                }

                // ---------- Bottom row: device · share · lyrics · queue ----------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isCompactHeight) 0.dp else 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val external = outputName.isNotBlank() && outputName != "This phone"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenDevices() }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.ic_sp_devices), "Connect to a device", tint = if (external) p.accent else p.ink.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                        if (external) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(outputName, color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp))
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (enableOfflineDownloads && showQuickDownloadButton) {
                        IconButton(
                            onClick = {
                                if (isTrackDownloaded) onRemoveDownload()
                                else if (downloadProgress == null) onDownloadTrack()
                            }
                        ) {
                            when {
                                downloadProgress != null -> CircularProgressIndicator(
                                    color = p.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                isTrackDownloaded -> Icon(
                                    imageVector = Icons.Default.DownloadDone,
                                    contentDescription = "Downloaded offline",
                                    tint = p.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download offline",
                                    tint = p.ink.copy(alpha = 0.8f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = { activePanel = PlayerPanelTab.LYRICS }) {
                        Icon(
                            imageVector = if (track.isGeneralVideo) Icons.Default.ClosedCaption else Icons.Default.Lyrics,
                            contentDescription = if (track.isGeneralVideo) "Subtitles" else "Lyrics",
                            tint = if (track.isGeneralVideo && selectedSubtitleTrack != null) p.accent else p.ink.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { shareCurrentTrack() }) {
                        Icon(painterResource(R.drawable.ic_sp_share), "Share", tint = p.ink.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { activePanel = PlayerPanelTab.QUEUE }) {
                        Icon(painterResource(R.drawable.ic_sp_queue), "Queue", tint = p.ink.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ================= Page 1: the player itself (portrait or side-by-side landscape) =================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isLargeScreen && !isLandscapeWide) Modifier.widthIn(max = 560.dp) else Modifier)
                    .height((pageHeight - lyricsPeek - navBottom).coerceAtLeast(if (isCompactHeight) 360.dp else 420.dp))
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(
                        horizontal = if (isLandscapeWide) 28.dp else 22.dp,
                        vertical = if (isCompactHeight) 2.dp else 6.dp
                    )
            ) {
                // ---------- Top bar: ⌄  PLAYING FROM …  ⋮ ----------
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCollapse) {
                        Icon(Icons.Default.KeyboardArrowDown, "Minimize", tint = p.ink, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isBuffering) "LOADING…" else playSourceLabel,
                            color = p.ink.copy(alpha = 0.78f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playSourceSubtitle.ifBlank { track.artist },
                            color = p.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(Icons.Default.MoreVert, "More", tint = p.ink)
                        }
                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false },
                            modifier = Modifier.background(p.surfaceElevated)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add to playlist", color = p.ink) },
                                leadingIcon = { Icon(Icons.Default.PlaylistAdd, null, tint = p.muted) },
                                onClick = { showTopMenu = false; onAddToPlaylist() }
                            )
                            DropdownMenuItem(
                                text = { Text("Go to artist", color = p.ink) },
                                leadingIcon = { Icon(Icons.Default.Person, null, tint = p.muted) },
                                onClick = { showTopMenu = false; onOpenArtist(track.artist) }
                            )
                            DropdownMenuItem(
                                text = { Text("Quality & modes (${audioQuality.label.substringBefore(" ")})", color = p.ink) },
                                leadingIcon = { Icon(Icons.Default.Tune, null, tint = p.muted) },
                                onClick = { showTopMenu = false; activePopup = PlayerPopupType.MODES_QUALITY }
                            )
                            DropdownMenuItem(
                                text = {
                                    val eqName = com.yurimusic.audio.YuriEqEngine.state.collectAsState().value
                                        .let { if (it.enabled) it.presetName else "Off" }
                                    Text("Equalizer ($eqName)", color = p.ink)
                                },
                                leadingIcon = { Icon(Icons.Default.GraphicEq, null, tint = p.muted) },
                                onClick = { showTopMenu = false; activePopup = PlayerPopupType.MIXER }
                            )
                            if (videoSubtitles.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Subtitles (${selectedSubtitleTrack?.label ?: "Off"})",
                                            color = p.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ClosedCaption,
                                            null,
                                            tint = if (selectedSubtitleTrack != null) p.accent else p.muted
                                        )
                                    },
                                    onClick = { showTopMenu = false; showSubtitlePicker = true }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Share", color = p.ink) },
                                leadingIcon = { Icon(Icons.Default.Share, null, tint = p.muted) },
                                onClick = { showTopMenu = false; shareCurrentTrack() }
                            )
                        }
                    }
                }

                // ---------- Song / Video switch (only when video mode is enabled & available) ----------
                if (allowVideoSwitch && hasVideoAvailable) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(3.dp)
                    ) {
                        listOf(PlayerMode.AUDIO to "Song", PlayerMode.VIDEO to "Video").forEach { (mode, label) ->
                            val selected = playerMode == mode
                            Text(
                                text = label,
                                color = if (selected) p.ink else p.ink.copy(alpha = 0.6f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { if (!selected) onToggleMode() }
                                    .padding(horizontal = 18.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Active Sleep timer / Speed / A-B loop indicator pill
                val hasActiveModePill = sleepTimerMinutes != null || sleepEndOfTrack ||
                    playbackSpeed != 1.0f || (abLoopStartMs != null && abLoopEndMs != null)
                if (hasActiveModePill) {
                    val statusParts = buildList {
                        if (sleepTimerMinutes != null) add("Sleep ${sleepTimerMinutes}m")
                        else if (sleepEndOfTrack) add("Sleep at end")
                        if (playbackSpeed != 1.0f) add("${playbackSpeed}x")
                        if (abLoopStartMs != null && abLoopEndMs != null) add("A-B Loop")
                    }
                    Text(
                        text = statusParts.joinToString(" • "),
                        color = p.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(p.accent.copy(alpha = 0.9f))
                            .clickable { activePopup = PlayerPopupType.MODES_QUALITY }
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                }

                if (isLandscapeWide) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .widthIn(max = 1120.dp)
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = if (isCompactHeight) 4.dp else 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        artworkOrVideoContent(
                            Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier.weight(1.05f),
                            contentAlignment = Alignment.Center
                        ) {
                            trackControlsContent(
                                Modifier
                                    .widthIn(max = 520.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (p.isLight) Color.White.copy(alpha = 0.55f)
                                        else Color.Black.copy(alpha = 0.36f)
                                    )
                                    .padding(
                                        horizontal = 20.dp,
                                        vertical = if (isCompactHeight) 10.dp else 16.dp
                                    )
                            )
                        }
                    }
                } else {
                    artworkOrVideoContent(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 14.dp)
                    )
                    trackControlsContent(Modifier.fillMaxWidth())
                }
            }

            // ================= Below the fold: Spotify cards =================
            val upNext = queue.drop(currentIndex + 1).take(3)
            val useTwoColCards = isLandscapeWide && pageWidth >= 840.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            useTwoColCards -> Modifier.widthIn(max = 1120.dp)
                            isLargeScreen -> Modifier.widthIn(max = 760.dp)
                            else -> Modifier
                        }
                    )
                    .displayCutoutPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = if (isLargeScreen) 24.dp else 14.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val lyricsCardBlock: @Composable () -> Unit = {
                    SpotifyLyricsCard(
                        syncedLyrics = syncedLyrics,
                        plainLyrics = lyricsText,
                        syncPos = syncPos,
                        isLoading = isLyricsLoading || (track.isGeneralVideo && isSubtitlesLoading),
                        isGeneralVideo = track.isGeneralVideo,
                        cardColor = artColor,
                        isLight = p.isLight,
                        onOpen = { activePanel = PlayerPanelTab.LYRICS },
                        onSeek = onSeek
                    )
                }
                val upNextCardBlock: @Composable () -> Unit = {
                    if (upNext.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceElevated)
                                .padding(vertical = 12.dp)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Next in queue", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                Text(
                                    "Open queue",
                                    color = p.ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .border(1.dp, p.muted, RoundedCornerShape(50))
                                        .clickable { activePanel = PlayerPanelTab.QUEUE }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            upNext.forEachIndexed { i, t ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPlayQueueIndex(currentIndex + 1 + i) }
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(model = t.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t.title, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(t.artist, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                val artistCardBlock: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.surfaceElevated)
                            .clickable { onOpenArtist(track.artist) }
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                            AsyncImage(
                                model = track.highResThumbnail,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent))))
                            Text(
                                "About the artist",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(track.artist, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "View artist",
                                color = p.ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(1.dp, p.muted, RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (useTwoColCards) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.05f)) { lyricsCardBlock() }
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            upNextCardBlock()
                            artistCardBlock()
                        }
                    }
                } else {
                    lyricsCardBlock()
                    upNextCardBlock()
                    artistCardBlock()
                }
            }
        }

        // ================= Full-screen lyrics / queue (Spotify opens these over the player) =================
        androidx.compose.animation.AnimatedVisibility(
            visible = activePanel != PlayerPanelTab.NONE,
            enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()
        ) {
            val isLyrics = activePanel == PlayerPanelTab.LYRICS
            androidx.activity.compose.BackHandler { activePanel = PlayerPanelTab.NONE }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isLyrics) artColor else p.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isLargeScreen) Modifier.widthIn(max = 820.dp) else Modifier)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    val onBg = if (isLyrics && !p.isLight) Color.White else p.ink
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activePanel = PlayerPanelTab.NONE }) {
                        Icon(Icons.Default.KeyboardArrowDown, "Close", tint = onBg, modifier = Modifier.size(30.dp))
                    }
                    if (isLyrics) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(track.title, color = onBg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = onBg.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(48.dp))
                    } else {
                        Text("Queue", color = onBg, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    }
                }
                Box(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                    if (isLyrics) {
                        LyricsPanel(
                            syncedLyrics = syncedLyrics,
                            subtitleCues = subtitleCues,
                            plainLyrics = lyricsText,
                            positionMs = positionMs,
                            isLoading = isLyricsLoading || (track.isGeneralVideo && isSubtitlesLoading),
                            isGeneralVideo = track.isGeneralVideo,
                            onSeek = onSeek,
                            bgColor = artColor,
                            trackTitle = track.title,
                            trackArtist = track.artist,
                            enableLyricsCopy = enableLyricsCopy,
                            lyricsCopyIncludeHeader = lyricsCopyIncludeHeader,
                            lyricsTapLineToCopy = lyricsTapLineToCopy,
                            lyricsFontScale = lyricsFontScale
                        )
                    } else {
                        QueuePanel(
                            queue = queue,
                            currentIndex = currentIndex,
                            sourceSubtitle = playSourceSubtitle.ifBlank { track.artist },
                            isAutoplay = isAutoplay,
                            onToggleAutoplay = onToggleAutoplay,
                            onSelectIndex = onPlayQueueIndex,
                            onRemoveIndex = onRemoveFromQueue,
                            onShuffleQueue = onShuffleQueue,
                            onClearQueue = onClearQueue
                        )
                    }
                }
                // Seek bar + transport controls stay available, matching Spotify
                SpotifySeekBar(positionMs = positionMs, durationMs = durationMs, onSeek = onSeek, color = onBg)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = if (isLyrics) Arrangement.Center else Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isLyrics) {
                        ToggleIconRes(R.drawable.ic_sp_shuffle, "Shuffle", isShuffle, onToggleShuffle)
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(painterResource(R.drawable.ic_sp_skip_back), "Previous", tint = onBg, modifier = Modifier.size(32.dp))
                    }
                    if (isLyrics) Spacer(Modifier.width(18.dp))
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (isLyrics) Color.White else playBg)
                            .clickable { onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(if (isPlaying) R.drawable.ic_sp_pause else R.drawable.ic_sp_play),
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (isLyrics) Color.Black else playFg,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    if (isLyrics) Spacer(Modifier.width(18.dp))
                    IconButton(onClick = onNext) {
                        Icon(painterResource(R.drawable.ic_sp_skip_next), "Next", tint = onBg, modifier = Modifier.size(32.dp))
                    }
                    if (!isLyrics) {
                        ToggleIconRes(
                            if (repeatMode == RepeatMode.ONE) R.drawable.ic_sp_repeat_one else R.drawable.ic_sp_repeat,
                            "Repeat",
                            repeatMode != RepeatMode.OFF,
                            onCycleRepeat
                        )
                    }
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
                    "Equalizer",
                    color = p.ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                EqualizerPanel(selectedPreset = eqPreset, onSelectPreset = onSelectEq)
            },
            confirmButton = {
                TextButton(onClick = { activePopup = PlayerPopupType.NONE }) {
                    Text("Done", color = p.accent, fontWeight = FontWeight.Bold)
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
                    "Quality & modes",
                    color = p.ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(modifier = Modifier.height(340.dp)) {
                    ModesPanel(
                        audioQuality = audioQuality,
                        videoQuality = videoQuality,
                        hasVideoAvailable = allowVideoSwitch && hasVideoAvailable,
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
                    Text("Done", color = p.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showSubtitlePicker) {
        SubtitlePickerDialog(
            tracks = videoSubtitles,
            selectedTrack = selectedSubtitleTrack,
            isLoading = isSubtitlesLoading,
            onSelect = {
                onSelectSubtitleTrack(it)
                showSubtitlePicker = false
            },
            onDismiss = { showSubtitlePicker = false }
        )
    }
}

private data class SyncPosition(
    val activeIdx: Int,
    val passedIdx: Int,
    val scrollTargetIdx: Int
)

private fun computeSyncPosition(
    syncedLyrics: List<LyricLine>,
    subtitleCues: List<SubtitleCue>,
    isGeneralVideo: Boolean,
    positionMs: Long
): SyncPosition {
    if (isGeneralVideo && subtitleCues.isNotEmpty()) {
        val passed = findLastStartedSubtitleIndex(subtitleCues, positionMs)
        val active = if (passed >= 0 && positionMs <= subtitleCues[passed].endMs) passed else -1
        return SyncPosition(activeIdx = active, passedIdx = passed, scrollTargetIdx = passed)
    }
    if (syncedLyrics.isEmpty()) return SyncPosition(-1, -1, -1)
    var low = 0
    var high = syncedLyrics.lastIndex
    var passed = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (syncedLyrics[mid].timeMs <= positionMs) {
            passed = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return SyncPosition(activeIdx = passed, passedIdx = passed, scrollTargetIdx = passed)
}

private fun findLastStartedSubtitleIndex(cues: List<SubtitleCue>, positionMs: Long): Int {
    if (cues.isEmpty()) return -1
    var low = 0
    var high = cues.lastIndex
    var candidate = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (cues[mid].startMs <= positionMs) {
            candidate = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return candidate
}

private fun findActiveSubtitleCue(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? {
    val idx = findLastStartedSubtitleIndex(cues, positionMs)
    if (idx < 0) return null
    val cue = cues[idx]
    return if (positionMs <= cue.endMs) cue else null
}

@Composable
private fun SubtitleOverlay(
    text: String,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = Color.White,
        fontSize = if (isFullscreen) 16.sp else 12.sp,
        lineHeight = if (isFullscreen) 22.sp else 16.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .widthIn(max = if (isFullscreen) 640.dp else 360.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.76f))
            .padding(
                horizontal = if (isFullscreen) 14.dp else 9.dp,
                vertical = if (isFullscreen) 6.dp else 4.dp
            )
    )
}

@Composable
private fun SubtitleTogglePill(
    selectedTrack: VideoSubtitleTrack?,
    isLoading: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = selectedTrack != null
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = if (active) accentColor else Color.White.copy(alpha = 0.35f),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.ClosedCaption,
            contentDescription = "Subtitles",
            tint = if (active) accentColor else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (isLoading) "…" else (selectedTrack?.languageCode?.uppercase()?.substringBefore("-") ?: "OFF"),
            color = if (active) accentColor else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SubtitlePickerDialog(
    tracks: List<VideoSubtitleTrack>,
    selectedTrack: VideoSubtitleTrack?,
    isLoading: Boolean,
    onSelect: (VideoSubtitleTrack?) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalYuriPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subtitles / Captions", color = p.ink, fontWeight = FontWeight.Bold)
                if (isLoading) {
                    CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val offSelected = selectedTrack == null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (offSelected) p.accent.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelect(null) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Off",
                        color = if (offSelected) p.accent else p.ink,
                        fontWeight = if (offSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (offSelected) {
                        Icon(Icons.Default.Check, null, tint = p.accent, modifier = Modifier.size(18.dp))
                    }
                }
                tracks.forEach { sub ->
                    val isSel = selectedTrack?.url == sub.url
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) p.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelect(sub) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sub.label,
                            color = if (isSel) p.accent else p.ink,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSel) {
                            Icon(Icons.Default.Check, null, tint = p.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = p.accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun QueuePanel(
    queue: List<YuriTrack>,
    currentIndex: Int,
    sourceSubtitle: String = "",
    isAutoplay: Boolean,
    onToggleAutoplay: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onShuffleQueue: () -> Unit = {},
    onClearQueue: () -> Unit = {}
) {
    val p = LocalYuriPalette.current
    val upcoming = queue.withIndex().filter { it.index > currentIndex }
    val nextTitle = if (sourceSubtitle.isNotBlank()) "Next from: $sourceSubtitle" else "Next up (${upcoming.size})"
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        queue.getOrNull(currentIndex)?.let { now ->
            item(key = "q_now_title") { QueueHeader("Now playing") }
            item(key = "q_now") {
                QueueRow(track = now, isCurrent = true, onClick = { onSelectIndex(currentIndex) }, onRemove = null)
            }
        }
        item(key = "q_next_title") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = nextTitle,
                        color = p.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Autoplay", color = p.muted, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = isAutoplay,
                        onCheckedChange = { onToggleAutoplay() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = p.onAccent,
                            checkedTrackColor = p.accent,
                            uncheckedThumbColor = p.muted,
                            uncheckedTrackColor = p.surfaceElevated,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
                if (upcoming.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = "Shuffle upcoming",
                            color = p.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.surfaceElevated)
                                .clickable { onShuffleQueue() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        Text(
                            text = "Clear queue",
                            color = p.muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.surfaceElevated)
                                .clickable { onClearQueue() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        if (upcoming.isEmpty()) {
            item(key = "q_empty") {
                Text(
                    text = if (isAutoplay) "Similar songs will be added automatically." else "Your queue is empty.",
                    color = p.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
        items(upcoming.size, key = { i -> "q_${upcoming[i].index}_${upcoming[i].value.id}" }) { i ->
            val (index, item) = upcoming[i]
            QueueRow(
                track = item,
                isCurrent = false,
                onClick = { onSelectIndex(index) },
                onRemove = { onRemoveIndex(index) }
            )
        }
    }
}

@Composable
private fun QueueHeader(text: String) {
    val p = LocalYuriPalette.current
    Text(text, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
private fun QueueRow(
    track: YuriTrack,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(p.surfaceElevated)
        ) {
            AsyncImage(
                model = track.highResThumbnail,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) com.yurimusic.ui.components.NowPlayingOverlay(Modifier.matchParentSize())
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) p.accent else p.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(track.artist, color = p.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Close, contentDescription = "Remove from queue", tint = p.muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun LyricsPanel(
    syncedLyrics: List<LyricLine>,
    subtitleCues: List<SubtitleCue> = emptyList(),
    plainLyrics: String?,
    positionMs: Long,
    isLoading: Boolean,
    isGeneralVideo: Boolean = false,
    onSeek: (Long) -> Unit,
    bgColor: Color = Color(0xFF3A3A3A),
    trackTitle: String = "",
    trackArtist: String = "",
    enableLyricsCopy: Boolean = false,
    lyricsCopyIncludeHeader: Boolean = true,
    lyricsTapLineToCopy: Boolean = true,
    lyricsFontScale: LyricsFontScale = LyricsFontScale.NORMAL
) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scale = lyricsFontScale.multiplier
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

    fun copySingleLine(idx: Int) {
        val line = baseTexts.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: return
        val secondary = when (displayMode) {
            LyricsDisplayMode.ORIGINAL -> null
            LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
            LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
        }?.takeIf { it.isNotBlank() && it != line }
        val textToCopy = if (secondary != null) "$line\n$secondary" else line
        clipboard.setText(AnnotatedString(textToCopy))
        Toast.makeText(context, "Baris lirik disalin", Toast.LENGTH_SHORT).show()
    }

    fun copyAllLyrics() {
        if (baseTexts.isEmpty()) return
        val body = baseTexts.mapIndexed { idx, line ->
            val secondary = when (displayMode) {
                LyricsDisplayMode.ORIGINAL -> null
                LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
                LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
            }?.takeIf { it.isNotBlank() && it != line }
            if (secondary != null) "$line\n$secondary" else line
        }.joinToString("\n")
        val full = if (lyricsCopyIncludeHeader && trackTitle.isNotBlank()) {
            val header = if (trackArtist.isNotBlank()) "$trackTitle — $trackArtist" else trackTitle
            "$header\n\n$body"
        } else {
            body
        }
        clipboard.setText(AnnotatedString(full))
        Toast.makeText(context, "Semua lirik disalin", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(displayMode, targetLang, baseTexts) {
        // Drop results that belong to the previous song / language before loading new ones.
        translatedLines = emptyList()
        romajiLines = emptyList()
        if (baseTexts.isEmpty() || displayMode == LyricsDisplayMode.ORIGINAL) {
            isTranslating = false
            return@LaunchedEffect
        }
        isTranslating = true
        try {
            when (displayMode) {
                LyricsDisplayMode.TRANSLATE ->
                    translatedLines = LyricsTranslator.translateLines(baseTexts, targetLang.code)
                LyricsDisplayMode.ROMAJI ->
                    romajiLines = LyricsTranslator.romajiLines(baseTexts)
                LyricsDisplayMode.ORIGINAL -> Unit
            }
        } finally {
            // Also runs when the effect is cancelled (mode/song changed mid-request),
            // so the spinner can never get stuck.
            isTranslating = false
        }
    }

    val syncPos = remember(syncedLyrics, subtitleCues, isGeneralVideo, positionMs) {
        computeSyncPosition(
            syncedLyrics = syncedLyrics,
            subtitleCues = subtitleCues,
            isGeneralVideo = isGeneralVideo,
            positionMs = positionMs
        )
    }

    // Keep the active line in the upper third, like Spotify (snappy scroll without lag)
    // A different song can have the same active line index as the previous one.
    // Include the track identity so the lyrics jump to the matching line immediately.
    LaunchedEffect(trackTitle, syncPos.scrollTargetIdx, viewType) {
        val targetIdx = syncPos.scrollTargetIdx
        if (viewType == LyricsViewType.PER_MINUTE && targetIdx >= 0 && syncedLyrics.isNotEmpty()) {
            val info = listState.layoutInfo
            val viewport = info.viewportSize.height
            val item = info.visibleItemsInfo.firstOrNull { it.index == targetIdx }
            if (item != null) {
                listState.animateScrollBy(
                    value = (item.offset - viewport / 3).toFloat(),
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                )
            } else {
                listState.animateScrollToItem(targetIdx, scrollOffset = -(viewport / 3))
            }
        }
    }

    // Lyrics card: cover colour, white text (Spotify). On light theme use a soft tint + dark ink.
    val cardColor = if (p.isLight) bgColor else bgColor.copy(alpha = 1f)
    val activeColor = if (p.isLight) Color(0xFF111111) else Color.White
    val sungColor = activeColor.copy(alpha = 0.72f)
    val upcomingColor = if (p.isLight) Color(0xFF111111).copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.55f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(cardColor)
    ) {
        // ---------- Header: title + mode + translate ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isGeneralVideo) "Subtitles" else "Lyrics",
                color = activeColor,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            if (enableLyricsCopy && baseTexts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .clickable { copyAllLyrics() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy all lyrics",
                        tint = activeColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Copy All",
                        color = activeColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
            if (syncedLyrics.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.18f))
                        .padding(2.dp)
                ) {
                    LyricsViewType.entries.forEach { type ->
                        val sel = viewType == type
                        Text(
                            text = type.label,
                            color = if (sel) activeColor else activeColor.copy(alpha = 0.6f),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable { viewType = type }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            if (isTranslating) {
                // Lyrics stay readable; romaji/translation fill in under each line when ready.
                CircularProgressIndicator(
                    color = activeColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.padding(start = 8.dp).size(16.dp)
                )
            }
            Box {
                IconButton(onClick = { showTranslateMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Translate & romaji",
                        tint = if (displayMode != LyricsDisplayMode.ORIGINAL) activeColor else activeColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = showTranslateMenu,
                    onDismissRequest = { showTranslateMenu = false },
                    modifier = Modifier.background(p.surfaceElevated)
                ) {
                    LyricsDisplayMode.entries.forEach { mode ->
                        if (mode == LyricsDisplayMode.TRANSLATE) {
                            TargetLanguage.entries.forEach { lang ->
                                val sel = displayMode == mode && targetLang == lang
                                DropdownMenuItem(
                                    text = { Text("Translate → ${lang.label}", color = if (sel) p.accent else p.ink) },
                                    onClick = {
                                        displayMode = mode
                                        targetLang = lang
                                        showTranslateMenu = false
                                    }
                                )
                            }
                        } else {
                            val sel = displayMode == mode
                            DropdownMenuItem(
                                text = { Text(mode.label, color = if (sel) p.accent else p.ink) },
                                onClick = {
                                    displayMode = mode
                                    showTranslateMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)) {
            when {
                isLoading -> CircularProgressIndicator(
                    color = activeColor,
                    strokeWidth = 3.dp,
                    modifier = Modifier.align(Alignment.Center)
                )

                baseTexts.isEmpty() -> Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (isGeneralVideo) "Subtitles aren't available" else "Lyrics aren't available",
                        color = activeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        if (isGeneralVideo) "This video doesn't have captions available." else "We couldn't find lyrics for this song yet.",
                        color = activeColor.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }

                viewType == LyricsViewType.KARAOKE && syncedLyrics.isNotEmpty() -> {
                    // Karaoke: one big line at a time, filling as it's sung
                    val curIdx = (if (syncPos.activeIdx >= 0) syncPos.activeIdx else syncPos.passedIdx).coerceAtLeast(0)
                    val curStart = syncedLyrics.getOrNull(curIdx)?.timeMs ?: 0L
                    val cueEnd = if (isGeneralVideo) subtitleCues.getOrNull(curIdx)?.endMs else null
                    val nextStart = cueEnd ?: syncedLyrics.getOrNull(curIdx + 1)?.timeMs ?: (curStart + 4000L)
                    val lineDuration = (nextStart - curStart).coerceAtLeast(300L)
                    val target = ((positionMs - curStart).toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)
                    val progress by animateFloatAsState(target, tween(140), label = "karaoke_progress")

                    AnimatedContent(
                        targetState = curIdx,
                        transitionSpec = {
                            fadeIn(tween(160)).togetherWith(fadeOut(tween(120)))
                        },
                        label = "karaoke_line",
                        modifier = Modifier.fillMaxSize()
                    ) { idx ->
                        val secondary = when (displayMode) {
                            LyricsDisplayMode.ORIGINAL -> null
                            LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
                            LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = baseTexts.getOrNull(idx).orEmpty(),
                                color = activeColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = (30 * scale).sp,
                                lineHeight = (36 * scale).sp
                            )
                            if (!secondary.isNullOrBlank() && secondary != baseTexts.getOrNull(idx)) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(secondary, color = sungColor, fontWeight = FontWeight.SemiBold, fontSize = (17 * scale).sp)
                            }
                            if (enableLyricsCopy) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.Black.copy(alpha = 0.22f))
                                        .clickable { copySingleLine(idx) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ContentCopy, "Copy line", tint = activeColor, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy lirik ini", color = activeColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = activeColor,
                                trackColor = activeColor.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                            baseTexts.getOrNull(idx + 1)?.takeIf { it.isNotBlank() }?.let { next ->
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(next, color = upcomingColor, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp)
                            }
                        }
                    }
                }

                else -> {
                    val synced = syncedLyrics.isNotEmpty()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(baseTexts) { idx, line ->
                            val isActive = synced && idx == syncPos.activeIdx
                            val isSung = synced && idx <= syncPos.passedIdx && !isActive
                            val target = when {
                                !synced -> activeColor
                                isActive -> activeColor
                                isSung -> sungColor
                                else -> upcomingColor
                            }
                            val color by animateColorAsState(target, tween(160), label = "lyric_color")
                            val secondary = when (displayMode) {
                                LyricsDisplayMode.ORIGINAL -> null
                                LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
                                LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .combinedClickable(
                                        enabled = synced || (enableLyricsCopy && lyricsTapLineToCopy),
                                        onClick = {
                                            if (synced) {
                                                syncedLyrics.getOrNull(idx)?.let { onSeek(it.timeMs) }
                                            } else if (enableLyricsCopy && lyricsTapLineToCopy) {
                                                copySingleLine(idx)
                                            }
                                        },
                                        onLongClick = if (enableLyricsCopy && lyricsTapLineToCopy) {
                                            { copySingleLine(idx) }
                                        } else null
                                    ),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = line,
                                        color = color,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = ((if (!synced) 20f else if (isActive) 26f else 22f) * scale).sp,
                                        lineHeight = ((if (!synced) 27f else if (isActive) 33f else 29f) * scale).sp
                                    )
                                    if (!secondary.isNullOrBlank() && secondary != line) {
                                        Text(
                                            text = secondary,
                                            color = color.copy(alpha = color.alpha * 0.8f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = (15f * scale).sp
                                        )
                                    }
                                }
                                if (enableLyricsCopy) {
                                    IconButton(
                                        onClick = { copySingleLine(idx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Salin baris lirik ini",
                                            tint = activeColor.copy(alpha = 0.55f),
                                            modifier = Modifier.size(16.dp)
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

/**
 * Parametric equalizer, powered by Equalizer314's engine (bearinmindcat, GPL-3.0).
 * Drag a dot on the curve: left/right = frequency, up/down = gain. Tap a band chip to
 * fine-tune its type, gain and Q.
 */
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqualizerPanel(
    selectedPreset: EqualizerPreset,
    onSelectPreset: (EqualizerPreset) -> Unit
) {
    val p = LocalYuriPalette.current
    val engine = com.yurimusic.audio.YuriEqEngine
    val st by engine.state.collectAsState()
    var selected by remember { mutableStateOf(0) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val bandColors = listOf(
        Color(0xFFFF6B6B), Color(0xFFFFB84D), Color(0xFF5EE38A), Color(0xFF4DB8FF), Color(0xFFC084FC)
    )

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        // ---- On/off + engine ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (st.enabled) st.presetName else "Off", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(st.engineLabel, color = p.muted, fontSize = 11.sp)
            }
            Switch(
                checked = st.enabled,
                onCheckedChange = { engine.setEnabled(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = p.onAccent,
                    checkedTrackColor = p.accent,
                    uncheckedThumbColor = p.muted,
                    uncheckedTrackColor = p.surfaceElevated,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        Spacer(Modifier.height(8.dp))

        // ---- Response curve with draggable bands ----
        val logMin = kotlin.math.log10(com.yurimusic.audio.YuriEqEngine.MIN_FREQ)
        val logMax = kotlin.math.log10(com.yurimusic.audio.YuriEqEngine.MAX_FREQ)
        val range = 15f // graph shows ±15 dB
        val freqs = remember {
            FloatArray(140) { i -> 10f.pow(logMin + (logMax - logMin) * i / 139f) }
        }
        val curve = remember(st.bands) { engine.responseDb(st.bands, freqs) }
        val latestBands by androidx.compose.runtime.rememberUpdatedState(st.bands)
        var dragIndex by remember { mutableStateOf(-1) }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.25f))
                .pointerInput(Unit) {
                    fun xOf(f: Float) = (kotlin.math.log10(f) - logMin) / (logMax - logMin) * size.width
                    fun yOf(g: Float) = (0.5f - g / (2 * range)) * size.height
                    detectDragGestures(
                        onDragStart = { o ->
                            dragIndex = latestBands.indices.minByOrNull { i ->
                                val b = latestBands[i]
                                val dx = xOf(b.freq) - o.x
                                val dy = yOf(b.gainDb) - o.y
                                dx * dx + dy * dy
                            } ?: -1
                            if (dragIndex >= 0) selected = dragIndex
                        },
                        onDragEnd = { dragIndex = -1 },
                        onDragCancel = { dragIndex = -1 },
                        onDrag = { change, _ ->
                            val i = dragIndex
                            if (i >= 0) {
                                val pos = change.position
                                val f = 10f.pow(logMin + (pos.x / size.width).coerceIn(0f, 1f) * (logMax - logMin))
                                val g = ((0.5f - pos.y / size.height) * 2 * range)
                                engine.setBand(i, latestBands[i].copy(freq = f, gainDb = (g * 2).roundToInt() / 2f))
                            }
                        }
                    )
                }
        ) {
            fun xOf(f: Float) = (kotlin.math.log10(f) - logMin) / (logMax - logMin) * size.width
            fun yOf(g: Float) = (0.5f - g / (2 * range)) * size.height
            // grid: 0 / ±6 / ±12 dB and 100 Hz · 1 kHz · 10 kHz
            listOf(-12f, -6f, 0f, 6f, 12f).forEach { g ->
                drawLine(
                    Color.White.copy(alpha = if (g == 0f) 0.28f else 0.1f),
                    Offset(0f, yOf(g)), Offset(size.width, yOf(g)), 1.dp.toPx()
                )
            }
            listOf(100f, 1000f, 10000f).forEach { f ->
                drawLine(Color.White.copy(alpha = 0.1f), Offset(xOf(f), 0f), Offset(xOf(f), size.height), 1.dp.toPx())
            }
            val curveColor = if (st.enabled) p.accent else p.muted
            val path = androidx.compose.ui.graphics.Path()
            freqs.forEachIndexed { i, f ->
                val y = yOf(curve[i].coerceIn(-range, range))
                if (i == 0) path.moveTo(xOf(f), y) else path.lineTo(xOf(f), y)
            }
            val fill = androidx.compose.ui.graphics.Path().apply {
                addPath(path)
                lineTo(size.width, yOf(0f)); lineTo(0f, yOf(0f)); close()
            }
            drawPath(fill, curveColor.copy(alpha = 0.18f))
            drawPath(path, curveColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            st.bands.forEachIndexed { i, b ->
                val c = Offset(xOf(b.freq), yOf(b.gainDb.coerceIn(-range, range)))
                val col = bandColors[i % bandColors.size]
                drawCircle(col.copy(alpha = 0.3f), radius = if (i == selected) 16.dp.toPx() else 11.dp.toPx(), center = c)
                drawCircle(col, radius = 6.dp.toPx(), center = c)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("20", "100", "1k", "10k", "20k").forEach { Text(it, color = p.muted, fontSize = 9.sp) }
        }
        Spacer(Modifier.height(10.dp))

        // ---- Band chips ----
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            st.bands.forEachIndexed { i, _ ->
                val sel = i == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) bandColors[i % bandColors.size].copy(alpha = 0.3f) else p.surfaceElevated)
                        .clickable { selected = i }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${i + 1}", color = if (sel) p.ink else p.muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // ---- Selected band editor ----
        st.bands.getOrNull(selected)?.let { b ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${formatHz(b.freq)} · ${"%+.1f".format(b.gainDb)} dB · Q ${"%.2f".format(b.q)}",
                    color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                // Tap to cycle Bell → Low shelf → High shelf
                Text(
                    b.type.label,
                    color = p.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, p.muted, RoundedCornerShape(50))
                        .clickable {
                            val types = com.yurimusic.audio.YuriEqEngine.BandType.entries
                            engine.setBand(selected, b.copy(type = types[(b.type.ordinal + 1) % types.size]))
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            EqSliderRow("Gain", b.gainDb, -12f..12f, p) { engine.setBand(selected, b.copy(gainDb = it)) }
            EqSliderRow(
                "Freq",
                kotlin.math.log10(b.freq),
                logMin..logMax,
                p
            ) { engine.setBand(selected, b.copy(freq = 10f.pow(it))) }
            EqSliderRow("Q", b.q.toFloat(), 0.2f..8f, p) { engine.setBand(selected, b.copy(q = it.toDouble())) }
        }

        // ---- Preamp ----
        EqSliderRow("Preamp", st.preampDb, -12f..6f, p) { engine.setPreamp(it) }
        Spacer(Modifier.height(10.dp))

        // ---- Presets ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Presets", color = p.muted, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(
                "Reset",
                color = p.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.clickable { engine.reset() }.padding(6.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EqualizerPreset.entries.forEach { preset ->
                BrutalistChip(
                    label = preset.label,
                    selected = st.presetName == preset.label,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }

        // ---- Credit ----
        Spacer(Modifier.height(14.dp))
        Text(
            "EQ engine by Equalizer314 (bearinmindcat) · GPL-3.0 — thank you! ♥",
            color = p.muted,
            fontSize = 11.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { uriHandler.openUri("https://github.com/bearinmindcat/Equalizer314") }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun EqSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    p: com.yurimusic.ui.theme.YuriPalette,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = p.muted, fontSize = 11.sp, modifier = Modifier.width(52.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = p.accent,
                activeTrackColor = p.accent,
                inactiveTrackColor = p.ink.copy(alpha = 0.15f)
            ),
            modifier = Modifier.weight(1f).height(34.dp)
        )
    }
}

private fun formatHz(f: Float): String =
    if (f >= 1000f) "%.1f kHz".format(f / 1000f) else "${f.roundToInt()} Hz"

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
            fontWeight = FontWeight.Bold,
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
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalistChip(
                label = if (abLoopStartMs != null) "A: ${formatMs(abLoopStartMs)}" else "Set A",
                selected = abLoopStartMs != null,
                onClick = onSetAbLoopA
            )
            BrutalistChip(
                label = if (abLoopEndMs != null) "B: ${formatMs(abLoopEndMs)}" else "Set B",
                selected = abLoopEndMs != null,
                onClick = onSetAbLoopB
            )
            if (abLoopStartMs != null || abLoopEndMs != null) {
                BrutalistChip(
                    label = "Clear",
                    selected = false,
                    onClick = onClearAbLoop
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Audio quality",
            color = p.accent,
            fontWeight = FontWeight.Bold,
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
                text = "Video quality",
                color = p.accent,
                fontWeight = FontWeight.Bold,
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
            text = "Playback speed",
            color = p.accent,
            fontWeight = FontWeight.Bold,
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
            text = "Sleep timer",
            color = p.accent,
            fontWeight = FontWeight.Bold,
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
                label = "End of track",
                selected = sleepEndOfTrack,
                onClick = { onSetSleepTimer(null, true) }
            )
        }
    }
}

@Composable
private fun ToggleIconRes(
    iconRes: Int,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = if (active) p.accent else p.ink.copy(alpha = 0.75f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (active) p.accent else Color.Transparent)
        )
    }
}

@Composable
private fun ToggleIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) p.accent else p.ink.copy(alpha = 0.75f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (active) p.accent else Color.Transparent)
        )
    }
}

@Composable
private fun PanelToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.ink.copy(alpha = 0.14f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) p.accent else p.muted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) p.ink else p.muted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

/** Spotify seek bar: 4dp track, small thumb, drag or tap to seek (applied on release). */
@Composable
private fun SpotifySeekBar(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit, color: Color) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableStateOf(1f) }
    val fraction = dragFraction ?: (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(safeDuration) {
                    detectTapGestures { o -> onSeek(((o.x / widthPx).coerceIn(0f, 1f) * safeDuration).toLong()) }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> dragFraction = (o.x / widthPx).coerceIn(0f, 1f) },
                        onHorizontalDrag = { change, _ -> dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f) },
                        onDragEnd = {
                            dragFraction?.let { onSeek((it * safeDuration).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null }
                    )
                }
        ) {
            val y = size.height / 2
            val track = if (dragFraction != null) 6.dp.toPx() else 4.dp.toPx()
            drawLine(color.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), track, StrokeCap.Round)
            drawLine(color, Offset(0f, y), Offset(size.width * fraction, y), track, StrokeCap.Round)
            drawCircle(color, radius = if (dragFraction != null) 8.dp.toPx() else 6.dp.toPx(), center = Offset(size.width * fraction, y))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(dragFraction?.let { (it * safeDuration).toLong() } ?: positionMs), color = color.copy(alpha = 0.7f), fontSize = 11.sp)
            Text(formatMs(durationMs), color = color.copy(alpha = 0.7f), fontSize = 11.sp)
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%d:%02d", min, sec)
}

/**
 * Spotify's lyrics card below the player: a fixed-height card in the cover colour whose
 * lyrics scroll by themselves with the song (active line white, sung lines dimmed,
 * upcoming lines dark), with an expand button and a "Show lyrics" button at the bottom.
 * Tap a line to jump there; tap anywhere else to open the full-screen lyrics.
 */
@Composable
private fun SpotifyLyricsCard(
    syncedLyrics: List<LyricLine>,
    plainLyrics: String?,
    syncPos: SyncPosition,
    isLoading: Boolean,
    isGeneralVideo: Boolean = false,
    cardColor: Color,
    isLight: Boolean = false,
    onOpen: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val lines = remember(syncedLyrics, plainLyrics) {
        if (syncedLyrics.isNotEmpty()) syncedLyrics.map { it.text }
        else plainLyrics?.lines()?.filter { it.isNotBlank() }.orEmpty()
    }
    val synced = syncedLyrics.isNotEmpty()
    val listState = rememberLazyListState()
    val cardInk = if (isLight) Color(0xFF111111) else Color.White
    val upcomingInk = if (isLight) Color(0xFF111111).copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.6f)
    val pillBg = if (isLight) Color(0xFF111111) else Color.White
    val pillFg = if (isLight) Color.White else Color.Black

    // Glide the active line to the top of the card, like Spotify.
    LaunchedEffect(syncPos.scrollTargetIdx, lines.size, syncedLyrics) {
        val targetIdx = syncPos.scrollTargetIdx
        if (!synced || targetIdx < 0) return@LaunchedEffect
        val target = (targetIdx - 1).coerceAtLeast(0)
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
        if (item != null) {
            listState.animateScrollBy(
                item.offset.toFloat(),
                tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        } else {
            listState.animateScrollToItem(target)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(cardColor)
            .clickable { onOpen() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isGeneralVideo) "Subtitles" else if (synced) "Lyrics" else "Lyrics preview",
                color = cardInk,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpen) {
                Icon(
                    Icons.Default.OpenInFull,
                    contentDescription = "Open lyrics",
                    tint = cardInk,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (isLight) Color.Black.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.25f))
                        .padding(7.dp)
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                isLoading -> CircularProgressIndicator(
                    color = cardInk,
                    strokeWidth = 2.dp,
                    modifier = Modifier.align(Alignment.Center).size(26.dp)
                )
                lines.isEmpty() -> Text(
                    if (isGeneralVideo) "Subtitles aren't available for this video." else "Lyrics aren't available for this song.",
                    color = cardInk.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
                else -> {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = false, // the page itself scrolls; the card follows the song
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lines) { idx, line ->
                            val isActive = synced && idx == syncPos.activeIdx
                            val isSung = synced && idx <= syncPos.passedIdx && !isActive
                            val target = when {
                                !synced || isActive -> cardInk
                                isSung -> cardInk.copy(alpha = 0.65f)
                                else -> upcomingInk
                            }
                            val color by animateColorAsState(target, tween(160), label = "card_lyric_color")
                            Text(
                                text = line,
                                color = color,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                lineHeight = 28.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = synced) {
                                        syncedLyrics.getOrNull(idx)?.let { onSeek(it.timeMs) }
                                    }
                            )
                        }
                    }
                    // Fade the bottom into the card colour, with Spotify's "Show lyrics" button.
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(90.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, cardColor)))
                    )
                    Text(
                        if (isGeneralVideo) "Show subtitles" else "Show lyrics",
                        color = pillFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(pillBg)
                            .clickable { onOpen() }
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
