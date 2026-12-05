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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import android.content.Intent
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.shape.CircleShape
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
    openQueueSignal: Int = 0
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

    // Spotify-style backdrop colour picked from the cover art
    val artColor = com.yurimusic.ui.components.rememberArtworkColor(
        url = if (artworkBackground) track.highResThumbnail else "",
        fallback = p.surfaceElevated,
        isLight = p.isLight
    )
    // Spotify's main button is white with a dark icon (dark theme) / black on light theme
    val playBg = if (p.isLight) Color(0xFF111111) else Color.White
    val playFg = if (p.isLight) Color.White else Color.Black
    val activeLyricIdx = remember(syncedLyrics, positionMs) {
        if (syncedLyrics.isEmpty()) -1 else syncedLyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        val pageHeight = maxHeight
        val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars
            .asPaddingValues().calculateBottomPadding()
        // Spotify: the player is a bit shorter than the screen, so the top of the lyrics
        // card peeks in below the controls and invites you to scroll down.
        val lyricsPeek = 56.dp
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // ================= Page 1: the player itself (exactly one screen tall) =================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pageHeight - lyricsPeek - navBottom)
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
            ) {
                // ---------- Top bar: ⌄  PLAYING FROM …  ⋮ ----------
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCollapse) {
                        Icon(Icons.Default.KeyboardArrowDown, "Minimize", tint = p.ink, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isBuffering) "LOADING…" else "PLAYING FROM QUEUE",
                            color = p.ink.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = track.artist,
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
                            DropdownMenuItem(
                                text = { Text("Share", color = p.ink) },
                                leadingIcon = { Icon(Icons.Default.Share, null, tint = p.muted) },
                                onClick = { showTopMenu = false; shareCurrentTrack() }
                            )
                        }
                    }
                }

                // ---------- Song / Video switch (only when a video exists) ----------
                if (hasVideoAvailable) {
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

                // ---------- Artwork / video ----------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (playerMode == PlayerMode.VIDEO && exoPlayer != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer; useController = false } },
                                update = { view -> if (view.player !== exoPlayer) view.player = exoPlayer },
                                modifier = Modifier.fillMaxSize()
                            )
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
                                // Spotify: full content width, square, same size playing or paused
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .shadow(16.dp, RoundedCornerShape(6.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .background(p.surfaceElevated)
                        )
                    } else {
                        SpinningVinyl3D(
                            artworkUrl = track.highResThumbnail,
                            isPlaying = isPlaying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                    }
                }

                // ---------- Title / artist / like ----------
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.artist,
                            color = p.ink.copy(alpha = 0.7f),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenArtist(track.artist) }
                        )
                    }
                    // Spotify: ⊕ to save, green ✓ when saved
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .then(
                                if (isLiked) Modifier.background(p.accent)
                                else Modifier.border(1.8.dp, p.ink.copy(alpha = 0.8f), CircleShape)
                            )
                            .clickable { onToggleLike() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = if (isLiked) "Remove from Liked Songs" else "Save to Liked Songs",
                            tint = if (isLiked) p.onAccent else p.ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ---------- Thin Spotify seek bar ----------
                SpotifySeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    color = p.ink
                )

                Spacer(modifier = Modifier.height(6.dp))

                // ---------- Transport ----------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToggleIcon(Icons.Default.Shuffle, "Shuffle", isShuffle, onToggleShuffle)
                    IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipPrevious, "Previous", tint = p.ink, modifier = Modifier.size(40.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(playBg)
                            .clickable { onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(color = playFg, modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = playFg,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipNext, "Next", tint = p.ink, modifier = Modifier.size(40.dp))
                    }
                    ToggleIcon(
                        if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        "Repeat",
                        repeatMode != RepeatMode.OFF,
                        onCycleRepeat
                    )
                }

                // ---------- Bottom row: device · share · queue (icons only, like Spotify) ----------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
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
                        Icon(Icons.Default.Speaker, "Connect to a device", tint = if (external) p.accent else p.ink.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                        if (external) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(outputName, color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp))
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { shareCurrentTrack() }) {
                        Icon(Icons.Default.Share, "Share", tint = p.ink.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { activePanel = PlayerPanelTab.QUEUE }) {
                        Icon(Icons.Default.QueueMusic, "Queue", tint = p.ink.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
                    }
                }
            }

            // ================= Below the fold: Spotify cards =================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ---- Lyrics card (Spotify): live, follows the song ----
                SpotifyLyricsCard(
                    syncedLyrics = syncedLyrics,
                    plainLyrics = lyricsText,
                    activeIdx = activeLyricIdx,
                    isLoading = isLyricsLoading,
                    cardColor = artColor,
                    onOpen = { activePanel = PlayerPanelTab.LYRICS },
                    onSeek = onSeek
                )

                // ---- Up next card ----
                val upNext = queue.drop(currentIndex + 1).take(3)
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

                // ---- About the artist card ----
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
        }

        // ================= Full-screen lyrics / queue (Spotify opens these over the player) =================
        androidx.compose.animation.AnimatedVisibility(
            visible = activePanel != PlayerPanelTab.NONE,
            enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()
        ) {
            val isLyrics = activePanel == PlayerPanelTab.LYRICS
            androidx.activity.compose.BackHandler { activePanel = PlayerPanelTab.NONE }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isLyrics) artColor else p.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                val onBg = if (isLyrics) Color.White else p.ink
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activePanel = PlayerPanelTab.NONE }) {
                        Icon(Icons.Default.KeyboardArrowDown, "Close", tint = onBg, modifier = Modifier.size(30.dp))
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(track.title, color = onBg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, color = onBg.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(48.dp))
                }
                Box(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                    if (isLyrics) {
                        LyricsPanel(
                            syncedLyrics = syncedLyrics,
                            plainLyrics = lyricsText,
                            positionMs = positionMs,
                            isLoading = isLyricsLoading,
                            onSeek = onSeek,
                            bgColor = artColor
                        )
                    } else {
                        QueuePanel(
                            queue = queue,
                            currentIndex = currentIndex,
                            isAutoplay = isAutoplay,
                            onToggleAutoplay = onToggleAutoplay,
                            onSelectIndex = onPlayQueueIndex,
                            onRemoveIndex = onRemoveFromQueue
                        )
                    }
                }
                // Seek bar + play/pause stay available, as in Spotify's lyrics view
                SpotifySeekBar(positionMs = positionMs, durationMs = durationMs, onSeek = onSeek, color = onBg)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, "Previous", tint = onBg, modifier = Modifier.size(32.dp)) }
                    Spacer(Modifier.width(18.dp))
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(if (isLyrics) Color.White else playBg).clickable { onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            if (isPlaying) "Pause" else "Play",
                            tint = if (isLyrics) Color.Black else playFg,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Next", tint = onBg, modifier = Modifier.size(32.dp)) }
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
                    Text("Done", color = p.accent, fontWeight = FontWeight.Bold)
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
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        queue.getOrNull(currentIndex)?.let { now ->
            item(key = "q_now_title") { QueueHeader("Now playing") }
            item(key = "q_now") {
                QueueRow(track = now, isCurrent = true, onClick = { onSelectIndex(currentIndex) }, onRemove = null)
            }
        }
        item(key = "q_next_title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Next up", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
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
        }
        val upcoming = queue.withIndex().filter { it.index > currentIndex }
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

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricsPanel(
    syncedLyrics: List<LyricLine>,
    plainLyrics: String?,
    positionMs: Long,
    isLoading: Boolean,
    onSeek: (Long) -> Unit,
    bgColor: Color = Color(0xFF3A3A3A)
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

    val activeIdx = remember(syncedLyrics, positionMs) {
        if (syncedLyrics.isEmpty()) -1
        else syncedLyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    // Keep the active line in the upper third, like Spotify
    LaunchedEffect(activeIdx, viewType) {
        if (viewType == LyricsViewType.PER_MINUTE && activeIdx >= 0 && syncedLyrics.isNotEmpty()) {
            val info = listState.layoutInfo
            val viewport = info.viewportSize.height
            val item = info.visibleItemsInfo.firstOrNull { it.index == activeIdx }
            if (item != null) {
                // Line is on screen: glide it up with a soft ease instead of a hard jump.
                listState.animateScrollBy(
                    value = (item.offset - viewport / 3).toFloat(),
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
                )
            } else {
                listState.animateScrollToItem(activeIdx, scrollOffset = -(viewport / 3))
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
                text = "Lyrics",
                color = activeColor,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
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
                    Text("Lyrics aren't available", color = activeColor, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "We couldn't find lyrics for this song yet.",
                        color = activeColor.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }

                viewType == LyricsViewType.KARAOKE && syncedLyrics.isNotEmpty() -> {
                    // Karaoke: one big line at a time, filling as it's sung
                    val curIdx = if (activeIdx >= 0) activeIdx else 0
                    val curStart = syncedLyrics.getOrNull(curIdx)?.timeMs ?: 0L
                    val nextStart = syncedLyrics.getOrNull(curIdx + 1)?.timeMs ?: (curStart + 4000L)
                    val lineDuration = (nextStart - curStart).coerceAtLeast(500L)
                    val target = ((positionMs - curStart).toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)
                    val progress by animateFloatAsState(target, tween(250), label = "karaoke_progress")

                    AnimatedContent(
                        targetState = curIdx,
                        transitionSpec = {
                            (slideInVertically(tween(300)) { it / 3 } + fadeIn(tween(300)))
                                .togetherWith(slideOutVertically(tween(220)) { -it / 3 } + fadeOut(tween(220)))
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
                                fontSize = 30.sp,
                                lineHeight = 36.sp
                            )
                            if (!secondary.isNullOrBlank() && secondary != baseTexts.getOrNull(idx)) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(secondary, color = sungColor, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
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
                            val target = when {
                                !synced -> activeColor
                                idx == activeIdx -> activeColor
                                idx < activeIdx -> sungColor
                                else -> upcomingColor
                            }
                            val color by animateColorAsState(target, tween(450), label = "lyric_color")
                            val secondary = when (displayMode) {
                                LyricsDisplayMode.ORIGINAL -> null
                                LyricsDisplayMode.ROMAJI -> romajiLines.getOrNull(idx)
                                LyricsDisplayMode.TRANSLATE -> translatedLines.getOrNull(idx)
                            }

                            // ---- Line-change animation ----
                            val dist = if (synced && activeIdx >= 0) idx - activeIdx else 0
                            val isActive = synced && dist == 0
                            // Active line grows slightly; the rest settle back a touch smaller.
                            val lineScale by animateFloatAsState(
                                targetValue = if (!synced || isActive) 1f else 0.93f,
                                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
                                label = "lyric_scale"
                            )
                            // Soft glow behind the line being sung.
                            val glow by animateFloatAsState(
                                targetValue = if (isActive) 18f else 0f,
                                animationSpec = tween(500),
                                label = "lyric_glow"
                            )
                            // Staggered "wave": on each line change, lines below the active one
                            // lag a little and spring back one after another.
                            val lag = remember { Animatable(0f) }
                            LaunchedEffect(activeIdx) {
                                if (synced && activeIdx > 0 && dist in 0..8) {
                                    lag.snapTo(22f)
                                    delay(dist * 45L)
                                    lag.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = lineScale
                                        scaleY = lineScale
                                        translationY = lag.value * density
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = synced) {
                                        syncedLyrics.getOrNull(idx)?.let { onSeek(it.timeMs) }
                                    }
                            ) {
                                Text(
                                    text = line,
                                    color = color,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (synced) 24.sp else 20.sp,
                                    lineHeight = if (synced) 31.sp else 27.sp,
                                    style = TextStyle(
                                        shadow = if (glow > 0.5f) Shadow(
                                            color = activeColor.copy(alpha = 0.45f),
                                            offset = Offset.Zero,
                                            blurRadius = glow
                                        ) else null
                                    )
                                )
                                if (!secondary.isNullOrBlank() && secondary != line) {
                                    Text(
                                        text = secondary,
                                        color = color.copy(alpha = color.alpha * 0.8f),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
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

@kotlin.OptIn(ExperimentalLayoutApi::class)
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
                    androidx.compose.foundation.gestures.detectDragGestures(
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
    activeIdx: Int,
    isLoading: Boolean,
    cardColor: Color,
    onOpen: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val lines = remember(syncedLyrics, plainLyrics) {
        if (syncedLyrics.isNotEmpty()) syncedLyrics.map { it.text }
        else plainLyrics?.lines()?.filter { it.isNotBlank() }.orEmpty()
    }
    val synced = syncedLyrics.isNotEmpty()
    val listState = rememberLazyListState()

    // Glide the active line to the top of the card, like Spotify.
    LaunchedEffect(activeIdx, lines.size) {
        if (!synced || activeIdx < 0) return@LaunchedEffect
        val target = (activeIdx - 1).coerceAtLeast(0)
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
        if (item != null) {
            listState.animateScrollBy(
                item.offset.toFloat(),
                tween(durationMillis = 650, easing = FastOutSlowInEasing)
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
                if (synced) "Lyrics" else "Lyrics preview",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpen) {
                Icon(
                    Icons.Default.OpenInFull,
                    contentDescription = "Open lyrics",
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(7.dp)
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                isLoading -> CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.align(Alignment.Center).size(26.dp)
                )
                lines.isEmpty() -> Text(
                    "Lyrics aren't available for this song.",
                    color = Color.White.copy(alpha = 0.85f),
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
                            val target = when {
                                !synced || idx == activeIdx -> Color.White
                                idx < activeIdx -> Color.White.copy(alpha = 0.65f)
                                else -> Color.Black.copy(alpha = 0.6f)
                            }
                            val color by animateColorAsState(target, tween(450), label = "card_lyric_color")
                            val scale by animateFloatAsState(
                                if (!synced || idx == activeIdx) 1f else 0.96f,
                                spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
                                label = "card_lyric_scale"
                            )
                            Text(
                                text = line,
                                color = color,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                lineHeight = 29.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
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
                        "Show lyrics",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .clickable { onOpen() }
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
