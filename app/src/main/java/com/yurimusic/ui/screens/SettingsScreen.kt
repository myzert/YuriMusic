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

import android.content.ComponentName
import android.content.pm.PackageManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.DevicePickerSheet
import com.yurimusic.ui.theme.AccentColorPresets
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.util.DeviceSupport

/** All toggles/values shown on the Settings screen. */
data class SettingsState(
    val isMangaLight: Boolean,
    val accentColorArgb: Long,
    val useStaticCover: Boolean,
    val artworkBackground: Boolean,
    val showDailyMix: Boolean,
    val audioQuality: AudioQuality,
    val videoQuality: VideoQuality,
    val isAutoplay: Boolean,
    val skipSilence: Boolean,
    val pauseOnDisconnect: Boolean,
    val pauseForOtherApps: Boolean,
    val keepScreenOn: Boolean,
    val phoneEffects: Boolean = true,
    val enableMusicVideos: Boolean = false,
    val enableGeneralYtVideo: Boolean = false,
    val autoVideoForMv: Boolean = true,
    val separateVideoHistory: Boolean = true,
    val autoResumeOnLaunch: Boolean = false,
    val updateState: com.yurimusic.update.UpdateState = com.yurimusic.update.UpdateState.Idle,
    val autoCheckUpdates: Boolean = true,
    val updateNotifications: Boolean = true
)

