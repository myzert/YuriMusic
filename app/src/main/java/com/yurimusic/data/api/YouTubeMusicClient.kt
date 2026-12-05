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
import com.yurimusic.data.model.UpNextResult
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.data.model.YuriArtist
import com.yurimusic.data.model.YuriPlaylist
import com.yurimusic.data.model.YuriTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import java.util.concurrent.TimeUnit

object YouTubeMusicClient {

    private const val YTM_API_BASE = "https://music.youtube.com/youtubei/v1"
    private const val WEB_REMIX_VERSION = "1.20241127.01.00"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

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

    suspend fun searchArtistChannels(query: String): List<YuriArtist> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            search(query, SearchFilter.ARTISTS).artists
        }

    suspend fun fetchHome(
        favoriteChannels: List<YuriArtist> = emptyList(),
        preferredArtists: List<String> = emptyList(),
        preferredGenres: List<String> = emptyList()
    ): List<HomeShelf> = withContext(Dispatchers.IO) {
        val shelves = mutableListOf<HomeShelf>()

        // Resolve real UC... channels from favoriteChannels first, then fallback to preferredArtists
        val resolvedChannels = mutableListOf<YuriArtist>()
        resolvedChannels.addAll(favoriteChannels.filter { !it.browseId.isNullOrBlank() })

        val missingNames = preferredArtists.filter { name ->
            resolvedChannels.none { it.name.equals(name, ignoreCase = true) }
        }
        missingNames.take(5).forEach { name ->
            findBestArtistMatch(name)?.let { resolvedChannels.add(it) }
        }

        // 1. Personalized "For You" Shelf fetched directly from each real UC... Artist Channel
        val forYouTracks = mutableListOf<YuriTrack>()
        resolvedChannels.take(4).forEach { channel ->
            val profile = getArtistProfile(channel.name, channel.browseId)
            forYouTracks.addAll(profile.topTracks.take(4))
        }
        if (forYouTracks.size < 6) {
            val genreSeed = preferredGenres.take(2).joinToString(" ").ifBlank { "japanese rock indie alternative" }
            forYouTracks.addAll(search(genreSeed, SearchFilter.SONGS).tracks.take(10 - forYouTracks.size))
        }
        val cleanForYou = forYouTracks.distinctBy { it.id }.shuffled().take(12)
        if (cleanForYou.isNotEmpty()) {
            shelves.add(
                HomeShelf(
                    title = "For You",
                    subtitle = if (resolvedChannels.isNotEmpty()) {
                        "From channels: ${resolvedChannels.take(3).joinToString(", ") { it.name }}"
                    } else "Daily Mix • Acid Lime Selection",
                    badge = "FOR YOU",
                    items = cleanForYou
                )
            )
        }

        // 2. Favorite & Recommended Official Artist Channels Shelf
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

        // 3. Official YT Music Home / Explore Shelves
        val homeJson = postInnerTube(
            "browse",
            JSONObject().apply {
                put("context", webRemixContext())
                put("browseId", "FEmusic_home")
            }
        )
        if (homeJson != null) {
            shelves.addAll(parseBrowseShelves(homeJson, defaultBadge = "YTM HOME"))
        }

        if (shelves.size <= 2) {
            val exploreJson = postInnerTube(
                "browse",
                JSONObject().apply {
                    put("context", webRemixContext())
                    put("browseId", "FEmusic_explore")
                }
            )
            if (exploreJson != null) {
                shelves.addAll(parseBrowseShelves(exploreJson, defaultBadge = "EXPLORE"))
            }
        }

        shelves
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

    fun extractYouTubeVideoId(rawUrl: String): String? {
        val url = rawUrl.trim()
        if (url.isBlank()) return null
        val isHttpUrl = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
        if (!isHttpUrl) return null
        val regex = Regex(
            "(?:youtube\\.com/(?:watch\\?(?:.*&)?v=|shorts/|live/|embed/)|youtu\\.be/|music\\.youtube\\.com/watch\\?(?:.*&)?v=)([a-zA-Z0-9_-]{11})",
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
        videoQuality: VideoQuality = VideoQuality.P720
    ): StreamResult? = withContext(Dispatchers.IO) {
        if (videoId.startsWith("http://", ignoreCase = true) || videoId.startsWith("https://", ignoreCase = true)) {
            return@withContext StreamResult(
                audioUrl = videoId,
                videoUrl = videoId,
                hasVideo = true
            )
        }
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

            if (bestAudio != null || bestMuxedVideo != null) {
                return@withContext StreamResult(
                    audioUrl = bestAudio ?: bestMuxedVideo,
                    videoUrl = bestMuxedVideo,
                    hasVideo = bestMuxedVideo != null,
                    videoOnlyUrl = bestVideoOnly,
                    durationMs = extractor.length * 1000L,
                    title = extractor.name ?: "",
                    artist = extractor.uploaderName ?: "",
                    thumbnailUrl = thumb
                )
            }
        } catch (_: Exception) {
            // Fall through to InnerTube ANDROID_VR fallback
        }

        resolveViaAndroidVr(videoId)
    }

    private fun resolveViaAndroidVr(videoId: String): StreamResult? {
        return try {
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

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val json = JSONObject(response.body?.string() ?: return null)
                val streamingData = json.optJSONObject("streamingData") ?: return null
                val formats = streamingData.optJSONArray("formats") ?: JSONArray()
                val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()

                var muxedUrl: String? = null
                var audioUrl: String? = null
                var bestBitrate = 0

                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val url = f.optString("url", "")
                    if (url.isNotBlank()) {
                        muxedUrl = url
                    }
                }
                for (i in 0 until adaptive.length()) {
                    val f = adaptive.optJSONObject(i) ?: continue
                    val mime = f.optString("mimeType", "")
                    val url = f.optString("url", "")
                    val bitrate = f.optInt("bitrate", 0)
                    if (mime.startsWith("audio/") && url.isNotBlank() && bitrate >= bestBitrate) {
                        bestBitrate = bitrate
                        audioUrl = url
                    }
                }
                val videoDetails = json.optJSONObject("videoDetails")
                StreamResult(
                    audioUrl = audioUrl ?: muxedUrl,
                    videoUrl = muxedUrl,
                    hasVideo = muxedUrl != null,
                    durationMs = (videoDetails?.optString("lengthSeconds", "0")?.toLongOrNull() ?: 0L) * 1000L,
                    title = videoDetails?.optString("title", "") ?: "",
                    artist = videoDetails?.optString("author", "") ?: "",
                    thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                )
            }
        } catch (_: Exception) {
            null
        }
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
                        val watchId = r.optJSONObject("navigationEndpoint")
                            ?.optJSONObject("watchEndpoint")
                            ?.optString("videoId")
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
                                    isVideo = isVideoCarousel || itemSub.contains("views", ignoreCase = true)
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

        val metaText = extractRunsText(
            flex?.optJSONObject(1)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        )
        val parts = metaText.split("•").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.firstOrNull()?.equals("Episode", ignoreCase = true) == true) return null
        val durationPart = parts.lastOrNull { it.matches(Regex("\\d+:\\d{2}(:\\d{2})?")) } ?: ""
        val artistPart = parts.firstOrNull {
            !it.equals("Song", ignoreCase = true) &&
                !it.equals("Video", ignoreCase = true) &&
                it != durationPart
        } ?: metaText.ifBlank { "YT Music" }

        val isVideo = forceVideo || metaText.contains("Video", ignoreCase = true) ||
            metaText.contains("views", ignoreCase = true)
        val thumb = extractThumbnail(renderer.optJSONObject("thumbnail"))

        return YuriTrack(
            id = videoId,
            title = title,
            artist = artistPart,
            durationText = durationPart,
            durationSeconds = parseDurationSeconds(durationPart),
            thumbnailUrl = thumb,
            isVideo = isVideo,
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
        val navPlaylistId = renderer.optJSONObject("navigationEndpoint")
            ?.optJSONObject("watchEndpoint")
            ?.optString("playlistId")
            ?.takeIf { it.isNotBlank() }

        return YuriTrack(
            id = videoId,
            title = title,
            artist = artist,
            durationText = durationText,
            durationSeconds = parseDurationSeconds(durationText),
            thumbnailUrl = thumb,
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
