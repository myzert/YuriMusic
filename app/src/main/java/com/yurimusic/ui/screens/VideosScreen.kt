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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.data.api.YouTubeMusicClient
import com.yurimusic.data.model.HomeShelf
import com.yurimusic.data.model.SearchFilter
import com.yurimusic.data.model.VideoBrowseCategory
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.MangaSectionTitle
import com.yurimusic.ui.components.NowPlayingOverlay
import com.yurimusic.ui.components.PlayVideoUrlSheet
import com.yurimusic.ui.theme.LocalYuriPalette

@Composable
fun VideosScreen(
    query: String,
    searchMode: SearchFilter,
    searchResults: List<YuriTrack>,
    isSearching: Boolean,
    videoShelves: List<HomeShelf>,
    isHomeLoading: Boolean,
    videoHistory: List<YuriTrack>,
    enableGeneralYtVideo: Boolean,
    recentUrls: List<String>,
    currentTrack: YuriTrack?,
    likedIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onSelectMode: (SearchFilter) -> Unit,
    onRefresh: () -> Unit,
    onClearVideoHistory: () -> Unit,
    onPlayVideo: (YuriTrack, List<YuriTrack>?) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    onPlayVideoUrl: (String, Boolean, (Boolean, String) -> Unit) -> Unit
) {
    val p = LocalYuriPalette.current
    val focus = LocalFocusManager.current
    var showUrlSheet by remember { mutableStateOf(false) }

    val pastedUrl = remember(query) { YouTubeMusicClient.extractFirstUrl(query) }

    if (showUrlSheet) {
        PlayVideoUrlSheet(
            recentUrls = recentUrls,
            defaultVideoMode = true,
            onDismiss = { showUrlSheet = false },
            onPlay = { url, preferVideo, onResult ->
                onPlayVideoUrl(url, preferVideo) { ok, msg ->
                    if (ok) showUrlSheet = false
                    onResult(ok, msg)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Videos & MVs",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.surfaceElevated)
                    .border(1.dp, p.border, RoundedCornerShape(50))
                    .clickable { showUrlSheet = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Link, null, tint = p.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Play URL", color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Refresh, "Refresh videos", tint = p.ink, modifier = Modifier.size(20.dp))
            }
        }

        // Video Search Bar
        val barColor = if (p.isLight) p.surfaceElevated else Color.White
        val textColor = Color(0xFF121212)
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(barColor)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, null, tint = textColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = if (enableGeneralYtVideo) "Search YouTube videos, MVs, or paste URL"
                        else "Search Music Videos (MV)",
                        color = Color(0xFF535353),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                    cursorBrush = SolidColor(textColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focus.clearFocus()
                        onSearch(query)
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, "Clear", tint = textColor)
                }
            }
        }

        // Mode Chips (General YouTube vs Music Videos)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (enableGeneralYtVideo) {
                BrutalistChip(
                    label = "YouTube Videos",
                    selected = searchMode == SearchFilter.YT_VIDEOS,
                    onClick = { onSelectMode(SearchFilter.YT_VIDEOS) }
                )
            }
            BrutalistChip(
                label = "Music Videos (MV)",
                selected = searchMode == SearchFilter.VIDEOS || !enableGeneralYtVideo,
                onClick = { onSelectMode(SearchFilter.VIDEOS) }
            )
        }

        if (isSearching && searchResults.isNotEmpty()) {
            LinearProgressIndicator(
                color = p.accent,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(2.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Smart URL card if user pasted a URL directly into the search bar
            if (!pastedUrl.isNullOrBlank()) {
                item(key = "pasted_url_card") {
                    PastedUrlActionCard(
                        url = pastedUrl,
                        onPlayVideo = { onPlayVideoUrl(pastedUrl, true) { _, _ -> } },
                        onPlayAudio = { onPlayVideoUrl(pastedUrl, false) { _, _ -> } }
                    )
                }
            }

            if (query.isNotBlank()) {
                when {
                    isSearching && searchResults.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = p.accent, strokeWidth = 3.dp)
                            }
                        }
                    }

                    searchResults.isEmpty() && !isSearching -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Videocam, null, tint = p.muted, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("No videos found", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("Try another search or paste a YouTube URL.", color = p.muted, fontSize = 13.sp)
                            }
                        }
                    }

                    else -> {
                        items(searchResults, key = { "vs_${it.id}" }) { video ->
                            VideoWideCard(
                                track = video,
                                isCurrent = currentTrack?.id == video.id,
                                isLiked = video.id in likedIds,
                                onPlay = { onPlayVideo(video, searchResults) },
                                onToggleLike = { onToggleLike(video) },
                                onMoreClick = { onTrackOptions(video) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            } else {
                // Quick category chips
                item(key = "vid_cats") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        val cats = VideoBrowseCategory.entries.filter { it.isMv || enableGeneralYtVideo }
                        items(cats, key = { it.name }) { cat ->
                            BrutalistChip(
                                label = cat.label,
                                selected = false,
                                onClick = {
                                    onSelectMode(if (cat.isMv || !enableGeneralYtVideo) SearchFilter.VIDEOS else SearchFilter.YT_VIDEOS)
                                    onSearch(cat.query)
                                }
                            )
                        }
                    }
                }

                // Separate Video Watch History
                if (videoHistory.isNotEmpty()) {
                    item(key = "vh_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MangaSectionTitle(
                                text = "Recently watched",
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Clear",
                                color = p.muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onClearVideoHistory() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    item(key = "vh_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            items(videoHistory.take(15), key = { "vh_${it.id}" }) { video ->
                                VideoCompactCard(
                                    track = video,
                                    isCurrent = currentTrack?.id == video.id,
                                    onClick = { onPlayVideo(video, videoHistory) }
                                )
                            }
                        }
                    }
                }

                if (isHomeLoading && videoShelves.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = p.accent, strokeWidth = 3.dp)
                        }
                    }
                }

                // Video Shelves (MVs + General YT Picks)
                videoShelves.forEachIndexed { idx, shelf ->
                    if (shelf.items.isEmpty()) return@forEachIndexed
                    item(key = "vshelf_h_$idx") {
                        MangaSectionTitle(
                            text = shelf.title,
                            subtitle = shelf.subtitle,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                    item(key = "vshelf_row_$idx") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            items(shelf.items, key = { "vc_${idx}_${it.id}" }) { video ->
                                VideoCompactCard(
                                    track = video,
                                    isCurrent = currentTrack?.id == video.id,
                                    onClick = { onPlayVideo(video, shelf.items) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PastedUrlActionCard(
    url: String,
    onPlayVideo: () -> Unit,
    onPlayAudio: () -> Unit,
    onImportLink: (() -> Unit)? = null,
    showVideoOption: Boolean = true
) {
    val p = LocalYuriPalette.current
    val ytId = remember(url) { YouTubeMusicClient.extractYouTubeVideoId(url) }
    val isPlaylist = url.contains("list=", ignoreCase = true) ||
        url.contains("/playlist/", ignoreCase = true) ||
        url.contains("/album/", ignoreCase = true)

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(p.surfaceElevated)
            .border(1.dp, p.accent, RoundedCornerShape(10.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!ytId.isNullOrBlank()) {
                AsyncImage(
                    model = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(88.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(p.surface)
                )
                Spacer(Modifier.width(12.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(p.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Link, null, tint = p.accent)
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Link detected", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(url, color = p.ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isPlaylist && onImportLink != null) {
                Text(
                    text = "Open / Import Playlist",
                    color = p.onAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.accent)
                        .clickable { onImportLink() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            } else {
                if (showVideoOption) {
                    Text(
                        text = "Watch Video",
                        color = p.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.accent)
                            .clickable { onPlayVideo() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Text(
                    text = if (showVideoOption) "Listen Audio" else "Play Link",
                    color = if (showVideoOption) p.ink else p.onAccent,
                    fontWeight = if (showVideoOption) FontWeight.SemiBold else FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (showVideoOption) p.surface else p.accent)
                        .then(
                            if (showVideoOption) Modifier.border(1.dp, p.border, RoundedCornerShape(50))
                            else Modifier
                        )
                        .clickable { onPlayAudio() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoCompactCard(
    track: YuriTrack,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = Modifier
            .width(216.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(p.surfaceElevated)
        ) {
            AsyncImage(
                model = track.highResThumbnail,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) NowPlayingOverlay(Modifier.matchParentSize())

            // Badge: MV or YT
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
            if (track.durationText.isNotBlank()) {
                Text(
                    text = track.durationText,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = track.title,
            color = if (isCurrent && !p.isLight) p.accent else p.ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 2,
            lineHeight = 17.sp,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(track.artist)
                if (track.viewCountText.isNotBlank()) {
                    append(" • ")
                    append(track.viewCountText)
                }
            },
            color = p.muted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VideoWideCard(
    track: YuriTrack,
    isCurrent: Boolean,
    isLiked: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(p.surfaceElevated)
            .clickable { onPlay() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(p.surface)
        ) {
            AsyncImage(
                model = track.highResThumbnail,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                NowPlayingOverlay(Modifier.matchParentSize())
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            Text(
                text = if (track.isGeneralVideo) "YOUTUBE" else "MV",
                color = if (track.isGeneralVideo) Color.White else p.onAccent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (track.isGeneralVideo) Color(0xCCFF0000) else p.accent)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
            if (track.durationText.isNotBlank()) {
                Text(
                    text = track.durationText,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrent) p.accent else p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    lineHeight = 19.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(track.artist)
                        if (track.viewCountText.isNotBlank()) {
                            append(" • ")
                            append(track.viewCountText)
                        }
                    },
                    color = p.muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleLike, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = if (isLiked) p.accent else p.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onMoreClick, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.MoreVert, "Options", tint = p.muted, modifier = Modifier.size(20.dp))
            }
        }
    }
}
