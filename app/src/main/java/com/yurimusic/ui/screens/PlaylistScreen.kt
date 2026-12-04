package com.yurimusic.ui.screens

import android.net.Uri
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
    PLAYLISTS("PLAYLISTS"),
    LIKED("GREEN HEARTS"),
    HISTORY("HISTORY")
}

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
    onTrackOptions: (YuriTrack) -> Unit
) {
    val p = LocalYuriPalette.current
    var activeTab by remember { mutableStateOf(LibraryTab.PLAYLISTS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importUrl by remember { mutableStateOf("") }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    if (openedPlaylist != null) {
        PlaylistDetailView(
            playlist = openedPlaylist,
            isLoading = isPlaylistLoading,
            currentTrack = currentTrack,
            likedIds = likedIds,
            onBack = onClosePlaylist,
            onUpdateMetadata = { title, cover ->
                onUpdatePlaylistMetadata(openedPlaylist.id, title, cover)
            },
            onPlayAll = {
                if (openedPlaylist.tracks.isNotEmpty()) {
                    onPlayTrack(openedPlaylist.tracks.first(), openedPlaylist.tracks)
                }
            },
            onShufflePlay = {
                if (openedPlaylist.tracks.isNotEmpty()) {
                    val shuffled = openedPlaylist.tracks.shuffled()
                    onPlayTrack(shuffled.first(), shuffled)
                }
            },
            onPlayTrack = { track -> onPlayTrack(track, openedPlaylist.tracks) },
            onToggleLike = onToggleLike,
            onTrackOptions = onTrackOptions
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "LIBRARY // ALBUM",
                    color = p.ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
                Text(
                    text = "MIXTAPES (UP TO 8K TRACKS) & SETTINGS",
                    color = p.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = p.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                BrutalistBox(
                    backgroundColor = p.surface,
                    borderColor = p.border,
                    shadowOffset = 3.dp,
                    onClick = {
                        importFeedback = null
                        showImportDialog = true
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = "Import Link",
                            tint = p.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "IMPORT",
                            color = p.ink,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
                BrutalistBox(
                    backgroundColor = p.accent,
                    borderColor = YuriColors.PureBlack,
                    shadowColor = p.shadow,
                    shadowOffset = 3.dp,
                    onClick = { showCreateDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New",
                            tint = p.onAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "NEW",
                            color = p.onAccent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryTab.entries.forEach { tab ->
                BrutalistChip(
                    label = tab.label,
                    selected = activeTab == tab,
                    onClick = { activeTab = tab }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeTab) {
            LibraryTab.PLAYLISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(localPlaylists, key = { it.id }) { pl ->
                        BrutalistBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp),
                            backgroundColor = p.surface,
                            borderColor = p.border,
                            onClick = { onOpenPlaylist(pl) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(2.dp, p.accent, RoundedCornerShape(6.dp))
                                        .background(YuriColors.PureBlack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (pl.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = pl.thumbnailUrl,
                                            contentDescription = pl.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.QueueMusic,
                                            contentDescription = null,
                                            tint = p.accent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    BrutalistSticker(text = "${pl.tracks.size} / 8000 TRACKS")
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = pl.title,
                                        color = p.ink,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pl.subtitle,
                                        color = p.muted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = p.muted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.LIKED -> {
                if (likedTracks.isEmpty()) {
                    EmptyStateBox(
                        icon = Icons.Default.Favorite,
                        title = "NO GREEN HEARTS YET",
                        subtitle = "Tap the heart icon on any song or MV to save it here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(likedTracks, key = { "lk_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = true,
                                onPlay = { onPlayTrack(track, likedTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { onTrackOptions(track) }
                            )
                        }
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (historyTracks.isEmpty()) {
                    EmptyStateBox(
                        icon = Icons.Default.History,
                        title = "NO PLAY HISTORY YET",
                        subtitle = "Songs and videos you play will appear here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(historyTracks, key = { "hs_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = track.id in likedIds,
                                onPlay = { onPlayTrack(track, historyTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { onTrackOptions(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = p.surface,
            title = {
                Text(
                    text = "NEW MIXTAPE // PLAYLIST",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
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
                    Text("CREATE", color = p.accent, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("CANCEL", color = p.muted)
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
                    text = "IMPORT PLAYLIST LINK",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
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
                    Text("IMPORT", color = p.accent, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isImportingPlaylist,
                    onClick = { showImportDialog = false }
                ) {
                    Text("CANCEL", color = p.muted)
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
    likedIds: Set<String>,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = p.ink
                )
            }
            if (playlist.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = playlist.thumbnailUrl,
                    contentDescription = playlist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.5.dp, p.accent, RoundedCornerShape(6.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    color = p.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.tracks.size} tracks",
                    color = p.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
            if (playlist.isLocal) {
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Cover & Name",
                        tint = p.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Play All + Shuffle Play + Search inside Playlist
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalistBox(
                modifier = Modifier.weight(1f),
                backgroundColor = p.accent,
                borderColor = YuriColors.PureBlack,
                shadowOffset = 3.dp,
                onClick = onPlayAll
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = p.onAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PLAY ALL", color = p.onAccent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }
            BrutalistBox(
                modifier = Modifier.weight(1f),
                backgroundColor = p.surface,
                borderColor = p.border,
                shadowOffset = 3.dp,
                onClick = onShufflePlay
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shuffle, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SHUFFLE", color = p.ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (playlist.tracks.size > 5) {
            OutlinedTextField(
                value = filterText,
                onValueChange = { filterText = it },
                placeholder = { Text("Filter tracks in playlist...", color = p.muted, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.accent,
                    unfocusedBorderColor = p.border.copy(alpha = 0.4f),
                    focusedTextColor = p.ink,
                    unfocusedTextColor = p.ink
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = p.accent)
            }
        } else if (filteredTracks.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Default.QueueMusic,
                title = "EMPTY MIXTAPE",
                subtitle = "Use the 3-dot menu on any track to add it to this playlist."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredTracks, key = { "pd_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = currentTrack?.id == track.id,
                        isLiked = track.id in likedIds,
                        onPlay = { onPlayTrack(track) },
                        onToggleLike = { onToggleLike(track) },
                        onMoreClick = { onTrackOptions(track) }
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = p.surface,
            title = {
                Text(
                    text = "CUSTOMIZE PLAYLIST",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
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
                                text = "PICK COVER FROM GALLERY",
                                color = p.ink,
                                fontFamily = FontFamily.Monospace,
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
                    Text("SAVE", color = p.accent, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("CANCEL", color = p.muted)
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
    BrutalistBox(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, end = 4.dp),
        backgroundColor = p.surface,
        borderColor = p.border.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = p.ink,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = p.muted,
                fontSize = 12.sp
            )
        }
    }
}
