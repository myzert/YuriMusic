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

package com.yurimusic.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter2
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Phone-specific helpers: output device picker ("Connect"), background-playback
 * battery exemption (important on vivo / OriginOS, Xiaomi, Oppo…), and system EQ.
 */
object DeviceSupport {

    val isVivo: Boolean
        get() = Build.MANUFACTURER.equals("vivo", ignoreCase = true) ||
            Build.BRAND.equals("vivo", ignoreCase = true) ||
            Build.BRAND.equals("iqoo", ignoreCase = true)

    /** An output the in-app device picker can offer. [device] null = "This phone" (default route). */
    data class OutputDevice(val id: Int, val name: String, val kind: Kind, val device: AudioDeviceInfo?) {
        enum class Kind { PHONE, BLUETOOTH, WIRED, USB, OTHER }
    }

    /** Output the user picked in the app, or null for Android's automatic choice. */
    @Volatile
    var selectedOutputId: Int? = null
        private set

    @Volatile
    private var selectedOutputDevice: AudioDeviceInfo? = null

    /** Outputs we can play to right now: this phone + connected Bluetooth / wired / USB audio. */
    fun availableOutputs(context: Context): List<OutputDevice> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val outs = am?.let { runCatching { it.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }.getOrNull() }
            .orEmpty()
        val speakerDevice = outs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        val externalList = mutableListOf<OutputDevice>()
        val seen = HashSet<String>()
        for (d in outs) {
            val kind = when (d.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> OutputDevice.Kind.BLUETOOTH
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> OutputDevice.Kind.WIRED
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE -> OutputDevice.Kind.USB
                else -> continue // speaker, earpiece, telephony, bus… are covered by "This phone"
            }
            val raw = d.productName?.toString().orEmpty()
            val name = when {
                raw.isNotBlank() && raw != Build.MODEL -> raw
                kind == OutputDevice.Kind.WIRED -> "Wired headphones"
                kind == OutputDevice.Kind.USB -> "USB audio"
                else -> "Bluetooth device"
            }
            // Bluetooth devices often appear twice (A2DP + BLE): keep one entry per name/kind
            if (seen.add("$kind/$name")) externalList += OutputDevice(d.id, name, kind, d)
        }
        // Only pass builtinSpeaker explicitly when external outputs exist; otherwise use system default (null)
        val phoneDevice = if (externalList.isNotEmpty()) speakerDevice else null
        val list = listOf(OutputDevice(-1, "This phone", OutputDevice.Kind.PHONE, phoneDevice)) + externalList
        // Forget a choice whose device was disconnected (or revert to auto when no external outputs remain)
        val sel = selectedOutputId
        if (sel != null && (sel != -1 && list.none { it.id == sel } || sel == -1 && externalList.isEmpty())) {
            selectedOutputId = null
            selectedOutputDevice = null
            com.yurimusic.player.YuriMediaService.sharedPlayer?.let { player ->
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runCatching { player.setPreferredAudioDevice(null) }
                }
            }
        }
        return list
    }

    /**
     * Send our audio to [output] (Spotify-style "Connect"). Uses ExoPlayer's preferred audio
     * device, so only YuriMusic is rerouted; remembers selection even before playback starts.
     */
    fun selectOutput(output: OutputDevice) {
        selectedOutputId = if (output.id == -1 && output.device == null) null else output.id
        selectedOutputDevice = output.device
        val player = com.yurimusic.player.YuriMediaService.sharedPlayer ?: return
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching { player.setPreferredAudioDevice(output.device) }
        }
    }

    /** Apply any output selected before the ExoPlayer instance was created (e.g. from Settings). */
    fun applyPreferredOutput(player: androidx.media3.exoplayer.ExoPlayer) {
        val dev = selectedOutputDevice ?: return
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching { player.setPreferredAudioDevice(dev) }
        }
    }

    /** Name of the device audio is going to right now, e.g. "This phone" or "Galaxy Buds". */
    fun currentOutputName(context: Context): String {
        selectedOutputId?.let { id ->
            availableOutputs(context).firstOrNull { it.id == id }?.let { return it.name }
        }
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "This phone"
        val outs = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }
            .getOrDefault(emptyList())
        val preferred = listOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET
        )
        for (type in preferred) {
            outs.firstOrNull { it.type == type }?.let { dev ->
                val name = dev.productName?.toString().orEmpty()
                return when {
                    name.isNotBlank() && name != Build.MODEL -> name
                    type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        type == AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headphones"
                    else -> "Bluetooth device"
                }
            }
        }
        return "This phone"
    }

    /**
     * Opens the system "play on…" output switcher (Bluetooth, speakers, Cast…).
     * Android 14+: MediaRouter2 switcher. Android 11–13: Settings media-output panel.
     * Fallback (some vivo builds hide the panel): Bluetooth settings.
     */
    @SuppressLint("NewApi")
    fun openOutputSwitcher(context: Context) {
        if (Build.VERSION.SDK_INT >= 34) {
            val shown = runCatching { MediaRouter2.getInstance(context).showSystemOutputSwitcher() }
                .getOrDefault(false)
            if (shown) return
        }
        val panel = Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
            .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(panel) }.isSuccess) return
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isBackgroundPlaybackAllowed(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Ask Android to stop killing playback in the background (battery optimisation exemption). */
    @SuppressLint("BatteryLife")
    fun requestBackgroundPlayback(context: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(direct) }.isSuccess) return
        openAppDetails(context)
    }

    fun openAppDetails(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** Opens the phone's own equalizer (vivo, Samsung, Dolby…) for our audio session. */
    fun openSystemEqualizer(context: Context, audioSessionId: Int?): Boolean {
        val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
            .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (audioSessionId != null && audioSessionId != 0) {
            intent.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun appVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    }.getOrDefault("?")
}
