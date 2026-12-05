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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yurimusic.R
import com.yurimusic.update.UpdateInfo
import com.yurimusic.update.UpdateState
import com.yurimusic.ui.theme.LocalYuriPalette

private val Lime = Color(0xFFA6FA04)
private val Ink = Color(0xFF111111)

private fun mb(bytes: Long) = if (bytes <= 0) "?" else String.format("%.1f MB", bytes / 1_048_576f)

/**
 * Promo-style update popup (like Spotify's in-app ads): poster on top, what's new,
 * then Update now → progress → Install.
 */
@Composable
fun UpdatePopup(
    state: UpdateState,
    currentVersion: String,
    onUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
    onOpenReleasePage: (String) -> Unit
) {
    val info: UpdateInfo = when (state) {
        is UpdateState.Available -> state.info
        is UpdateState.Downloading -> state.info
        is UpdateState.Ready -> state.info
        is UpdateState.Error -> state.info
        else -> null
    } ?: return
    val p = LocalYuriPalette.current

    Dialog(onDismissRequest = onLater, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .padding(horizontal = 22.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(p.surfaceElevated)
        ) {
            // ---------- Poster ----------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(Brush.linearGradient(listOf(Lime, Color(0xFF5BBF00))))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    // manga speed lines
                    for (i in 0 until 16) {
                        val x = size.width * 0.45f + i * 26f
                        drawLine(Color.Black.copy(alpha = 0.08f), Offset(x, 0f), Offset(x - 160f, size.height), 5f)
                    }
                }
                Image(
                    painter = painterResource(R.drawable.art_manga_duo_cutout),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxHeight()
                        .padding(top = 14.dp)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 20.dp)
                ) {
                    Text(
                        "NEW UPDATE",
                        color = Lime,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Ink)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("YuriMusic", color = Ink, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                    Text("v${info.version}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable { onLater() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }

            // ---------- Body ----------
            Column(modifier = Modifier.padding(20.dp)) {
                Text("A new version is ready", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(
                    "You have $currentVersion • ${mb(info.apkSize)}" + (if (info.publishedAt.isNotBlank()) " • ${info.publishedAt}" else ""),
                    color = p.muted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                Text("What's new", color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 150.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val notes = info.notes.ifEmpty { listOf("Improvements and bug fixes.") }
                    notes.forEach { n ->
                        Row {
                            Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(p.accent))
                            Spacer(Modifier.width(10.dp))
                            Text(n, color = p.ink.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
                Text(
                    "Full release notes",
                    color = p.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable { onOpenReleasePage(info.pageUrl) }
                )

                Spacer(Modifier.height(18.dp))
                when (state) {
                    is UpdateState.Downloading -> {
                        if (state.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                color = p.accent,
                                trackColor = p.border,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        } else {
                            LinearProgressIndicator(
                                color = p.accent,
                                trackColor = p.border,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            Text(
                                "Downloading… ${mb(state.doneBytes)} of ${mb(state.totalBytes)}",
                                color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f)
                            )
                            if (state.progress >= 0f) Text("${(state.progress * 100).toInt()}%", color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        PopupButton("Cancel", filled = false, onClick = onCancelDownload)
                    }
                    is UpdateState.Ready -> {
                        Text("Downloaded. Tap install, then confirm in Android's installer.", color = p.muted, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        PopupButton("Install now", filled = true, onClick = onUpdate)
                    }
                    is UpdateState.Error -> {
                        Text(state.message, color = p.alertRed, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        PopupButton("Try again", filled = true, onClick = onUpdate)
                    }
                    else -> PopupButton("Update now", filled = true, onClick = onUpdate)
                }
                if (state !is UpdateState.Downloading) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Skip this version", color = p.muted, fontSize = 13.sp, modifier = Modifier.clickable { onSkip() }.padding(8.dp))
                        Text("Later", color = p.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onLater() }.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Text(
        text = label,
        color = if (filled) p.onAccent else p.ink,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(if (filled) p.accent else p.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp)
    )
}
