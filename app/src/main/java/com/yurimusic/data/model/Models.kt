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

package com.yurimusic.data.model

data class YuriTrack(
    val id: String,
    val title: String,
    val artist: String,
    val artistBrowseId: String? = null,
    val album: String = "",
    val durationText: String = "",
    val durationSeconds: Long = 0L,
    val thumbnailUrl: String = "",
    val isVideo: Boolean = false,
    val playlistId: String? = null,
    val params: String? = null
) {
    val highResThumbnail: String
        get() = if (thumbnailUrl.isNotBlank()) {
            thumbnailUrl
                .replace("w120-h120", "w544-h544")
                .replace("w60-h60", "w544-h544")
                .replace("=w120", "=w544")
                .replace("hqdefault.jpg", "maxresdefault.jpg")
        } else {
            "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        }
}

data class YuriArtist(
    val id: String,
    val name: String,
    val subtitle: String = "Artist",
    val subscriberCount: String = "",
    val thumbnailUrl: String = "",
    val backdropUrl: String = "",
    val browseId: String? = null,
    val topTracks: List<YuriTrack> = emptyList(),
    val videos: List<YuriTrack> = emptyList(),
    val albums: List<YuriPlaylist> = emptyList()
)

data class YuriPlaylist(
    val id: String,
    val browseId: String = id,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String = "",
    val tracks: List<YuriTrack> = emptyList(),
    val isLocal: Boolean = false
)

data class HomeShelf(
    val title: String,
    val subtitle: String = "",
    val badge: String = "YTM MIX",
    val items: List<YuriTrack> = emptyList(),
    val playlists: List<YuriPlaylist> = emptyList(),
    val artists: List<YuriArtist> = emptyList()
)

enum class SearchFilter(val label: String, val params: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D"),
    VIDEOS("Videos", "EgWKAQIQAWoKEAMQBBAJEAoQBQ%3D%3D"),
    ARTISTS("Artists", "EgWKAQIgAWoKEAMQBBAJEAoQBQ%3D%3D"),
    PLAYLISTS("Playlists", "EgWKAQIoAWoKEAMQBBAJEAoQBQ%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAMQBBAJEAoQBQ%3D%3D")
}

data class SearchResults(
    val tracks: List<YuriTrack> = emptyList(),
    val playlists: List<YuriPlaylist> = emptyList(),
    val artists: List<YuriArtist> = emptyList()
)

data class UpNextResult(
    val tracks: List<YuriTrack>,
    val playlistId: String?,
    val lyricsBrowseId: String?,
    val relatedBrowseId: String?
)

data class StreamResult(
    val audioUrl: String?,
    val videoUrl: String?,
    val hasVideo: Boolean = false,
    val videoOnlyUrl: String? = null,
    val durationMs: Long = 0L,
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = ""
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

enum class AudioQuality(val label: String, val maxBitrateKbps: Int) {
    HIGH("High (Best)", 999),
    MEDIUM("Medium (128k)", 140),
    LOW("Data Saver (64k)", 75)
}

enum class VideoQuality(val label: String, val maxHeight: Int) {
    P1080("1080p HD", 1080),
    P720("720p HD", 720),
    P480("480p SD", 480),
    P360("360p Saver", 360)
}

enum class PlayerMode(val label: String) {
    AUDIO("SONG"),
    VIDEO("VIDEO")
}

enum class RepeatMode(val label: String) {
    OFF("OFF"),
    ALL("REPEAT ALL"),
    ONE("REPEAT 1")
}

enum class EqualizerPreset(val label: String, val bandLevels: List<Short>) {
    FLAT("FLAT // PURE", listOf(0, 0, 0, 0, 0)),
    ROCK_MITSUKI("MITSUKI ROCK", listOf(450, 200, -100, 300, 500)),
    BASS_BOOST("DEEP BASS", listOf(650, 450, 100, 0, 100)),
    ANIME_VOCAL("AYA VOCAL", listOf(-100, 150, 450, 400, 200)),
    LOFI_CD_SHOP("CD SHOP LO-FI", listOf(300, 200, 50, -200, -350)),
    LIVE_HOUSE("LIVE HOUSE", listOf(500, 250, 100, 350, 450))
}

enum class MoodPreset(val label: String, val query: String, val tag: String) {
    GREEN_YURI("Green Yuri", "indie rock alternative shoegaze japanese rock", "SIDE A"),
    JROCK_ANIME("J-Rock / Anime", "japanese rock anime opening", "LIVE"),
    GRUNGE_90S("90s Grunge", "nirvana smashing pumpkins 90s alternative rock", "VINYL"),
    CITY_POP("Night Drive", "japanese city pop midnight chill", "TAPE"),
    INDIE_CHILL("After School", "indie bedroom pop acoustic chill", "CHILL"),
    HIGH_ENERGY("Riot / Punk", "punk rock energetic guitar riff", "LOUD")
}

object OnboardingCatalog {
    val starterArtists = listOf(
        "Kessoku Band",
        "Asian Kung-Fu Generation",
        "Sheena Ringo",
        "YOASOBI",
        "Ado",
        "Nirvana",
        "Hitsujibungaku",
        "CreepHyp",
        "Radiohead",
        "Vaundy",
        "King Gnu",
        "Fujii Kaze",
        "My Bloody Valentine",
        "Green Day",
        "tuki.",
        "Yorushika"
    )

    val starterGenres = listOf(
        "J-Rock",
        "Indie Rock",
        "90s Grunge",
        "Vocaloid / Utaite",
        "Anime OST",
        "Shoegaze",
        "City Pop",
        "Lo-Fi Chill"
    )
}
