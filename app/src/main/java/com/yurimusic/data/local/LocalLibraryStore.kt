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

    fun updatePlaylistMetadata(playlistId: String, title: String, thumbnailUrl: String): List<YuriPlaylist> {
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) {
                pl.copy(
                    title = title.trim().ifBlank { pl.title },
                    thumbnailUrl = thumbnailUrl.trim().ifBlank { pl.thumbnailUrl }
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

    // --- Generic boolean settings (playback / display toggles) ---
    fun getFlag(key: String, default: Boolean): Boolean = prefs.getBoolean("flag_$key", default)

    fun setFlag(key: String, value: Boolean) {
        prefs.edit().putBoolean("flag_$key", value).apply()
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
                        isLocal = true
                    )
                )
            }
            list
        } catch (_: Exception) {
            defaultPlaylists()
        }
    }

    fun createPlaylist(title: String, subtitle: String = "CUSTOM // GREEN YURI"): List<YuriPlaylist> {
        val current = getPlaylists().toMutableList()
        val id = "local_${System.currentTimeMillis()}"
        current.add(
            0,
            YuriPlaylist(
                id = id,
                browseId = id,
                title = title.trim().ifBlank { "NEW MIXTAPE" },
                subtitle = subtitle,
                isLocal = true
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
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) {
                val updatedTracks = (listOf(track) + pl.tracks.filterNot { it.id == track.id })
                pl.copy(
                    tracks = updatedTracks,
                    thumbnailUrl = pl.thumbnailUrl.ifBlank { track.highResThumbnail }
                )
            } else pl
        }
        savePlaylists(current)
        return current
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String): List<YuriPlaylist> {
        val current = getPlaylists().map { pl ->
            if (pl.id == playlistId) {
                pl.copy(tracks = pl.tracks.filterNot { it.id == trackId })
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

    private fun tracksToJsonArray(tracks: List<YuriTrack>): JSONArray {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("artist", t.artist)
                put("album", t.album)
                put("durationText", t.durationText)
                put("durationSeconds", t.durationSeconds)
                put("thumbnailUrl", t.thumbnailUrl)
                put("isVideo", t.isVideo)
                put("playlistId", t.playlistId ?: "")
            })
        }
        return arr
    }

    private fun jsonArrayToTracks(arr: JSONArray?): List<YuriTrack> {
        if (arr == null) return emptyList()
        val list = mutableListOf<YuriTrack>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                YuriTrack(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    artist = obj.optString("artist"),
                    album = obj.optString("album"),
                    durationText = obj.optString("durationText"),
                    durationSeconds = obj.optLong("durationSeconds"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    isVideo = obj.optBoolean("isVideo"),
                    playlistId = obj.optString("playlistId").takeIf { it.isNotBlank() }
                )
            )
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
    }
}
