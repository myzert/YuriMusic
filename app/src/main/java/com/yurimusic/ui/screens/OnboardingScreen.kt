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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.data.api.YouTubeMusicClient
import com.yurimusic.data.model.OnboardingCatalog
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.ui.theme.LocalYuriPalette
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay

/** Spotify-style genre tiles: name to colour. */
private val GenreColors = listOf(
    0xFFE13300, 0xFF8D67AB, 0xFF1E3264, 0xFF608108, 0xFFE8115B, 0xFF148A08,
    0xFF503750, 0xFF477D95, 0xFFDC148C, 0xFFBA5D07, 0xFF7D4B32, 0xFF0D73EC,
    0xFF27856A, 0xFFAF2896
)

private val ExtraGenres = listOf("Anime", "K-Pop", "Pop", "Hip-Hop", "Acoustic", "Jazz")

/**
 * Same artist = same channel id. Many artists share a display name ("Lisa"), so the
 * name is only used when one of them has no channel id.
 */
private fun sameArtist(a: YuriArtist, b: YuriArtist): Boolean {
    val ia = a.browseId?.takeIf { it.isNotBlank() }
    val ib = b.browseId?.takeIf { it.isNotBlank() }
    return if (ia != null && ib != null) ia == ib else a.name.equals(b.name, ignoreCase = true)
}

private fun artistKey(a: YuriArtist): String = a.browseId?.takeIf { it.isNotBlank() } ?: ("n:" + a.name.lowercase())

/**
 * First-run setup, Spotify style:
 *  1. "Choose artists you like": real artist channels with photos, live search.
 *  2. "What do you like to listen to?": colour genre tiles.
 */
