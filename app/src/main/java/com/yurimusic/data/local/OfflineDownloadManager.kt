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

package com.yurimusic.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.yurimusic.data.api.PlaylistImporterAndLyrics
import com.yurimusic.data.api.YouTubeMusicClient
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.DownloadedTrackEntry
import com.yurimusic.data.model.LyricLine
import com.yurimusic.data.model.YuriTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Manages offline audio downloads & optional cached lyrics stored inside app-private files.
 */
class OfflineDownloadManager(
    private val context: Context,
    private val store: LocalLibraryStore
) {
    private val audioDir = File(context.filesDir, "offline_audio").apply { mkdirs() }
    private val lyricsDir = File(context.filesDir, "offline_lyrics").apply { mkdirs() }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _downloads = MutableStateFlow(loadVerifiedDownloads())
    val downloads: StateFlow<List<DownloadedTrackEntry>> = _downloads.asStateFlow()

    /** Map of trackId -> progress fraction (0f..1f, or -1f when indeterminate). */
    private val _activeProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeProgress: StateFlow<Map<String, Float>> = _activeProgress.asStateFlow()

    private fun loadVerifiedDownloads(): List<DownloadedTrackEntry> {
        val valid = store.getDownloadedTracks().filter { entry ->
            val f = File(entry.filePath)
            f.exists() && f.length() > 0L
        }
        if (valid.size != store.getDownloadedTracks().size) {
            store.saveDownloadedTracks(valid)
        }
        return valid
    }

    fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun getOfflineFile(trackId: String): File? {
        val entry = _downloads.value.firstOrNull { it.track.id == trackId } ?: return null
        val file = File(entry.filePath)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun getOfflineUri(trackId: String): Uri? = getOfflineFile(trackId)?.let { Uri.fromFile(it) }

    fun totalStorageBytes(): Long = _downloads.value.sumOf {
        val f = File(it.filePath)
        if (f.exists()) f.length() else it.fileSizeBytes
    }

    suspend fun downloadTrack(
        track: YuriTrack,
        quality: AudioQuality,
        wifiOnly: Boolean,
        saveLyrics: Boolean
    ): Result<DownloadedTrackEntry> = withContext(Dispatchers.IO) {
        if (track.id in _activeProgress.value) {
            return@withContext Result.failure(IllegalStateException("Lagu ini sedang diunduh."))
        }
        if (wifiOnly && !isWifiConnected()) {
            return@withContext Result.failure(IllegalStateException("Mode Wi-Fi Only aktif. Hubungkan ke Wi-Fi terlebih dahulu."))
        }
        val existing = getOfflineFile(track.id)
        if (existing != null) {
            val existingEntry = _downloads.value.first { it.track.id == track.id }
            return@withContext Result.success(existingEntry)
        }

        setProgress(track.id, -1f)
        val safeName = safeFileKey(track.id)
        val tmpFile = File(audioDir, "$safeName.part")
        val targetFile = File(audioDir, "$safeName.audio")

        try {
            val streams = YouTubeMusicClient.resolveStreams(
                videoId = track.id,
                audioQuality = quality,
                preferSubtitles = false
            ) ?: return@withContext Result.failure(IllegalStateException("Stream audio tidak ditemukan untuk lagu ini."))
            val streamUrl = streams.audioUrl ?: streams.videoUrl
            if (streamUrl.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("Stream audio tidak ditemukan untuk lagu ini."))
            }

            val req = Request.Builder().url(streamUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Gagal mengunduh (HTTP ${resp.code})."))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Response kosong."))
                val total = body.contentLength()
                var downloaded = 0L
                val buf = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        while (true) {
                            ensureActive()
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                setProgress(track.id, (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }

            if (saveLyrics) {
                runCatching {
                    val upNext = YouTubeMusicClient.getUpNextQueue(track.id, track.playlistId)
                    val (lrc, plain) = PlaylistImporterAndLyrics.getSyncedLyrics(
                        title = track.title,
                        artist = track.artist,
                        lyricsBrowseId = upNext.lyricsBrowseId
                    )
                    if (lrc.isNotEmpty() || !plain.isNullOrBlank()) {
                        saveOfflineLyrics(track.id, lrc, plain)
                    }
                }
            }

            val finalTrack = if (streams.durationMs > 0L && track.durationSeconds <= 0L) {
                track.copy(durationSeconds = streams.durationMs / 1000L)
            } else track

            val entry = DownloadedTrackEntry(
                track = finalTrack,
                filePath = targetFile.absolutePath,
                fileSizeBytes = targetFile.length(),
                downloadedAt = System.currentTimeMillis(),
                quality = quality
            )
            val updated = listOf(entry) + _downloads.value.filterNot { it.track.id == track.id }
            store.saveDownloadedTracks(updated)
            _downloads.value = updated
            Result.success(entry)
        } catch (t: Throwable) {
            runCatching { tmpFile.delete() }
            Result.failure(t)
        } finally {
            setProgress(track.id, null)
        }
    }

    fun removeDownload(trackId: String) {
        val current = _downloads.value
        current.firstOrNull { it.track.id == trackId }?.let { entry ->
            runCatching { File(entry.filePath).delete() }
        }
        runCatching { File(lyricsDir, "${safeFileKey(trackId)}.json").delete() }
        val updated = current.filterNot { it.track.id == trackId }
        store.saveDownloadedTracks(updated)
        _downloads.value = updated
    }

    fun clearAllDownloads() {
        audioDir.listFiles()?.forEach { runCatching { it.delete() } }
        lyricsDir.listFiles()?.forEach { runCatching { it.delete() } }
        store.saveDownloadedTracks(emptyList())
        _downloads.value = emptyList()
    }

    fun getOfflineLyrics(trackId: String): Pair<List<LyricLine>, String?>? {
        val file = File(lyricsDir, "${safeFileKey(trackId)}.json")
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            val arr = obj.optJSONArray("synced")
            val synced = if (arr != null) {
                List(arr.length()) { i ->
                    val item = arr.getJSONObject(i)
                    LyricLine(item.optLong("t", 0L), item.optString("s", ""))
                }.filter { it.text.isNotBlank() }
            } else emptyList()
            val plain = obj.optString("plain").takeIf { it.isNotBlank() }
            if (synced.isEmpty() && plain == null) null else synced to plain
        }.getOrNull()
    }

    private fun saveOfflineLyrics(trackId: String, synced: List<LyricLine>, plain: String?) {
        val arr = JSONArray()
        synced.forEach { line ->
            arr.put(JSONObject().apply {
                put("t", line.timeMs)
                put("s", line.text)
            })
        }
        val obj = JSONObject().apply {
            put("synced", arr)
            put("plain", plain ?: "")
        }
        File(lyricsDir, "${safeFileKey(trackId)}.json").writeText(obj.toString())
    }

    private fun setProgress(trackId: String, value: Float?) {
        val map = _activeProgress.value.toMutableMap()
        if (value == null) map.remove(trackId) else map[trackId] = value
        _activeProgress.value = map
    }

    private fun safeFileKey(id: String): String =
        id.replace(Regex("[^A-Za-z0-9_-]"), "_").take(80).ifBlank { "track_${id.hashCode()}" }
}
