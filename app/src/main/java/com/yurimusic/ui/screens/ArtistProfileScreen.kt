package com.yurimusic.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.TrackRowItem
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

private enum class ArtistTab(val label: String) {
    ALL("ALL"),
    SONGS("SONGS"),
    VIDEOS("VIDEOS"),
    ALBUMS("ALBUMS")
}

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
    val heroBanner = artist.backdropUrl.ifBlank { artist.thumbnailUrl }
    var activeTab by remember { mutableStateOf(ArtistTab.ALL) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Full-Width Channel Backdrop Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .background(YuriColors.PureBlack)
            ) {
                AsyncImage(
                    model = heroBanner,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Dark gradient overlay so text & avatar pop crisply
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.25f),
                                    p.background.copy(alpha = 0.96f)
                                )
                            )
                        )
                )

                // Back Button
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.5.dp, p.accent, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Channel Identity Overlay at Bottom
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = artist.thumbnailUrl.ifBlank { heroBanner },
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, p.accent, CircleShape)
                            .background(YuriColors.PureBlack)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrutalistSticker(text = "OFFICIAL CHANNEL")
                            if (artist.subscriberCount.isNotBlank()) {
                                BrutalistSticker(
                                    text = artist.subscriberCount,
                                    bgColor = YuriColors.PureBlack,
                                    textColor = p.accent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = artist.name,
                            color = p.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (artist.subtitle.isNotBlank()) {
                            Text(
                                text = artist.subtitle,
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

        // Action Buttons (Play Top Mix + Follow Channel)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalistBox(
                    modifier = Modifier.weight(1f),
                    backgroundColor = p.accent,
                    borderColor = YuriColors.PureBlack,
                    shadowOffset = 3.dp,
                    onClick = {
                        if ((activeTab == ArtistTab.ALL || activeTab == ArtistTab.SONGS) && artist.topTracks.isNotEmpty()) {
                            onPlayTrack(artist.topTracks.first(), artist.topTracks)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = p.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PLAY TOP MIX",
                            color = p.onAccent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }

                BrutalistBox(
                    modifier = Modifier.weight(0.75f),
                    backgroundColor = if (isFollowed) p.surfaceElevated else p.surface,
                    borderColor = p.border,
                    shadowOffset = 3.dp,
                    onClick = onToggleFollow
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isFollowed) "✓ FOLLOWING" else "+ FOLLOW",
                            color = if (isFollowed) p.accent else p.ink,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Channel Tabs (ALL | SONGS | VIDEOS | ALBUMS)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                items(ArtistTab.entries) { tab ->
                    BrutalistChip(
                        label = tab.label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab }
                    )
                }
            }
        }

        if (isLoading && artist.topTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = p.accent)
                }
            }
        }

        if ((activeTab == ArtistTab.ALL || activeTab == ArtistTab.SONGS) && artist.topTracks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Popular Songs (${artist.topTracks.size})",
                        color = p.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp
                    )
                    BrutalistBox(
                        backgroundColor = p.surfaceElevated,
                        borderColor = p.border,
                        shadowOffset = 2.dp,
                        onClick = onLoadAllSongs
                    ) {
                        Text(
                            text = "ALL SONGS",
                            color = p.accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            items(artist.topTracks, key = { "art_tr_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onPlay = { onPlayTrack(track, artist.topTracks) },
                    onToggleLike = { onToggleLike(track) },
                    onMoreClick = { onTrackOptions(track) },
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        if ((activeTab == ArtistTab.ALL || activeTab == ArtistTab.VIDEOS) && artist.videos.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Music Videos",
                        color = p.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp
                    )
                    BrutalistSticker(text = "MV")
                }
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    items(artist.videos, key = { "art_mv_${it.id}" }) { mv ->
                        BrutalistBox(
                            modifier = Modifier.width(196.dp),
                            backgroundColor = p.surface,
                            borderColor = p.border,
                            shadowOffset = 3.dp,
                            onClick = { onPlayTrack(mv, artist.videos) }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(106.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(YuriColors.PureBlack)
                                ) {
                                    AsyncImage(
                                        model = mv.highResThumbnail,
                                        contentDescription = mv.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .background(p.accent)
                                            .border(1.dp, YuriColors.PureBlack)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Videocam,
                                            contentDescription = "MV",
                                            tint = p.onAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = mv.title,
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
        }

        if ((activeTab == ArtistTab.ALL || activeTab == ArtistTab.ALBUMS) && artist.albums.isNotEmpty()) {
            item {
                Text(
                    text = "Albums & Releases",
                    color = p.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    items(artist.albums, key = { "art_alb_${it.id}" }) { alb ->
                        BrutalistBox(
                            modifier = Modifier.width(146.dp),
                            backgroundColor = p.surface,
                            borderColor = p.border,
                            shadowOffset = 3.dp,
                            onClick = { onOpenPlaylist(alb) }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                AsyncImage(
                                    model = alb.thumbnailUrl,
                                    contentDescription = alb.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(126.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = alb.title,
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
        }
    }
}