@Composable
fun OnboardingScreen(
    initialChannels: List<YuriArtist> = emptyList(),
    initialArtists: List<String> = emptyList(),
    initialGenres: List<String> = emptyList(),
    onFinish: (channels: List<YuriArtist>, artists: List<String>, genres: List<String>) -> Unit
) {
    val p = LocalYuriPalette.current
    var step by remember { mutableStateOf(0) }

    // Selected artists are real channels (browseId + photo), not just names
    val selected = remember { mutableStateListOf<YuriArtist>().apply { addAll(initialChannels) } }
    var genres by remember {
        mutableStateOf(initialGenres.toSet())
    }

    // Starter grid: resolve each suggested name to its real YouTube Music channel (photo)
    val starterNames = remember { (initialArtists + OnboardingCatalog.starterArtists).distinct() }
    val starters = remember { mutableStateListOf<YuriArtist>() }
    var startersLoading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        val resolved = kotlinx.coroutines.coroutineScope {
            starterNames.map { name ->
                async { runCatching { YouTubeMusicClient.findBestArtistMatch(name) }.getOrNull() }
            }.awaitAll()
        }
        starters.clear()
        starters.addAll(resolved.filterNotNull().distinctBy { artistKey(it) })
        startersLoading = false
    }

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<YuriArtist>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList(); searching = false; return@LaunchedEffect
        }
        searching = true
        delay(350) // debounce while typing
        results = runCatching { YouTubeMusicClient.searchArtistChannels(q) }.getOrDefault(emptyList())
        searching = false
    }

    fun toggle(a: YuriArtist) {
        val i = selected.indexOfFirst { sameArtist(it, a) }
        if (i >= 0) selected.removeAt(i) else selected.add(a)
    }

    fun finish() {
        onFinish(selected.toList(), selected.map { it.name }, genres.toList())
    }

    BackHandler(enabled = step == 1) { step = 0 }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding_step"
        ) { s ->
            if (s == 0) {
                val showing = (if (query.trim().length >= 2) results else starters.toList())
                    .distinctBy { artistKey(it) }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "Skip",
                                    color = p.muted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { finish() }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Text(
                                "Choose artists you like.",
                                color = p.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                lineHeight = 34.sp
                            )
                            Spacer(Modifier.height(16.dp))
                            ArtistSearchBar(query, onChange = { query = it })
                            Spacer(Modifier.height(6.dp))
                        }
                    }

                    if ((startersLoading && query.isBlank()) || searching) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = p.accent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                            }
                        }
                    } else if (showing.isEmpty() && query.trim().length >= 2) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                "No artists found for \"${query.trim()}\"",
                                color = p.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(24.dp)
                            )
                        }
                    }

                    items(showing, key = { "a_" + artistKey(it) }) { artist ->
                        ArtistBubble(
                            artist = artist,
                            selected = selected.any { sameArtist(it, artist) },
                            onClick = { toggle(artist) }
                        )
                    }

                    // Picked artists that aren't in the current grid (e.g. picked from search)
                    val extra = selected.filter { a -> showing.none { sameArtist(it, a) } }
                    if (extra.isNotEmpty() && query.isBlank()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text("Your picks", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                        items(extra, key = { "x_" + artistKey(it) }) { artist ->
                            ArtistBubble(artist = artist, selected = true, onClick = { toggle(artist) })
                        }
                    }
                }
            } else {
                GenreStep(
                    selected = genres,
                    onToggle = { g -> genres = if (g in genres) genres - g else genres + g },
                    onAdd = { g -> genres = genres + g },
                    onBack = { step = 0 }
                )
            }
        }

        // Bottom action, fading gradient behind it like Spotify
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Transparent, p.background.copy(alpha = 0.95f), p.background)
                    )
                )
                .navigationBarsPadding()
                .padding(top = 28.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val enabled = if (step == 0) selected.isNotEmpty() else true
            val label = when {
                step == 1 -> "Done"
                selected.isEmpty() -> "Pick at least 1 artist"
                else -> "Next  •  ${selected.size} selected"
            }
            Text(
                text = label,
                color = if (enabled) p.onAccent else p.muted,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (enabled) p.accent else p.surfaceElevated)
                    .clickable(enabled = enabled) { if (step == 0) step = 1 else finish() }
                    .padding(horizontal = 32.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun ArtistSearchBar(value: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = Color(0xFF121212), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Search artists", color = Color(0xFF6A6A6A), fontSize = 15.sp)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Color(0xFF121212), fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(Color(0xFF121212)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onChange("") }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, "Clear", tint = Color(0xFF121212), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ArtistBubble(artist: YuriArtist, selected: Boolean, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    val scale by animateFloatAsState(if (selected) 0.92f else 1f, label = "bubble")
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer { scaleX = scale; scaleY = scale }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(p.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(artist.name.take(1).uppercase(), color = p.muted, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                AsyncImage(
                    model = artist.thumbnailUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (selected) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                        .border(2.dp, p.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, "Selected", tint = p.onAccent, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = artist.name,
            color = p.ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GenreStep(
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onAdd: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalYuriPalette.current
    val all = remember(selected) {
        (OnboardingCatalog.starterGenres + ExtraGenres + selected).distinct()
    }
    var custom by remember { mutableStateOf("") }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = p.ink)
                }
                Text(
                    "What do you like to listen to?",
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp
                )
                Spacer(Modifier.height(6.dp))
                Text("Pick a few, it helps your Home feed.", color = p.muted, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
            }
        }
        items(all, key = { it }) { genre ->
            val isOn = genre in selected
            val color = Color(GenreColors[(genre.hashCode() and 0x7fffffff) % GenreColors.size])
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color)
                    .then(if (isOn) Modifier.border(3.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier)
                    .clickable { onToggle(genre) }
                    .padding(12.dp)
            ) {
                Text(genre, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.align(Alignment.TopStart))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isOn) Color.White else Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isOn) Icons.Default.Check else Icons.Default.Add,
                        null,
                        tint = if (isOn) color else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surface)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    if (custom.isEmpty()) Text("Add another genre…", color = p.muted, fontSize = 14.sp)
                    BasicTextField(
                        value = custom,
                        onValueChange = { custom = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            custom.trim().takeIf { it.isNotEmpty() }?.let(onAdd); custom = ""
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                IconButton(onClick = { custom.trim().takeIf { it.isNotEmpty() }?.let(onAdd); custom = "" }) {
                    Icon(Icons.Default.Add, "Add genre", tint = p.accent)
                }
            }
        }
    }
}
