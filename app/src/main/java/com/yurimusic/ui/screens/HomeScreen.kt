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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    onTrackOptions: (YuriTrack) -> Unit
) {
    val p = LocalYuriPalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean Spotify / YT Music style Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GreenYuriVinylEmblem(isPlaying = isPlaying)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "YuriMusic",
                        color = p.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 23.sp,
                        letterSpacing = (-0.5).sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrutalistVisualizerBars(isPlaying = isPlaying)
                    Spacer(modifier = Modifier.width(6.dp))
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    BrutalistChip(
                        label = "For You",
                        selected = selectedMood == null,
                        onClick = { onSelectMood(null) }
                    )
                }
                items(MoodPreset.entries) { mood ->
                    BrutalistChip(
                        label = mood.label,
                        selected = selectedMood == mood,
                        onClick = { onSelectMood(mood) }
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
                            text = "LOADING YT MUSIC...",
                            color = p.muted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Spotify-style 2-Column "Jump Back In / Quick Picks" Grid from first shelf
        val firstShelfTracks = shelves.firstOrNull()?.items.orEmpty()
        if (firstShelfTracks.isNotEmpty()) {
            item(key = "quick_grid_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Picks",
                        color = p.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp
                    )
                    BrutalistSticker(text = "SPOTIFY // YTM")
                }
            }
            item(key = "quick_grid_body") {
                val pairs = firstShelfTracks.take(6).chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pairs.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { track ->
                                QuickPickGridCard(
                                    track = track,
                                    isCurrent = currentTrack?.id == track.id,
                                    onClick = { onPlayTrack(track, null) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Remaining Shelves as Spotify / YT Music Horizontal Carousels + Lists + Artists
        shelves.forEachIndexed { index, shelf ->
            val displayItems = if (index == 0) shelf.items.drop(6) else shelf.items
            if (displayItems.isEmpty() && shelf.playlists.isEmpty() && shelf.artists.isEmpty()) return@forEachIndexed

            item(key = "shelf_header_$index") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shelf.title,
                            color = p.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (shelf.subtitle.isNotBlank()) {
                            Text(
                                text = shelf.subtitle,
                                color = p.muted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    BrutalistSticker(text = shelf.badge)
                }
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
                                        .border(2.5.dp, p.accent, CircleShape)
                                        .background(YuriColors.PureBlack)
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
        backgroundColor = if (isCurrent) p.surfaceElevated else p.surface,
        borderColor = if (isCurrent) p.accent else p.border.copy(alpha = 0.55f),
        shadowColor = if (isCurrent) p.accent else p.shadow,
        borderWidth = if (isCurrent) 2.dp else 1.5.dp,
        shadowOffset = 2.5.dp,
        cornerRadius = 6.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = track.highResThumbnail,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .background(YuriColors.PureBlack)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = track.title,
                color = if (isCurrent && !p.isLight) p.accent else p.ink,
                fontWeight = FontWeight.Bold,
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

@Composable
private fun TrackCarouselCard(
    track: YuriTrack,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    BrutalistBox(
        modifier = Modifier.width(152.dp),
        backgroundColor = if (isCurrent) p.surfaceElevated else p.surface,
        borderColor = if (isCurrent) p.accent else p.border.copy(alpha = 0.7f),
        shadowColor = p.shadow,
        shadowOffset = 3.dp,
        cornerRadius = 8.dp,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.5.dp, YuriColors.PureBlack, RoundedCornerShape(4.dp))
                    .background(YuriColors.PureBlack)
            ) {
                AsyncImage(
                    model = track.highResThumbnail,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(p.accent)
                        .border(1.5.dp, YuriColors.PureBlack, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (track.isVideo) Icons.Default.Videocam else Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = p.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                color = if (isCurrent && !p.isLight) p.accent else p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = p.muted,
                fontSize = 11.sp,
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
        modifier = Modifier.width(156.dp),
        backgroundColor = p.surface,
        borderColor = p.border.copy(alpha = 0.7f),
        shadowColor = p.shadow,
        shadowOffset = 3.dp,
        cornerRadius = 8.dp,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.5.dp, YuriColors.PureBlack, RoundedCornerShape(4.dp))
                    .background(YuriColors.PureBlack)
            ) {
                AsyncImage(
                    model = playlist.thumbnailUrl,
                    contentDescription = playlist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                BrutalistSticker(
                    text = "MIX",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = playlist.title,
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = playlist.subtitle.ifBlank { "YT Music Playlist" },
                color = p.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
