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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.yurimusic.R
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.MangaSectionTitle
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.theme.LocalYuriPalette

private const val POPULAR_COLLAPSED = 5
private const val POPULAR_EXPANDED = 20

@Composable
fun ArtistProfileScreen(
    artist: YuriArtist,
    isLoading: Boolean,
    isFollowed: Boolean,
    currentTrack: YuriTrack?,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onLoadAllSongs: () -> Unit,
    onPlayTrack: (YuriTrack, List<YuriTrack>?) -> Unit,
    onOpenPlaylist: (YuriPlaylist) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit
) {
    val p = LocalYuriPalette.current
    val heroImage = artist.backdropUrl.ifBlank { artist.thumbnailUrl }
    // 0 = collapsed (5), 1 = expanded (20), 2 = everything
    var popularLevel by rememberSaveable(artist.name) { mutableStateOf(0) }

    val popularLimit = when (popularLevel) {
        0 -> POPULAR_COLLAPSED
        1 -> POPULAR_EXPANDED
        else -> Int.MAX_VALUE
    }
    val visibleTracks = artist.topTracks.take(popularLimit)
    val playable = artist.topTracks.ifEmpty { artist.videos }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // ---------- Header ----------
        item(key = "artist_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(p.surfaceElevated)
            ) {
                if (heroImage.isNotBlank()) {
                    AsyncImage(
                        model = heroImage,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.30f),
                                0.45f to Color.Transparent,
                                1f to p.background
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = artist.name,
                        color = p.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ---------- Stats + actions ----------
        item(key = "artist_actions") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (artist.subscriberCount.isNotBlank()) {
                    Text(
                        text = artist.subscriberCount,
                        color = p.muted,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Follow (outlined pill)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                1.dp,
                                if (isFollowed) p.accent else p.muted,
                                RoundedCornerShape(50)
                            )
                            .clickable { onToggleFollow() }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isFollowed) "Following" else "Follow",
                            color = if (isFollowed) p.accent else p.ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = {
                            if (playable.isNotEmpty()) {
                                val shuffled = playable.shuffled()
                                onPlayTrack(shuffled.first(), shuffled)
                            }
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            tint = p.muted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(p.accent)
                            .clickable(enabled = playable.isNotEmpty()) {
                                onPlayTrack(playable.first(), playable)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = p.onAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        // ---------- Loading ----------
        if (isLoading && artist.topTracks.isEmpty() && artist.videos.isEmpty()) {
            item(key = "artist_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = p.accent, strokeWidth = 3.dp)
                }
            }
        }

        // ---------- Popular ----------
        if (artist.topTracks.isNotEmpty()) {
            item(key = "popular_title") { SectionTitle("Popular") }
            itemsIndexed(visibleTracks, key = { _, t -> "art_tr_${t.id}" }) { index, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onPlay = { onPlayTrack(track, artist.topTracks) },
                    onToggleLike = { onToggleLike(track) },
                    onMoreClick = { onTrackOptions(track) },
                    leadingIndex = index + 1,
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                )
            }
            item(key = "popular_more") {
                val hasHidden = artist.topTracks.size > visibleTracks.size
                val label = when {
                    hasHidden -> "See more"
                    popularLevel < 2 && !isLoading -> "Load all songs"
                    isLoading -> "Loading…"
                    else -> "Show less"
                }
                Text(
                    text = label,
                    color = p.muted,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, p.border, RoundedCornerShape(50))
                        .clickable(enabled = !isLoading) {
                            when {
                                hasHidden -> popularLevel = (popularLevel + 1).coerceAtMost(2)
                                popularLevel < 2 -> {
                                    popularLevel = 2
                                    onLoadAllSongs()
                                }
                                else -> popularLevel = 0
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }

        // ---------- Music videos ----------
        if (artist.videos.isNotEmpty()) {
            item(key = "videos_title") { SectionTitle("Music videos") }
            item(key = "videos_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(artist.videos, key = { "art_mv_${it.id}" }) { mv ->
                        Column(
                            modifier = Modifier
                                .width(200.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onPlayTrack(mv, artist.videos) }
                        ) {
                            AsyncImage(
                                model = mv.highResThumbnail,
                                contentDescription = mv.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.surfaceElevated)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = mv.title,
                                color = p.ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 2,
                                lineHeight = 17.sp,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (mv.viewCountText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = mv.viewCountText,
                                    color = p.muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- Discography ----------
        if (artist.albums.isNotEmpty()) {
            item(key = "albums_title") { SectionTitle("Discography") }
            item(key = "albums_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(artist.albums, key = { "art_alb_${it.id}" }) { alb ->
                        Column(
                            modifier = Modifier
                                .width(140.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenPlaylist(alb) }
                        ) {
                            AsyncImage(
                                model = alb.thumbnailUrl,
                                contentDescription = alb.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.surfaceElevated)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = alb.title,
                                color = p.ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (alb.subtitle.isNotBlank()) {
                                Text(
                                    text = alb.subtitle,
                                    color = p.muted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- About ----------
        val about = artist.subtitle.takeIf {
            it.isNotBlank() && it != "Artist" && !it.equals(artist.subscriberCount, ignoreCase = true)
        }
        if (about != null) {
            item(key = "about_title") { SectionTitle("About") }
            item(key = "about_body") {
                Text(
                    text = about,
                    color = p.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // ---------- Empty ----------
        if (!isLoading && artist.topTracks.isEmpty() && artist.videos.isEmpty() && artist.albums.isEmpty()) {
            item(key = "artist_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.art_manga_duo),
                        contentDescription = null,
                        modifier = Modifier.size(160.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Nothing found for this channel yet.",
                        color = p.muted,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    MangaSectionTitle(
        text = text,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 10.dp)
    )
}
