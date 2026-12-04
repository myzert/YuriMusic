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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yurimusic.ui.theme.LocalYuriPalette

/** "+" in Your Library: Spotify-style sheet with Playlist / Import. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateChooserSheet(
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onImport: () -> Unit
) {
    val p = LocalYuriPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.surfaceElevated
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            SheetOption(Icons.Default.MusicNote, "Playlist", "Build a playlist with songs") { onDismiss(); onCreate() }
            SheetOption(Icons.Default.Download, "Import playlist", "From Spotify, YouTube, YT Music or Deezer") { onDismiss(); onImport() }
        }
    }
}

@Composable
private fun SheetOption(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(p.surface),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = p.ink, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(subtitle, color = p.muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun FullScreen(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) { content() }
}

/** Spotify "Give your playlist a name" screen. */
@Composable
fun CreatePlaylistScreen(
    suggestedName: String,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val p = LocalYuriPalette.current
    var name by remember {
        mutableStateOf(TextFieldValue(suggestedName, selection = TextRange(0, suggestedName.length)))
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val submit = { name.text.trim().ifBlank { suggestedName }.let(onCreate) }

    FullScreen(onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF5A5A5A), p.background)))
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Give your playlist a name", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(36.dp))
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus)
            )
            Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(1.dp).background(Color.White.copy(alpha = 0.6f)))
            Spacer(Modifier.height(40.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PillButton("Cancel", filled = false, onClick = onDismiss)
                PillButton("Create", filled = true, onClick = { submit() })
            }
        }
    }
}

private enum class LinkSource(val label: String, val color: Long) {
    SPOTIFY("Spotify", 0xFF1ED760), YT_MUSIC("YT Music", 0xFFFF0033), YOUTUBE("YouTube", 0xFFFF0000),
    DEEZER("Deezer", 0xFFA238FF), UNKNOWN("Link", 0xFF777777)
}

private fun detectSource(url: String): LinkSource {
    val u = url.lowercase()
    return when {
        "spotify" in u -> LinkSource.SPOTIFY
        "music.youtube" in u -> LinkSource.YT_MUSIC
        "youtu" in u -> LinkSource.YOUTUBE
        "deezer" in u -> LinkSource.DEEZER
        else -> LinkSource.UNKNOWN
    }
}

/** Import a playlist from a link: paste, auto-detect the service, progress and result. */
@Composable
fun ImportPlaylistScreen(
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onImport: (String, (Boolean, String) -> Unit) -> Unit
) {
    val p = LocalYuriPalette.current
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val source = detectSource(url)

    FullScreen(onDismiss = { if (!isImporting) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(p.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                IconButton(onClick = onDismiss, enabled = !isImporting) {
                    Icon(Icons.Default.Close, "Close", tint = p.ink)
                }
                Text("Import playlist", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("Bring your music over", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Paste a playlist or album link. Songs are matched on YouTube Music (up to 8,000).",
                color = p.muted, fontSize = 14.sp
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(LinkSource.SPOTIFY, LinkSource.YT_MUSIC, LinkSource.YOUTUBE, LinkSource.DEEZER).forEach { s ->
                    val active = s == source
                    Text(
                        s.label,
                        color = if (active) Color.Black else p.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) Color(s.color) else p.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            // Link field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.surface)
                    .border(1.dp, if (source != LinkSource.UNKNOWN) Color(source.color) else p.border, RoundedCornerShape(10.dp))
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Link, null, tint = if (source != LinkSource.UNKNOWN) Color(source.color) else p.muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                    if (url.isEmpty()) Text("https://open.spotify.com/playlist/…", color = p.muted, fontSize = 14.sp)
                    BasicTextField(
                        value = url,
                        onValueChange = { url = it; result = null },
                        singleLine = true,
                        enabled = !isImporting,
                        textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.accent),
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
                            .clickable { clipboard.getText()?.text?.trim()?.let { url = it; result = null } }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                } else if (!isImporting) {
                    IconButton(onClick = { url = ""; result = null }) {
                        Icon(Icons.Default.Close, "Clear", tint = p.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            when {
                isImporting -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Importing from ${source.label}…", color = p.ink, fontWeight = FontWeight.SemiBold)
                        Text("Matching songs on YouTube Music. Big playlists take a while.", color = p.muted, fontSize = 12.sp)
                    }
                }
                result != null -> {
                    val (ok, msg) = result!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (ok) p.accent.copy(alpha = 0.15f) else p.alertRed.copy(alpha = 0.15f))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline, null, tint = if (ok) p.accent else p.alertRed)
                        Spacer(Modifier.width(10.dp))
                        Text(msg, color = p.ink, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            val canImport = url.isNotBlank() && !isImporting
            Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
                if (result?.first == true) {
                    PillButton("Done", filled = true, onClick = onDismiss)
                } else {
                    PillButton(
                        if (isImporting) "Importing…" else "Import",
                        filled = canImport,
                        onClick = {
                            if (canImport) onImport(url.trim()) { ok, msg -> result = ok to msg }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PillButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Text(
        text = label,
        color = if (filled) p.onAccent else p.ink,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (filled) Modifier.background(p.accent)
                else Modifier.border(1.dp, p.muted, RoundedCornerShape(50))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 30.dp, vertical = 13.dp)
    )
}
