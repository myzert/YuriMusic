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
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.AudioNormalizerLevel
import com.yurimusic.data.model.DiscordOnlineStatus
import com.yurimusic.data.model.DownloadedTrackEntry
import com.yurimusic.data.model.LyricLine
import com.yurimusic.data.model.LyricsFontScale
import com.yurimusic.data.model.PlayerMode
import com.yurimusic.data.model.RepeatMode
import com.yurimusic.data.model.SavedPlaybackState
import com.yurimusic.data.model.SearchHistoryEntry
import com.yurimusic.data.model.SearchHistoryType
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import org.json.JSONArray
import org.json.JSONObject

class LocalLibraryStore(context: Context) {

    private val prefs = context.getSharedPreferences("yuri_music_store", Context.MODE_PRIVATE)

    fun isMangaLight(): Boolean = prefs.getBoolean(KEY_IS_MANGA_LIGHT, false)

    fun setMangaLight(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_MANGA_LIGHT, enabled).apply()
    }

    fun getAccentColorArgb(): Long = prefs.getLong(KEY_ACCENT_COLOR, 0xFFA6FA04L)

    fun setAccentColorArgb(argb: Long) {
        prefs.edit().putLong(KEY_ACCENT_COLOR, argb).apply()
    }

    /** Epoch-day on which the Home "Daily Mix" card was dismissed (-1 = never). */
    fun getDailyMixDismissedDay(): Long = prefs.getLong(KEY_DAILY_MIX_DISMISSED_DAY, -1L)

    fun setDailyMixDismissedDay(epochDay: Long) {
        prefs.edit().putLong(KEY_DAILY_MIX_DISMISSED_DAY, epochDay).apply()
    }

    fun isStaticCover(): Boolean = prefs.getBoolean(KEY_STATIC_COVER, true)

    fun setStaticCover(staticCover: Boolean) {
        prefs.edit().putBoolean(KEY_STATIC_COVER, staticCover).apply()
    }

    fun updatePlaylistMetadata(
        playlistId: String,
        title: String,
        thumbnailUrl: String,
        subtitle: String? = null
    ): List<YuriPlaylist> {
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) {
                pl.copy(
                    title = title.trim().ifBlank { pl.title },
                    subtitle = subtitle?.trim()?.ifBlank { "Playlist" } ?: pl.subtitle,
                    thumbnailUrl = thumbnailUrl.trim().ifBlank { pl.thumbnailUrl },
                    updatedAt = System.currentTimeMillis()
                )
            } else pl
        }
        savePlaylists(current)
        return current
    }

    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun saveOnboardingPreferences(artists: List<String>, genres: List<String>) {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .putString(KEY_SELECTED_ARTISTS, JSONArray(artists).toString())
            .putString(KEY_SELECTED_GENRES, JSONArray(genres).toString())
            .apply()
    }

    fun getSelectedArtists(): List<String> {
        val raw = prefs.getString(KEY_SELECTED_ARTISTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getSelectedGenres(): List<String> {
        val raw = prefs.getString(KEY_SELECTED_GENRES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getFollowedArtists(): List<YuriArtist> {
        val raw = prefs.getString(KEY_FOLLOWED_ARTISTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                YuriArtist(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    subtitle = obj.optString("subtitle"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    browseId = obj.optString("browseId").takeIf { it.isNotBlank() }
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveFollowedArtists(artists: List<YuriArtist>): List<YuriArtist> {
        val deduped = artists.distinctBy { it.browseId?.takeIf { id -> id.isNotBlank() } ?: it.name.lowercase() }
        val arr = JSONArray()
        deduped.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("subtitle", a.subtitle)
                put("thumbnailUrl", a.thumbnailUrl)
                put("browseId", a.browseId ?: "")
            })
        }
        prefs.edit().putString(KEY_FOLLOWED_ARTISTS, arr.toString()).apply()
        return deduped
    }

    /** Match by channel id; fall back to the name only when an id is missing (names repeat: "Lisa"). */
    fun isSameArtist(a: YuriArtist, b: YuriArtist): Boolean {
        val ia = a.browseId?.takeIf { it.isNotBlank() }
        val ib = b.browseId?.takeIf { it.isNotBlank() }
        return if (ia != null && ib != null) ia == ib else a.name.equals(b.name, ignoreCase = true)
    }

    fun toggleFollowArtist(artist: YuriArtist): List<YuriArtist> {
        val current = getFollowedArtists().toMutableList()
        val idx = current.indexOfFirst { isSameArtist(it, artist) }
        if (idx >= 0) {
            current.removeAt(idx)
        } else {
            current.add(0, artist)
        }
        return saveFollowedArtists(current)
    }

    fun saveImportedPlaylist(playlist: YuriPlaylist): List<YuriPlaylist> {
        val current = getPlaylists().toMutableList()
        current.add(0, playlist.copy(isLocal = true))
        savePlaylists(current)
        return current
    }

    fun getLikedTracks(): List<YuriTrack> = readTrackList(KEY_LIKED)

    fun toggleLike(track: YuriTrack): List<YuriTrack> {
        val current = getLikedTracks().toMutableList()
        val existingIdx = current.indexOfFirst { it.id == track.id }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(0, track)
        }
        writeTrackList(KEY_LIKED, current)
        return current
    }

    fun getHistory(): List<YuriTrack> = readTrackList(KEY_HISTORY)

    fun recordHistory(track: YuriTrack): List<YuriTrack> {
        val current = getHistory().filterNot { it.id == track.id }.toMutableList()
        current.add(0, track)
        val trimmed = current.take(50)
        writeTrackList(KEY_HISTORY, trimmed)
        return trimmed
    }

    fun getSearchHistory(): List<String> {
        val raw = prefs.getString(KEY_SEARCH_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addSearchQuery(query: String): List<String> {
        val clean = query.trim()
        if (clean.isBlank()) return getSearchHistory()
        val updated = (listOf(clean) + getSearchHistory().filterNot { it.equals(clean, ignoreCase = true) }).take(15)
        prefs.edit().putString(KEY_SEARCH_HISTORY, JSONArray(updated).toString()).apply()
        return updated
    }

    fun removeSearchQuery(query: String): List<String> {
        val updated = getSearchHistory().filterNot { it.equals(query, ignoreCase = true) }
        prefs.edit().putString(KEY_SEARCH_HISTORY, JSONArray(updated).toString()).apply()
        return updated
    }

    fun clearSearchHistory() {
        prefs.edit().remove(KEY_SEARCH_HISTORY).apply()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun getVideoHistory(): List<YuriTrack> = readTrackList(KEY_VIDEO_HISTORY)

    fun recordVideoHistory(track: YuriTrack): List<YuriTrack> {
        val current = getVideoHistory().filterNot { it.id == track.id }.toMutableList()
        current.add(0, track)
        val trimmed = current.take(40)
        writeTrackList(KEY_VIDEO_HISTORY, trimmed)
        return trimmed
    }

    fun clearVideoHistory() {
        prefs.edit().remove(KEY_VIDEO_HISTORY).apply()
    }

    fun getRecentUrls(): List<String> {
        val raw = prefs.getString(KEY_RECENT_URLS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addRecentUrl(url: String): List<String> {
        val clean = url.trim()
        if (clean.isBlank()) return getRecentUrls()
        val updated = (listOf(clean) + getRecentUrls().filterNot { it == clean }).take(8)
        prefs.edit().putString(KEY_RECENT_URLS, JSONArray(updated).toString()).apply()
        return updated
    }

    fun getArtistPlayCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_ARTIST_COUNTS, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key -> put(key, obj.optInt(key, 0)) }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun incrementArtistPlayCount(artist: String) {
        val clean = artist.trim()
        if (clean.isBlank() || clean.equals("YouTube", true) || clean.equals("YT Music", true) || clean.equals("Direct URL", true)) return
        val map = getArtistPlayCounts().toMutableMap()
        map[clean] = (map[clean] ?: 0) + 1
        // Keep top 40 artists so prefs stay compact
        val trimmed = map.entries.sortedByDescending { it.value }.take(40)
        val obj = JSONObject()
        trimmed.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_ARTIST_COUNTS, obj.toString()).apply()
    }

    fun getAudioQuality(): AudioQuality =
        prefs.getString(KEY_AUDIO_QUALITY, null)?.let { name ->
            AudioQuality.entries.firstOrNull { it.name == name }
        } ?: AudioQuality.HIGH

    fun setAudioQuality(q: AudioQuality) {
        prefs.edit().putString(KEY_AUDIO_QUALITY, q.name).apply()
    }

    fun getVideoQuality(): VideoQuality =
        prefs.getString(KEY_VIDEO_QUALITY, null)?.let { name ->
            VideoQuality.entries.firstOrNull { it.name == name }
        } ?: VideoQuality.P720

    fun setVideoQuality(q: VideoQuality) {
        prefs.edit().putString(KEY_VIDEO_QUALITY, q.name).apply()
    }

    fun getRepeatMode(): RepeatMode =
        prefs.getString(KEY_REPEAT_MODE, null)?.let { name ->
            RepeatMode.entries.firstOrNull { it.name == name }
        } ?: RepeatMode.OFF

    fun setRepeatMode(mode: RepeatMode) {
        prefs.edit().putString(KEY_REPEAT_MODE, mode.name).apply()
    }

    fun isShuffle(): Boolean = prefs.getBoolean(KEY_SHUFFLE, false)

    fun setShuffle(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHUFFLE, enabled).apply()
    }

    fun saveLastPlaybackState(
        track: YuriTrack?,
        queue: List<YuriTrack>,
        currentIndex: Int,
        positionMs: Long,
        durationMs: Long,
        playerMode: PlayerMode
    ) {
        if (track == null) {
            prefs.edit().remove(KEY_LAST_PLAYBACK).apply()
            return
        }
        // Keep a window of up to 40 tracks around currentIndex so prefs stay fast
        val windowStart = (currentIndex - 10).coerceAtLeast(0)
        val windowEnd = (windowStart + 40).coerceAtMost(queue.size)
        val trimmedQueue = if (queue.isNotEmpty() && windowStart < windowEnd) {
            queue.subList(windowStart, windowEnd)
        } else {
            listOf(track)
        }
        val adjustedIdx = (currentIndex - windowStart).coerceIn(0, (trimmedQueue.size - 1).coerceAtLeast(0))
        val obj = JSONObject().apply {
            put("track", trackToJson(track))
            put("queue", tracksToJsonArray(trimmedQueue))
            put("index", adjustedIdx)
            put("positionMs", positionMs.coerceAtLeast(0L))
            put("durationMs", durationMs.coerceAtLeast(0L))
            put("playerMode", playerMode.name)
        }
        prefs.edit().putString(KEY_LAST_PLAYBACK, obj.toString()).apply()
    }

    fun getLastPlaybackState(): SavedPlaybackState? {
        val raw = prefs.getString(KEY_LAST_PLAYBACK, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val trackObj = obj.optJSONObject("track") ?: return null
            val track = jsonToTrack(trackObj) ?: return null
            val queue = jsonArrayToTracks(obj.optJSONArray("queue")).ifEmpty { listOf(track) }
            val rawIdx = obj.optInt("index", 0).coerceIn(0, queue.lastIndex)
            val resolvedIdx = if (queue.getOrNull(rawIdx)?.id == track.id) rawIdx
            else queue.indexOfFirst { it.id == track.id }.let { if (it >= 0) it else 0 }
            val mode = PlayerMode.entries.firstOrNull { it.name == obj.optString("playerMode") }
                ?: if (track.isVideo) PlayerMode.VIDEO else PlayerMode.AUDIO
            SavedPlaybackState(
                track = track,
                queue = queue,
                currentIndex = resolvedIdx,
                positionMs = obj.optLong("positionMs", 0L).coerceAtLeast(0L),
                durationMs = obj.optLong("durationMs", track.durationSeconds * 1000L).coerceAtLeast(0L),
                playerMode = mode
            )
        } catch (_: Exception) {
            null
        }
    }

    // --- Generic boolean / int / string settings (playback / display / RPC toggles) ---
    fun getFlag(key: String, default: Boolean): Boolean = prefs.getBoolean("flag_$key", default)

    fun setFlag(key: String, value: Boolean) {
        prefs.edit().putBoolean("flag_$key", value).apply()
    }

    fun getInt(key: String, default: Int): Int = prefs.getInt("int_$key", default)

    fun setInt(key: String, value: Int) {
        prefs.edit().putInt("int_$key", value).apply()
    }

    fun getPrefString(key: String): String? = prefs.getString("str_$key", null)

    fun setPrefString(key: String, value: String?) {
        prefs.edit().apply {
            if (value == null) remove("str_$key") else putString("str_$key", value)
        }.apply()
    }

    // --- Spotify-style Direct Search History ---
    fun getDirectSearchHistory(): List<SearchHistoryEntry> {
        val raw = prefs.getString(KEY_DIRECT_SEARCH_HISTORY, null)
        if (raw == null) {
            // Migrate legacy string-only queries smoothly
            return getSearchHistory().map { q ->
                SearchHistoryEntry(
                    key = "q_${q.lowercase()}",
                    type = SearchHistoryType.QUERY,
                    title = q,
                    query = q
                )
            }
        }
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SearchHistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("key")
                val type = SearchHistoryType.entries.firstOrNull { it.name == obj.optString("type") }
                    ?: SearchHistoryType.QUERY
                val title = obj.optString("title")
                if (key.isBlank() || title.isBlank()) continue
                val track = jsonToTrack(obj.optJSONObject("track"))
                val artistObj = obj.optJSONObject("artist")
                val artist = artistObj?.let {
                    YuriArtist(
                        id = it.optString("id"),
                        name = it.optString("name"),
                        subtitle = it.optString("subtitle", "Artist"),
                        thumbnailUrl = it.optString("thumbnailUrl"),
                        browseId = it.optString("browseId").takeIf { b -> b.isNotBlank() }
                    )
                }
                val plObj = obj.optJSONObject("playlist")
                val playlist = plObj?.let {
                    YuriPlaylist(
                        id = it.optString("id"),
                        browseId = it.optString("browseId", it.optString("id")),
                        title = it.optString("title"),
                        subtitle = it.optString("subtitle"),
                        thumbnailUrl = it.optString("thumbnailUrl")
                    )
                }
                list.add(
                    SearchHistoryEntry(
                        key = key,
                        type = type,
                        title = title,
                        subtitle = obj.optString("subtitle"),
                        thumbnailUrl = obj.optString("thumbnailUrl"),
                        track = track,
                        artist = artist,
                        playlist = playlist,
                        query = obj.optString("query").takeIf { it.isNotBlank() },
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addDirectSearchHistory(entry: SearchHistoryEntry, maxItems: Int = 20): List<SearchHistoryEntry> {
        val current = getDirectSearchHistory().filterNot { it.key.equals(entry.key, ignoreCase = true) }
        val updated = (listOf(entry.copy(timestamp = System.currentTimeMillis())) + current)
            .take(maxItems.coerceIn(5, 60))
        saveDirectSearchHistory(updated)
        return updated
    }

    fun removeDirectSearchHistory(key: String): List<SearchHistoryEntry> {
        val updated = getDirectSearchHistory().filterNot { it.key == key }
        saveDirectSearchHistory(updated)
        return updated
    }

    fun clearAllSearchHistory() {
        prefs.edit()
            .remove(KEY_SEARCH_HISTORY)
            .remove(KEY_DIRECT_SEARCH_HISTORY)
            .apply()
    }

    private fun saveDirectSearchHistory(entries: List<SearchHistoryEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("key", e.key)
                put("type", e.type.name)
                put("title", e.title)
                put("subtitle", e.subtitle)
                put("thumbnailUrl", e.thumbnailUrl)
                e.track?.let { put("track", trackToJson(it)) }
                e.artist?.let { a ->
                    put("artist", JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("subtitle", a.subtitle)
                        put("thumbnailUrl", a.thumbnailUrl)
                        put("browseId", a.browseId ?: "")
                    })
                }
                e.playlist?.let { pl ->
                    put("playlist", JSONObject().apply {
                        put("id", pl.id)
                        put("browseId", pl.browseId)
                        put("title", pl.title)
                        put("subtitle", pl.subtitle)
                        put("thumbnailUrl", pl.thumbnailUrl)
                    })
                }
                put("query", e.query ?: "")
                put("timestamp", e.timestamp)
            })
        }
        prefs.edit().putString(KEY_DIRECT_SEARCH_HISTORY, arr.toString()).apply()
    }

    // --- Offline Downloads Index ---
    fun getDownloadedTracks(): List<DownloadedTrackEntry> {
        val raw = prefs.getString(KEY_DOWNLOADED_TRACKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<DownloadedTrackEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val track = jsonToTrack(obj.optJSONObject("track")) ?: continue
                val path = obj.optString("filePath")
                if (path.isBlank()) continue
                val quality = AudioQuality.entries.firstOrNull { it.name == obj.optString("quality") }
                    ?: AudioQuality.HIGH
                list.add(
                    DownloadedTrackEntry(
                        track = track,
                        filePath = path,
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        downloadedAt = obj.optLong("downloadedAt", 0L),
                        quality = quality
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDownloadedTracks(entries: List<DownloadedTrackEntry>) {
        val arr = JSONArray()
        entries.forEach { d ->
            arr.put(JSONObject().apply {
                put("track", trackToJson(d.track))
                put("filePath", d.filePath)
                put("fileSizeBytes", d.fileSizeBytes)
                put("downloadedAt", d.downloadedAt)
                put("quality", d.quality.name)
            })
        }
        prefs.edit().putString(KEY_DOWNLOADED_TRACKS, arr.toString()).apply()
    }

    // --- Discord & Extra Settings Enum Helpers ---
    fun getDiscordOnlineStatus(): DiscordOnlineStatus =
        prefs.getString(KEY_DISCORD_STATUS, null)?.let { name ->
            DiscordOnlineStatus.entries.firstOrNull { it.name == name }
        } ?: DiscordOnlineStatus.ONLINE

    fun setDiscordOnlineStatus(status: DiscordOnlineStatus) {
        prefs.edit().putString(KEY_DISCORD_STATUS, status.name).apply()
    }

    fun getLyricsFontScale(): LyricsFontScale =
        prefs.getString(KEY_LYRICS_FONT_SCALE, null)?.let { name ->
            LyricsFontScale.entries.firstOrNull { it.name == name }
        } ?: LyricsFontScale.NORMAL

    fun setLyricsFontScale(scale: LyricsFontScale) {
        prefs.edit().putString(KEY_LYRICS_FONT_SCALE, scale.name).apply()
    }

    fun getAudioNormalizerLevel(): AudioNormalizerLevel =
        prefs.getString(KEY_NORMALIZER_LEVEL, null)?.let { name ->
            AudioNormalizerLevel.entries.firstOrNull { it.name == name }
        } ?: AudioNormalizerLevel.MEDIUM

    fun setAudioNormalizerLevel(level: AudioNormalizerLevel) {
        prefs.edit().putString(KEY_NORMALIZER_LEVEL, level.name).apply()
    }

    fun getDownloadAudioQuality(): AudioQuality =
        prefs.getString(KEY_DOWNLOAD_QUALITY, null)?.let { name ->
            AudioQuality.entries.firstOrNull { it.name == name }
        } ?: AudioQuality.HIGH

    fun setDownloadAudioQuality(quality: AudioQuality) {
        prefs.edit().putString(KEY_DOWNLOAD_QUALITY, quality.name).apply()
    }

    fun getPlaylists(): List<YuriPlaylist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null)
        if (raw == null) {
            val defaults = defaultPlaylists()
            savePlaylists(defaults)
            return defaults
        }
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<YuriPlaylist>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    YuriPlaylist(
                        id = obj.optString("id"),
                        browseId = obj.optString("id"),
                        title = obj.optString("title"),
                        subtitle = obj.optString("subtitle"),
                        thumbnailUrl = obj.optString("thumbnailUrl"),
                        tracks = jsonArrayToTracks(obj.optJSONArray("tracks")),
                        isLocal = true,
                        isPinned = obj.optBoolean("isPinned", false),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
            list
        } catch (_: Exception) {
            defaultPlaylists()
        }
    }

    fun createPlaylist(title: String, subtitle: String = "Playlist"): List<YuriPlaylist> {
        val current = getPlaylists().toMutableList()
        val id = "local_${System.currentTimeMillis()}"
        current.add(
            0,
            YuriPlaylist(
                id = id,
                browseId = id,
                title = title.trim().ifBlank { "My playlist" },
                subtitle = subtitle.trim().ifBlank { "Playlist" },
                isLocal = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        savePlaylists(current)
        return current
    }

    fun createPlaylistWithTracks(title: String, subtitle: String, tracks: List<YuriTrack>): List<YuriPlaylist> {
        val current = getPlaylists().toMutableList()
        val id = "local_${System.currentTimeMillis()}"
        current.add(
            0,
            YuriPlaylist(
                id = id,
                browseId = id,
                title = title.trim().ifBlank { "Smart Mix" },
                subtitle = subtitle.trim().ifBlank { "Playlist" },
                thumbnailUrl = tracks.firstOrNull()?.highResThumbnail.orEmpty(),
                tracks = tracks.distinctBy { it.id },
                isLocal = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        savePlaylists(current)
        return current
    }

    fun togglePinPlaylist(playlistId: String): List<YuriPlaylist> {
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) pl.copy(isPinned = !pl.isPinned) else pl
        }
        savePlaylists(current)
        return current
    }

    fun duplicatePlaylist(playlistId: String): List<YuriPlaylist> {
        val current = getPlaylists().toMutableList()
        val source = current.find { it.id == playlistId } ?: return current
        val newId = "local_${System.currentTimeMillis()}"
        current.add(
            0,
            source.copy(
                id = newId,
                browseId = newId,
                title = "${source.title} (Copy)",
                isPinned = false,
                updatedAt = System.currentTimeMillis()
            )
        )
        savePlaylists(current)
        return current
    }

    fun deletePlaylist(playlistId: String): List<YuriPlaylist> {
        val current = getPlaylists().filterNot { it.id == playlistId }
        savePlaylists(current)
        return current
    }

    fun addTrackToPlaylist(playlistId: String, track: YuriTrack): List<YuriPlaylist> {
        return addTracksToPlaylist(playlistId, listOf(track))
    }

    fun addTracksToPlaylist(playlistId: String, tracksToAdd: List<YuriTrack>): List<YuriPlaylist> {
        if (tracksToAdd.isEmpty()) return getPlaylists()
        val now = System.currentTimeMillis()
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) {
                val existingIds = pl.tracks.map { it.id }.toSet()
                val fresh = tracksToAdd.filter { it.id !in existingIds }
                val updatedTracks = pl.tracks + fresh
                pl.copy(
                    tracks = updatedTracks,
                    thumbnailUrl = pl.thumbnailUrl.ifBlank { updatedTracks.firstOrNull()?.highResThumbnail.orEmpty() },
                    updatedAt = now
                )
            } else pl
        }
        savePlaylists(current)
        return current
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String): List<YuriPlaylist> {
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) {
                pl.copy(
                    tracks = pl.tracks.filterNot { it.id == trackId },
                    updatedAt = System.currentTimeMillis()
                )
            } else pl
        }
        savePlaylists(current)
        return current
    }

    private fun savePlaylists(playlists: List<YuriPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            arr.put(JSONObject().apply {
                put("id", pl.id)
                put("title", pl.title)
                put("subtitle", pl.subtitle)
                put("thumbnailUrl", pl.thumbnailUrl)
                put("tracks", tracksToJsonArray(pl.tracks))
                put("isPinned", pl.isPinned)
                put("updatedAt", pl.updatedAt)
            })
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    private fun readTrackList(key: String): List<YuriTrack> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            jsonArrayToTracks(JSONArray(raw))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeTrackList(key: String, tracks: List<YuriTrack>) {
        prefs.edit().putString(key, tracksToJsonArray(tracks).toString()).apply()
    }

    private fun trackToJson(t: YuriTrack): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("title", t.title)
        put("artist", t.artist)
        put("artistBrowseId", t.artistBrowseId ?: "")
        put("album", t.album)
        put("durationText", t.durationText)
        put("durationSeconds", t.durationSeconds)
        put("thumbnailUrl", t.thumbnailUrl)
        put("isVideo", t.isVideo)
        put("isGeneralVideo", t.isGeneralVideo)
        put("viewCountText", t.viewCountText)
        put("playlistId", t.playlistId ?: "")
        put("params", t.params ?: "")
    }

    private fun jsonToTrack(obj: JSONObject?): YuriTrack? {
        if (obj == null) return null
        val id = obj.optString("id")
        if (id.isBlank()) return null
        return YuriTrack(
            id = id,
            title = obj.optString("title"),
            artist = obj.optString("artist"),
            artistBrowseId = obj.optString("artistBrowseId").takeIf { it.isNotBlank() },
            album = obj.optString("album"),
            durationText = obj.optString("durationText"),
            durationSeconds = obj.optLong("durationSeconds"),
            thumbnailUrl = obj.optString("thumbnailUrl"),
            isVideo = obj.optBoolean("isVideo"),
            isGeneralVideo = obj.optBoolean("isGeneralVideo", false),
            viewCountText = obj.optString("viewCountText"),
            playlistId = obj.optString("playlistId").takeIf { it.isNotBlank() },
            params = obj.optString("params").takeIf { it.isNotBlank() }
        )
    }

    private fun tracksToJsonArray(tracks: List<YuriTrack>): JSONArray {
        val arr = JSONArray()
        tracks.forEach { t -> arr.put(trackToJson(t)) }
        return arr
    }

    private fun jsonArrayToTracks(arr: JSONArray?): List<YuriTrack> {
        if (arr == null) return emptyList()
        val list = mutableListOf<YuriTrack>()
        for (i in 0 until arr.length()) {
            jsonToTrack(arr.optJSONObject(i))?.let { list.add(it) }
        }
        return list
    }

    private fun defaultPlaylists(): List<YuriPlaylist> = listOf(
        YuriPlaylist(
            id = "local_mitsuki_shelf",
            browseId = "local_mitsuki_shelf",
            title = "MITSUKI'S VINYL SHELF",
            subtitle = "CD SHOP AFTER SCHOOL // ROCK & GRUNGE",
            isLocal = true
        ),
        YuriPlaylist(
            id = "local_aya_mix",
            browseId = "local_aya_mix",
            title = "AYA'S SECRET EARPHONE MIX",
            subtitle = "GREEN YURI // SIDE A",
            isLocal = true
        )
    )

    companion object {
        private const val KEY_LIKED = "liked_tracks"
        private const val KEY_HISTORY = "history_tracks"
        private const val KEY_VIDEO_HISTORY = "video_history_tracks"
        private const val KEY_RECENT_URLS = "recent_urls"
        private const val KEY_ARTIST_COUNTS = "artist_play_counts"
        private const val KEY_PLAYLISTS = "local_playlists"
        private const val KEY_SEARCH_HISTORY = "search_history"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_SELECTED_ARTISTS = "selected_artists"
        private const val KEY_SELECTED_GENRES = "selected_genres"
        private const val KEY_FOLLOWED_ARTISTS = "followed_artists"
        private const val KEY_IS_MANGA_LIGHT = "is_manga_light"
        private const val KEY_ACCENT_COLOR = "accent_color_argb"
        private const val KEY_STATIC_COVER = "player_static_cover"
        private const val KEY_DAILY_MIX_DISMISSED_DAY = "daily_mix_dismissed_day"
        private const val KEY_LAST_PLAYBACK = "last_playback_state"
        private const val KEY_AUDIO_QUALITY = "audio_quality"
        private const val KEY_VIDEO_QUALITY = "video_quality"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_SHUFFLE = "shuffle_enabled"
        private const val KEY_DIRECT_SEARCH_HISTORY = "direct_search_history"
        private const val KEY_DOWNLOADED_TRACKS = "downloaded_tracks"
        private const val KEY_DISCORD_STATUS = "discord_online_status"
        private const val KEY_LYRICS_FONT_SCALE = "lyrics_font_scale"
        private const val KEY_NORMALIZER_LEVEL = "audio_normalizer_level"
        private const val KEY_DOWNLOAD_QUALITY = "download_audio_quality"
    }
}