class SettingsActions(
    val onBack: () -> Unit,
    val onSetMangaLight: (Boolean) -> Unit,
    val onSetAccentColor: (Long) -> Unit,
    val onSetStaticCover: (Boolean) -> Unit,
    val onSetArtworkBackground: (Boolean) -> Unit,
    val onSetShowDailyMix: (Boolean) -> Unit,
    val onEditTaste: () -> Unit,
    val onSelectAudioQuality: (AudioQuality) -> Unit,
    val onSelectVideoQuality: (VideoQuality) -> Unit,
    val onToggleAutoplay: () -> Unit,
    val onSetSkipSilence: (Boolean) -> Unit,
    val onSetPauseOnDisconnect: (Boolean) -> Unit,
    val onSetPauseForOtherApps: (Boolean) -> Unit,
    val onSetKeepScreenOn: (Boolean) -> Unit,
    val onClearSearchHistory: () -> Unit,
    val onClearListeningHistory: () -> Unit,
    val audioSessionId: () -> Int?,
    val onSetPhoneEffects: (Boolean) -> Unit = {},
    val onSetEnableMusicVideos: (Boolean) -> Unit = {},
    val onSetEnableGeneralYtVideo: (Boolean) -> Unit = {},
    val onSetAutoVideoForMv: (Boolean) -> Unit = {},
    val onSetSeparateVideoHistory: (Boolean) -> Unit = {},
    val onSetAutoResumeOnLaunch: (Boolean) -> Unit = {},
    val onClearVideoHistory: () -> Unit = {},
    val onCheckForUpdates: () -> Unit = {},
    val onOpenUpdate: () -> Unit = {},
    val onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    val onSetUpdateNotifications: (Boolean) -> Unit = {}
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(state: SettingsState, actions: SettingsActions) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    var hexInput by remember(state.accentColorArgb) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and state.accentColorArgb.toInt())))
    }
    var toast by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    // Re-check things the user may have changed in system settings when we come back
    var bgAllowed by remember { mutableStateOf(DeviceSupport.isBackgroundPlaybackAllowed(context)) }
    var outputName by remember { mutableStateOf(DeviceSupport.currentOutputName(context)) }
    var showDevicePicker by remember { mutableStateOf(false) }

    if (showDevicePicker) {
        DevicePickerSheet(
            onDismiss = {
                showDevicePicker = false
                outputName = DeviceSupport.currentOutputName(context)
            },
            onChanged = {
                outputName = DeviceSupport.currentOutputName(context)
            }
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                bgAllowed = DeviceSupport.isBackgroundPlaybackAllowed(context)
                outputName = DeviceSupport.currentOutputName(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    fun switchLauncherIcon(aliasSuffix: String, label: String) {
        toast = try {
            val pm = context.packageManager
            val pkg = context.packageName
            listOf(".LauncherDefault", ".LauncherGreen", ".LauncherRound").forEach { alias ->
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, "$pkg$alias"),
                    if (alias == aliasSuffix) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            "App icon changed to $label"
        } catch (_: Exception) {
            "This launcher doesn't support icon switching"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = actions.onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = p.ink)
                }
                Text("Settings", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            }
            toast?.let {
                Text(
                    text = it,
                    color = p.onAccent,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.accent)
                        .clickable { toast = null }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // ---------------- Devices & phone ----------------
        item { Header("Devices") }
        item {
            NavRow(
                icon = Icons.Default.Speaker,
                title = "Connect to a device",
                subtitle = "Listening on: $outputName",
                onClick = { showDevicePicker = true }
            )
        }
        item {
            NavRow(
                icon = Icons.Default.BatteryChargingFull,
                title = "Background playback",
                subtitle = when {
                    bgAllowed -> "Allowed — music keeps playing with the screen off"
                    DeviceSupport.isVivo -> "Recommended on vivo: stop the system from killing music"
                    else -> "Allow so the system doesn't stop music in the background"
                },
                trailing = if (bgAllowed) "On" else null,
                onClick = {
                    if (bgAllowed) DeviceSupport.openAppDetails(context)
                    else DeviceSupport.requestBackgroundPlayback(context)
                }
            )
        }
        item {
            SwitchRow(
                title = if (DeviceSupport.isVivo) "Use vivo DeepField" else "Use phone sound effects",
                subtitle = if (DeviceSupport.isVivo) "Let DeepField (Panoramic Surround, Clear Voice…) process YuriMusic, like Spotify"
                else "Let Dolby / Dirac / built-in effects process YuriMusic",
                checked = state.phoneEffects,
                onChange = actions.onSetPhoneEffects
            )
        }
        item {
            NavRow(
                icon = Icons.Default.Equalizer,
                title = if (DeviceSupport.isVivo) "DeepField settings" else "Phone sound effects",
                subtitle = if (DeviceSupport.isVivo) "Pick a DeepField mode for YuriMusic"
                else "Open the system equalizer / sound effects",
                onClick = {
                    if (!DeviceSupport.openSystemEqualizer(context, actions.audioSessionId())) {
                        toast = if (DeviceSupport.isVivo)
                            "Open Settings → Sound & vibration → Audio effects (DeepField) on your phone"
                        else "No system equalizer on this phone — use the in-player Equalizer"
                    }
                }
            )
        }

        // ---------------- Music & Video ----------------
        item { Header("Video & Media") }
        item {
            SwitchRow(
                "Show Music Videos (MV)",
                "Enable MV shelves on Home, Music Videos search filter, and Song / Video switch in Player",
                state.enableMusicVideos,
                actions.onSetEnableMusicVideos
            )
        }
        item {
            SwitchRow(
                "General YouTube video search & URL",
                "Show YT Videos filter, Play Video URL button, and general YouTube video playback",
                state.enableGeneralYtVideo,
                actions.onSetEnableGeneralYtVideo
            )
        }
        if (state.enableMusicVideos || state.enableGeneralYtVideo) {
            item {
                SwitchRow(
                    "Auto-play Video for MVs",
                    "Open Music Videos in video mode automatically (off = audio-only by default)",
                    state.autoVideoForMv,
                    actions.onSetAutoVideoForMv
                )
            }
            item {
                SwitchRow(
                    "Separate video watch history",
                    "Keep watched videos out of your Music listening history & Home mix",
                    state.separateVideoHistory,
                    actions.onSetSeparateVideoHistory
                )
            }
        }

        // ---------------- Playback ----------------
        item { Header("Playback") }
        item {
            SwitchRow(
                "Auto-resume on app open",
                "Automatically start playing your last song when reopening YuriMusic (off = paused & ready)",
                state.autoResumeOnLaunch,
                actions.onSetAutoResumeOnLaunch
            )
        }
        item {
            SwitchRow("Autoplay", "Keep playing similar songs when your queue ends", state.isAutoplay) {
                actions.onToggleAutoplay()
            }
        }
        item {
            SwitchRow("Skip silence", "Trim silent gaps inside tracks", state.skipSilence, actions.onSetSkipSilence)
        }
        item {
            SwitchRow(
                "Pause when headphones disconnect",
                "Stop playback when wired or Bluetooth audio is unplugged",
                state.pauseOnDisconnect,
                actions.onSetPauseOnDisconnect
            )
        }
        item {
            SwitchRow(
                "Pause for other apps",
                "Pause during calls, videos or other music apps",
                state.pauseForOtherApps,
                actions.onSetPauseForOtherApps
            )
        }
        item {
            SwitchRow(
                "Keep screen on in player",
                "Handy for lyrics and karaoke",
                state.keepScreenOn,
                actions.onSetKeepScreenOn
            )
        }

        // ---------------- Quality ----------------
        item { Header("Audio quality") }
        item {
            ChipRow {
                AudioQuality.entries.forEach { q ->
                    BrutalistChip(q.label, state.audioQuality == q, { actions.onSelectAudioQuality(q) })
                }
            }
        }
        item { Header("Video quality") }
        item {
            ChipRow {
                VideoQuality.entries.forEach { q ->
                    BrutalistChip(q.label, state.videoQuality == q, { actions.onSelectVideoQuality(q) })
                }
            }
        }

        // ---------------- Display ----------------
        item { Header("Display") }
        item {
            SwitchRow("Light mode", "Manga-paper white theme", state.isMangaLight, actions.onSetMangaLight)
        }
        item {
            SwitchRow(
                "Show Daily Mix card",
                "The lime card on Home (✕ hides it for one day)",
                state.showDailyMix,
                actions.onSetShowDailyMix
            )
        }
        item {
            SwitchRow(
                "Colourful player background",
                "Tint the player with the colours of the cover art",
                state.artworkBackground,
                actions.onSetArtworkBackground
            )
        }
        item {
            SwitchRow(
                "Vinyl record in player",
                "Show a spinning record instead of the cover",
                !state.useStaticCover
            ) { actions.onSetStaticCover(!it) }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Accent colour", color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentColorPresets.presets.forEach { (name, argb) ->
                        val selected = state.accentColorArgb == argb
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(52.dp)
                                .clickable { actions.onSetAccentColor(argb) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(if (selected) 2.dp else 0.dp, p.ink, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Default.Check, name, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(name.substringBefore(" "), color = p.muted, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(p.surfaceElevated)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it },
                            singleLine = true,
                            textStyle = TextStyle(color = p.ink, fontSize = 14.sp),
                            cursorBrush = SolidColor(p.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Apply",
                        color = p.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.accent)
                            .clickable {
                                val clean = hexInput.trim().removePrefix("#")
                                val parsed = clean.toLongOrNull(16)
                                if (parsed != null && (clean.length == 6 || clean.length == 8)) {
                                    actions.onSetAccentColor(if (clean.length == 6) (0xFF000000L or parsed) else parsed)
                                } else {
                                    toast = "Use a hex colour like #A6FA04"
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("App icon", color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalistChip("Default", false, { switchLauncherIcon(".LauncherDefault", "Default") })
                    BrutalistChip("Manga", false, { switchLauncherIcon(".LauncherGreen", "Manga") })
                    BrutalistChip("Round", false, { switchLauncherIcon(".LauncherRound", "Round") })
                }
            }
        }

        // ---------------- Taste ----------------
        item { Header("Your taste") }
        item {
            NavRow(
                icon = Icons.Default.Favorite,
                title = "Favourite artists & genres",
                subtitle = "Tune Home recommendations",
                onClick = actions.onEditTaste
            )
        }

        // ---------------- Storage ----------------
        item { Header("Storage & privacy") }
        item {
            NavRow(Icons.Default.History, "Clear search history", "Remove recent searches") {
                confirm = "Clear all recent searches?" to {
                    actions.onClearSearchHistory()
                    toast = "Search history cleared"
                }
            }
        }
        item {
            NavRow(Icons.Default.DeleteOutline, "Clear listening history", "Reset Recently played music") {
                confirm = "Clear your listening history?" to {
                    actions.onClearListeningHistory()
                    toast = "Listening history cleared"
                }
            }
        }
        item {
            NavRow(Icons.Default.DeleteOutline, "Clear video watch history", "Reset Recently watched videos") {
                confirm = "Clear your video watch history?" to {
                    actions.onClearVideoHistory()
                    toast = "Video history cleared"
                }
            }
        }
        item {
            NavRow(Icons.Default.Image, "Clear image cache", "Free space used by cover art") {
                runCatching {
                    context.imageLoader.memoryCache?.clear()
                    context.imageLoader.diskCache?.clear()
                }
                toast = "Image cache cleared"
            }
        }

        // ---------------- Updates ----------------
        item { Header("Updates") }
        item {
            val us = state.updateState
            val lastCheck = com.yurimusic.update.UpdateManager.lastCheck(context)
            val lastText = if (lastCheck <= 0L) "Never checked"
            else "Last checked " + android.text.format.DateUtils.getRelativeTimeSpanString(
                lastCheck, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS
            )
            val (title, subtitle, badge) = when (us) {
                is com.yurimusic.update.UpdateState.Checking -> Triple("Checking for updates…", "Contacting GitHub", null)
                is com.yurimusic.update.UpdateState.UpToDate -> Triple("You're up to date", "Version ${DeviceSupport.appVersion(context)} • $lastText", null)
                is com.yurimusic.update.UpdateState.Available -> Triple("Update available: ${us.info.version}", "Tap to see what's new and install", "NEW")
                is com.yurimusic.update.UpdateState.Downloading -> Triple(
                    "Downloading ${us.info.version}…",
                    if (us.progress >= 0f) "${(us.progress * 100).toInt()}% downloaded" else "Downloading",
                    null
                )
                is com.yurimusic.update.UpdateState.Ready -> Triple("Update ${us.info.version} ready", "Tap to install", "INSTALL")
                is com.yurimusic.update.UpdateState.Error -> Triple("Check for updates", us.message, null)
                else -> Triple("Check for updates", "Version ${DeviceSupport.appVersion(context)} • $lastText", null)
            }
            val hasUpdate = us is com.yurimusic.update.UpdateState.Available ||
                us is com.yurimusic.update.UpdateState.Downloading || us is com.yurimusic.update.UpdateState.Ready
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = us !is com.yurimusic.update.UpdateState.Checking) {
                        if (hasUpdate) actions.onOpenUpdate() else actions.onCheckForUpdates()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (hasUpdate) p.accent else p.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (us is com.yurimusic.update.UpdateState.Checking) {
                        androidx.compose.material3.CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = if (hasUpdate) p.onAccent else p.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, color = if (us is com.yurimusic.update.UpdateState.Error) p.alertRed else p.muted, fontSize = 12.sp)
                }
                if (badge != null) {
                    Text(
                        badge,
                        color = p.onAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.accent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                } else if (us !is com.yurimusic.update.UpdateState.Checking) {
                    Text(
                        "Check",
                        color = p.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
        item {
            SwitchRow(
                title = "Check automatically",
                subtitle = "Look for a new version when the app opens",
                checked = state.autoCheckUpdates,
                onChange = actions.onSetAutoCheckUpdates
            )
        }
        item {
            SwitchRow(
                title = "Update notifications",
                subtitle = "Get a notification when a new version is out",
                checked = state.updateNotifications,
                onChange = actions.onSetUpdateNotifications
            )
        }
        item {
            NavRow(Icons.Default.NewReleases, "Release notes", "See every version on GitHub") {
                com.yurimusic.update.UpdateManager.openReleasePage(context)
            }
        }

        // ---------------- About ----------------
        item { Header("About") }
        item {
            NavRow(
                icon = Icons.Default.Info,
                title = "YuriMusic",
                subtitle = "Version ${DeviceSupport.appVersion(context)} • ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                onClick = { DeviceSupport.openAppDetails(context) }
            )
        }

        // ---------------- Credits ----------------
        item { Header("Credits") }
        item {
            NavRow(
                icon = Icons.Default.GraphicEq,
                title = "Equalizer314 by bearinmindcat",
                subtitle = "The parametric EQ engine (DynamicsProcessing). GPL-3.0. Thank you! ♥",
                onClick = { openLink(context, "https://github.com/bearinmindcat/Equalizer314") }
            )
        }
        item {
            NavRow(
                icon = Icons.Default.Code,
                title = "NewPipeExtractor",
                subtitle = "YouTube stream extraction by Team NewPipe. GPL-3.0",
                onClick = { openLink(context, "https://github.com/TeamNewPipe/NewPipeExtractor") }
            )
        }
    }

    confirm?.let { (question, action) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = p.surfaceElevated,
            title = { Text(question, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = { Text("This can't be undone.", color = p.muted) },
            confirmButton = {
                TextButton(onClick = { action(); confirm = null }) {
                    Text("Clear", color = p.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("Cancel", color = p.muted) }
            }
        )
    }
}

@Composable
private fun Header(text: String) {
    val p = LocalYuriPalette.current
    Text(
        text = text,
        color = p.ink,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 6.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = p.muted, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onAccent,
                checkedTrackColor = p.accent,
                uncheckedThumbColor = p.muted,
                uncheckedTrackColor = p.surfaceElevated,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: String? = null,
    onClick: () -> Unit
) {
    val p = LocalYuriPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = p.muted, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = p.muted, fontSize = 12.sp)
        }
        if (trailing != null) {
            Text(trailing, color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = p.muted)
    }
}

private fun openLink(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
