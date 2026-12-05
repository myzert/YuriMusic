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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import com.yurimusic.data.model.SearchFilter
import com.yurimusic.data.model.SearchResults
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.theme.LocalYuriPalette

/** Colourful "Browse all" tiles (title, search query, tile colour). */
private val BrowseTiles = listOf(
    Triple("J-Rock", "japanese rock", 0xFFE13300),
    Triple("Anime", "anime opening songs", 0xFF8D67AB),
    Triple("Pop", "top pop hits", 0xFF1E3264),
    Triple("Indie", "indie rock", 0xFF608108),
    Triple("City Pop", "japanese city pop", 0xFFE8115B),
    Triple("Vocaloid", "vocaloid hits", 0xFF148A08),
    Triple("Shoegaze", "shoegaze", 0xFF503750),
    Triple("Lo-Fi", "lofi chill beats", 0xFF477D95),
    Triple("K-Pop", "kpop hits", 0xFFDC148C),
    Triple("Hip-Hop", "hip hop hits", 0xFFBA5D07),
    Triple("Acoustic", "acoustic covers", 0xFF7D4B32),
    Triple("Workout", "workout rock energy", 0xFF777777),
    Triple("Chill", "chill vibes", 0xFF0D73EC),
    Triple("Sleep", "sleep piano ambient", 0xFF1E3264),
    Triple("90s Grunge", "90s grunge rock", 0xFF27856A),
    Triple("Party", "party dance hits", 0xFFAF2896)
)

