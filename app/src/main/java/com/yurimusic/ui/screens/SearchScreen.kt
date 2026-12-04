package com.yurimusic.ui.screens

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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

@OptIn(ExperimentalLayoutApi::class)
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
    onTrackOptions: (YuriTrack) -> Unit
) {
    val p = LocalYuriPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = "SEARCH // YT MUSIC",
            color = YuriColors.NeonYuriGreen,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Neo-Brutalist Search Input
        BrutalistBox(
            backgroundColor = YuriColors.DeepForest,
            borderColor = YuriColors.NeonYuriGreen,
            shadowColor = YuriColors.PureBlack
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = YuriColors.NeonYuriGreen
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search songs, MVs, artists, anime...",
                            color = YuriColors.MutedGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = YuriColors.CrispWhite,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(YuriColors.NeonYuriGreen),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = YuriColors.CrispWhite
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SearchFilter.entries) { item ->
                BrutalistChip(
                    label = item.label,
                    selected = filter == item,
                    onClick = { onSelectFilter(item) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Suggestions
        if (suggestions.isNotEmpty() && query.isNotBlank()) {
            BrutalistBox(
                backgroundColor = YuriColors.CardGreen,
                borderColor = YuriColors.BorderDimGreen
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    suggestions.take(5).forEach { sug ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSearch(sug) }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = YuriColors.NeonYuriGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = sug,
                                color = YuriColors.CrispWhite,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = YuriColors.NeonYuriGreen)
            }
        } else if (results.tracks.isEmpty() && results.playlists.isEmpty() && results.artists.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                if (history.isNotEmpty()) {
                    item {
                        Text(
                            text = "RECENT SEARCHES",
                            color = YuriColors.MutedGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            history.forEach { term ->
                                BrutalistChip(
                                    label = term,
                                    selected = false,
                                    onClick = { onSearch(term) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                item {
                    Text(
                        text = "GREEN YURI QUICK TAGS",
                        color = YuriColors.NeonYuriGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val quickTags = listOf(
                        "Asian Kung-Fu Generation",
                        "Bocchi the Rock",
                        "Sheena Ringo",
                        "Nirvana",
                        "Mitsuki rock mix",
                        "Japanese Shoegaze",
                        "Official Music Video"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTags.forEach { tag ->
                            BrutalistChip(
                                label = tag,
                                selected = false,
                                onClick = { onSearch(tag) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (results.artists.isNotEmpty()) {
                    item {
                        Text(
                            text = "ARTISTS",
                            color = p.accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                    items(results.artists, key = { "sr_art_${it.id}" }) { artist ->
                        BrutalistBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp, end = 4.dp),
                            backgroundColor = p.surface,
                            borderColor = p.accent,
                            onClick = { onOpenArtist(artist) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = artist.thumbnailUrl,
                                    contentDescription = artist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, p.accent, CircleShape)
                                        .background(YuriColors.PureBlack)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    BrutalistSticker(text = "ARTIST")
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = artist.name,
                                        color = p.ink,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = artist.subtitle,
                                        color = p.muted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile",
                                    tint = p.accent
                                )
                            }
                        }
                    }
                }

                if (results.playlists.isNotEmpty()) {
                    item {
                        Text(
                            text = "PLAYLISTS & ALBUMS",
                            color = YuriColors.NeonYuriGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                    items(results.playlists, key = { "sr_pl_${it.id}" }) { pl ->
                        BrutalistBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp, end = 4.dp),
                            backgroundColor = YuriColors.DeepForest,
                            borderColor = YuriColors.MintHighlight,
                            onClick = { onOpenPlaylist(pl) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = pl.thumbnailUrl,
                                    contentDescription = pl.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .border(1.5.dp, YuriColors.NeonYuriGreen)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    BrutalistSticker(text = "PLAYLIST")
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = pl.title,
                                        color = YuriColors.CrispWhite,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pl.subtitle,
                                        color = YuriColors.MutedGreen,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.QueueMusic,
                                    contentDescription = null,
                                    tint = YuriColors.NeonYuriGreen
                                )
                            }
                        }
                    }
                }

                if (results.tracks.isNotEmpty()) {
                    item {
                        Text(
                            text = "TRACKS & VIDEOS",
                            color = YuriColors.NeonYuriGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                    items(results.tracks, key = { "sr_tr_${it.id}" }) { track ->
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
    }
}
