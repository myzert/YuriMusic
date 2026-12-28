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

import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.HomeShelf
import com.yurimusic.data.model.SearchFilter
import com.yurimusic.data.model.SearchResults
import com.yurimusic.data.model.StreamResult
import com.yurimusic.data.model.SubtitleCue
import com.yurimusic.data.model.UpNextResult
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.data.model.VideoSubtitleTrack
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object YouTubeMusicClient {

    private const val YTM_API_BASE = "https://music.youtube.com/youtubei/v1"
    private const val YT_API_BASE = "https://www.youtube.com/youtubei/v1"
    private const val WEB_REMIX_VERSION = "1.20241127.01.00"
    private const val WEB_VERSION = "2.20241126.01.00"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private data class CachedStream(
        val result: StreamResult,
        val cachedAtMs: Long
    )

    private const val STREAM_CACHE_TTL_MS = 2L * 60L * 60L * 1000L
    private const val STREAM_CACHE_MAX_ENTRIES = 120
    private val streamCache = ConcurrentHashMap<String, CachedStream>()
    private val inFlightStreams = ConcurrentHashMap<String, CompletableDeferred<StreamResult?>>()

    private fun streamCacheKey(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        preferSubtitles: Boolean
    ): String = "$videoId|${audioQuality.name}|${videoQuality.name}|$preferSubtitles"

    private fun getCachedStream(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        preferSubtitles: Boolean
    ): StreamResult? {
        val now = System.currentTimeMillis()
        val exactKey = streamCacheKey(videoId, audioQuality, videoQuality, preferSubtitles)
        val candidate = streamCache[exactKey]
            ?: if (!preferSubtitles) {
                streamCache[streamCacheKey(videoId, audioQuality, videoQuality, true)]
            } else {
                null
            }
        if (candidate != null) {
            if (now - candidate.cachedAtMs <= STREAM_CACHE_TTL_MS) {
                return candidate.result
            }
            streamCache.remove(exactKey)
        }
        return null
    }

    private fun putCachedStream(key: String, result: StreamResult) {
        if (streamCache.size >= STREAM_CACHE_MAX_ENTRIES) {
            val oldestKey = streamCache.entries.minByOrNull { it.value.cachedAtMs }?.key
            if (oldestKey != null) streamCache.remove(oldestKey)
        }
        streamCache[key] = CachedStream(result, System.currentTimeMillis())
    }

    fun invalidateStreamCache(videoId: String) {
        val prefix = "$videoId|"
        streamCache.keys.filter { it.startsWith(prefix) }.forEach { streamCache.remove(it) }
    }

    suspend fun prefetchStream(
        videoId: String,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        videoQuality: VideoQuality = VideoQuality.P720
    ) {
        if (videoId.isBlank() ||
            videoId.startsWith("http://", ignoreCase = true) ||
            videoId.startsWith("https://", ignoreCase = true)
        ) return
        if (getCachedStream(videoId, audioQuality, videoQuality, preferSubtitles = false) != null) return
        runCatching {
            resolveStreams(
                videoId = videoId,
                audioQuality = audioQuality,
                videoQuality = videoQuality,
                preferSubtitles = false
            )
        }
    }

    @Volatile
    private var newPipeInitialized = false

    fun ensureInit() {
        if (!newPipeInitialized) {
            synchronized(this) {
                if (!newPipeInitialized) {
                    NewPipe.init(NewPipeDownloader(client))
                    newPipeInitialized = true
                }
            }
        }
    }

    private fun webRemixContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB_REMIX")
            put("clientVersion", WEB_REMIX_VERSION)
            put("hl", "en")
            put("gl", "US")
        })
    }

    private fun webContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB")
            put("clientVersion", WEB_VERSION)
            put("hl", "en")
            put("gl", "US")
        })
    }

    private fun postInnerTube(endpoint: String, body: JSONObject): JSONObject? {
        return try {
            val request = Request.Builder()
                .url("$YTM_API_BASE/$endpoint?prettyPrint=false")
                .header("User-Agent", USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", WEB_REMIX_VERSION)
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val raw = response.body?.string() ?: return null
                JSONObject(raw)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun postYouTubeWeb(endpoint: String, body: JSONObject): JSONObject? {
        return try {
            val request = Request.Builder()
                .url("$YT_API_BASE/$endpoint?prettyPrint=false")
                .header("User-Agent", USER_AGENT)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/")
                .header("X-YouTube-Client-Name", "1")
                .header("X-YouTube-Client-Version", WEB_VERSION)
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val raw = response.body?.string() ?: return null
                JSONObject(raw)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchArtistChannels(query: String): List<YuriArtist> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            search(query, SearchFilter.ARTISTS).artists
        }

    suspend fun fetchHome(
        favoriteChannels: List<YuriArtist> = emptyList(),
        preferredArtists: List<String> = emptyList(),
        preferredGenres: List<String> = emptyList(),
        recentTracks: List<YuriTrack> = emptyList(),
        likedTracks: List<YuriTrack> = emptyList(),
        artistPlayCounts: Map<String, Int> = emptyMap(),
        separateMusicAndVideo: Boolean = true,
        includeMusicVideos: Boolean = false,
        refreshSeed: Int = 0
    ): List<HomeShelf> = withContext(Dispatchers.IO) {
        coroutineScope {
            val shelves = mutableListOf<HomeShelf>()
            val musicRecent = recentTracks.filterNot { it.isGeneralVideo }
            val musicLiked = likedTracks.filterNot { it.isGeneralVideo }

            // Build affinity map across play counts, likes, recent history, and followed channels
            val artistScores = mutableMapOf<String, Int>()
            fun addScore(name: String, delta: Int) {
                val clean = name.trim()
                if (clean.isBlank() || clean.equals("YT Music", true) || clean.equals("YouTube", true)) return
                artistScores[clean] = (artistScores[clean] ?: 0) + delta
            }
            artistPlayCounts.forEach { (k, v) -> addScore(k, v * 2) }
            favoriteChannels.forEach { addScore(it.name, 6) }
            musicLiked.take(25).forEachIndexed { idx, t -> addScore(t.artist, (25 - idx).coerceAtLeast(2) / 3 + 2) }
            musicRecent.take(20).forEachIndexed { idx, t -> addScore(t.artist, (20 - idx).coerceAtLeast(1) / 4 + 1) }
            preferredArtists.forEach { addScore(it, 4) }

            val rankedArtists = artistScores.entries
                .sortedByDescending { it.value }
                .map { it.key }

            // Resolve real UC... channels from favoriteChannels + top ranked artists
            val resolvedChannels = mutableListOf<YuriArtist>()
            resolvedChannels.addAll(favoriteChannels.filter { !it.browseId.isNullOrBlank() })
            val candidateNames = (preferredArtists + rankedArtists).distinctBy { it.lowercase() }
            val missingNames = candidateNames.filter { name ->
                resolvedChannels.none { it.name.equals(name, ignoreCase = true) }
            }.take(5)

            val resolvedDeferred = async {
                missingNames.map { name -> async { findBestArtistMatch(name) } }.awaitAll().filterNotNull()
            }

            // Pick a rotating seed track from liked/recent tracks for YT Music radio personalization
            val seedPool = (musicLiked.take(10) + musicRecent.take(10)).distinctBy { it.id }
            val primarySeed = if (seedPool.isNotEmpty()) seedPool[refreshSeed % seedPool.size] else null
            val secondarySeed = if (seedPool.size > 1) seedPool[(refreshSeed + 1) % seedPool.size] else null

            val radioDeferred1 = async {
                primarySeed?.let { runCatching { getUpNextQueue(it.id, it.playlistId).tracks }.getOrDefault(emptyList()) }
                    ?: emptyList()
            }
            val radioDeferred2 = async {
                secondarySeed?.let { runCatching { getUpNextQueue(it.id, it.playlistId).tracks }.getOrDefault(emptyList()) }
                    ?: emptyList()
            }

            // Time-of-day vibe discovery query
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val timeVibe = when (hour) {
                in 5..10 -> "Morning Boost" to "${preferredGenres.firstOrNull() ?: "indie pop"} upbeat morning"
                in 11..16 -> "Afternoon Flow" to "${preferredGenres.getOrNull(1) ?: preferredGenres.firstOrNull() ?: "japanese rock"} alternative"
                in 17..21 -> "Evening Mix" to "${preferredGenres.firstOrNull() ?: "city pop"} evening indie"
                else -> "Late Night Session" to "late night chill lofi indie"
            }

            val discoveryDeferred = async {
                runCatching { search(timeVibe.second, SearchFilter.SONGS).tracks }.getOrDefault(emptyList())
            }

            val homeJsonDeferred = async {
                postInnerTube(
                    "browse",
                    JSONObject().apply {
                        put("context", webRemixContext())
                        put("browseId", "FEmusic_home")
                    }
                )
            }

            // Finish resolving channels
            resolvedChannels.addAll(resolvedDeferred.await())

            // Fetch top tracks + MVs from top 3 channels in parallel
            val channelShift = if (resolvedChannels.size > 3) refreshSeed % resolvedChannels.size else 0
            val rotatedChannels = if (resolvedChannels.isNotEmpty()) {
                resolvedChannels.drop(channelShift) + resolvedChannels.take(channelShift)
            } else emptyList()

            val profilesDeferred = rotatedChannels.take(3).map { ch ->
                async { runCatching { getArtistProfile(ch.name, ch.browseId) }.getOrNull() }
            }

            val focusArtistName = rankedArtists.getOrNull(refreshSeed % rankedArtists.size.coerceAtLeast(1))
            val focusArtistDeferred = async {
                if (!focusArtistName.isNullOrBlank()) {
                    runCatching { search("$focusArtistName songs", SearchFilter.SONGS).tracks }.getOrDefault(emptyList())
                } else emptyList()
            }

            val mvGenreQuery = (rankedArtists.firstOrNull() ?: preferredGenres.firstOrNull() ?: "japanese rock") + " official mv"
            val mvDeferred = async {
                if (!includeMusicVideos) emptyList()
                else runCatching { search(mvGenreQuery, SearchFilter.VIDEOS).tracks }.getOrDefault(emptyList())
            }

            val profiles = profilesDeferred.awaitAll().filterNotNull()
            val radioTracks = (radioDeferred1.await() + radioDeferred2.await())
                .filterNot { it.isGeneralVideo }
                .distinctBy { it.id }
            val channelTracks = profiles.flatMap { it.topTracks.take(5) }
            val discoveryTracks = discoveryDeferred.await()

            val recentIds = musicRecent.take(8).map { it.id }.toSet()

            // 1. "For You" personalized mix: blend radio automix + favorite channels + time-of-day discovery
            val forYouPool = buildList {
                addAll(radioTracks.filterNot { it.id in recentIds }.take(6))
                addAll(channelTracks.shuffled().take(5))
                addAll(discoveryTracks.filterNot { it.id in recentIds }.take(4))
                if (size < 8) {
                    addAll(radioTracks)
                    addAll(channelTracks)
                    addAll(discoveryTracks)
                }
            }.distinctBy { it.id }.take(15)

            if (forYouPool.isNotEmpty()) {
                val subtitle = when {
                    primarySeed != null -> "Inspired by ${primarySeed.artist} & ${timeVibe.first.lowercase()}"
                    resolvedChannels.isNotEmpty() -> "From ${resolvedChannels.take(3).joinToString(", ") { it.name }}"
                    else -> "${timeVibe.first} • Acid Lime Mix"
                }
                shelves.add(
                    HomeShelf(
                        title = "For You",
                        subtitle = subtitle,
                        badge = "FOR YOU",
                        items = forYouPool
                    )
                )
            }

            val usedTrackIds = forYouPool.map { it.id }.toMutableSet()

            // 2. "Jump Back In" from listening history (music only when separated)
            val jumpBack = musicRecent.distinctBy { it.id }.take(10)
            if (jumpBack.size >= 3) {
                shelves.add(
                    HomeShelf(
                        title = "Jump Back In",
                        subtitle = "Recently played music",
                        badge = "RECENT",
                        items = jumpBack
                    )
                )
            }

            // 3. "Because you listen to <Artist>" shelf
            val artistFocusTracks = focusArtistDeferred.await()
                .filter { it.id !in usedTrackIds }
                .distinctBy { it.id }
                .take(12)
            if (!focusArtistName.isNullOrBlank() && artistFocusTracks.isNotEmpty()) {
                usedTrackIds.addAll(artistFocusTracks.map { it.id })
                shelves.add(
                    HomeShelf(
                        title = "More from $focusArtistName",
                        subtitle = "Because you listen to $focusArtistName",
                        badge = "ARTIST MIX",
                        items = artistFocusTracks
                    )
                )
            }

            // 4. "Music Videos for You" (Only when Music Videos are enabled in Settings)
            if (includeMusicVideos) {
                val profileMvs = profiles.flatMap { it.videos }
                val mvItems = (profileMvs + mvDeferred.await())
                    .map { it.copy(isVideo = true, isGeneralVideo = false) }
                    .distinctBy { it.id }
                    .take(12)
                if (mvItems.isNotEmpty()) {
                    shelves.add(
                        HomeShelf(
                            title = "Music Videos (MV)",
                            subtitle = "Watch official MVs & live cuts",
                            badge = "MV",
                            items = mvItems
                        )
                    )
                }
            }

            // 5. Favorite & Recommended Official Artist Channels Shelf
            val recArtists = if (resolvedChannels.isNotEmpty()) {
                resolvedChannels
            } else {
                listOfNotNull(
                    findBestArtistMatch("Ado"),
                    findBestArtistMatch("Kessoku Band"),
                    findBestArtistMatch("Asian Kung-Fu Generation"),
                    findBestArtistMatch("Sheena Ringo"),
                    findBestArtistMatch("YOASOBI")
                )
            }
            if (recArtists.isNotEmpty()) {
                shelves.add(
                    HomeShelf(
                        title = if (favoriteChannels.isNotEmpty()) "Your Artist Channels" else "Recommended Artists",
                        subtitle = "Official YT Music Channels",
                        badge = "CHANNELS",
                        artists = recArtists.distinctBy { it.browseId ?: it.name.lowercase() }
                    )
                )
            }

            // 6. Official YT Music Home / Explore Shelves (deduplicated & respecting separation)
            val homeJson = homeJsonDeferred.await()
            val ytmShelves = mutableListOf<HomeShelf>()
            if (homeJson != null) {
                ytmShelves.addAll(parseBrowseShelves(homeJson, defaultBadge = "YTM HOME"))
            }
            if (ytmShelves.isEmpty()) {
                val exploreJson = postInnerTube(
                    "browse",
                    JSONObject().apply {
                        put("context", webRemixContext())
                        put("browseId", "FEmusic_explore")
                    }
                )
                if (exploreJson != null) {
                    ytmShelves.addAll(parseBrowseShelves(exploreJson, defaultBadge = "EXPLORE"))
                }
            }

            ytmShelves.forEach { shelf ->
                if (!includeMusicVideos && shelf.title.contains("VIDEO", ignoreCase = true)) {
                    return@forEach
                }
                val filteredItems = shelf.items
                    .filterNot { separateMusicAndVideo && it.isGeneralVideo }
                    .filterNot { !includeMusicVideos && it.isVideo }
                    .filter { it.id !in usedTrackIds }
                usedTrackIds.addAll(filteredItems.map { it.id })
                if (filteredItems.isNotEmpty() || shelf.playlists.isNotEmpty() || shelf.artists.isNotEmpty()) {
                    shelves.add(shelf.copy(items = filteredItems))
                }
            }

            shelves
        }
    }

    /**
     * Dedicated feed for the Videos hub: Music Videos (MVs) + General YouTube Videos.
     */
    suspend fun fetchVideoHome(
        favoriteChannels: List<YuriArtist> = emptyList(),
        preferredArtists: List<String> = emptyList(),
        enableGeneralYtVideo: Boolean = true
    ): List<HomeShelf> = withContext(Dispatchers.IO) {
        coroutineScope {
            val shelves = mutableListOf<HomeShelf>()
            val artistNames = (favoriteChannels.map { it.name } + preferredArtists)
                .distinctBy { it.lowercase() }
                .take(3)

            val mvSeedDeferred = async {
                val q = artistNames.firstOrNull()?.let { "$it official music video" } ?: "official music video hits"
                runCatching { search(q, SearchFilter.VIDEOS).tracks }.getOrDefault(emptyList())
            }
            val trendingMvDeferred = async {
                runCatching { search("trending music video 2025", SearchFilter.VIDEOS).tracks }.getOrDefault(emptyList())
            }
            val generalYtDeferred = async {
                if (!enableGeneralYtVideo) emptyList()
                else {
                    val q = artistNames.getOrNull(1)?.let { "$it live concert interview" } ?: "music live performance session 4k"
                    runCatching { searchYouTubeGeneral(q) }.getOrDefault(emptyList())
                }
            }

            val artistMvs = mvSeedDeferred.await()
                .map { it.copy(isVideo = true, isGeneralVideo = false) }
                .distinctBy { it.id }
            if (artistMvs.isNotEmpty()) {
                shelves.add(
                    HomeShelf(
                        title = if (artistNames.isNotEmpty()) "MVs • ${artistNames.first()}" else "Recommended MVs",
                        subtitle = "Official music videos",
                        badge = "MV",
                        items = artistMvs
                    )
                )
            }

            val trendingMvs = trendingMvDeferred.await()
                .map { it.copy(isVideo = true, isGeneralVideo = false) }
                .distinctBy { it.id }
            if (trendingMvs.isNotEmpty()) {
                shelves.add(
                    HomeShelf(
                        title = "Trending Music Videos",
                        subtitle = "Popular MVs on YT Music",
                        badge = "MV",
                        items = trendingMvs
                    )
                )
            }

            val generalVideos = generalYtDeferred.await()
                .distinctBy { it.id }
            if (generalVideos.isNotEmpty()) {
                shelves.add(
                    HomeShelf(
                        title = "YouTube Video Picks",
                        subtitle = "Live stages, covers & YouTube clips",
                        badge = "YOUTUBE",
                        items = generalVideos
                    )
                )
            }

            shelves
        }
    }

    suspend fun findBestArtistMatch(artistName: String): YuriArtist? {
        val candidates = search(artistName, SearchFilter.ARTISTS).artists
        if (candidates.isEmpty()) return null
        // Compare names without case/punctuation ("tuki." == "tuki"), and when several
        // channels share the name pick the one with the biggest audience.
        val target = normalizeName(artistName)
        val same = candidates.filter { normalizeName(it.name) == target }
        if (same.isNotEmpty()) return same.maxByOrNull { audienceOf(it.subtitle) }
        return candidates.firstOrNull { normalizeName(it.name).startsWith(target) }
            ?: candidates.first()
    }

    private fun normalizeName(name: String): String =
        name.lowercase().filter { it.isLetterOrDigit() }

    /** "Artist • 12.7M monthly audience" -> 12_700_000 */
    private fun audienceOf(subtitle: String): Double {
        val m = Regex("([\\d.,]+)\\s*([KMB]?)\\s*(monthly|subscribers)", RegexOption.IGNORE_CASE)
            .find(subtitle) ?: return 0.0
        val n = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return 0.0
        return n * when (m.groupValues[2].uppercase()) {
            "K" -> 1e3; "M" -> 1e6; "B" -> 1e9; else -> 1.0
        }
    }

    suspend fun getArtistProfile(artistName: String, browseId: String? = null): YuriArtist =
        withContext(Dispatchers.IO) {
            val matchedArtist = if (browseId.isNullOrBlank() || !browseId.startsWith("UC")) {
                findBestArtistMatch(artistName)
            } else null

            val effectiveBrowseId = browseId?.takeIf { it.startsWith("UC") } ?: matchedArtist?.browseId
            var resolvedName = matchedArtist?.name ?: artistName
            var resolvedThumb = matchedArtist?.thumbnailUrl.orEmpty()
            var resolvedBackdrop = ""
            var resolvedSubs = ""
            var resolvedSub = matchedArtist?.subtitle ?: "Official YT Music Channel"
            val topTracks = mutableListOf<YuriTrack>()
            val videos = mutableListOf<YuriTrack>()
            val albums = mutableListOf<YuriPlaylist>()
            var allSongsBrowseId: String? = null

            if (!effectiveBrowseId.isNullOrBlank()) {
                val json = postInnerTube(
                    "browse",
                    JSONObject().apply {
                        put("context", webRemixContext())
                        put("browseId", effectiveBrowseId)
                    }
                )
                if (json != null) {
                    val header = json.optJSONObject("header")
                        ?.optJSONObject("musicImmersiveHeaderRenderer")
                        ?: json.optJSONObject("header")?.optJSONObject("musicVisualHeaderRenderer")
                        ?: json.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")
                    if (header != null) {
                        resolvedName = extractRunsText(header.optJSONObject("title")).ifBlank { resolvedName }
                        val desc = extractRunsText(header.optJSONObject("description"))
                        if (desc.isNotBlank()) resolvedSub = desc.take(140)
                        val banner = extractThumbnail(header.optJSONObject("thumbnail"))
                        if (banner.isNotBlank()) {
                            resolvedBackdrop = banner
                            if (resolvedThumb.isBlank()) resolvedThumb = banner
                        }
                        val subBtn = header.optJSONObject("subscriptionButton")
                            ?.optJSONObject("subscribeButtonRenderer")
                        val subCount = extractRunsText(subBtn?.optJSONObject("longSubscriberCountText"))
                            .ifBlank { extractRunsText(subBtn?.optJSONObject("subscriberCountText")) }
                        if (subCount.isNotBlank()) resolvedSubs = subCount
                    }
                    // Check if Songs shelf has a "See All" bottomEndpoint browseId
                    val secArr = json.optJSONObject("contents")
                        ?.optJSONObject("singleColumnBrowseResultsRenderer")
                        ?.optJSONArray("tabs")
                        ?.optJSONObject(0)
                        ?.optJSONObject("tabRenderer")
                        ?.optJSONObject("content")
                        ?.optJSONObject("sectionListRenderer")
                        ?.optJSONArray("contents")
                    if (secArr != null) {
                        for (i in 0 until secArr.length()) {
                            val ms = secArr.optJSONObject(i)?.optJSONObject("musicShelfRenderer")
                            val bId = ms?.optJSONObject("bottomEndpoint")
                                ?.optJSONObject("browseEndpoint")
                                ?.optString("browseId")
                            if (!bId.isNullOrBlank()) {
                                allSongsBrowseId = bId
                                break
                            }
                        }
                    }

                    val browseShelves = parseBrowseShelves(json, defaultBadge = "CHANNEL")
                    browseShelves.forEach { s ->
                        if (s.title.contains("VIDEO", ignoreCase = true)) {
                            videos.addAll(s.items.map { it.copy(isVideo = true) })
                        } else {
                            topTracks.addAll(s.items.filterNot { it.isVideo })
                            videos.addAll(s.items.filter { it.isVideo })
                        }
                        albums.addAll(s.playlists)
                    }
                }
            }

            if (!allSongsBrowseId.isNullOrBlank()) {
                getPlaylistTracks(allSongsBrowseId!!)?.tracks?.let { all ->
                    topTracks.addAll(all)
                }
            }

            if (resolvedSubs.isBlank() && matchedArtist?.subtitle?.contains("subscriber", ignoreCase = true) == true) {
                resolvedSubs = matchedArtist.subtitle.substringAfter("•").trim()
            }

            if (topTracks.size < 15) {
                val searched = search(resolvedName, SearchFilter.SONGS).tracks
                val exactOnly = searched.filter {
                    it.artist.contains(resolvedName, ignoreCase = true) ||
                        it.title.contains(resolvedName, ignoreCase = true)
                }
                topTracks.addAll((exactOnly.ifEmpty { searched }).take(20))
            }
            if (videos.isEmpty()) {
                val searchedMv = search("$resolvedName official mv", SearchFilter.VIDEOS).tracks
                val exactMv = searchedMv.filter { it.artist.contains(resolvedName, ignoreCase = true) }
                videos.addAll((exactMv.ifEmpty { searchedMv }).take(12).map { it.copy(isVideo = true) })
            }
            if (albums.isEmpty()) {
                albums.addAll(search(resolvedName, SearchFilter.ALBUMS).playlists.take(8))
            }
            if (resolvedThumb.isBlank()) {
                resolvedThumb = topTracks.firstOrNull()?.highResThumbnail.orEmpty()
            }
            if (resolvedBackdrop.isBlank()) {
                resolvedBackdrop = resolvedThumb
            }

            YuriArtist(
                id = effectiveBrowseId ?: resolvedName.lowercase().replace(" ", "_"),
                name = resolvedName,
                subtitle = resolvedSub,
                subscriberCount = resolvedSubs,
                thumbnailUrl = resolvedThumb,
                backdropUrl = resolvedBackdrop,
                browseId = effectiveBrowseId,
                topTracks = topTracks.distinctBy { it.id },
                videos = videos.distinctBy { it.id },
                albums = albums.distinctBy { it.id }
            )
        }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): SearchResults =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext SearchResults()
            if (filter == SearchFilter.YT_VIDEOS) {
                return@withContext SearchResults(tracks = searchYouTubeGeneral(query))
            }
            val body = JSONObject().apply {
                put("context", webRemixContext())
                put("query", query)
                if (filter.params != null) {
                    put("params", filter.params)
                }
            }
            val json = postInnerTube("search", body) ?: return@withContext SearchResults()
            parseSearchResults(json, filter)
        }

    /**
     * Searches general YouTube videos (beyond YT Music catalog) via InnerTube WEB search,
     * with NewPipeExtractor fallback.
     */
    suspend fun searchYouTubeGeneral(query: String): List<YuriTrack> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val results = mutableListOf<YuriTrack>()
        val body = JSONObject().apply {
            put("context", webContext())
            put("query", query)
            // sp=EgIQAQ%3D%3D restricts YouTube search to Videos (excludes channels/playlists/shorts shelves noise)
            put("params", "EgIQAQ%3D%3D")
        }
        val json = postYouTubeWeb("search", body)
        if (json != null) {
            val sections = json.optJSONObject("contents")
                ?.optJSONObject("twoColumnSearchResultsRenderer")
                ?.optJSONObject("primaryContents")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents")
            if (sections != null) {
                for (i in 0 until sections.length()) {
                    val items = sections.optJSONObject(i)
                        ?.optJSONObject("itemSectionRenderer")
                        ?.optJSONArray("contents") ?: continue
                    for (j in 0 until items.length()) {
                        val v = items.optJSONObject(j)?.optJSONObject("videoRenderer") ?: continue
                        parseWebVideoRenderer(v)?.let { results.add(it) }
                    }
                }
            }
        }
        if (results.isNotEmpty()) return@withContext results.distinctBy { it.id }

        // Fallback to NewPipeExtractor YouTube search
        runCatching {
            ensureInit()
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            extractor.initialPage.items
                .filterIsInstance<org.schabi.newpipe.extractor.stream.StreamInfoItem>()
                .mapNotNull { item ->
                    val vidId = extractYouTubeVideoId(item.url) ?: return@mapNotNull null
                    val thumb = item.thumbnails.maxByOrNull { it.width }?.url
                        ?: "https://i.ytimg.com/vi/$vidId/hqdefault.jpg"
                    val dur = item.duration.coerceAtLeast(0L)
                    YuriTrack(
                        id = vidId,
                        title = item.name ?: return@mapNotNull null,
                        artist = item.uploaderName ?: "YouTube",
                        durationText = if (dur > 0) formatSeconds(dur) else "",
                        durationSeconds = dur,
                        thumbnailUrl = thumb,
                        isVideo = true,
                        isGeneralVideo = true,
                        viewCountText = if (item.viewCount > 0) formatViewCount(item.viewCount) else ""
                    )
                }
        }.getOrDefault(emptyList())
    }

    /**
     * Fetches related YouTube videos via WEB `next` endpoint for general YouTube videos.
     */
    suspend fun getRelatedYouTubeVideos(videoId: String): List<YuriTrack> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("context", webContext())
            put("videoId", videoId)
        }
        val json = postYouTubeWeb("next", body) ?: return@withContext emptyList()
        val results = mutableListOf<YuriTrack>()
        val secondary = json.optJSONObject("contents")
            ?.optJSONObject("twoColumnWatchNextResults")
            ?.optJSONObject("secondaryResults")
            ?.optJSONObject("secondaryResults")
            ?.optJSONArray("results") ?: return@withContext emptyList()

        for (i in 0 until secondary.length()) {
            val item = secondary.optJSONObject(i) ?: continue
            val compact = item.optJSONObject("compactVideoRenderer")
                ?: item.optJSONObject("lockupViewModel")?.let { null }
                ?: continue
            val id = compact.optString("videoId", "")
            if (id.isBlank()) continue
            val title = extractRunsText(compact.optJSONObject("title"))
            if (title.isBlank()) continue
            val artist = extractRunsText(compact.optJSONObject("longBylineText"))
                .ifBlank { extractRunsText(compact.optJSONObject("shortBylineText")) }
                .ifBlank { "YouTube" }
            val durText = extractRunsText(compact.optJSONObject("lengthText"))
            val views = extractRunsText(compact.optJSONObject("shortViewCountText"))
            val thumb = extractThumbnail(compact.optJSONObject("thumbnail"))
                .ifBlank { "https://i.ytimg.com/vi/$id/hqdefault.jpg" }
            results.add(
                YuriTrack(
                    id = id,
                    title = title,
                    artist = artist,
                    durationText = durText,
                    durationSeconds = parseDurationSeconds(durText),
                    thumbnailUrl = thumb,
                    isVideo = true,
                    isGeneralVideo = true,
                    viewCountText = views
                )
            )
        }
        results.distinctBy { it.id }
    }

    private fun parseWebVideoRenderer(v: JSONObject): YuriTrack? {
        val videoId = v.optString("videoId", "")
        if (videoId.isBlank()) return null
        val title = extractRunsText(v.optJSONObject("title"))
        if (title.isBlank()) return null
        val ownerObj = v.optJSONObject("ownerText") ?: v.optJSONObject("longBylineText")
        val channelName = extractRunsText(ownerObj).ifBlank { "YouTube" }
        val channelId = ownerObj?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            ?.takeIf { it.isNotBlank() }
        val durationText = extractRunsText(v.optJSONObject("lengthText"))
        val views = extractRunsText(v.optJSONObject("shortViewCountText"))
            .ifBlank { extractRunsText(v.optJSONObject("viewCountText")) }
        val thumb = extractThumbnail(v.optJSONObject("thumbnail"))
            .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }

        return YuriTrack(
            id = videoId,
            title = title,
            artist = channelName,
            artistBrowseId = channelId,
            durationText = durationText,
            durationSeconds = parseDurationSeconds(durationText),
            thumbnailUrl = thumb,
            isVideo = true,
            isGeneralVideo = true,
            viewCountText = views
        )
    }

    private fun formatSeconds(sec: Long): String {
        val h = sec / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
        else String.format("%d:%02d", m, s)
    }

    private fun formatViewCount(views: Long): String = when {
        views >= 1_000_000_000L -> String.format("%.1fB views", views / 1e9)
        views >= 1_000_000L -> String.format("%.1fM views", views / 1e6)
        views >= 1_000L -> String.format("%.1fK views", views / 1e3)
        else -> "$views views"
    }

    suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("input", query)
        }
        val json = postInnerTube("music/get_search_suggestions", body) ?: return@withContext emptyList()
        val results = mutableListOf<String>()
        val contents = json.optJSONArray("contents") ?: return@withContext emptyList()
        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i)?.optJSONObject("searchSuggestionsSectionRenderer") ?: continue
            val items = section.optJSONArray("contents") ?: continue
            for (j in 0 until items.length()) {
                val renderer = items.optJSONObject(j)?.optJSONObject("searchSuggestionRenderer") ?: continue
                val text = extractRunsText(renderer.optJSONObject("suggestion"))
                if (text.isNotBlank()) results.add(text)
            }
        }
        results.distinct()
    }

    /**
     * Uses YouTube Music's official `next` endpoint (`RDAMVM<videoId>` radio/automix)
     * so the Up Next queue and autoplay follow YT Music's exact recommendation algorithm.
     */
    suspend fun getUpNextQueue(videoId: String, playlistId: String? = null): UpNextResult =
        withContext(Dispatchers.IO) {
            val effectivePlaylistId = playlistId ?: "RDAMVM$videoId"
            val body = JSONObject().apply {
                put("context", webRemixContext())
                put("videoId", videoId)
                put("playlistId", effectivePlaylistId)
                put("isAudioOnly", true)
                put("enablePersistentPlaylistPanel", true)
            }
            val json = postInnerTube("next", body)
                ?: return@withContext UpNextResult(emptyList(), effectivePlaylistId, null, null)

            val tracks = mutableListOf<YuriTrack>()
            var resolvedPlaylistId: String? = effectivePlaylistId
            var lyricsBrowseId: String? = null
            var relatedBrowseId: String? = null

            val watchNext = json.optJSONObject("contents")
                ?.optJSONObject("singleColumnMusicWatchNextResultsRenderer")
                ?.optJSONObject("tabbedRenderer")
                ?.optJSONObject("watchNextTabbedResultsRenderer")

            val tabs = watchNext?.optJSONArray("tabs")
            if (tabs != null) {
                for (i in 0 until tabs.length()) {
                    val tabRenderer = tabs.optJSONObject(i)?.optJSONObject("tabRenderer") ?: continue
                    val title = tabRenderer.optString("title", "").lowercase()
                    val browseEndpoint = tabRenderer.optJSONObject("endpoint")
                        ?.optJSONObject("browseEndpoint")
                    val browseId = browseEndpoint?.optString("browseId")

                    if (title.contains("lyrics") && !browseId.isNullOrBlank()) {
                        lyricsBrowseId = browseId
                    } else if (title.contains("related") && !browseId.isNullOrBlank()) {
                        relatedBrowseId = browseId
                    }

                    val queueItems = tabRenderer.optJSONObject("content")
                        ?.optJSONObject("musicQueueRenderer")
                        ?.optJSONObject("content")
                        ?.optJSONObject("playlistPanelRenderer")

                    if (queueItems != null) {
                        val pid = queueItems.optString("playlistId", "")
                        if (pid.isNotBlank()) resolvedPlaylistId = pid
                        val contents = queueItems.optJSONArray("contents")
                        if (contents != null) {
                            for (j in 0 until contents.length()) {
                                val panelVideo = contents.optJSONObject(j)
                                    ?.optJSONObject("playlistPanelVideoRenderer")
                                if (panelVideo != null) {
                                    parsePlaylistPanelVideo(panelVideo, resolvedPlaylistId)?.let {
                                        tracks.add(it)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            UpNextResult(
                tracks = tracks.distinctBy { it.id },
                playlistId = resolvedPlaylistId,
                lyricsBrowseId = lyricsBrowseId,
                relatedBrowseId = relatedBrowseId
            )
        }

    suspend fun getLyrics(lyricsBrowseId: String): String? = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("browseId", lyricsBrowseId)
        }
        val json = postInnerTube("browse", body) ?: return@withContext null
        val sectionList = json.optJSONObject("contents")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return@withContext null

        for (i in 0 until sectionList.length()) {
            val desc = sectionList.optJSONObject(i)?.optJSONObject("musicDescriptionShelfRenderer")
            if (desc != null) {
                val lyrics = extractRunsText(desc.optJSONObject("description"))
                if (lyrics.isNotBlank()) return@withContext lyrics
            }
        }
        null
    }

    suspend fun getPlaylistTracks(browseId: String): YuriPlaylist? = withContext(Dispatchers.IO) {
        val normalizedId = if (browseId.startsWith("PL") || browseId.startsWith("RD") || browseId.startsWith("OLAK")) {
            "VL$browseId"
        } else {
            browseId
        }
        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("browseId", normalizedId)
        }
        val json = postInnerTube("browse", body) ?: return@withContext null

        var title = "YTM Playlist"
        var subtitle = ""
        var albumArtist = ""
        var thumb = ""
        val tracks = mutableListOf<YuriTrack>()

        // Try twoColumnBrowseResultsRenderer (newer YTM) and singleColumnBrowseResultsRenderer
        val contents = json.optJSONObject("contents")
        val twoCol = contents?.optJSONObject("twoColumnBrowseResultsRenderer")
        val headerObj = twoCol?.optJSONArray("tabs")
            ?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")
            ?.optJSONObject(0)
            ?.optJSONObject("musicResponsiveHeaderRenderer")
            ?: json.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")
            ?: json.optJSONObject("header")?.optJSONObject("musicResponsiveHeaderRenderer")

        if (headerObj != null) {
            title = extractRunsText(headerObj.optJSONObject("title")).ifBlank { title }
            subtitle = extractRunsText(headerObj.optJSONObject("subtitle"))
            albumArtist = extractRunsText(headerObj.optJSONObject("straplineTextOne")).ifBlank {
                artistFromSubtitle(subtitle).takeIf { it != "YT Music" }.orEmpty()
            }
            thumb = extractThumbnail(headerObj.optJSONObject("thumbnail"))
        }

        val secondarySection = twoCol?.optJSONObject("secondaryContents")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")
            ?: contents?.optJSONObject("singleColumnBrowseResultsRenderer")
                ?.optJSONArray("tabs")
                ?.optJSONObject(0)
                ?.optJSONObject("tabRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents")

        if (secondarySection != null) {
            for (i in 0 until secondarySection.length()) {
                val sec = secondarySection.optJSONObject(i) ?: continue
                val shelf = sec.optJSONObject("musicPlaylistShelfRenderer")
                    ?: sec.optJSONObject("musicShelfRenderer")
                    ?: sec.optJSONObject("itemSectionRenderer")
                        ?.optJSONArray("contents")
                        ?.optJSONObject(0)
                        ?.let { it.optJSONObject("musicPlaylistShelfRenderer") ?: it.optJSONObject("musicShelfRenderer") }
                val items = shelf?.optJSONArray("contents") ?: continue
                for (j in 0 until items.length()) {
                    val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                    parseResponsiveListItem(item, forceVideo = false)?.let { parsed ->
                        val withThumb = if (parsed.thumbnailUrl.isBlank()) parsed.copy(thumbnailUrl = thumb) else parsed
                        val withArtist = if (albumArtist.isNotBlank() && (withThumb.artist.isBlank() || withThumb.artist == "YT Music")) {
                            withThumb.copy(artist = albumArtist)
                        } else {
                            withThumb
                        }
                        tracks.add(withArtist)
                    }
                }
            }
        }

        YuriPlaylist(
            id = browseId,
            browseId = normalizedId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumb,
            tracks = tracks,
            isLocal = false
        )
    }

    fun extractFirstUrl(rawText: String): String? {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return null
        return Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(trimmed)?.value
            ?.trimEnd(',', '.', ')', ']', '>', '"', '\'')
    }

    fun extractYouTubeVideoId(rawUrl: String): String? {
        val url = extractFirstUrl(rawUrl) ?: rawUrl.trim()
        if (url.isBlank()) return null
        val isHttpUrl = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
        if (!isHttpUrl) return null
        val regex = Regex(
            "(?:youtube(?:-nocookie)?\\.com/(?:watch\\?(?:.*&)?v=|shorts/|live/|embed/|v/)|youtu\\.be/)([a-zA-Z0-9_-]{11})",
            RegexOption.IGNORE_CASE
        )
        return regex.find(url)?.groupValues?.getOrNull(1)
    }

    /**
     * Resolves playable Audio & Video stream URLs using NewPipeExtractor,
     * respecting selected AudioQuality and VideoQuality.
     */
    suspend fun resolveStreams(
        videoId: String,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        videoQuality: VideoQuality = VideoQuality.P720,
        preferSubtitles: Boolean = false
    ): StreamResult? = withContext(Dispatchers.IO) {
        if (videoId.startsWith("http://", ignoreCase = true) || videoId.startsWith("https://", ignoreCase = true)) {
            return@withContext StreamResult(
                audioUrl = videoId,
                videoUrl = videoId,
                hasVideo = true
            )
        }
        getCachedStream(videoId, audioQuality, videoQuality, preferSubtitles)?.let {
            return@withContext it
        }

        val key = streamCacheKey(videoId, audioQuality, videoQuality, preferSubtitles)
        val existingDeferred = inFlightStreams[key]
        if (existingDeferred != null) {
            return@withContext existingDeferred.await()
        }

        val deferred = CompletableDeferred<StreamResult?>()
        val raced = inFlightStreams.putIfAbsent(key, deferred)
        if (raced != null) {
            return@withContext raced.await()
        }

        try {
            val resolved = resolveStreamsUncached(videoId, audioQuality, videoQuality, preferSubtitles)
            if (resolved != null) {
                putCachedStream(key, resolved)
            }
            deferred.complete(resolved)
            resolved
        } catch (t: CancellationException) {
            // A newer track was selected. Do not turn that normal cancellation into
            // a failed stream (which would incorrectly auto-skip the old track).
            deferred.completeExceptionally(t)
            throw t
        } catch (t: Throwable) {
            deferred.complete(null)
            null
        } finally {
            inFlightStreams.remove(key, deferred)
        }
    }

    private fun resolveStreamsUncached(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        preferSubtitles: Boolean
    ): StreamResult? {
        ensureInit()
        try {
            val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
            extractor.fetchPage()

            val validAudio = extractor.audioStreams.filter { !it.content.isNullOrBlank() }
            val bestAudio = validAudio
                .filter { it.averageBitrate <= audioQuality.maxBitrateKbps }
                .maxByOrNull { it.averageBitrate }
                ?.content
                ?: validAudio.maxByOrNull { it.averageBitrate }?.content

            val validMuxed = extractor.videoStreams.filter { !it.content.isNullOrBlank() }
            val bestMuxedVideo = validMuxed
                .filter { it.height <= videoQuality.maxHeight }
                .maxByOrNull { it.height }
                ?.content
                ?: validMuxed.minByOrNull { it.height }?.content

            val bestVideoOnly = extractor.videoOnlyStreams
                .filter { !it.content.isNullOrBlank() && it.height <= videoQuality.maxHeight }
                .maxByOrNull { it.height }
                ?.content

            val thumb = extractor.thumbnails.maxByOrNull { it.width }?.url
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

            val rawSubs = if (preferSubtitles) {
                runCatching { extractor.getSubtitles(MediaFormat.VTT) }
                    .getOrNull()?.takeIf { it.isNotEmpty() }
                    ?: runCatching { extractor.subtitlesDefault }.getOrNull().orEmpty()
            } else {
                runCatching { extractor.subtitlesDefault }.getOrNull().orEmpty()
            }
            var subtitles = rawSubs.mapNotNull { sub ->
                val subUrl = sub.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val lang = sub.languageTag.orEmpty().ifBlank { "und" }
                val baseLabel = sub.displayLanguageName?.takeIf { it.isNotBlank() }
                    ?: sub.locale?.getDisplayLanguage(java.util.Locale.ENGLISH)?.takeIf { it.isNotBlank() }
                    ?: lang.uppercase()
                val label = if (sub.isAutoGenerated && !baseLabel.contains("auto", ignoreCase = true)) {
                    "$baseLabel (Auto)"
                } else {
                    baseLabel
                }
                VideoSubtitleTrack(
                    languageCode = lang,
                    label = label,
                    url = subUrl,
                    isAutoGenerated = sub.isAutoGenerated
                )
            }
                .sortedBy { it.isAutoGenerated }
                .distinctBy { "${it.languageCode}_${it.isAutoGenerated}" }

            if (subtitles.isEmpty() && preferSubtitles) {
                subtitles = fetchSubtitlesViaAndroidVr(videoId)
            }

            if (bestAudio != null || bestMuxedVideo != null || bestVideoOnly != null) {
                return StreamResult(
                    audioUrl = bestAudio ?: bestMuxedVideo,
                    videoUrl = bestMuxedVideo ?: bestVideoOnly,
                    hasVideo = bestMuxedVideo != null || bestVideoOnly != null,
                    videoOnlyUrl = bestVideoOnly,
                    durationMs = extractor.length * 1000L,
                    title = extractor.name ?: "",
                    artist = extractor.uploaderName ?: "",
                    thumbnailUrl = thumb,
                    subtitles = subtitles
                )
            }
        } catch (_: Exception) {
            // Fall through to InnerTube ANDROID_VR fallback
        }

        return resolveViaAndroidVr(videoId, audioQuality, videoQuality)
    }

    private fun fetchAndroidVrPlayerJson(videoId: String): JSONObject? {
        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "ANDROID_VR")
                    put("clientVersion", "1.60.19")
                    put("deviceMake", "Oculus")
                    put("deviceModel", "Quest 3")
                    put("osName", "Android")
                    put("osVersion", "12")
                    put("hl", "en")
                    put("gl", "US")
                })
            })
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }
        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; Quest 3)")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) null
            else response.body?.string()?.let { JSONObject(it) }
        }
    }

    private fun parseCaptionTracks(json: JSONObject): List<VideoSubtitleTrack> {
        val captionTracks = json.optJSONObject("captions")
            ?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks")
        return buildList {
            if (captionTracks != null) {
                for (i in 0 until captionTracks.length()) {
                    val item = captionTracks.optJSONObject(i) ?: continue
                    val rawBaseUrl = item.optString("baseUrl", "").takeIf { it.isNotBlank() } ?: continue
                    val baseUrl = if (rawBaseUrl.startsWith("/")) "https://www.youtube.com$rawBaseUrl" else rawBaseUrl
                    val vttUrl = if ("fmt=" in baseUrl) baseUrl
                    else if ('?' in baseUrl) "$baseUrl&fmt=vtt"
                    else "$baseUrl?fmt=vtt"
                    val lang = item.optString("languageCode", "und").ifBlank { "und" }
                    val isAuto = item.optString("kind", "") == "asr"
                    val rawName = extractRunsText(item.optJSONObject("name")).ifBlank { lang.uppercase() }
                    val label = if (isAuto && !rawName.contains("auto", ignoreCase = true)) {
                        "$rawName (Auto)"
                    } else {
                        rawName
                    }
                    add(
                        VideoSubtitleTrack(
                            languageCode = lang,
                            label = label,
                            url = vttUrl,
                            isAutoGenerated = isAuto
                        )
                    )
                }
            }
        }.sortedBy { it.isAutoGenerated }.distinctBy { "${it.languageCode}_${it.isAutoGenerated}" }
    }

    private fun fetchSubtitlesViaAndroidVr(videoId: String): List<VideoSubtitleTrack> {
        return try {
            val json = fetchAndroidVrPlayerJson(videoId) ?: return emptyList()
            parseCaptionTracks(json)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun resolveViaAndroidVr(
        videoId: String,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        videoQuality: VideoQuality = VideoQuality.P720
    ): StreamResult? {
        return try {
            val json = fetchAndroidVrPlayerJson(videoId) ?: return null
            val streamingData = json.optJSONObject("streamingData") ?: return null
            val formats = streamingData.optJSONArray("formats") ?: JSONArray()
            val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()

            var muxedUrl: String? = null
            var muxedHeight = 0
            var audioUrl: String? = null
            var bestAudioBitrate = -1
            var fallbackAudioUrl: String? = null
            var fallbackAudioBitrate = -1
            var videoOnlyUrl: String? = null
            var bestVideoOnlyHeight = 0
            val maxAudioBps = audioQuality.maxBitrateKbps * 1000

            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url", "")
                val h = f.optInt("height", 360)
                if (url.isNotBlank() && h <= videoQuality.maxHeight && h >= muxedHeight) {
                    muxedHeight = h
                    muxedUrl = url
                } else if (url.isNotBlank() && muxedUrl == null) {
                    muxedUrl = url
                }
            }
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val mime = f.optString("mimeType", "")
                val url = f.optString("url", "")
                val bitrate = f.optInt("averageBitrate", f.optInt("bitrate", 0))
                val h = f.optInt("height", 0)
                if (mime.startsWith("audio/") && url.isNotBlank()) {
                    if (bitrate <= maxAudioBps && bitrate >= bestAudioBitrate) {
                        bestAudioBitrate = bitrate
                        audioUrl = url
                    }
                    if (bitrate >= fallbackAudioBitrate) {
                        fallbackAudioBitrate = bitrate
                        fallbackAudioUrl = url
                    }
                } else if (mime.startsWith("video/") && url.isNotBlank() && h in 1..videoQuality.maxHeight && h >= bestVideoOnlyHeight) {
                    bestVideoOnlyHeight = h
                    videoOnlyUrl = url
                }
            }
            val selectedAudioUrl = audioUrl ?: fallbackAudioUrl
            val videoDetails = json.optJSONObject("videoDetails")
            val subtitles = parseCaptionTracks(json)

            StreamResult(
                audioUrl = selectedAudioUrl ?: muxedUrl,
                videoUrl = muxedUrl ?: videoOnlyUrl,
                hasVideo = muxedUrl != null || videoOnlyUrl != null,
                videoOnlyUrl = videoOnlyUrl,
                durationMs = (videoDetails?.optString("lengthSeconds", "0")?.toLongOrNull() ?: 0L) * 1000L,
                title = videoDetails?.optString("title", "") ?: "",
                artist = videoDetails?.optString("author", "") ?: "",
                thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                subtitles = subtitles
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Downloads and parses a YouTube WebVTT (or TTML/XML fallback) subtitle track into timed cues. */
    suspend fun fetchVideoSubtitles(url: String): List<SubtitleCue> = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext emptyList()
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                resp.body?.string().orEmpty().removePrefix("\uFEFF")
            }
            if (body.isBlank()) return@withContext emptyList()
            if ("-->" in body) parseVttSubtitles(body) else parseXmlSubtitles(body)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseVttSubtitles(raw: String): List<SubtitleCue> {
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').lines()
        val rawCues = mutableListOf<SubtitleCue>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if ("-->" in line) {
                val arrowIdx = line.indexOf("-->")
                val startPart = line.substring(0, arrowIdx).trim()
                val endPart = line.substring(arrowIdx + 3).trim().substringBefore(' ').substringBefore('\t')
                val startMs = parseTimestampMs(startPart)
                val endMs = parseTimestampMs(endPart)
                i++
                val textLines = mutableListOf<String>()
                while (i < lines.size && lines[i].isNotBlank()) {
                    val cleaned = cleanSubtitleText(lines[i])
                    if (cleaned.isNotBlank()) textLines.add(cleaned)
                    i++
                }
                val text = textLines.distinct().joinToString("\n")
                if (startMs >= 0L && endMs > startMs && text.isNotBlank()) {
                    rawCues.add(SubtitleCue(startMs, endMs, text))
                }
            } else {
                i++
            }
        }
        return collapseRollingCaptions(rawCues)
    }

    private fun parseXmlSubtitles(raw: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val textTagRegex = Regex("<text\\s+[^>]*start=\"([0-9.]+)\"(?:\\s+[^>]*dur=\"([0-9.]+)\")?[^>]*>(.*?)</text>", RegexOption.DOT_MATCHES_ALL)
        for (m in textTagRegex.findAll(raw)) {
            val startSec = m.groupValues[1].toDoubleOrNull() ?: continue
            val durSec = m.groupValues[2].toDoubleOrNull() ?: 3.0
            val text = cleanSubtitleText(m.groupValues[3])
            if (text.isNotBlank()) {
                val startMs = (startSec * 1000.0).toLong()
                val endMs = startMs + (durSec * 1000.0).toLong().coerceAtLeast(500L)
                cues.add(SubtitleCue(startMs, endMs, text))
            }
        }
        if (cues.isNotEmpty()) return collapseRollingCaptions(cues)

        val pTagRegex = Regex("<p\\s+[^>]*begin=\"([^\"]+)\"[^>]*end=\"([^\"]+)\"[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
        for (m in pTagRegex.findAll(raw)) {
            val startMs = parseTimestampMs(m.groupValues[1])
            val endMs = parseTimestampMs(m.groupValues[2])
            val text = cleanSubtitleText(m.groupValues[3])
            if (startMs >= 0L && endMs > startMs && text.isNotBlank()) {
                cues.add(SubtitleCue(startMs, endMs, text))
            }
        }
        if (cues.isNotEmpty()) return collapseRollingCaptions(cues)

        val srv3Regex = Regex("<p\\s+[^>]*t=\"([0-9]+)\"(?:\\s+[^>]*d=\"([0-9]+)\")?[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
        for (m in srv3Regex.findAll(raw)) {
            val startMs = m.groupValues[1].toLongOrNull() ?: continue
            val durMs = (m.groupValues[2].toLongOrNull() ?: 3000L).coerceAtLeast(500L)
            val text = cleanSubtitleText(m.groupValues[3])
            if (text.isNotBlank()) {
                cues.add(SubtitleCue(startMs, startMs + durMs, text))
            }
        }
        return collapseRollingCaptions(cues)
    }

    private fun collapseRollingCaptions(rawCues: List<SubtitleCue>): List<SubtitleCue> {
        if (rawCues.isEmpty()) return emptyList()
        val sorted = rawCues.sortedBy { it.startMs }
        val out = mutableListOf<SubtitleCue>()
        for (rawCue in sorted) {
            // Skip near-zero flash cues (e.g., 10ms YouTube ASR transition cues)
            if (rawCue.endMs - rawCue.startMs < 120L && out.isNotEmpty()) continue
            val prev = out.lastOrNull()
            var cueText = rawCue.text
            if (prev != null && rawCue.startMs <= prev.endMs + 400L) {
                val prevLines = prev.text.lines().map { it.trim() }.filter { it.isNotBlank() }
                val curLines = cueText.lines().map { it.trim() }.filter { it.isNotBlank() }
                val maxOverlap = minOf(prevLines.size, curLines.size)
                var overlap = 0
                for (k in maxOverlap downTo 1) {
                    if (prevLines.takeLast(k) == curLines.take(k)) {
                        overlap = k
                        break
                    }
                }
                if (overlap > 0) {
                    val remaining = curLines.drop(overlap)
                    if (remaining.isEmpty()) {
                        out[out.lastIndex] = prev.copy(endMs = maxOf(prev.endMs, rawCue.endMs))
                        continue
                    }
                    cueText = remaining.joinToString("\n")
                }
            }
            val cue = if (cueText == rawCue.text) rawCue else rawCue.copy(text = cueText)
            if (prev != null && prev.text == cue.text && cue.startMs <= prev.endMs + 250L) {
                out[out.lastIndex] = prev.copy(endMs = maxOf(prev.endMs, cue.endMs))
                continue
            }
            if (prev != null && cue.startMs < prev.endMs) {
                // Trim previous cue end so two cues don't overlap simultaneously
                if (cue.startMs > prev.startMs) {
                    out[out.lastIndex] = prev.copy(endMs = cue.startMs)
                }
            }
            out.add(cue)
        }
        return out
    }

    private fun parseTimestampMs(ts: String): Long {
        val clean = ts.trim().replace(',', '.').removeSuffix("s")
        if (':' !in clean) {
            val sec = clean.toDoubleOrNull() ?: return -1L
            return (sec * 1000.0).toLong()
        }
        val parts = clean.split(':')
        return when (parts.size) {
            2 -> {
                val min = parts[0].toLongOrNull() ?: return -1L
                val sec = parts[1].toDoubleOrNull() ?: return -1L
                min * 60_000L + (sec * 1000.0).toLong()
            }
            3 -> {
                val hr = parts[0].toLongOrNull() ?: return -1L
                val min = parts[1].toLongOrNull() ?: return -1L
                val sec = parts[2].toDoubleOrNull() ?: return -1L
                hr * 3_600_000L + min * 60_000L + (sec * 1000.0).toLong()
            }
            else -> -1L
        }
    }

    private fun cleanSubtitleText(raw: String): String {
        val withBreaks = raw.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        val noTags = withBreaks.replace(Regex("<[^>]+>"), "")
        val decoded = noTags
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("&#(\\d+);")) { m ->
                m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
            }
            .replace(Regex("&#x([0-9a-fA-F]+);")) { m ->
                m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
            }
        return decoded.lines()
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    // --- JSON Parsers ---

    private fun parseBrowseShelves(json: JSONObject, defaultBadge: String): List<HomeShelf> {
        val shelves = mutableListOf<HomeShelf>()
        val sectionContents = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")
            ?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return shelves

        for (i in 0 until sectionContents.length()) {
            val section = sectionContents.optJSONObject(i) ?: continue
            val musicShelf = section.optJSONObject("musicShelfRenderer")
            if (musicShelf != null) {
                val shelfTitle = extractRunsText(musicShelf.optJSONObject("title")).ifBlank { "SONGS" }
                val isVideoShelf = shelfTitle.contains("video", ignoreCase = true)
                val shelfItems = musicShelf.optJSONArray("contents")
                val shelfTracks = mutableListOf<YuriTrack>()
                if (shelfItems != null) {
                    for (j in 0 until shelfItems.length()) {
                        val r = shelfItems.optJSONObject(j)
                            ?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                        parseResponsiveListItem(r, forceVideo = isVideoShelf)?.let { shelfTracks.add(it) }
                    }
                }
                if (shelfTracks.isNotEmpty()) {
                    shelves.add(
                        HomeShelf(
                            title = shelfTitle.uppercase(),
                            badge = defaultBadge,
                            items = shelfTracks
                        )
                    )
                }
            }

            val carousel = section.optJSONObject("musicCarouselShelfRenderer")
            if (carousel != null) {
                val header = carousel.optJSONObject("header")
                    ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                val title = extractRunsText(header?.optJSONObject("title")).ifBlank { "YT MUSIC MIX" }
                val isVideoCarousel = title.contains("video", ignoreCase = true)
                val strapline = extractRunsText(header?.optJSONObject("strapline"))
                val items = carousel.optJSONArray("contents") ?: continue
                val tracks = mutableListOf<YuriTrack>()
                val playlists = mutableListOf<YuriPlaylist>()

                for (j in 0 until items.length()) {
                    val obj = items.optJSONObject(j) ?: continue
                    obj.optJSONObject("musicResponsiveListItemRenderer")?.let { r ->
                        parseResponsiveListItem(r, forceVideo = isVideoCarousel)?.let { tracks.add(it) }
                    }
                    obj.optJSONObject("musicTwoRowItemRenderer")?.let { r ->
                        val watchEp = r.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")
                        val watchId = watchEp?.optString("videoId")
                        val browseId = r.optJSONObject("navigationEndpoint")
                            ?.optJSONObject("browseEndpoint")
                            ?.optString("browseId")
                        val itemTitle = extractRunsText(r.optJSONObject("title"))
                        val itemSub = extractRunsText(r.optJSONObject("subtitle"))
                        val thumb = extractThumbnail(r.optJSONObject("thumbnailRenderer"))

                        if (!watchId.isNullOrBlank() && itemTitle.isNotBlank()) {
                            tracks.add(
                                YuriTrack(
                                    id = watchId,
                                    title = itemTitle,
                                    artist = artistFromSubtitle(itemSub),
                                    thumbnailUrl = thumb,
                                    isVideo = isVideoCarousel || isWatchEndpointVideo(watchEp) ||
                                        itemSub.contains("views", ignoreCase = true) ||
                                        itemSub.contains("ditonton", ignoreCase = true)
                                )
                            )
                        } else if (!browseId.isNullOrBlank() && itemTitle.isNotBlank() &&
                            (browseId.startsWith("VL") || browseId.startsWith("MPRE") || browseId.startsWith("PL"))
                        ) {
                            playlists.add(
                                YuriPlaylist(
                                    id = browseId,
                                    browseId = browseId,
                                    title = itemTitle,
                                    subtitle = itemSub,
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                        Unit
                    }
                }

                if (tracks.isNotEmpty() || playlists.isNotEmpty()) {
                    shelves.add(
                        HomeShelf(
                            title = title.uppercase(),
                            subtitle = strapline,
                            badge = defaultBadge,
                            items = tracks,
                            playlists = playlists
                        )
                    )
                }
            }
        }
        return shelves
    }

    private fun parseSearchResults(json: JSONObject, filter: SearchFilter): SearchResults {
        val tracks = mutableListOf<YuriTrack>()
        val playlists = mutableListOf<YuriPlaylist>()
        val artists = mutableListOf<YuriArtist>()

        val sectionContents = json.optJSONObject("contents")
            ?.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")
            ?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return SearchResults()

        for (i in 0 until sectionContents.length()) {
            val section = sectionContents.optJSONObject(i) ?: continue
            val card = section.optJSONObject("musicCardShelfRenderer")
            if (card != null) {
                val title = extractRunsText(card.optJSONObject("title"))
                val subtitle = extractRunsText(card.optJSONObject("subtitle"))
                val videoId = card.optJSONObject("onTap")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId")
                val cardBrowseId = card.optJSONObject("onTap")
                    ?.optJSONObject("browseEndpoint")
                    ?.optString("browseId")
                val thumb = extractThumbnail(card.optJSONObject("thumbnail"))
                if (!videoId.isNullOrBlank() && title.isNotBlank()) {
                    tracks.add(
                        YuriTrack(
                            id = videoId,
                            title = title,
                            artist = artistFromSubtitle(subtitle),
                            thumbnailUrl = thumb,
                            isVideo = filter == SearchFilter.VIDEOS
                        )
                    )
                } else if (!cardBrowseId.isNullOrBlank() && cardBrowseId.startsWith("UC") && title.isNotBlank()) {
                    artists.add(
                        YuriArtist(
                            id = cardBrowseId,
                            name = title,
                            subtitle = subtitle.ifBlank { "Artist" },
                            thumbnailUrl = thumb,
                            browseId = cardBrowseId
                        )
                    )
                }
            }

            // YouTube Music now returns results in three shapes:
            //  - musicShelfRenderer   (old: "Songs", "Videos"… lists)
            //  - itemSectionRenderer  (new: ~25 sections with ONE item each)
            //  - musicCardShelfRenderer.contents (the top-result card's own songs)
            // Reading only musicShelfRenderer made one-word searches show a single result.
            val contents = section.optJSONObject("musicShelfRenderer")?.optJSONArray("contents")
                ?: section.optJSONObject("itemSectionRenderer")?.optJSONArray("contents")
                ?: card?.optJSONArray("contents")
                ?: continue
            for (j in 0 until contents.length()) {
                val renderer = contents.optJSONObject(j)
                    ?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                val browseEndpoint = renderer.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                val browseId = browseEndpoint?.optString("browseId")
                val pageType = browseEndpoint?.optJSONObject("browseEndpointContextSupportedConfigs")
                    ?.optJSONObject("browseEndpointContextMusicConfig")
                    ?.optString("pageType")
                    .orEmpty()

                when {
                    // Podcasts / shows: not music, skip
                    pageType.contains("PODCAST") || browseId?.startsWith("MPSP") == true -> Unit

                    !browseId.isNullOrBlank() && (
                        pageType == "MUSIC_PAGE_TYPE_ARTIST" ||
                            pageType == "MUSIC_PAGE_TYPE_USER_CHANNEL" ||
                            filter == SearchFilter.ARTISTS ||
                            (pageType.isBlank() && browseId.startsWith("UC"))
                        ) -> parseArtistFromResponsiveItem(renderer, browseId)?.let { artists.add(it) }

                    !browseId.isNullOrBlank() && (
                        pageType == "MUSIC_PAGE_TYPE_ALBUM" ||
                            pageType == "MUSIC_PAGE_TYPE_PLAYLIST" ||
                            filter == SearchFilter.PLAYLISTS || filter == SearchFilter.ALBUMS ||
                            browseId.startsWith("VL") || browseId.startsWith("MPRE")
                        ) -> parsePlaylistFromResponsiveItem(renderer, browseId)?.let { playlists.add(it) }

                    browseId.isNullOrBlank() ->
                        parseResponsiveListItem(renderer, forceVideo = filter == SearchFilter.VIDEOS)
                            ?.let { t ->
                                // Songs inside the artist "top result" card omit the artist name
                                val cardArtist = card?.let { extractRunsText(it.optJSONObject("title")) }
                                val missingArtist = t.artist.startsWith("Song") || t.artist.startsWith("Video") ||
                                    t.artist.matches(Regex("\\d+:\\d{2}.*"))
                                tracks.add(
                                    if (cardArtist != null && cardArtist.isNotBlank() && missingArtist) t.copy(artist = cardArtist)
                                    else t
                                )
                            }
                }
            }
        }

        return SearchResults(
            tracks = tracks.distinctBy { it.id },
            playlists = playlists.distinctBy { it.id },
            artists = artists.distinctBy { it.id }
        )
    }

    private fun parseArtistFromResponsiveItem(
        renderer: JSONObject,
        browseId: String
    ): YuriArtist? {
        val flex = renderer.optJSONArray("flexColumns") ?: return null
        val name = extractRunsText(
            flex.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        )
        if (name.isBlank()) return null
        val subtitle = extractRunsText(
            flex.optJSONObject(1)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        )
        val thumb = extractThumbnail(renderer.optJSONObject("thumbnail"))
        return YuriArtist(
            id = browseId,
            name = name,
            subtitle = subtitle.ifBlank { "Artist" },
            thumbnailUrl = thumb,
            browseId = browseId
        )
    }

    private fun parsePlaylistFromResponsiveItem(
        renderer: JSONObject,
        browseId: String
    ): YuriPlaylist? {
        val flex = renderer.optJSONArray("flexColumns") ?: return null
        val title = extractRunsText(
            flex.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        )
        if (title.isBlank()) return null
        val subtitle = extractRunsText(
            flex.optJSONObject(1)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        )
        val thumb = extractThumbnail(renderer.optJSONObject("thumbnail"))
        return YuriPlaylist(
            id = browseId,
            browseId = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumb
        )
    }

    private fun isWatchEndpointVideo(watchEndpoint: JSONObject?): Boolean {
        val mvType = watchEndpoint
            ?.optJSONObject("watchEndpointMusicSupportedConfigs")
            ?.optJSONObject("watchEndpointMusicConfig")
            ?.optString("musicVideoType")
            .orEmpty()
        return mvType == "MUSIC_VIDEO_TYPE_OMV" || mvType == "MUSIC_VIDEO_TYPE_UGC"
    }

    private fun parseResponsiveListItem(renderer: JSONObject, forceVideo: Boolean): YuriTrack? {
        val overlayWatch = renderer.optJSONObject("overlay")
            ?.optJSONObject("musicItemThumbnailOverlayRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("musicPlayButtonRenderer")
            ?.optJSONObject("playNavigationEndpoint")
            ?.optJSONObject("watchEndpoint")

        val flex = renderer.optJSONArray("flexColumns")
        val titleCol = flex?.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
        val titleRuns = titleCol?.optJSONArray("runs")
        val titleWatch = titleRuns?.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("watchEndpoint")

        val playlistItemVideoId = renderer.optJSONObject("playlistItemData")?.optString("videoId")
        val videoId = overlayWatch?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: titleWatch?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: playlistItemVideoId?.takeIf { it.isNotBlank() }
            ?: return null

        val playlistId = overlayWatch?.optString("playlistId")?.takeIf { it.isNotBlank() }
            ?: titleWatch?.optString("playlistId")?.takeIf { it.isNotBlank() }

        val title = extractRunsText(titleCol)
        if (title.isBlank()) return null

        val metaObj = flex?.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
        val metaText = extractRunsText(metaObj)
        val parts = metaText.split("•").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.firstOrNull()?.equals("Episode", ignoreCase = true) == true) return null
        val durationPart = parts.lastOrNull { it.matches(Regex("\\d+:\\d{2}(:\\d{2})?")) } ?: ""
        val viewCountPart = parts.firstOrNull {
            Regex("(?i).*(views?|ditonton|plays?|kali diputar).*").matches(it)
        }.orEmpty()
        val artistPart = parts.firstOrNull {
            !it.equals("Song", ignoreCase = true) &&
                !it.equals("Video", ignoreCase = true) &&
                it != durationPart &&
                it != viewCountPart
        } ?: parts.firstOrNull { it != durationPart && it != viewCountPart }.orEmpty().ifBlank { "YT Music" }

        var artistBrowseId: String? = null
        val metaRuns = metaObj?.optJSONArray("runs")
        if (metaRuns != null) {
            for (k in 0 until metaRuns.length()) {
                val bId = metaRuns.optJSONObject(k)
                    ?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                    ?.optString("browseId")
                if (!bId.isNullOrBlank() && bId.startsWith("UC")) {
                    artistBrowseId = bId
                    break
                }
            }
        }

        val isVideo = forceVideo ||
            isWatchEndpointVideo(overlayWatch ?: titleWatch) ||
            metaText.contains("Video", ignoreCase = true) ||
            metaText.contains("views", ignoreCase = true) ||
            metaText.contains("ditonton", ignoreCase = true)
        val thumb = extractThumbnail(renderer.optJSONObject("thumbnail"))

        return YuriTrack(
            id = videoId,
            title = title,
            artist = artistPart,
            artistBrowseId = artistBrowseId,
            durationText = durationPart,
            durationSeconds = parseDurationSeconds(durationPart),
            thumbnailUrl = thumb,
            isVideo = isVideo,
            viewCountText = viewCountPart,
            playlistId = playlistId
        )
    }

    /**
     * YT Music subtitles look like "Song • She & Him • 2:51" or "Video • Artist • 1.2M views".
     * Keep only the artist: drop the type word, durations, view/play counts and years.
     * (Previously "She & Him • 2:51" ended up as the artist name.)
     */
    private fun artistFromSubtitle(subtitle: String): String {
        val typeWords = setOf("song", "video", "single", "album", "ep", "episode", "podcast", "playlist", "lagu")
        val counts = Regex("(?i).*\\b(views|view|plays|x ditonton|ditonton|diputar)\\b.*")
        val duration = Regex("\\d+:\\d{2}(:\\d{2})?")
        val year = Regex("(19|20)\\d{2}")
        val artist = subtitle.split("•")
            .map { it.trim() }
            .firstOrNull { part ->
                part.isNotBlank() &&
                    part.lowercase() !in typeWords &&
                    !part.matches(duration) &&
                    !part.matches(year) &&
                    !part.matches(counts)
            }
        return artist ?: subtitle.ifBlank { "YT Music" }
    }

    private fun parsePlaylistPanelVideo(renderer: JSONObject, playlistId: String?): YuriTrack? {
        val videoId = renderer.optString("videoId", "")
        if (videoId.isBlank()) return null
        val title = extractRunsText(renderer.optJSONObject("title"))
        if (title.isBlank()) return null
        val longByline = extractRunsText(renderer.optJSONObject("longBylineText"))
        val shortByline = extractRunsText(renderer.optJSONObject("shortBylineText"))
        val artist = shortByline.ifBlank { longByline.substringBefore("•").trim() }.ifBlank { "YT Music" }
        val durationText = extractRunsText(renderer.optJSONObject("lengthText"))
        val thumb = extractThumbnail(renderer.optJSONObject("thumbnail"))
        val watchEp = renderer.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")
        val navPlaylistId = watchEp
            ?.optString("playlistId")
            ?.takeIf { it.isNotBlank() }

        return YuriTrack(
            id = videoId,
            title = title,
            artist = artist,
            durationText = durationText,
            durationSeconds = parseDurationSeconds(durationText),
            thumbnailUrl = thumb,
            isVideo = isWatchEndpointVideo(watchEp),
            playlistId = navPlaylistId ?: playlistId
        )
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText", "")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text", "") ?: "")
        }
        return sb.toString().trim()
    }

    private fun extractThumbnail(obj: JSONObject?): String {
        if (obj == null) return ""
        val thumbnails = obj.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?: obj.optJSONArray("thumbnails")
            ?: return ""
        if (thumbnails.length() == 0) return ""
        return thumbnails.optJSONObject(thumbnails.length() - 1)?.optString("url", "") ?: ""
    }

    private fun parseDurationSeconds(durationText: String): Long {
        if (durationText.isBlank()) return 0L
        val parts = durationText.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0L
        }
    }
}