@Composable
fun SearchScreen(
    query: String,
    filter: SearchFilter,
    results: SearchResults,
    suggestions: List<String>,
    history: List<String>,
    isSearching: Boolean,
    currentTrack: YuriTrack?,
    likedIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onPlayTrack: (YuriTrack) -> Unit,
    onOpenPlaylist: (YuriPlaylist) -> Unit,
    onOpenArtist: (YuriArtist) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    isPlaying: Boolean = false,
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onPlayVideoUrl: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> }
) {
    val p = LocalYuriPalette.current
    val focus = LocalFocusManager.current
    var showVideoUrlDialog by remember { mutableStateOf(false) }
    val hasResults = results.tracks.isNotEmpty() || results.playlists.isNotEmpty() || results.artists.isNotEmpty()
    val showSuggestions = query.isNotBlank() && suggestions.isNotEmpty() && !isSearching

    fun submit(q: String) {
        focus.clearFocus()
        onSearch(q)
    }

    if (showVideoUrlDialog) {
        PlayVideoUrlDialog(
            onDismiss = { showVideoUrlDialog = false },
            onPlay = { url, onResult ->
                onPlayVideoUrl(url) { ok, msg ->
                    if (ok) showVideoUrlDialog = false
                    onResult(ok, msg)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // ---------- Title + Play Video URL button + search bar ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Search",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.surfaceElevated)
                    .border(1.dp, p.border, RoundedCornerShape(50))
                    .clickable { showVideoUrlDialog = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = "Play Video URL",
                    tint = p.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Video URL",
                    color = p.ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        SearchBar(
            query = query,
            onQueryChange = onQueryChange,
            onSubmit = { submit(query) }
        )

        if (isSearching && hasResults) {
            androidx.compose.material3.LinearProgressIndicator(
                color = p.accent,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(2.dp)
            )
        }
        if (hasResults || isSearching) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                items(SearchFilter.entries) { f ->
                    BrutalistChip(label = f.label, selected = filter == f, onClick = { onSelectFilter(f) })
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        when {
            showSuggestions && !hasResults && !isSearching -> SuggestionList(
                suggestions = suggestions,
                onPick = { submit(it) },
                onFill = onQueryChange
            )

            isSearching && !hasResults -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = p.accent, strokeWidth = 3.dp)
            }

            hasResults -> ResultsList(
                results = results,
                filter = filter,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                likedIds = likedIds,
                onPlayTrack = onPlayTrack,
                onOpenPlaylist = onOpenPlaylist,
                onOpenArtist = onOpenArtist,
                onToggleLike = onToggleLike,
                onTrackOptions = onTrackOptions,
                onSelectFilter = onSelectFilter
            )

            else -> BrowsePage(
                history = history,
                onSearch = { submit(it) },
                onRemoveHistory = onRemoveHistory,
                onClearHistory = onClearHistory
            )
        }
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, onSubmit: () -> Unit) {
    val p = LocalYuriPalette.current
    // Spotify uses a bright white bar on dark; on the light theme use a soft grey bar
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
        Icon(Icons.Default.Search, contentDescription = null, tint = textColor, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "What do you want to listen to?",
                    color = Color(0xFF535353),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                cursorBrush = SolidColor(textColor),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Clear", tint = textColor)
            }
        }
    }
}

@Composable
private fun SuggestionList(suggestions: List<String>, onPick: (String) -> Unit, onFill: (String) -> Unit) {
    val p = LocalYuriPalette.current
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        items(suggestions.take(8)) { sug ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(sug) }
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = p.muted, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = sug,
                    color = p.ink,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onFill("$sug ") }) {
                    Icon(Icons.Default.NorthWest, contentDescription = "Use", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun BrowsePage(
    history: List<String>,
    onSearch: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val p = LocalYuriPalette.current
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        if (history.isNotEmpty()) {
            item {
                Text(
                    "Recent searches",
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            items(history.take(6), key = { "h_$it" }) { term ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSearch(term) }
                        .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(p.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.History, null, tint = p.muted)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = term,
                        color = p.ink,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemoveHistory(term) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = p.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            item {
                Text(
                    text = "Clear recent searches",
                    color = p.ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(16.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.surfaceElevated)
                        .clickable { onClearHistory() }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        item {
            Text(
                "Browse all",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            )
        }
        items(BrowseTiles.chunked(2), key = { "row_${it.first().first}" }) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (title, q, color) ->
                    BrowseTile(title = title, color = Color(color), modifier = Modifier.weight(1f)) { onSearch(q) }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BrowseTile(title: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .clickable { onClick() }
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(12.dp)
        )
        // tilted "cover" in the corner, like Spotify's genre tiles
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 14.dp, y = 6.dp)
                .rotate(25f)
                .size(62.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.MusicNote, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun ResultsList(
    results: SearchResults,
    filter: SearchFilter,
    currentTrack: YuriTrack?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onPlayTrack: (YuriTrack) -> Unit,
    onOpenPlaylist: (YuriPlaylist) -> Unit,
    onOpenArtist: (YuriArtist) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit
) {
    val p = LocalYuriPalette.current
    val showAll = filter == SearchFilter.ALL
    val topArtist = results.artists.firstOrNull()
    val topTrack = results.tracks.firstOrNull()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        // ---------- Top result ----------
        if (showAll && (topArtist != null || topTrack != null)) {
            item(key = "top_title") { ResultHeader("Top result") }
            item(key = "top_card") {
                val isArtist = topArtist != null
                val trackIsCurrent = !isArtist && currentTrack?.id == topTrack?.id
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.surfaceElevated)
                        .clickable {
                            if (isArtist) onOpenArtist(topArtist!!) else onPlayTrack(topTrack!!)
                        }
                        .padding(16.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = if (isArtist) topArtist!!.thumbnailUrl else topTrack!!.highResThumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(if (isArtist) CircleShape else RoundedCornerShape(4.dp))
                                .background(p.surface)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isArtist) topArtist!!.name else topTrack!!.title,
                            color = if (trackIsCurrent) p.accent else p.ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isArtist) "Artist" else "Song • ${topTrack!!.artist}",
                            color = p.muted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isArtist) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(p.accent)
                                .clickable { onPlayTrack(topTrack!!) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (trackIsCurrent && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play",
                                tint = p.onAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        // ---------- Songs ----------
        if (results.tracks.isNotEmpty() && (showAll || filter == SearchFilter.SONGS || filter == SearchFilter.VIDEOS)) {
            item(key = "songs_title") {
                ResultHeader(if (filter == SearchFilter.VIDEOS) "Videos" else "Songs")
            }
            val list = if (showAll) results.tracks.take(5) else results.tracks
            items(list, key = { "sr_tr_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onPlay = { onPlayTrack(track) },
                    onToggleLike = { onToggleLike(track) },
                    onMoreClick = { onTrackOptions(track) },
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                )
            }
            if (showAll && results.tracks.size > list.size) {
                item(key = "songs_more") {
                    Text(
                        text = "See all songs",
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(p.surfaceElevated)
                            .clickable { onSelectFilter(SearchFilter.SONGS) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // ---------- Artists ----------
        if (results.artists.isNotEmpty() && (showAll || filter == SearchFilter.ARTISTS)) {
            item(key = "art_title") { ResultHeader("Artists") }
            if (showAll) {
                item(key = "art_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(results.artists, key = { "sr_art_${it.id}" }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(120.dp)
                                    .clickable { onOpenArtist(artist) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AsyncImage(
                                    model = artist.thumbnailUrl,
                                    contentDescription = artist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(CircleShape)
                                        .background(p.surfaceElevated)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(artist.name, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Artist", color = p.muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                items(results.artists, key = { "sr_art_${it.id}" }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(artist) }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = artist.thumbnailUrl,
                            contentDescription = artist.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(p.surfaceElevated)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(artist.name, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Artist", color = p.muted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // ---------- Playlists & albums ----------
        if (results.playlists.isNotEmpty() && (showAll || filter == SearchFilter.PLAYLISTS || filter == SearchFilter.ALBUMS)) {
            item(key = "pl_title") {
                ResultHeader(
                    when (filter) {
                        SearchFilter.ALBUMS -> "Albums"
                        SearchFilter.PLAYLISTS -> "Playlists"
                        else -> "Albums & playlists"
                    }
                )
            }
            if (showAll) {
                item(key = "pl_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(results.playlists, key = { "sr_pl_${it.id}" }) { pl ->
                            Column(
                                modifier = Modifier
                                    .width(140.dp)
                                    .clickable { onOpenPlaylist(pl) }
                            ) {
                                AsyncImage(
                                    model = pl.thumbnailUrl,
                                    contentDescription = pl.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.surfaceElevated)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(pl.title, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pl.subtitle, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            } else {
                items(results.playlists, key = { "sr_pl_${it.id}" }) { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPlaylist(pl) }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = pl.thumbnailUrl,
                            contentDescription = pl.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(p.surfaceElevated)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.title, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pl.subtitle, color = p.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultHeader(text: String) {
    val p = LocalYuriPalette.current
    Text(
        text = text,
        color = p.ink,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
    )
}

@Composable
private fun PlayVideoUrlDialog(
    onDismiss: () -> Unit,
    onPlay: (String, (Boolean, String) -> Unit) -> Unit
) {
    val p = LocalYuriPalette.current
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(p.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close", tint = p.ink)
                }
                Text("Play Video via URL", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("Watch or listen via URL", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Paste a YouTube or direct video URL (for stories, podcasts, or any video). URL is required.",
                color = p.muted,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.surface)
                    .border(
                        1.dp,
                        if (errorMsg != null) p.alertRed else if (url.isNotBlank()) p.accent else p.border,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Link,
                    null,
                    tint = if (url.isNotBlank()) p.accent else p.muted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                    if (url.isEmpty()) {
                        Text("https://youtu.be/... or https://youtube.com/watch?v=...", color = p.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BasicTextField(
                        value = url,
                        onValueChange = { url = it; errorMsg = null },
                        singleLine = true,
                        textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            onPlay(url.trim()) { ok, msg -> if (!ok) errorMsg = msg }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (url.isEmpty()) {
                    Text(
                        "Paste",
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.surfaceElevated)
                            .clickable {
                                clipboard.getText()?.text?.trim()?.let {
                                    url = it
                                    errorMsg = null
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                } else {
                    IconButton(onClick = { url = ""; errorMsg = null }) {
                        Icon(Icons.Default.Close, "Clear", tint = p.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (errorMsg != null) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.alertRed.copy(alpha = 0.15f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ErrorOutline, null, tint = p.alertRed)
                    Spacer(Modifier.width(10.dp))
                    Text(errorMsg!!, color = p.ink, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.weight(1f))
            val canPlay = url.isNotBlank()
            Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "Play Video",
                    color = if (canPlay) p.onAccent else p.muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (canPlay) Modifier.background(p.accent)
                            else Modifier.border(1.dp, p.muted, RoundedCornerShape(50))
                        )
                        .clickable {
                            onPlay(url.trim()) { ok, msg -> if (!ok) errorMsg = msg }
                        }
                        .padding(horizontal = 32.dp, vertical = 13.dp)
                )
            }
        }
    }
}
