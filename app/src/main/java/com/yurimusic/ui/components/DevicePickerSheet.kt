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

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.util.DeviceSupport

/**
 * Spotify-style "Connect to a device" sheet, drawn by the app itself on a solid background.
 * Replaces the system output panel, which some skins (e.g. Infinix XOS) render almost
 * transparent over the player (GitHub issue #3).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicePickerSheet(
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    val am = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    var outputs by remember { mutableStateOf(DeviceSupport.availableOutputs(context)) }
    var selectedId by remember { mutableStateOf(DeviceSupport.selectedOutputId) }

    // Live list: headphones plugged in / Bluetooth connected while the sheet is open
    DisposableEffect(am) {
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) {
                outputs = DeviceSupport.availableOutputs(context)
                selectedId = DeviceSupport.selectedOutputId
            }

            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) {
                outputs = DeviceSupport.availableOutputs(context)
                selectedId = DeviceSupport.selectedOutputId
                onChanged()
            }
        }
        am?.registerAudioDeviceCallback(cb, null)
        onDispose { am?.unregisterAudioDeviceCallback(cb) }
    }

    // Which row is "current": the user's pick, else the device Android routes to automatically
    val autoName = remember(outputs, selectedId) { DeviceSupport.currentOutputName(context) }
    val currentId = selectedId ?: outputs.firstOrNull { it.name == autoName }?.id ?: -1
    val current = outputs.firstOrNull { it.id == currentId } ?: outputs.first()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.surface, // completely opaque dark/light surface, never see-through
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(p.muted.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.surface)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Connect to a device",
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, "Close", tint = p.muted)
                }
            }
            Spacer(Modifier.height(10.dp))

            // ---- Current device card ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceElevated)
                    .border(1.dp, p.border, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text("Current device", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(p.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(iconFor(current.kind), null, tint = p.accent, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(current.name, color = p.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Listening on this device", color = p.muted, fontSize = 12.sp)
                    }
                }
            }

            // ---- Volume ----
            if (am != null) {
                val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
                var vol by remember { mutableFloatStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, "Volume", tint = p.ink, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = vol,
                        onValueChange = {
                            vol = it
                            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0) }
                        },
                        valueRange = 0f..max.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = p.ink,
                            activeTrackColor = p.ink,
                            inactiveTrackColor = p.ink.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---- Other devices ----
            Spacer(Modifier.height(14.dp))
            Text("Select a device", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            outputs.forEach { out ->
                val selected = out.id == currentId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) p.accent.copy(alpha = 0.14f) else p.surfaceElevated)
                        .border(1.dp, if (selected) p.accent else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable {
                            DeviceSupport.selectOutput(out)
                            selectedId = DeviceSupport.selectedOutputId
                            onChanged()
                        }
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(iconFor(out.kind), null, tint = if (selected) p.accent else p.ink, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(
                        out.name,
                        color = if (selected) p.accent else p.ink,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) Icon(Icons.Default.Check, "Selected", tint = p.accent, modifier = Modifier.size(20.dp))
                }
            }

            // ---- Pair / system switcher ----
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PillButton("Pair Bluetooth", Icons.Default.Bluetooth, Modifier.weight(1f)) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                PillButton("System output", Icons.Default.Cast, Modifier.weight(1f)) {
                    onDismiss()
                    DeviceSupport.openOutputSwitcher(context)
                }
            }
        }
    }
}

@Composable
private fun PillButton(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalYuriPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(p.surfaceElevated)
            .border(1.dp, p.border, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = p.ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

private fun iconFor(kind: DeviceSupport.OutputDevice.Kind): ImageVector = when (kind) {
    DeviceSupport.OutputDevice.Kind.PHONE -> Icons.Default.PhoneAndroid
    DeviceSupport.OutputDevice.Kind.BLUETOOTH -> Icons.Default.Headphones
    DeviceSupport.OutputDevice.Kind.WIRED -> Icons.Default.Headphones
    DeviceSupport.OutputDevice.Kind.USB -> Icons.Default.Usb
    DeviceSupport.OutputDevice.Kind.OTHER -> Icons.Default.Speaker
}
