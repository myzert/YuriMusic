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
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.R
import com.yurimusic.data.model.LibrarySortOption
import com.yurimusic.data.model.PlaylistTrackSort
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.LikedSongsArt
import com.yurimusic.ui.components.NowPlayingOverlay
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.components.rememberArtworkColor
import com.yurimusic.ui.theme.LocalYuriPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LibraryTab(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    LIKED("Liked Songs"),
    DOWNLOADS("Downloads"),
    HISTORY("Recently played")
}

/** Built-in collections that open like a playlist. */
const val COLLECTION_LIKED = "__liked__"
const val COLLECTION_DOWNLOADS = "__downloads__"
const val COLLECTION_HISTORY = "__history__"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    localPlaylists: List<YuriPlaylist>,
    likedTracks: List<YuriTrack>,
    historyTracks: List<YuriTrack>,
    followedArtists: List<YuriArtist> = emptyList(),
    openedPlaylist: YuriPlaylist?,
    isPlaylistLoading: Boolean,
    isImportingPlaylist: Boolean,
    isEnhancingPlaylist: Boolean = false,
    libraryGridMode: Boolean = false,
    librarySort: LibrarySortOption = LibrarySortOption.RECENTS,
    currentTrack: YuriTrack?,
    likedIds: Set<String>,
    onCreatePlaylist: (title: String, subtitle: String) -> Unit,
    onUpdatePlaylistMetadata: (playlistId: String, title: String, thumbnailUrl: String, subtitle: String?) -> Unit,
    onImportPlaylistUrl: (String, (Boolean, String) -> Unit) -> Unit,
    onGenerateSmartPlaylist: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit,
    onTogglePinPlaylist: (String) -> Unit = {},
    onDuplicatePlaylist: (String) -> Unit = {},
    onEnhancePlaylist: (String, (Int) -> Unit) -> Unit = { _, _ -> },
    onAddTrackToPlaylist: (String, YuriTrack) -> Unit = { _, _ -> },
    onRemoveTrackFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onQuickSearchSongs: suspend (String) -> List<YuriTrack> = { emptyList() },
    onToggleGridMode: () -> Unit = {},
    onSelectLibrarySort: (LibrarySortOption) -> Unit = {},
    onOpenArtist: (YuriArtist) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenPlaylist: (YuriPlaylist) -> Unit,
    onClosePlaylist: () -> Unit,
    onPlayTrack: (YuriTrack, List<YuriTrack>?) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    isPlaying: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    openCollection: String? = null,
    onOpenCollection: (String?) -> Unit = {},
    downloadedTracks: List<YuriTrack> = emptyList(),
    downloadedIds: Set<String> = emptySet(),
    showOfflineBadge: Boolean = true
) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(LibraryTab.ALL) }
    var librarySearchOpen by remember { mutableStateOf(false) }
    var libraryFilterQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showSmartDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var sheetPlaylist by remember { mutableStateOf<YuriPlaylist?>(null) }
    var deleteTarget by remember { mutableStateOf<YuriPlaylist?>(null) }
    var editTarget by remember { mutableStateOf<YuriPlaylist?>(null) }
    var showChooser by remember { mutableStateOf(false) }

    // Liked Songs / Downloads / Recently played open as live "virtual" playlists
    val collection: YuriPlaylist? = when (openCollection) {
        COLLECTION_LIKED -> YuriPlaylist(
            id = COLLECTION_LIKED,
            title = "Liked Songs",
            subtitle = "Songs you've liked",
            tracks = likedTracks,
            isPinned = true
        )
        COLLECTION_DOWNLOADS -> YuriPlaylist(
            id = COLLECTION_DOWNLOADS,
            title = "Downloads",
            subtitle = "Offline music • ${downloadedTracks.size} songs",
            tracks = downloadedTracks,
            isPinned = true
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
            isEnhancing = isEnhancingPlaylist,
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            likedIds = likedIds,
            isLikedCollection = detail.id == COLLECTION_LIKED,
            onBack = { if (collection != null) onOpenCollection(null) else onClosePlaylist() },
            onUpdateMetadata = { title, cover, sub ->
                onUpdatePlaylistMetadata(detail.id, title, cover, sub)
            },
            onTogglePin = { onTogglePinPlaylist(detail.id) },
            onDuplicate = {
                onDuplicatePlaylist(detail.id)
                Toast.makeText(context, "Playlist duplicated", Toast.LENGTH_SHORT).show()
            },
            onEnhance = {
                onEnhancePlaylist(detail.id) { added ->
                    val msg = if (added > 0) "Added $added recommended songs" else "No new recommendations found"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDelete = {
                onDeletePlaylist(detail.id)
            },
            onAddTrack = { track ->
                onAddTrackToPlaylist(detail.id, track)
            },
            onRemoveTrack = { trackId ->
                onRemoveTrackFromPlaylist(detail.id, trackId)
            },
            onQuickSearchSongs = onQuickSearchSongs,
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
            onPlayTrack = { track, list ->
                if (currentTrack?.id == track.id) onTogglePlayPause() else onPlayTrack(track, list)
            },
            onToggleLike = onToggleLike,
            onTrackOptions = onTrackOptions,
            downloadedIds = downloadedIds,
            showOfflineBadge = showOfflineBadge
        )
        return
    }

    val sortedPlaylists = remember(localPlaylists, librarySort, libraryFilterQuery) {
        val filtered = if (libraryFilterQuery.isBlank()) localPlaylists
        else localPlaylists.filter {
            it.title.contains(libraryFilterQuery, ignoreCase = true) ||
                it.subtitle.contains(libraryFilterQuery, ignoreCase = true)
        }
        val comparator = when (librarySort) {
            LibrarySortOption.RECENTS -> compareByDescending<YuriPlaylist> { it.isPinned }
                .thenByDescending { it.updatedAt }
            LibrarySortOption.RECENTLY_ADDED -> compareByDescending<YuriPlaylist> { it.isPinned }
            LibrarySortOption.ALPHABETICAL -> compareByDescending<YuriPlaylist> { it.isPinned }
                .thenBy { it.title.lowercase() }
            LibrarySortOption.SONG_COUNT -> compareByDescending<YuriPlaylist> { it.isPinned }
                .thenByDescending { it.tracks.size }
        }
        filtered.sortedWith(comparator)
    }

    val filteredArtists = remember(followedArtists, libraryFilterQuery) {
        if (libraryFilterQuery.isBlank()) followedArtists
        else followedArtists.filter { it.name.contains(libraryFilterQuery, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // ---------- Spotify "Your Library" Header ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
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
                librarySearchOpen = !librarySearchOpen
                if (!librarySearchOpen) libraryFilterQuery = ""
            }) {
                Icon(
                    painter = painterResource(if (librarySearchOpen) R.drawable.ic_sp_search_active else R.drawable.ic_sp_search),
                    contentDescription = "Search Your Library",
                    tint = if (librarySearchOpen) p.accent else p.ink,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = { showChooser = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_sp_plus),
                    contentDescription = "Create or import",
                    tint = p.ink,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = p.ink)
            }
        }

        if (librarySearchOpen) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_sp_search), null, tint = p.muted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (libraryFilterQuery.isEmpty()) {
                        Text("Search Your Library", color = p.muted, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = libraryFilterQuery,
                        onValueChange = { libraryFilterQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (libraryFilterQuery.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        "Clear",
                        tint = p.muted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { libraryFilterQuery = "" }
                    )
                }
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

        // Spotify Sort & Grid/List Bar
        if (activeTab == LibraryTab.ALL || activeTab == LibraryTab.PLAYLISTS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showSortSheet = true }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sp_sort),
                        contentDescription = "Sort",
                        tint = p.ink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = librarySort.label,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggleGridMode, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painter = painterResource(if (libraryGridMode) R.drawable.ic_sp_list_view else R.drawable.ic_sp_grid_view),
                        contentDescription = if (libraryGridMode) "Change view mode to list" else "Change view mode to grid",
                        tint = p.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val gridCols = when {
                maxWidth >= 840.dp -> 4
                maxWidth >= 520.dp -> 3
                else -> 2
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                when (activeTab) {
                    LibraryTab.ALL, LibraryTab.PLAYLISTS -> {
                        if (libraryGridMode) {
                            // Multi-Column Spotify Grid View (2 on phone, 3-4 on tablet)
                            val gridEntries = buildList<GridLibraryItem> {
                                if (activeTab == LibraryTab.ALL && libraryFilterQuery.isBlank()) {
                                    add(GridLibraryItem.Liked(likedTracks.size))
                                    add(GridLibraryItem.Downloads(downloadedTracks.size))
                                    add(GridLibraryItem.History(historyTracks.size))
                                }
                                sortedPlaylists.forEach { add(GridLibraryItem.Playlist(it)) }
                                if (activeTab == LibraryTab.ALL) {
                                    filteredArtists.forEach { add(GridLibraryItem.Artist(it)) }
                                }
                            }
                            items(gridEntries.chunked(gridCols), key = { row -> row.first().key }) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        LibraryGridCard(
                                            item = item,
                                            isCurrentPlaylist = item is GridLibraryItem.Playlist &&
                                                currentTrack != null && item.playlist.tracks.any { it.id == currentTrack.id },
                                            onClick = {
                                                when (item) {
                                                    is GridLibraryItem.Liked -> onOpenCollection(COLLECTION_LIKED)
                                                    is GridLibraryItem.Downloads -> onOpenCollection(COLLECTION_DOWNLOADS)
                                                    is GridLibraryItem.History -> onOpenCollection(COLLECTION_HISTORY)
                                                    is GridLibraryItem.Playlist -> onOpenPlaylist(item.playlist)
                                                    is GridLibraryItem.Artist -> onOpenArtist(item.artist)
                                                }
                                            },
                                            onLongClick = {
                                                if (item is GridLibraryItem.Playlist) sheetPlaylist = item.playlist
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(gridCols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        } else {
                        // List View
                        if (activeTab == LibraryTab.ALL && libraryFilterQuery.isBlank()) {
                            item(key = "pin_liked") {
                                LibraryRow(
                                    title = "Liked Songs",
                                    subtitle = "Playlist • ${likedTracks.size} songs",
                                    pinned = true,
                                    art = { LikedSongsArt(Modifier.fillMaxSize(), iconSize = 24) },
                                    onClick = { onOpenCollection(COLLECTION_LIKED) }
                                )
                            }
                            item(key = "pin_downloads") {
                                LibraryRow(
                                    title = "Downloads",
                                    subtitle = "Offline • ${downloadedTracks.size} songs",
                                    pinned = downloadedTracks.isNotEmpty(),
                                    art = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.linearGradient(listOf(Color(0xFF0A4F2C), Color(0xFF1DB954)))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Download, null, tint = Color.White, modifier = Modifier.size(26.dp))
                                        }
                                    },
                                    onClick = { onOpenCollection(COLLECTION_DOWNLOADS) }
                                )
                            }
                            item(key = "pin_history") {
                                LibraryRow(
                                    title = "Recently played",
                                    subtitle = "${historyTracks.size} songs",
                                    pinned = false,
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
                        items(sortedPlaylists, key = { it.id }) { pl ->
                            val playingThis = currentTrack != null && pl.tracks.any { it.id == currentTrack.id }
                            LibraryRow(
                                title = pl.title,
                                subtitle = "Playlist • ${pl.tracks.size} songs",
                                pinned = pl.isPinned,
                                highlight = playingThis,
                                art = {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        PlaylistMosaicArtwork(playlist = pl, modifier = Modifier.fillMaxSize())
                                        if (playingThis) NowPlayingOverlay(Modifier.matchParentSize())
                                    }
                                },
                                onClick = { onOpenPlaylist(pl) },
                                onLongClick = { sheetPlaylist = pl },
                                onMore = { sheetPlaylist = pl }
                            )
                        }
                        if (activeTab == LibraryTab.ALL) {
                            items(filteredArtists, key = { "lib_art_${it.id}" }) { artist ->
                                LibraryRow(
                                    title = artist.name,
                                    subtitle = "Artist",
                                    isCircleArt = true,
                                    art = {
                                        AsyncImage(
                                            model = artist.thumbnailUrl,
                                            contentDescription = artist.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(p.surfaceElevated)
                                        )
                                    },
                                    onClick = { onOpenArtist(artist) }
                                )
                            }
                        }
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
                                    Icon(painterResource(R.drawable.ic_sp_plus), null, tint = p.ink, modifier = Modifier.size(24.dp))
                                }
                            },
                            onClick = { showCreateDialog = true }
                        )
                    }
                    item(key = "smart_row") {
                        LibraryRow(
                            title = "Smart Mix",
                            subtitle = "Auto-generate from a vibe or artist",
                            art = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(p.accent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(painterResource(R.drawable.ic_sp_enhance), null, tint = p.accent, modifier = Modifier.size(24.dp))
                                }
                            },
                            onClick = { showSmartDialog = true }
                        )
                    }
                    item(key = "import_row") {
                        LibraryRow(
                            title = "Import playlist",
                            subtitle = "From Spotify, YouTube or Deezer",
                            art = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(p.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Link, null, tint = p.ink, modifier = Modifier.size(24.dp))
                                }
                            },
                            onClick = { showImportDialog = true }
                        )
                    }
                }

                LibraryTab.ARTISTS -> {
                    if (filteredArtists.isEmpty()) {
                        item {
                            EmptyStateBox(
                                icon = Icons.Default.MusicNote,
                                title = "Artists you follow will show up here",
                                subtitle = "Open any artist channel and tap Follow."
                            )
                        }
                    } else {
                        items(filteredArtists, key = { "tab_art_${it.id}" }) { artist ->
                            LibraryRow(
                                title = artist.name,
                                subtitle = artist.subscriberCount.ifBlank { "Artist" },
                                isCircleArt = true,
                                art = {
                                    AsyncImage(
                                        model = artist.thumbnailUrl,
                                        contentDescription = artist.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(p.surfaceElevated)
                                    )
                                },
                                onClick = { onOpenArtist(artist) }
                            )
                        }
                    }
                }

                LibraryTab.LIKED -> {
                    if (likedTracks.isEmpty()) {
                        item { EmptyStateBox(Icons.Default.Favorite, "Songs you like will appear here", "Save songs by tapping the plus/heart icon.") }
                    } else {
                        items(likedTracks, key = { "lk_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = true,
                                isDownloaded = showOfflineBadge && track.id in downloadedIds,
                                onPlay = { if (currentTrack?.id == track.id) onTogglePlayPause() else onPlayTrack(track, likedTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { onTrackOptions(track) },
                                modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                            )
                        }
                    }
                }

                LibraryTab.DOWNLOADS -> {
                    if (downloadedTracks.isEmpty()) {
                        item {
                            EmptyStateBox(
                                Icons.Default.Download,
                                "No offline downloads yet",
                                "Open ⋮ on any song or tap Download in the player to save songs offline."
                            )
                        }
                    } else {
                        items(downloadedTracks, key = { "dl_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                isLiked = track.id in likedIds,
                                isDownloaded = showOfflineBadge,
                                onPlay = { if (currentTrack?.id == track.id) onTogglePlayPause() else onPlayTrack(track, downloadedTracks) },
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
                                isDownloaded = showOfflineBadge && track.id in downloadedIds,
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
    }

    // Sort By Bottom Sheet (Spotify exact pattern)
    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = p.surfaceElevated,
            tonalElevation = 0.dp,
            scrimColor = Color.Black.copy(alpha = 0.72f)
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                Text(
                    text = "Sort by",
                    color = p.muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                LibrarySortOption.entries.forEach { opt ->
                    val selected = librarySort == opt
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectLibrarySort(opt)
                                showSortSheet = false
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = opt.label,
                            color = if (selected) p.accent else p.ink,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(Icons.Default.Check, null, tint = p.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    // Playlist Context Options Bottom Sheet
    sheetPlaylist?.let { pl ->
        PlaylistOptionsSheet(
            playlist = pl,
            onDismiss = { sheetPlaylist = null },
            onTogglePin = {
                onTogglePinPlaylist(pl.id)
                sheetPlaylist = null
            },
            onEdit = {
                sheetPlaylist = null
                editTarget = pl
            },
            onEnhance = {
                sheetPlaylist = null
                onEnhancePlaylist(pl.id) { added ->
                    val msg = if (added > 0) "Added $added songs to ${pl.title}" else "No new recommendations found"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDuplicate = {
                onDuplicatePlaylist(pl.id)
                sheetPlaylist = null
                Toast.makeText(context, "Duplicated \"${pl.title}\"", Toast.LENGTH_SHORT).show()
            },
            onDelete = {
                sheetPlaylist = null
                deleteTarget = pl
            }
        )
    }

    editTarget?.let { pl ->
        EditPlaylistMetadataDialog(
            playlist = pl,
            onDismiss = { editTarget = null },
            onSave = { title, cover, sub ->
                onUpdatePlaylistMetadata(pl.id, title, cover, sub)
                editTarget = null
            }
        )
    }

    deleteTarget?.let { pl ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = p.surfaceElevated,
            title = { Text("Delete \"${pl.title}\"?", color = p.ink, fontWeight = FontWeight.Bold) },
            text = { Text("This playlist and its ${pl.tracks.size} songs will be removed from Your Library.", color = p.muted) },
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

    if (showChooser) {
        CreateChooserSheet(
            onDismiss = { showChooser = false },
            onCreate = { showCreateDialog = true },
            onSmartMix = { showSmartDialog = true },
            onImport = { showImportDialog = true }
        )
    }

    if (showCreateDialog) {
        CreatePlaylistScreen(
            suggestedName = "My playlist #${localPlaylists.size + 1}",
            onDismiss = { showCreateDialog = false },
            onCreate = { title, subtitle ->
                onCreatePlaylist(title, subtitle)
                showCreateDialog = false
            }
        )
    }

    if (showSmartDialog) {
        SmartPlaylistScreen(
            isGenerating = isImportingPlaylist,
            onDismiss = { showSmartDialog = false },
            onGenerate = onGenerateSmartPlaylist
        )
    }

    if (showImportDialog) {
        ImportPlaylistScreen(
            isImporting = isImportingPlaylist,
            onDismiss = { showImportDialog = false },
            onImport = onImportPlaylistUrl
        )
    }
}

private sealed class GridLibraryItem(val key: String) {
    data class Liked(val count: Int) : GridLibraryItem("grid_liked")
    data class Downloads(val count: Int) : GridLibraryItem("grid_downloads")
    data class History(val count: Int) : GridLibraryItem("grid_history")
    data class Playlist(val playlist: YuriPlaylist) : GridLibraryItem("grid_pl_${playlist.id}")
    data class Artist(val artist: YuriArtist) : GridLibraryItem("grid_art_${artist.id}")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryGridCard(
    item: GridLibraryItem,
    isCurrentPlaylist: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(if (item is GridLibraryItem.Artist) CircleShape else RoundedCornerShape(6.dp))
                .background(p.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            when (item) {
                is GridLibraryItem.Liked -> LikedSongsArt(Modifier.fillMaxSize(), iconSize = 48)
                is GridLibraryItem.Downloads -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF0A4F2C), Color(0xFF1DB954)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Download, null, tint = Color.White, modifier = Modifier.size(44.dp))
                }
                is GridLibraryItem.History -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF1E3264), Color(0xFF27856A)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.History, null, tint = Color.White, modifier = Modifier.size(44.dp))
                }
                is GridLibraryItem.Playlist -> {
                    PlaylistMosaicArtwork(playlist = item.playlist, modifier = Modifier.fillMaxSize())
                    if (isCurrentPlaylist) NowPlayingOverlay(Modifier.matchParentSize())
                }
                is GridLibraryItem.Artist -> AsyncImage(
                    model = item.artist.thumbnailUrl,
                    contentDescription = item.artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        val title = when (item) {
            is GridLibraryItem.Liked -> "Liked Songs"
            is GridLibraryItem.Downloads -> "Downloads"
            is GridLibraryItem.History -> "Recently played"
            is GridLibraryItem.Playlist -> item.playlist.title
            is GridLibraryItem.Artist -> item.artist.name
        }
        val subtitle = when (item) {
            is GridLibraryItem.Liked -> "Playlist • ${item.count} songs"
            is GridLibraryItem.Downloads -> "Offline • ${item.count} songs"
            is GridLibraryItem.History -> "${item.count} songs"
            is GridLibraryItem.Playlist -> "Playlist • ${item.playlist.tracks.size} songs"
            is GridLibraryItem.Artist -> "Artist"
        }
        val pinned = item is GridLibraryItem.Liked || item is GridLibraryItem.Downloads || (item is GridLibraryItem.Playlist && item.playlist.isPinned)
        Text(
            text = title,
            color = if (isCurrentPlaylist) p.accent else p.ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (pinned) {
                Icon(
                    painter = painterResource(R.drawable.ic_sp_pin_active),
                    contentDescription = "Pinned",
                    tint = p.accent,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(12.dp)
                )
            }
            Text(
                text = subtitle,
                color = p.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Renders custom cover if set, or Spotify-style 2x2 collage when there are >= 4 tracks,
 * or single cover / music icon fallback.
 */
@Composable
fun PlaylistMosaicArtwork(playlist: YuriPlaylist, modifier: Modifier = Modifier) {
    val p = LocalYuriPalette.current
    val customCover = playlist.thumbnailUrl
    val trackThumbs = remember(playlist.tracks) {
        playlist.tracks.map { it.highResThumbnail }.distinct().take(4)
    }
    when {
        customCover.isNotBlank() -> AsyncImage(
            model = customCover,
            contentDescription = playlist.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(p.surfaceElevated)
        )
        trackThumbs.size >= 4 -> Column(modifier = modifier) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AsyncImage(model = trackThumbs[0], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                AsyncImage(model = trackThumbs[1], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AsyncImage(model = trackThumbs[2], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                AsyncImage(model = trackThumbs[3], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
            }
        }
        trackThumbs.isNotEmpty() -> AsyncImage(
            model = trackThumbs.first(),
            contentDescription = playlist.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(p.surfaceElevated)
        )
        else -> Box(modifier = modifier.background(p.surfaceElevated), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.MusicNote, null, tint = p.muted, modifier = Modifier.size(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailView(
    playlist: YuriPlaylist,
    isLoading: Boolean,
    isEnhancing: Boolean,
    currentTrack: YuriTrack?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    isLikedCollection: Boolean,
    onBack: () -> Unit,
    onUpdateMetadata: (title: String, coverUrl: String, subtitle: String?) -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onEnhance: () -> Unit,
    onDelete: () -> Unit,
    onAddTrack: (YuriTrack) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onQuickSearchSongs: suspend (String) -> List<YuriTrack>,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayTrack: (YuriTrack, List<YuriTrack>) -> Unit,
    onToggleLike: (YuriTrack) -> Unit,
    onTrackOptions: (YuriTrack) -> Unit,
    downloadedIds: Set<String> = emptySet(),
    showOfflineBadge: Boolean = true
) {
    val p = LocalYuriPalette.current
    var filterText by remember { mutableStateOf("") }
    var trackSort by remember { mutableStateOf(PlaylistTrackSort.CUSTOM) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val displayedTracks = remember(playlist.tracks, filterText, trackSort) {
        val filtered = if (filterText.isBlank()) playlist.tracks
        else playlist.tracks.filter {
            it.title.contains(filterText, ignoreCase = true) ||
                it.artist.contains(filterText, ignoreCase = true)
        }
        when (trackSort) {
            PlaylistTrackSort.CUSTOM -> filtered
            PlaylistTrackSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            PlaylistTrackSort.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            PlaylistTrackSort.DURATION -> filtered.sortedByDescending { it.durationSeconds }
        }
    }

    val playingThis = currentTrack != null && playlist.tracks.any { it.id == currentTrack.id }
    val totalSeconds = playlist.tracks.sumOf { it.durationSeconds }
    val coverForTint = playlist.thumbnailUrl.ifBlank { playlist.tracks.firstOrNull()?.highResThumbnail.orEmpty() }
    val headerTint = if (isLikedCollection) Color(0xFF5038A0)
    else rememberArtworkColor(url = coverForTint, fallback = p.accent, isLight = p.isLight)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // ---------- Spotify Gradient Header + Find in playlist + Sort ----------
        item(key = "pl_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                headerTint.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 16.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = p.ink)
                        }
                        if (playlist.tracks.isNotEmpty()) {
                            // Inline "Find in playlist" + "Sort" bar like Spotify
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.ink.copy(alpha = 0.10f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(painterResource(R.drawable.ic_sp_search), null, tint = p.ink.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.weight(1f)) {
                                    if (filterText.isEmpty()) {
                                        Text("Find in playlist", color = p.ink.copy(alpha = 0.65f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
                                if (filterText.isNotEmpty()) {
                                    Icon(Icons.Default.Close, "Clear", tint = p.ink, modifier = Modifier.size(16.dp).clickable { filterText = "" })
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (trackSort == PlaylistTrackSort.CUSTOM) "Sort" else trackSort.label,
                                color = if (trackSort != PlaylistTrackSort.CUSTOM) p.accent else p.ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.ink.copy(alpha = 0.10f))
                                    .clickable { showSortSheet = true }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(216.dp)
                            .shadow(20.dp, RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .background(p.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLikedCollection) LikedSongsArt(Modifier.fillMaxSize(), iconSize = 72)
                        else PlaylistMosaicArtwork(playlist = playlist, modifier = Modifier.fillMaxSize())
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
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (playlist.isPinned && !isLikedCollection) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sp_pin_active),
                                contentDescription = "Pinned",
                                tint = p.accent,
                                modifier = Modifier.padding(end = 5.dp).size(13.dp)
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
                            fontSize = 12.sp
                        )
                    }

                    // ---------- Spotify Action Row ----------
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 16.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (playlist.isLocal) {
                            IconButton(onClick = { showAddSongsSheet = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sp_plus_circle),
                                    contentDescription = "Add songs",
                                    tint = p.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(onClick = onEnhance, enabled = !isEnhancing) {
                                if (isEnhancing) {
                                    CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_sp_enhance),
                                        contentDescription = "Enhance playlist",
                                        tint = p.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sp_edit),
                                    contentDescription = "Edit details",
                                    tint = p.muted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { showMoreSheet = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = p.muted)
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onShufflePlay) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sp_shuffle),
                                contentDescription = "Shuffle play",
                                tint = p.muted,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(p.accent)
                                .clickable(enabled = playlist.tracks.isNotEmpty()) { onPlayAll() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(if (playingThis && isPlaying) R.drawable.ic_sp_pause else R.drawable.ic_sp_play),
                                contentDescription = if (playingThis && isPlaying) "Pause" else "Play",
                                tint = p.onAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // Spotify "+ Add to this playlist" pill button for local playlists
        if (playlist.isLocal) {
            item(key = "pl_add_btn") {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.surfaceElevated)
                        .border(1.dp, p.border, RoundedCornerShape(50))
                        .clickable { showAddSongsSheet = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(painterResource(R.drawable.ic_sp_plus), null, tint = p.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add to this playlist", color = p.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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

            displayedTracks.isEmpty() -> item(key = "pl_empty") {
                EmptyStateBox(
                    icon = if (isLikedCollection) Icons.Default.Favorite else Icons.Default.MusicNote,
                    title = when {
                        filterText.isNotBlank() -> "No matches"
                        isLikedCollection -> "Songs you like will appear here"
                        else -> "Let's find something for your playlist"
                    },
                    subtitle = if (filterText.isNotBlank()) "Try a different word."
                    else if (playlist.isLocal) "Tap \"Add to this playlist\" above or use ⋮ on any song."
                    else "No tracks found."
                )
            }

            else -> items(displayedTracks, key = { "pd_${it.id}" }) { track ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackRowItem(
                        track = track,
                        isCurrent = currentTrack?.id == track.id,
                        isLiked = track.id in likedIds,
                        isDownloaded = showOfflineBadge && track.id in downloadedIds,
                        onPlay = { onPlayTrack(track, displayedTracks) },
                        onToggleLike = { onToggleLike(track) },
                        onMoreClick = { onTrackOptions(track) },
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp, end = if (playlist.isLocal) 0.dp else 4.dp)
                    )
                    if (playlist.isLocal) {
                        IconButton(onClick = { onRemoveTrack(track.id) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Remove from playlist", tint = p.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = p.surfaceElevated,
            tonalElevation = 0.dp,
            scrimColor = Color.Black.copy(alpha = 0.72f)
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                Text(
                    text = "Sort playlist by",
                    color = p.muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                PlaylistTrackSort.entries.forEach { opt ->
                    val selected = trackSort == opt
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                trackSort = opt
                                showSortSheet = false
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = opt.label,
                            color = if (selected) p.accent else p.ink,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) Icon(Icons.Default.Check, null, tint = p.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        PlaylistOptionsSheet(
            playlist = playlist,
            onDismiss = { showMoreSheet = false },
            onTogglePin = { onTogglePin(); showMoreSheet = false },
            onEdit = { showMoreSheet = false; showEditDialog = true },
            onEnhance = { showMoreSheet = false; onEnhance() },
            onDuplicate = { showMoreSheet = false; onDuplicate() },
            onDelete = { showMoreSheet = false; confirmDelete = true }
        )
    }

    if (showEditDialog) {
        EditPlaylistMetadataDialog(
            playlist = playlist,
            onDismiss = { showEditDialog = false },
            onSave = { title, cover, sub ->
                onUpdateMetadata(title, cover, sub)
                showEditDialog = false
            }
        )
    }

    if (showAddSongsSheet) {
        AddSongsToPlaylistSheet(
            playlistTitle = playlist.title,
            existingIds = playlist.tracks.map { it.id }.toSet(),
            onSearch = onQuickSearchSongs,
            onAddTrack = onAddTrack,
            onDismiss = { showAddSongsSheet = false }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.surfaceElevated,
            title = { Text("Delete \"${playlist.title}\"?", color = p.ink, fontWeight = FontWeight.Bold) },
            text = { Text("This playlist will be removed from Your Library.", color = p.muted) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = p.alertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = p.muted) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistOptionsSheet(
    playlist: YuriPlaylist,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onEnhance: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalYuriPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.surfaceElevated,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.72f)
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 14.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(4.dp))) {
                    PlaylistMosaicArtwork(playlist = playlist, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(playlist.title, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${playlist.tracks.size} songs", color = p.muted, fontSize = 13.sp)
                }
            }
            HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
            PlaylistSheetRow(
                iconRes = if (playlist.isPinned) R.drawable.ic_sp_pin_active else R.drawable.ic_sp_pin,
                label = if (playlist.isPinned) "Unpin playlist" else "Pin playlist",
                tint = if (playlist.isPinned) p.accent else null,
                onClick = onTogglePin
            )
            PlaylistSheetRow(R.drawable.ic_sp_edit, "Edit details", onClick = onEdit)
            PlaylistSheetRow(R.drawable.ic_sp_enhance, "Enhance (+5 songs)", tint = p.accent, onClick = onEnhance)
            PlaylistSheetRow(R.drawable.ic_sp_copy, "Duplicate playlist", onClick = onDuplicate)
            PlaylistSheetRow(R.drawable.ic_sp_delete, "Delete playlist", tint = p.alertRed, onClick = onDelete)
        }
    }
}

@Composable
private fun PlaylistSheetRow(iconRes: Int, label: String, tint: Color? = null, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), null, tint = tint ?: p.muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EditPlaylistMetadataDialog(
    playlist: YuriPlaylist,
    onDismiss: () -> Unit,
    onSave: (title: String, cover: String, subtitle: String) -> Unit
) {
    val p = LocalYuriPalette.current
    var editTitle by remember(playlist) { mutableStateOf(playlist.title) }
    var editSubtitle by remember(playlist) { mutableStateOf(playlist.subtitle) }
    var editCover by remember(playlist) { mutableStateOf(playlist.thumbnailUrl) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) editCover = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text("Edit details", color = p.ink, fontWeight = FontWeight.Bold) },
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
                    value = editSubtitle,
                    onValueChange = { editSubtitle = it },
                    label = { Text("Description", color = p.muted) },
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
                        Text("Change playlist cover art", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(editTitle, editCover, editSubtitle) }) {
                Text("Save", color = p.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = p.muted) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSongsToPlaylistSheet(
    playlistTitle: String,
    existingIds: Set<String>,
    onSearch: suspend (String) -> List<YuriTrack>,
    onAddTrack: (YuriTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalYuriPalette.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<YuriTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val clean = query.trim()
        if (clean.isBlank()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        delay(380)
        loading = true
        results = onSearch(clean)
        loading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.surfaceElevated,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp, max = 560.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Add to $playlistTitle",
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close", tint = p.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surface)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_sp_search), null, tint = p.muted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search songs to add...", color = p.muted, fontSize = 14.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            scope.launch {
                                loading = true
                                results = onSearch(query.trim())
                                loading = false
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    loading -> CircularProgressIndicator(color = p.accent, modifier = Modifier.align(Alignment.Center))
                    results.isEmpty() -> Text(
                        text = if (query.isBlank()) "Type a song or artist name" else "No songs found",
                        color = p.muted,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    else -> LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(results, key = { "add_${it.id}" }) { track ->
                            val already = track.id in existingIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !already) { onAddTrack(track) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = track.highResThumbnail,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(4.dp)).background(p.surface)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { if (!already) onAddTrack(track) }) {
                                    Icon(
                                        painter = painterResource(if (already) R.drawable.ic_sp_check_circle else R.drawable.ic_sp_plus_circle),
                                        contentDescription = if (already) "Added" else "Add",
                                        tint = if (already) p.accent else p.ink,
                                        modifier = Modifier.size(22.dp)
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

/** Spotify "Your Library" row: square/circle art, title, "Playlist • N songs", optional pin. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    art: @Composable () -> Unit,
    onClick: () -> Unit,
    pinned: Boolean = false,
    highlight: Boolean = false,
    isCircleArt: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(if (isCircleArt) CircleShape else RoundedCornerShape(4.dp))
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
                        painter = painterResource(R.drawable.ic_sp_pin_active),
                        contentDescription = "Pinned",
                        tint = p.accent,
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .size(13.dp)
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
