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

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import com.yurimusic.ui.components.LikedSongsArt
import com.yurimusic.ui.components.NowPlayingOverlay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

private enum class LibraryTab(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    LIKED("Liked Songs"),
    HISTORY("Recently played")
}

/** Built-in collections that open like a playlist. */
const val COLLECTION_LIKED = "__liked__"
const val COLLECTION_HISTORY = "__history__"

@Composable
fun PlaylistScreen(
    localPlaylists: List<YuriPlaylist>,
    likedTracks: List<YuriTrack>,
    historyTracks: List<YuriTrack>,
    openedPlaylist: YuriPlaylist?,
    isPlaylistLoading: Boolean,
    isImportingPlaylist: Boolean,
    currentTrack: YuriTrack?,
    likedIds: Set<String>,
    onCreatePlaylist: (String) -> Unit,
    onUpdatePlaylistMetadata: (playlistId: String, title: String, thumbnailUrl: String) -> Unit,
    onImportPlaylistUrl: (String, (Boolean, String) -> Unit) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaylist: (YuriPlaylist) -> Unit,
    onClosePlaylist: () -> Unit,
    onPlayTrack: (YuriTrack, List<YuriTrack>?) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    isPlaying: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    openCollection: String? = null,
    onOpenCollection: (String?) -> Unit = {}
) {
    val p = LocalYuriPalette.current
    var activeTab by remember { mutableStateOf(LibraryTab.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importUrl by remember { mutableStateOf("") }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<YuriPlaylist?>(null) }

    // Liked Songs / Recently played open as live "virtual" playlists
    val collection: YuriPlaylist? = when (openCollection) {
        COLLECTION_LIKED -> YuriPlaylist(
            id = COLLECTION_LIKED,
            title = "Liked Songs",
            subtitle = "Songs you've liked",
            tracks = likedTracks
        )
        COLLECTION_HISTORY -> YuriPlaylist(
            id = COLLECTION_HISTORY,
            title = "Recently played",
            subtitle = "Your listening history",
            tracks = historyTracks
        )
        else -> null
    }
    val detail = collection ?: openedPlaylist
    if (detail != null) {
        PlaylistDetailView(
            playlist = detail,
            isLoading = collection == null && isPlaylistLoading,
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            likedIds = likedIds,
            isLikedCollection = detail.id == COLLECTION_LIKED,
            onBack = { if (collection != null) onOpenCollection(null) else onClosePlaylist() },
            onUpdateMetadata = { title, cover ->
                onUpdatePlaylistMetadata(detail.id, title, cover)
            },
            onPlayAll = {
                val playingThis = currentTrack != null && detail.tracks.any { it.id == currentTrack.id }
                when {
                    playingThis -> onTogglePlayPause()
                    detail.tracks.isNotEmpty() -> onPlayTrack(detail.tracks.first(), detail.tracks)
                }
            },
            onShufflePlay = {
                if (detail.tracks.isNotEmpty()) {
                    val shuffled = detail.tracks.shuffled()
                    onPlayTrack(shuffled.first(), shuffled)
                }
            },
            onPlayTrack = { track ->
                if (currentTrack?.id == track.id) onTogglePlayPause() else onPlayTrack(track, detail.tracks)
            },
            onToggleLike = onToggleLike,
            onTrackOptions = onTrackOptions
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // ---------- Header ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(p.accent),
                contentAlignment = Alignment.Center
            ) {
                Text("Y", color = p.onAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Your Library",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                importFeedback = null
                showImportDialog = true
            }) {
                Icon(Icons.Default.Link, contentDescription = "Import playlist link", tint = p.ink)
            }
            IconButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "New playlist", tint = p.ink, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = p.ink)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                BrutalistChip(label = tab.label, selected = activeTab == tab, onClick = { activeTab = tab })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            when (activeTab) {
                LibraryTab.ALL, LibraryTab.PLAYLISTS -> {
                    if (activeTab == LibraryTab.ALL) {
                        item(key = "pin_liked") {
                            LibraryRow(
                                title = "Liked Songs",
                                subtitle = "Playlist • ${likedTracks.size} songs",
                                pinned = true,
                                art = { LikedSongsArt(Modifier.fillMaxSize(), iconSize = 24) },
                                onClick = { onOpenCollection(COLLECTION_LIKED) }
                            )
                        }
                        item(key = "pin_history") {
                            LibraryRow(
                                title = "Recently played",
                                subtitle = "${historyTracks.size} songs",
                                pinned = true,
                                art = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(listOf(Color(0xFF1E3264), Color(0xFF27856A)))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.History, null, tint = Color.White, modifier = Modifier.size(26.dp))
                                    }
                                },
                                onClick = { onOpenCollection(COLLECTION_HISTORY) }
                            )
                        }
                    }
                    items(localPlaylists, key = { it.id }) { pl ->
                        val playingThis = currentTrack != null && pl.tracks.any { it.id == currentTrack.id }
                        LibraryRow(
                            title = pl.title,
                            subtitle = "Playlist • ${pl.tracks.size} songs",
                            highlight = playingThis,
                            art = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(p.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val cover = pl.thumbnailUrl.ifBlank { pl.tracks.firstOrNull()?.highResThumbnail.orEmpty() }
                                    if (cover.isNotBlank()) {
                                        AsyncImage(
                                            model = cover,
                                            contentDescription = pl.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Default.MusicNote, null, tint = p.muted, modifier = Modifier.size(26.dp))
                                    }
                                    if (playingThis) NowPlayingOverlay(Modifier.matchParentSize())
                                }
                            },
                            onClick = { onOpenPlaylist(pl) },
                            onMore = { deleteTarget = pl }
                        )
                    }
                    item(key = "add_row") {
                        LibraryRow(
                            title = "Create playlist",
                            subtitle = "Build your own mix",
                            art = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(p.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, null, tint = p.ink, modifier = Modifier.size(28.dp))
                                }
                            },
                            onClick = { showCreateDialog = true }
                        )
                    }
                }

                LibraryTab.LIKED -> {
                    if (likedTracks.isEmpty()) {
                        item { EmptyStateBox(Icons.Default.Favorite, "Songs you like will appear here", "Save songs by tapping the heart icon.") }
                    } else {
                        items(likedTracks, key = { "lk_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = true,
                                onPlay = { if (currentTrack?.id == track.id) onTogglePlayPause() else onPlayTrack(track, likedTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { onTrackOptions(track) },
                                modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                            )
                        }
                    }
                }

                LibraryTab.HISTORY -> {
                    if (historyTracks.isEmpty()) {
                        item { EmptyStateBox(Icons.Default.History, "Nothing played yet", "Songs you play will show up here.") }
                    } else {
                        items(historyTracks, key = { "hs_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = track.id in likedIds,
                                onPlay = { if (currentTrack?.id == track.id) onTogglePlayPause() else onPlayTrack(track, historyTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { onTrackOptions(track) },
                                modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { pl ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = p.surfaceElevated,
            title = { Text("Delete \"${pl.title}\"?", color = p.ink, fontWeight = FontWeight.Bold) },
            text = { Text("This playlist and its ${pl.tracks.size} songs will be removed from your library.", color = p.muted) },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePlaylist(pl.id)
                    deleteTarget = null
                }) { Text("Delete", color = p.alertRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = p.muted) }
            }
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = p.surface,
            title = {
                Text(
                    text = "New playlist",
                    color = p.accent,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("e.g. CD Shop Favorites", color = p.muted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.border.copy(alpha = 0.4f),
                        focusedTextColor = p.ink,
                        unfocusedTextColor = p.ink
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreateDialog = false
                    }
                }) {
                    Text("Create", color = p.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = p.muted)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!isImportingPlaylist) showImportDialog = false },
            containerColor = p.surface,
            title = {
                Text(
                    text = "Import playlist link",
                    color = p.accent,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste a playlist link from YouTube, YT Music, Spotify, or Deezer (supports up to 8,000 tracks):",
                        color = p.ink,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = importUrl,
                        onValueChange = { importUrl = it },
                        placeholder = {
                            Text("https://open.spotify.com/playlist/...", color = p.muted, fontSize = 12.sp)
                        },
                        singleLine = true,
                        enabled = !isImportingPlaylist,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border.copy(alpha = 0.4f),
                            focusedTextColor = p.ink,
                            unfocusedTextColor = p.ink
                        )
                    )
                    if (isImportingPlaylist) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = p.accent,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Matching tracks on YT Music...",
                                color = p.accent,
                                fontSize = 12.sp
                            )
                        }
                    }
                    importFeedback?.let { msg ->
                        Text(text = msg, color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isImportingPlaylist && importUrl.isNotBlank(),
                    onClick = {
                        onImportPlaylistUrl(importUrl) { ok, msg ->
                            importFeedback = msg
                            if (ok) {
                                importUrl = ""
                                showImportDialog = false
                            }
                        }
                    }
                ) {
                    Text("Import", color = p.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isImportingPlaylist,
                    onClick = { showImportDialog = false }
                ) {
                    Text("Cancel", color = p.muted)
                }
            }
        )
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: YuriPlaylist,
    isLoading: Boolean,
    currentTrack: YuriTrack?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    isLikedCollection: Boolean,
    onBack: () -> Unit,
    onUpdateMetadata: (title: String, coverUrl: String) -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayTrack: (YuriTrack) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit
) {
    val p = LocalYuriPalette.current
    var filterText by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var editTitle by remember(playlist) { mutableStateOf(playlist.title) }
    var editCover by remember(playlist) { mutableStateOf(playlist.thumbnailUrl) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            editCover = uri.toString()
        }
    }

    val filteredTracks = remember(playlist.tracks, filterText) {
        if (filterText.isBlank()) playlist.tracks
        else playlist.tracks.filter {
            it.title.contains(filterText, ignoreCase = true) ||
                it.artist.contains(filterText, ignoreCase = true)
        }
    }

    val playingThis = currentTrack != null && playlist.tracks.any { it.id == currentTrack.id }
    val totalSeconds = playlist.tracks.sumOf { it.durationSeconds }
    val cover = playlist.thumbnailUrl.ifBlank { playlist.tracks.firstOrNull()?.highResThumbnail.orEmpty() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // ---------- Header with gradient ----------
        item(key = "pl_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                (if (isLikedCollection) Color(0xFF5038A0) else p.accent).copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = p.ink)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(220.dp)
                            .shadow(20.dp, RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .background(p.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isLikedCollection -> LikedSongsArt(Modifier.fillMaxSize(), iconSize = 72)
                            cover.isNotBlank() -> AsyncImage(
                                model = cover,
                                contentDescription = playlist.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> Icon(Icons.Default.MusicNote, null, tint = p.muted, modifier = Modifier.size(72.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = playlist.title,
                        color = p.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    if (playlist.subtitle.isNotBlank()) {
                        Text(
                            text = playlist.subtitle,
                            color = p.muted,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append("${playlist.tracks.size} songs")
                            if (totalSeconds > 0) {
                                val h = totalSeconds / 3600
                                val m = (totalSeconds % 3600) / 60
                                append(" • ")
                                append(if (h > 0) "${h} hr ${m} min" else "$m min")
                            }
                        },
                        color = p.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    // ---------- Actions ----------
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 16.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (playlist.isLocal) {
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit playlist", tint = p.muted)
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onShufflePlay) {
                            Icon(Icons.Default.Shuffle, contentDescription = "Shuffle play", tint = p.muted, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(p.accent)
                                .clickable(enabled = playlist.tracks.isNotEmpty()) { onPlayAll() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playingThis && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (playingThis && isPlaying) "Pause" else "Play",
                                tint = p.onAccent,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }

        if (playlist.tracks.size > 8) {
            item(key = "pl_filter") {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(p.surfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, null, tint = p.muted, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (filterText.isEmpty()) {
                            Text("Find in playlist", color = p.muted, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = filterText,
                            onValueChange = { filterText = it },
                            singleLine = true,
                            textStyle = TextStyle(color = p.ink, fontSize = 13.sp),
                            cursorBrush = SolidColor(p.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        when {
            isLoading && playlist.tracks.isEmpty() -> item(key = "pl_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = p.accent, strokeWidth = 3.dp)
                }
            }

            filteredTracks.isEmpty() -> item(key = "pl_empty") {
                EmptyStateBox(
                    icon = if (isLikedCollection) Icons.Default.Favorite else Icons.Default.MusicNote,
                    title = when {
                        filterText.isNotBlank() -> "No matches"
                        isLikedCollection -> "Songs you like will appear here"
                        else -> "Let's find something for your playlist"
                    },
                    subtitle = if (filterText.isNotBlank()) "Try a different word."
                    else "Use ⋮ on any song → \"Add to playlist\"."
                )
            }

            else -> items(filteredTracks, key = { "pd_${it.id}" }) { track ->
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
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = p.surface,
            title = {
                Text(
                    text = "Edit playlist",
                    color = p.accent,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Playlist Name", color = p.muted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border.copy(alpha = 0.4f),
                            focusedTextColor = p.ink,
                            unfocusedTextColor = p.ink
                        )
                    )
                    OutlinedTextField(
                        value = editCover,
                        onValueChange = { editCover = it },
                        label = { Text("Cover Image URL / URI", color = p.muted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border.copy(alpha = 0.4f),
                            focusedTextColor = p.ink,
                            unfocusedTextColor = p.ink
                        )
                    )
                    BrutalistBox(
                        backgroundColor = p.surfaceElevated,
                        borderColor = p.border,
                        shadowOffset = 2.dp,
                        onClick = { imagePicker.launch("image/*") }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Image, null, tint = p.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Choose cover from gallery",
                                color = p.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateMetadata(editTitle, editCover)
                    showEditDialog = false
                }) {
                    Text("Save", color = p.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = p.muted)
                }
            }
        )
    }
}

@Composable
private fun EmptyStateBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = p.muted, modifier = Modifier.size(44.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(6.dp))
        Text(subtitle, color = p.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

/** Spotify "Your Library" row: square art, title, "Playlist • N songs", optional pin. */
@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    art: @Composable () -> Unit,
    onClick: () -> Unit,
    pinned: Boolean = false,
    highlight: Boolean = false,
    onMore: (() -> Unit)? = null
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(4.dp))
        ) { art() }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (highlight) p.accent else p.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = p.accent,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(13.dp)
                            .rotate(45f)
                    )
                }
                Text(subtitle, color = p.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onMore != null) {
            IconButton(onClick = onMore) {
                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = p.muted)
            }
        }
    }
}
