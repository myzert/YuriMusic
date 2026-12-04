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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.yurimusic.data.api.YouTubeMusicClient
import com.yurimusic.data.model.OnboardingCatalog
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.components.GreenYuriMangaBackground
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors
import kotlinx.coroutines.launch

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialChannels: List<YuriArtist> = emptyList(),
    initialArtists: List<String> = emptyList(),
    initialGenres: List<String> = emptyList(),
    onFinish: (channels: List<YuriArtist>, artists: List<String>, genres: List<String>) -> Unit
) {
    val p = LocalYuriPalette.current
    val scope = rememberCoroutineScope()

    var selectedChannels by remember { mutableStateOf(initialChannels) }
    var availableArtists by remember {
        mutableStateOf((OnboardingCatalog.starterArtists + initialArtists).distinct())
    }
    var availableGenres by remember {
        mutableStateOf((OnboardingCatalog.starterGenres + initialGenres).distinct())
    }
    var selectedArtists by remember {
        mutableStateOf(
            if (initialArtists.isNotEmpty()) initialArtists.toSet()
            else if (initialChannels.isNotEmpty()) initialChannels.map { it.name }.toSet()
            else setOf("Ado", "Kessoku Band", "Asian Kung-Fu Generation")
        )
    }
    var selectedGenres by remember {
        mutableStateOf(
            if (initialGenres.isNotEmpty()) initialGenres.toSet()
            else setOf("J-Rock", "Indie Rock")
        )
    }

    var channelQuery by remember { mutableStateOf("") }
    var channelResults by remember { mutableStateOf<List<YuriArtist>>(emptyList()) }
    var isSearchingChannels by remember { mutableStateOf(false) }
    var customGenreInput by remember { mutableStateOf("") }

    fun searchRealChannels() {
        val q = channelQuery.trim()
        if (q.isBlank()) return
        scope.launch {
            isSearchingChannels = true
            channelResults = YouTubeMusicClient.searchArtistChannels(q)
            isSearchingChannels = false
        }
    }

    fun toggleChannel(channel: YuriArtist) {
        val exists = selectedChannels.any {
            (!channel.browseId.isNullOrBlank() && it.browseId == channel.browseId) ||
                it.name.equals(channel.name, ignoreCase = true)
        }
        selectedChannels = if (exists) {
            selectedChannels.filterNot {
                (!channel.browseId.isNullOrBlank() && it.browseId == channel.browseId) ||
                    it.name.equals(channel.name, ignoreCase = true)
            }
        } else {
            listOf(channel) + selectedChannels
        }
        if (channel.name !in availableArtists) {
            availableArtists = listOf(channel.name) + availableArtists
        }
        selectedArtists = if (exists) selectedArtists - channel.name else selectedArtists + channel.name
    }

    fun addCustomGenre() {
        val clean = customGenreInput.trim()
        if (clean.isNotBlank()) {
            if (clean !in availableGenres) availableGenres = listOf(clean) + availableGenres
            selectedGenres = selectedGenres + clean
            customGenreInput = ""
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GreenYuriMangaBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalistSticker(text = "YURIMUSIC // CHANNELS")
                Text(
                    text = "SKIP",
                    color = p.muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        onFinish(selectedChannels, selectedArtists.toList(), selectedGenres.toList())
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Favorite Channels",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp
            )
            Text(
                text = "Search & pick real YouTube Music artist channels + genres.",
                color = p.muted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "1. SEARCH REAL ARTIST CHANNELS",
                    color = p.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                CustomTagInputRow(
                    value = channelQuery,
                    placeholder = "Search official channel (e.g. Ado, Eve)...",
                    actionLabel = "FIND",
                    isSearch = true,
                    onValueChange = { channelQuery = it },
                    onAction = ::searchRealChannels
                )

                if (isSearchingChannels) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = p.accent, modifier = Modifier.size(24.dp))
                    }
                } else if (channelResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        channelResults.take(5).forEach { ch ->
                            val isPicked = selectedChannels.any {
                                (!ch.browseId.isNullOrBlank() && it.browseId == ch.browseId) ||
                                    it.name.equals(ch.name, ignoreCase = true)
                            }
                            BrutalistBox(
                                backgroundColor = if (isPicked) p.surfaceElevated else p.surface,
                                borderColor = if (isPicked) p.accent else p.border.copy(alpha = 0.5f),
                                shadowOffset = 2.dp,
                                onClick = { toggleChannel(ch) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = ch.thumbnailUrl,
                                        contentDescription = ch.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, p.accent, CircleShape)
                                            .background(YuriColors.PureBlack)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            BrutalistSticker(
                                                text = "CHANNEL",
                                                modifier = Modifier.padding(end = 6.dp)
                                            )
                                            Text(
                                                text = ch.name,
                                                color = p.ink,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = ch.subtitle,
                                            color = p.muted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isPicked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = p.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedChannels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "SAVED CHANNELS (${selectedChannels.size})",
                        color = p.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedChannels.forEach { ch ->
                            BrutalistChip(
                                label = "✓ ${ch.name}",
                                selected = true,
                                onClick = { toggleChannel(ch) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "QUICK PICKS (${selectedArtists.size} SELECTED)",
                    color = p.muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableArtists.forEach { artist ->
                        val isSelected = artist in selectedArtists
                        BrutalistChip(
                            label = artist,
                            selected = isSelected,
                            onClick = {
                                selectedArtists = if (isSelected) {
                                    selectedArtists - artist
                                } else {
                                    selectedArtists + artist
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "2. GENRES & VIBES (${selectedGenres.size} SELECTED)",
                    color = p.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                CustomTagInputRow(
                    value = customGenreInput,
                    placeholder = "Type custom genre (e.g. Math Rock, Phonk)...",
                    actionLabel = "ADD",
                    isSearch = false,
                    onValueChange = { customGenreInput = it },
                    onAction = ::addCustomGenre
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableGenres.forEach { genre ->
                        val isSelected = genre in selectedGenres
                        BrutalistChip(
                            label = genre,
                            selected = isSelected,
                            onClick = {
                                selectedGenres = if (isSelected) {
                                    selectedGenres - genre
                                } else {
                                    selectedGenres + genre
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            BrutalistBox(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = p.accent,
                borderColor = YuriColors.PureBlack,
                shadowColor = p.shadow,
                shadowOffset = 4.dp,
                cornerRadius = 8.dp,
                onClick = {
                    onFinish(selectedChannels, selectedArtists.toList(), selectedGenres.toList())
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SAVE & OPEN FOR YOU",
                        color = p.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomTagInputRow(
    value: String,
    placeholder: String,
    actionLabel: String,
    isSearch: Boolean,
    onValueChange: (String) -> Unit,
    onAction: () -> Unit
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(p.surface)
                .border(1.8.dp, p.border, RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = p.muted,
                    fontSize = 12.sp
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(
                    imeAction = if (isSearch) ImeAction.Search else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { onAction() },
                    onDone = { onAction() }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(p.accent)
                .border(1.8.dp, YuriColors.PureBlack, RoundedCornerShape(6.dp))
                .clickable { onAction() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isSearch) Icons.Default.Search else Icons.Default.Add,
                    contentDescription = actionLabel,
                    tint = p.onAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = actionLabel,
                    color = p.onAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
    }
}
