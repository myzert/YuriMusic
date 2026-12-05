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

package com.yurimusic.data.api

import com.yurimusic.data.model.LyricLine
import com.yurimusic.data.model.SearchFilter
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object PlaylistImporterAndLyrics {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun importFromUrl(rawUrl: String): YuriPlaylist? = withContext(Dispatchers.IO) {
        var url = rawUrl.trim()
        if (url.isBlank()) return@withContext null

        // Resolve short/redirect links (spotify.link, deezer.page.link, etc.)
        if (url.contains("spotify.link", ignoreCase = true) ||
            url.contains("deezer.page.link", ignoreCase = true) ||
            url.contains("dzr.page.link", ignoreCase = true)
        ) {
            url = resolveRedirectUrl(url) ?: url
        }

        return@withContext when {
            url.contains("youtube.com", ignoreCase = true) ||
                url.contains("youtu.be", ignoreCase = true) -> importYouTubePlaylistOrAlbum(url)

            url.contains("deezer.com", ignoreCase = true) -> importDeezerPlaylistOrAlbum(url)

            url.contains("spotify.com", ignoreCase = true) -> importSpotifyPlaylistOrAlbum(url)

            else -> {
                // Maybe user pasted a raw YT playlist or album browse ID (PL..., OLAK..., RD..., MPRE..., VL...)
                if (url.startsWith("PL") || url.startsWith("OLAK") || url.startsWith("RD") ||
                    url.startsWith("MPRE") || url.startsWith("VL")
                ) {
                    YouTubeMusicClient.getPlaylistTracks(url)?.takeIf { it.tracks.isNotEmpty() }?.copy(isLocal = true)
                } else null
            }
        }
    }

    private suspend fun importYouTubePlaylistOrAlbum(url: String): YuriPlaylist? {
        val listMatch = Regex("[?&]list=([a-zA-Z0-9_-]+)").find(url)
        val browseMatch = Regex("/browse/([a-zA-Z0-9_-]+)").find(url)
        val targetId = listMatch?.groupValues?.getOrNull(1)
            ?: browseMatch?.groupValues?.getOrNull(1)
            ?: return null

        val remote = YouTubeMusicClient.getPlaylistTracks(targetId)
            ?.takeIf { it.tracks.isNotEmpty() }
            ?: return null
        return remote.copy(
            id = "imp_yt_${System.currentTimeMillis()}",
            subtitle = "Imported from YouTube • ${remote.tracks.size} tracks",
            isLocal = true
        )
    }

    private suspend fun importDeezerPlaylistOrAlbum(url: String): YuriPlaylist? {
        val playlistMatch = Regex("playlist/(\\d+)").find(url)
        val albumMatch = Regex("album/(\\d+)").find(url)
        val isAlbum = playlistMatch == null && albumMatch != null
        val targetId = playlistMatch?.groupValues?.getOrNull(1)
            ?: albumMatch?.groupValues?.getOrNull(1)
            ?: return null

        val endpoint = if (isAlbum) "album" else "playlist"
        val jsonStr = httpGet("https://api.deezer.com/$endpoint/$targetId") ?: return null
        val json = JSONObject(jsonStr)
        if (json.has("error")) return null
        val title = json.optString("title", if (isAlbum) "Deezer Album" else "Deezer Playlist")
        val cover = json.optString(
            "cover_big",
            json.optString("picture_big", json.optString("cover_medium", json.optString("picture_medium", "")))
        )
        val albumArtist = json.optJSONObject("artist")?.optString("name", "") ?: ""
        val dataArr = json.optJSONObject("tracks")?.optJSONArray("data") ?: return null

        val queries = mutableListOf<Pair<String, String>>()
        for (i in 0 until dataArr.length().coerceAtMost(8000)) {
            val item = dataArr.optJSONObject(i) ?: continue
            val tTitle = item.optString("title", "")
            val tArtist = (item.optJSONObject("artist")?.optString("name", "") ?: "").ifBlank { albumArtist }
            if (tTitle.isNotBlank()) queries.add(tTitle to tArtist)
        }
        if (queries.isEmpty()) return null

        val matched = matchTracksOnYTMusic(queries)
        return YuriPlaylist(
            id = "imp_dz_${System.currentTimeMillis()}",
            title = title,
            subtitle = "Imported from Deezer • ${matched.size} tracks",
            thumbnailUrl = cover.ifBlank { matched.firstOrNull()?.highResThumbnail.orEmpty() },
            tracks = matched,
            isLocal = true
        )
    }

    private suspend fun importSpotifyPlaylistOrAlbum(url: String): YuriPlaylist? {
        val playlistMatch = Regex("playlist/([a-zA-Z0-9]+)").find(url)
        val albumMatch = Regex("album/([a-zA-Z0-9]+)").find(url)
        val isAlbum = playlistMatch == null && albumMatch != null
        val targetId = playlistMatch?.groupValues?.getOrNull(1)
            ?: albumMatch?.groupValues?.getOrNull(1)
            ?: return null

        val type = if (isAlbum) "album" else "playlist"
        val html = httpGet("https://open.spotify.com/embed/$type/$targetId") ?: return null

        var playlistTitle = if (isAlbum) "Spotify Album" else "Spotify Playlist"
        var cover = ""
        val queries = mutableListOf<Pair<String, String>>()

        // Parse __NEXT_DATA__ embedded JSON in Spotify embed page
        val nextDataMatch = Regex("<script id=\"__NEXT_DATA__\" type=\"application/json\">(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html)
        if (nextDataMatch != null) {
            try {
                val root = JSONObject(nextDataMatch.groupValues[1])
                val entity = root.optJSONObject("props")
                    ?.optJSONObject("pageProps")
                    ?.optJSONObject("state")
                    ?.optJSONObject("data")
                    ?.optJSONObject("entity")
                if (entity != null) {
                    playlistTitle = entity.optString("name", entity.optString("title", playlistTitle))
                    cover = extractSpotifyCover(entity)
                    val albumArtist = entity.optString("subtitle", "")
                    val trackList = entity.optJSONArray("trackList")
                    if (trackList != null) {
                        for (i in 0 until trackList.length().coerceAtMost(8000)) {
                            val t = trackList.optJSONObject(i) ?: continue
                            val tTitle = t.optString("title", t.optString("name", ""))
                            val tArtist = t.optString("subtitle", "").ifBlank { albumArtist }
                            if (tTitle.isNotBlank()) queries.add(tTitle to tArtist)
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        if (queries.isEmpty()) {
            // Fallback to oEmbed title
            val oembed = httpGet("https://open.spotify.com/oembed?url=https://open.spotify.com/$type/$targetId")
            if (oembed != null) {
                val oj = JSONObject(oembed)
                playlistTitle = oj.optString("title", playlistTitle)
                cover = oj.optString("thumbnail_url", "")
                val searchRes = YouTubeMusicClient.search(playlistTitle, SearchFilter.SONGS)
                return YuriPlaylist(
                    id = "imp_sp_${System.currentTimeMillis()}",
                    title = playlistTitle,
                    subtitle = "Imported from Spotify • ${searchRes.tracks.size} tracks",
                    thumbnailUrl = cover,
                    tracks = searchRes.tracks.take(15),
                    isLocal = true
                )
            }
            return null
        }

        val matched = matchTracksOnYTMusic(queries)
        return YuriPlaylist(
            id = "imp_sp_${System.currentTimeMillis()}",
            title = playlistTitle,
            subtitle = "Imported from Spotify • ${matched.size} tracks",
            thumbnailUrl = cover.ifBlank { matched.firstOrNull()?.highResThumbnail.orEmpty() },
            tracks = matched,
            isLocal = true
        )
    }

    private fun extractSpotifyCover(entity: JSONObject): String {
        val raw = entity.opt("coverArt")
        if (raw is String && raw.isNotBlank()) return raw
        if (raw is JSONObject) {
            val url = raw.optJSONArray("sources")?.optJSONObject(0)?.optString("url")
            if (!url.isNullOrBlank()) return url
        }
        val vi = entity.optJSONObject("visualIdentity")
            ?.optJSONArray("image")
            ?.optJSONObject(0)
            ?.optString("url")
        return vi.orEmpty()
    }

    private fun resolveRedirectUrl(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun matchTracksOnYTMusic(queries: List<Pair<String, String>>): List<YuriTrack> =
        coroutineScope {
            queries.chunked(10).flatMap { batch ->
                batch.map { (title, artist) ->
                    async {
                        val q = "$title $artist".trim()
                        YouTubeMusicClient.search(q, SearchFilter.SONGS).tracks.firstOrNull()
                    }
                }.awaitAll().filterNotNull()
            }
        }

    suspend fun getSyncedLyrics(
        title: String,
        artist: String,
        lyricsBrowseId: String?
    ): Pair<List<LyricLine>, String?> = withContext(Dispatchers.IO) {
        try {
            val cleanTitle = title.replace(Regex("\\(.*?\\)|\\[.*?\\]"), "").trim()
            val cleanArtist = artist.split(",", "•", "feat.", "ft.").firstOrNull()?.trim() ?: artist
            val q = URLEncoder.encode("$cleanTitle $cleanArtist", "UTF-8")
            val raw = httpGet("https://lrclib.net/api/search?q=$q")
            if (!raw.isNullOrBlank() && raw.trim().startsWith("[")) {
                val arr = org.json.JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val synced = obj.optString("syncedLyrics", "")
                    if (synced.isNotBlank() && synced != "null") {
                        val parsed = parseLrc(synced)
                        if (parsed.isNotEmpty()) {
                            return@withContext parsed to null
                        }
                    }
                }
                val plain = arr.optJSONObject(0)?.optString("plainLyrics", "")
                if (!plain.isNullOrBlank() && plain != "null") {
                    return@withContext emptyList<LyricLine>() to plain
                }
            }
        } catch (_: Exception) {
        }

        val ytmPlain = if (!lyricsBrowseId.isNullOrBlank()) {
            YouTubeMusicClient.getLyrics(lyricsBrowseId)
        } else null
        emptyList<LyricLine>() to ytmPlain
    }

    fun parseLrc(lrc: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        val regex = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\](.*)")
        lrc.lines().forEach { line ->
            val match = regex.find(line.trim()) ?: return@forEach
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracRaw = match.groupValues[3]
            val msPart = when (fracRaw.length) {
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                3 -> fracRaw.toLongOrNull() ?: 0L
                else -> 0L
            }
            val text = match.groupValues[4].trim()
            if (text.isNotBlank()) {
                result.add(LyricLine(timeMs = (min * 60_000L) + (sec * 1_000L) + msPart, text = text))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    private fun httpGet(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }
}
