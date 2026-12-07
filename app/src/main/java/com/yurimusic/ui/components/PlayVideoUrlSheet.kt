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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.data.api.YouTubeMusicClient
import com.yurimusic.ui.theme.LocalYuriPalette

private enum class UrlKind(val label: String, val color: Long) {
    YOUTUBE("YouTube", 0xFFFF0000),
    YT_SHORTS("YT Shorts", 0xFFFF2D55),
    YT_MUSIC("YT Music", 0xFFFF0033),
    DIRECT("Direct Stream", 0xFF1DB954),
    NONE("Link", 0xFF777777)
}

private fun detectUrlKind(url: String): UrlKind {
    val clean = (YouTubeMusicClient.extractFirstUrl(url) ?: url).lowercase()
    return when {
        clean.isBlank() -> UrlKind.NONE
        "music.youtube.com" in clean -> UrlKind.YT_MUSIC
        "youtube.com/shorts" in clean -> UrlKind.YT_SHORTS
        "youtube.com" in clean || "youtu.be" in clean -> UrlKind.YOUTUBE
        clean.substringBefore("?").let {
            it.endsWith(".mp4") || it.endsWith(".m3u8") || it.endsWith(".webm") ||
                it.endsWith(".mkv") || it.endsWith(".mp3") || it.endsWith(".m4a")
        } -> UrlKind.DIRECT
        else -> UrlKind.NONE
    }
}

/**
 * Clean, keyboard-safe bottom sheet for playing a YouTube or direct media URL as Video or Audio,
 * with live thumbnail preview, smart URL extraction, and recent URLs.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayVideoUrlSheet(
    recentUrls: List<String> = emptyList(),
    defaultVideoMode: Boolean = true,
    onDismiss: () -> Unit,
    onPlay: (url: String, preferVideo: Boolean, onResult: (Boolean, String) -> Unit) -> Unit
) {
    val p = LocalYuriPalette.current
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf("") }
    var preferVideo by remember { mutableStateOf(defaultVideoMode) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val extractedUrl = remember(url) { YouTubeMusicClient.extractFirstUrl(url) ?: url.trim() }
    val ytId = remember(extractedUrl) { YouTubeMusicClient.extractYouTubeVideoId(extractedUrl) }
    val urlKind = remember(extractedUrl) { detectUrlKind(extractedUrl) }

    fun submit() {
        onPlay(extractedUrl, preferVideo) { ok, msg ->
            if (!ok) errorMsg = msg
        }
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
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Play via URL",
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                if (urlKind != UrlKind.NONE) {
                    Text(
                        text = urlKind.label,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(urlKind.color))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, "Close", tint = p.muted)
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Paste any YouTube, YT Shorts, YT Music, or direct .mp4 / .m3u8 / .mp3 link.",
                color = p.muted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(14.dp))

            // URL Input Field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.surface)
                    .border(
                        1.dp,
                        when {
                            errorMsg != null -> p.alertRed
                            urlKind != UrlKind.NONE -> p.accent
                            else -> p.border
                        },
                        RoundedCornerShape(10.dp)
                    )
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = if (urlKind != UrlKind.NONE) p.accent else p.muted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 13.dp)
                ) {
                    if (url.isEmpty()) {
                        Text(
                            text = "https://youtu.be/... or paste share text",
                            color = p.muted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = url,
                        onValueChange = { url = it; errorMsg = null },
                        singleLine = true,
                        textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { submit() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.width(6.dp))
                if (url.isEmpty()) {
                    Text(
                        text = "Paste",
                        color = p.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.accent)
                            .clickable {
                                clipboard.getText()?.text?.trim()?.let {
                                    url = it
                                    errorMsg = null
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                } else {
                    IconButton(
                        onClick = { url = ""; errorMsg = null },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.Close, "Clear", tint = p.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Live YouTube Thumbnail Preview
            if (!ytId.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.surface)
                        .clickable { submit() }
                ) {
                    AsyncImage(
                        model = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                        contentDescription = "Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.5.dp, p.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = p.accent, modifier = Modifier.size(30.dp))
                    }
                    Text(
                        text = "ID: $ytId",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Mode switcher: Video vs Audio only
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeTogglePill(
                    icon = Icons.Default.Videocam,
                    label = "Play Video",
                    selected = preferVideo,
                    onClick = { preferVideo = true },
                    modifier = Modifier.weight(1f)
                )
                ModeTogglePill(
                    icon = Icons.Default.Headphones,
                    label = "Audio Only",
                    selected = !preferVideo,
                    onClick = { preferVideo = false },
                    modifier = Modifier.weight(1f)
                )
            }

            if (errorMsg != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.alertRed.copy(alpha = 0.15f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ErrorOutline, null, tint = p.alertRed, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(errorMsg!!, color = p.ink, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(18.dp))
            val canPlay = extractedUrl.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (canPlay) Modifier.background(p.accent)
                        else Modifier.border(1.dp, p.muted, RoundedCornerShape(50))
                    )
                    .clickable(enabled = canPlay) { submit() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (preferVideo) "Watch Video" else "Listen Audio",
                    color = if (canPlay) p.onAccent else p.muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            if (recentUrls.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, null, tint = p.muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recent links", color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentUrls.take(4).forEach { recent ->
                        val shortLabel = YouTubeMusicClient.extractYouTubeVideoId(recent)
                            ?.let { "YT • $it" }
                            ?: recent.removePrefix("https://").removePrefix("http://").take(26)
                        Text(
                            text = shortLabel,
                            color = p.ink,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.surface)
                                .border(1.dp, p.border, RoundedCornerShape(50))
                                .clickable {
                                    url = recent
                                    errorMsg = null
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) p.accent.copy(alpha = 0.18f) else p.surface)
            .border(1.dp, if (selected) p.accent else p.border, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) p.accent else p.muted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) p.ink else p.muted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}
