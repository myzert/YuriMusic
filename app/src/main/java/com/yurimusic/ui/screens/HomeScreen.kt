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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.data.model.HomeShelf
import com.yurimusic.data.model.MoodPreset
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.MangaHeroBanner
import com.yurimusic.ui.components.MangaSectionTitle
import com.yurimusic.ui.components.LikedSongsArt
import com.yurimusic.ui.components.NowPlayingOverlay
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.BrutalistVisualizerBars
import com.yurimusic.ui.components.GreenYuriVinylEmblem
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

@Composable
fun HomeScreen(
    shelves: List<HomeShelf>,
    isLoading: Boolean,
    selectedMood: MoodPreset?,
    currentTrack: YuriTrack?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onSelectMood: (MoodPreset?) -> Unit,
    onRefresh: () -> Unit,
    onPlayTrack: (YuriTrack, List<YuriTrack>?) -> Unit,
    onOpenPlaylist: (YuriPlaylist) -> Unit,
    onOpenArtist: (YuriArtist) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    dailyMixDismissedDay: Long = -1L,
    onDismissDailyMix: () -> Unit = {},
    showDailyMix: Boolean = true,
    likedCount: Int = 0,
    onOpenLiked: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {}
) {
    val p = LocalYuriPalette.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideTablet = maxWidth >= 600.dp
        val heroTracks = shelves.firstOrNull()?.items.orEmpty()
        val firstShelfTracks = heroTracks
        val today = remember { java.time.LocalDate.now() }
        val dailyMixVisible = showDailyMix && dailyMixDismissedDay != today.toEpochDay()
        val mixIsCurrent = currentTrack != null && heroTracks.any { it.id == currentTrack.id }
        val hasQuickPicks = firstShelfTracks.isNotEmpty() || likedCount > 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = if (isWideTablet) 24.dp else 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Spotify / YT Music style Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val greeting = remember {
                    when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
                        in 4..10 -> "Good morning"
                        in 11..14 -> "Good afternoon"
                        in 15..17 -> "Good evening"
                        else -> "Good night"
                    }
                }
                Text(
                    text = greeting,
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = p.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Mood & Genre Pills (Spotify / YT Music top pills)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                if (selectedMood != null) {
                    // Spotify: a filter is on → ✕ to clear it, only that chip stays
                    item(key = "clear") {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.surfaceElevated)
                                .clickable { onSelectMood(null) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, "Clear filter", tint = p.ink, modifier = Modifier.size(18.dp))
                        }
                    }
                    item(key = "sel") {
                        BrutalistChip(label = selectedMood.label, selected = true, onClick = { onSelectMood(null) })
                    }
                } else {
                    item(key = "all") {
                        BrutalistChip(label = "All", selected = true, onClick = { onSelectMood(null) })
                    }
                    items(MoodPreset.entries, key = { it.name }) { mood ->
                        BrutalistChip(label = mood.label, selected = false, onClick = { onSelectMood(mood) })
                    }
                }
            }
        }

        if (isWideTablet && dailyMixVisible && hasQuickPicks) {
            // Wide / Tablet layout: place Daily Mix banner beside Quick picks grid cleanly
            item(key = "wide_hero_and_quick") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.9f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MangaSectionTitle(text = "Featured for you")
                        MangaHeroBanner(
                            eyebrow = "Daily Mix • " + today.format(
                                java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM")
                            ),
                            onDismiss = onDismissDailyMix,
                            title = "Your daily mix",
                            subtitle = if (heroTracks.isNotEmpty()) {
                                heroTracks.take(3).joinToString(" • ") { it.artist }
                            } else {
                                "Songs picked for your taste"
                            },
                            actionLabel = when {
                                mixIsCurrent && isPlaying -> "❚❚  Pause"
                                mixIsCurrent -> "▶  Resume"
                                else -> "▶  Play mix"
                            },
                            onAction = {
                                when {
                                    mixIsCurrent -> onTogglePlayPause()
                                    heroTracks.isNotEmpty() -> onPlayTrack(heroTracks.first(), heroTracks)
                                    else -> onRefresh()
                                }
                            }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MangaSectionTitle(text = "Quick picks")
                        val tiles: List<YuriTrack?> = listOf<YuriTrack?>(null) + firstShelfTracks.take(5)
                        val pairs = tiles.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pairs.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { track ->
                                        if (track == null) {
                                            LikedSongsGridCard(
                                                count = likedCount,
                                                onClick = onOpenLiked,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            QuickPickGridCard(
                                                track = track,
                                                isCurrent = currentTrack?.id == track.id,
                                                onClick = {
                                                    if (currentTrack?.id == track.id) onTogglePlayPause()
                                                    else onPlayTrack(track, null)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Daily Mix card (manga panel). Dismiss with ✕ → hidden until tomorrow.
            item(key = "manga_hero") {
                androidx.compose.animation.AnimatedVisibility(
                    visible = dailyMixVisible,
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                ) {
                    MangaHeroBanner(
                        eyebrow = "Daily Mix • " + today.format(
                            java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM")
                        ),
                        onDismiss = onDismissDailyMix,
                        title = "Your daily mix",
                        subtitle = if (heroTracks.isNotEmpty()) {
                            heroTracks.take(3).joinToString(" • ") { it.artist }
                        } else {
                            "Songs picked for your taste"
                        },
                        actionLabel = when {
                            mixIsCurrent && isPlaying -> "❚❚  Pause"
                            mixIsCurrent -> "▶  Resume"
                            else -> "▶  Play mix"
                        },
                        onAction = {
                            when {
                                mixIsCurrent -> onTogglePlayPause()
                                heroTracks.isNotEmpty() -> onPlayTrack(heroTracks.first(), heroTracks)
                                else -> onRefresh()
                            }
                        },
                        modifier = if (isWideTablet) Modifier.widthIn(max = 560.dp) else Modifier
                    )
                }
            }
        }

        if (isLoading && shelves.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = p.accent)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Loading…",
                            color = p.muted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Spotify-style "Jump Back In / Quick Picks" Grid when not already shown alongside Daily Mix
        if (!(isWideTablet && dailyMixVisible) && hasQuickPicks) {
            item(key = "quick_grid_header") {
                MangaSectionTitle(text = "Quick picks")
            }
            item(key = "quick_grid_body") {
                // null = the pinned "Liked Songs" tile (Spotify puts it first)
                val cols = if (isWideTablet) 3 else 2
                val tiles: List<YuriTrack?> = listOf<YuriTrack?>(null) + firstShelfTracks.take(5)
                val rows = tiles.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { track ->
                                if (track == null) {
                                    LikedSongsGridCard(
                                        count = likedCount,
                                        onClick = onOpenLiked,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    QuickPickGridCard(
                                        track = track,
                                        isCurrent = currentTrack?.id == track.id,
                                        onClick = {
                                            if (currentTrack?.id == track.id) onTogglePlayPause()
                                            else onPlayTrack(track, null)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Remaining Shelves as Spotify / YT Music Horizontal Carousels + Lists + Artists
        shelves.forEachIndexed { index, shelf ->
            val displayItems = if (index == 0) shelf.items.drop(5) else shelf.items
            if (displayItems.isEmpty() && shelf.playlists.isEmpty() && shelf.artists.isEmpty()) return@forEachIndexed

            item(key = "shelf_header_$index") {
                MangaSectionTitle(
                    text = shelf.title,
                    subtitle = shelf.subtitle,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (shelf.artists.isNotEmpty()) {
                item(key = "shelf_art_$index") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(end = 8.dp, bottom = 4.dp)
                    ) {
                        items(shelf.artists, key = { "art_${index}_${it.id}" }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .clickable { onOpenArtist(artist) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AsyncImage(
                                    model = artist.thumbnailUrl,
                                    contentDescription = artist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(p.surfaceElevated)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = artist.name,
                                    color = p.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (displayItems.isNotEmpty()) {
                if (index == 0) {
                    if (isWideTablet) {
                        val extraRows = displayItems.take(6).chunked(2)
                        items(extraRows, key = { row -> "qp_extra_row_${row.first().id}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pair.forEach { track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = currentTrack?.id == track.id,
                                        isLiked = track.id in likedIds,
                                        onPlay = { onPlayTrack(track, null) },
                                        onToggleLike = { onToggleLike(track) },
                                        onMoreClick = { onTrackOptions(track) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(displayItems.take(6), key = { "qp_extra_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = track.id in likedIds,
                                onPlay = { onPlayTrack(track, null) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { onTrackOptions(track) }
                            )
                        }
                    }
                } else {
                    item(key = "shelf_row_$index") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 8.dp, bottom = 4.dp)
                        ) {
                            items(displayItems, key = { "card_${index}_${it.id}" }) { track ->
                                TrackCarouselCard(
                                    track = track,
                                    isCurrent = currentTrack?.id == track.id,
                                    onClick = { onPlayTrack(track, null) }
                                )
                            }
                        }
                    }
                }
            }

            if (shelf.playlists.isNotEmpty()) {
                item(key = "shelf_pl_$index") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 8.dp, bottom = 4.dp)
                    ) {
                        items(shelf.playlists, key = { "pl_${index}_${it.id}" }) { pl ->
                            PlaylistCarouselCard(
                                playlist = pl,
                                onClick = { onOpenPlaylist(pl) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
    }
}

@Composable
private fun QuickPickGridCard(
    track: YuriTrack,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    BrutalistBox(
        modifier = modifier,
        backgroundColor = p.surfaceElevated,
        cornerRadius = 6.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(54.dp)) {
                AsyncImage(
                    model = track.highResThumbnail,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(p.surface)
                )
                if (isCurrent) NowPlayingOverlay(Modifier.matchParentSize())
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = track.title,
                color = if (isCurrent && !p.isLight) p.accent else p.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
        }
    }
}

/** Spotify-style "Liked Songs" tile: purple→blue gradient with a white heart. */
@Composable
private fun LikedSongsGridCard(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalYuriPalette.current
    BrutalistBox(
        modifier = modifier,
        backgroundColor = p.surfaceElevated,
        cornerRadius = 6.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LikedSongsArt(Modifier.size(54.dp), iconSize = 22)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Liked Songs", color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                Text("$count songs", color = p.muted, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TrackCarouselCard(
    track: YuriTrack,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    val isMv = track.isVideo
    BrutalistBox(
        modifier = Modifier.width(if (isMv) 204.dp else 144.dp),
        backgroundColor = Color.Transparent,
        cornerRadius = 8.dp,
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isMv) 115.dp else 144.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(p.surfaceElevated)
            ) {
                AsyncImage(
                    model = track.highResThumbnail,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrent) NowPlayingOverlay(Modifier.matchParentSize())
                if (isMv) {
                    Text(
                        text = if (track.isGeneralVideo) "YT" else "MV",
                        color = if (track.isGeneralVideo) Color.White else p.onAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (track.isGeneralVideo) Color(0xCCFF0000) else p.accent)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                color = if (isCurrent && !p.isLight) p.accent else p.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = p.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlaylistCarouselCard(
    playlist: YuriPlaylist,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    BrutalistBox(
        modifier = Modifier.width(144.dp),
        backgroundColor = Color.Transparent,
        cornerRadius = 8.dp,
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(p.surfaceElevated)
            ) {
                AsyncImage(
                    model = playlist.thumbnailUrl,
                    contentDescription = playlist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = playlist.title,
                color = p.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = playlist.subtitle.ifBlank { "YT Music Playlist" },
                color = p.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
