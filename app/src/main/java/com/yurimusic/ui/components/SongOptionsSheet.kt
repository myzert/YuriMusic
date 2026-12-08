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

package com.yurimusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.R
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.theme.LocalYuriPalette

private enum class SheetPage { MAIN, PLAYLISTS }

/**
 * Spotify-style "⋮" sheet for a song: header with cover, then Like, Add to playlist,
 * Add to queue, Play next, Go to queue, Go to artist and Share.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsSheet(
    track: YuriTrack,
    isLiked: Boolean,
    playlists: List<YuriPlaylist>,
    canOpenQueue: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: (YuriPlaylist) -> Unit,
    onCreatePlaylistWithSong: (String) -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onOpenQueue: () -> Unit,
    onGoToArtist: () -> Unit,
    onShare: () -> Unit,
    onPlayAsVideo: (() -> Unit)? = null,
    onCopyLink: (() -> Unit)? = null,
    onStartRadio: (() -> Unit)? = null,
    isDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    onDownload: (() -> Unit)? = null,
    onRemoveDownload: (() -> Unit)? = null
) {
    val p = LocalYuriPalette.current
    var page by remember { mutableStateOf(SheetPage.MAIN) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.surfaceElevated,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // Header: cover + title + artist
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page == SheetPage.PLAYLISTS) {
                    IconButton(onClick = { page = SheetPage.MAIN }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = p.ink)
                    }
                    Spacer(Modifier.width(4.dp))
                }
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(p.surface)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = p.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 10.dp))

            if (page == SheetPage.MAIN) {
                Column(modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    SheetRowRes(
                        iconRes = if (isLiked) R.drawable.ic_sp_check_circle else R.drawable.ic_sp_plus_circle,
                        label = if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs",
                        tint = if (isLiked) p.accent else null
                    ) { onToggleLike(); onDismiss() }
                    SheetRowRes(R.drawable.ic_sp_add_to_playlist, "Add to playlist") { page = SheetPage.PLAYLISTS }
                    SheetRowRes(R.drawable.ic_sp_add_to_queue, "Add to queue") { onAddToQueue(); onDismiss() }
                    SheetRow(Icons.AutoMirrored.Filled.PlaylistPlay, "Play next") { onPlayNext(); onDismiss() }
                    if (canOpenQueue) {
                        SheetRowRes(R.drawable.ic_sp_queue, "Go to queue") { onDismiss(); onOpenQueue() }
                    }
                    if (onStartRadio != null && !track.isGeneralVideo) {
                        SheetRowRes(R.drawable.ic_sp_radio, "Go to song radio") { onDismiss(); onStartRadio() }
                    }
                    if (onPlayAsVideo != null) {
                        SheetRowRes(
                            iconRes = R.drawable.ic_sp_video,
                            label = if (track.isVideo) "Watch video" else "Watch MV / Video",
                            tint = p.accent
                        ) { onDismiss(); onPlayAsVideo() }
                    }
                    SheetRow(Icons.Default.Person, "Go to artist") { onDismiss(); onGoToArtist() }
                    if (onCopyLink != null) {
                        SheetRowRes(R.drawable.ic_sp_copy, "Copy link") { onDismiss(); onCopyLink() }
                    }
                    if (isDownloaded && onRemoveDownload != null) {
                        SheetRow(Icons.Default.DeleteOutline, "Remove offline download", tint = p.accent) {
                            onDismiss(); onRemoveDownload()
                        }
                    } else if (downloadProgress != null) {
                        val pct = if (downloadProgress >= 0f) "${(downloadProgress * 100).toInt()}%" else "..."
                        SheetRow(Icons.Default.Download, "Downloading offline ($pct)", tint = p.accent) {
                            onDismiss()
                        }
                    } else if (onDownload != null) {
                        SheetRow(Icons.Default.Download, "Download for offline") {
                            onDismiss(); onDownload()
                        }
                    }
                    SheetRowRes(R.drawable.ic_sp_share, "Share") { onDismiss(); onShare() }
                }
            } else {
                PlaylistPicker(
                    playlists = playlists,
                    trackId = track.id,
                    onPick = { onAddToPlaylist(it); onDismiss() },
                    onCreate = { onCreatePlaylistWithSong(it); onDismiss() }
                )
            }
        }
    }
}

@Composable
private fun SheetRowRes(iconRes: Int, label: String, tint: Color? = null, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), null, tint = tint ?: p.muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, tint: Color? = null, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint ?: p.muted, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PlaylistPicker(
    playlists: List<YuriPlaylist>,
    trackId: String,
    onPick: (YuriPlaylist) -> Unit,
    onCreate: (String) -> Unit
) {
    val p = LocalYuriPalette.current
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("My playlist #${playlists.size + 1}") }

    Column(
        modifier = Modifier
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState())
    ) {
        if (creating) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surface)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { name.trim().takeIf { it.isNotEmpty() }?.let(onCreate) }),
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp)
                )
                Text(
                    "Create",
                    color = p.onAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.accent)
                        .clickable { name.trim().takeIf { it.isNotEmpty() }?.let(onCreate) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { creating = true }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(p.surface),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Add, null, tint = p.ink) }
                Spacer(Modifier.width(14.dp))
                Text("New playlist", color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
        if (playlists.isEmpty()) {
            Text(
                "You don't have any playlists yet.",
                color = p.muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
        playlists.forEach { pl ->
            val already = pl.tracks.any { it.id == trackId }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !already) { onPick(pl) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(p.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LibraryMusic, null, tint = p.muted)
                    val cover = pl.thumbnailUrl.ifBlank { pl.tracks.firstOrNull()?.thumbnailUrl.orEmpty() }
                    if (cover.isNotBlank()) {
                        AsyncImage(model = cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(pl.title, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${pl.tracks.size} songs", color = p.muted, fontSize = 12.sp)
                }
                if (already) {
                    Icon(Icons.Default.CheckCircle, "Already added", tint = p.accent, modifier = Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
