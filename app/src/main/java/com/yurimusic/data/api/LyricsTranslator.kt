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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class LyricsDisplayMode(val label: String) {
    ORIGINAL("ORIG"),
    ROMAJI("ROMAJI"),
    TRANSLATE("TRANSLATE")
}

enum class TargetLanguage(val code: String, val label: String) {
    INDONESIAN("id", "Indonesia"),
    ENGLISH("en", "English"),
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어"),
    SPANISH("es", "Español"),
    CHINESE("zh-CN", "中文"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    ARABIC("ar", "العربية"),
    THAI("th", "ไทย")
}

object LyricsTranslator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val cache = mutableMapOf<String, List<String>>()

    suspend fun romajiLines(lines: List<String>): List<String> =
        withContext(Dispatchers.IO) {
            if (lines.isEmpty()) return@withContext emptyList()
            val cacheKey = "rm:${lines.hashCode()}"
            cache[cacheKey]?.let { return@withContext it }

            val hasKanji = lines.any { line -> line.any { it in '\u4E00'..'\u9FAF' } }
            if (!hasKanji) {
                val local = lines.map { toRomaji(it) }
                cache[cacheKey] = local
                return@withContext local
            }

            return@withContext try {
                val joined = lines.joinToString("\n")
                val encoded = URLEncoder.encode(joined, "UTF-8")
                // tl=en&dt=t&dt=rm reliably returns full Kanji+Kana romanization in sentences[*][3]
                val url =
                    "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=t&dt=rm&q=$encoded"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0")
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext lines.map { toRomaji(it) }
                    val raw = resp.body?.string() ?: return@withContext lines.map { toRomaji(it) }
                    val root = JSONArray(raw)
                    val sentences = root.optJSONArray(0) ?: return@withContext lines.map { toRomaji(it) }
                    val sb = StringBuilder()
                    for (i in 0 until sentences.length()) {
                        val item = sentences.optJSONArray(i) ?: continue
                        val rm3 = item.optString(3, "")
                        val rm2 = item.optString(2, "")
                        val chosen = when {
                            rm3.isNotBlank() && rm3 != "null" -> rm3
                            rm2.isNotBlank() && rm2 != "null" -> rm2
                            else -> ""
                        }
                        if (chosen.isNotBlank()) {
                            sb.append(chosen)
                        }
                    }
                    val result = sb.toString().lines().filter { it.isNotBlank() }
                    val aligned = if (result.size == lines.size) {
                        result
                    } else if (result.isNotEmpty()) {
                        List(lines.size) { idx -> result.getOrElse(idx) { toRomaji(lines[idx]) } }
                    } else {
                        lines.map { toRomaji(it) }
                    }
                    cache[cacheKey] = aligned
                    aligned
                }
            } catch (_: Exception) {
                lines.map { toRomaji(it) }
            }
        }

    suspend fun translateLines(lines: List<String>, targetLang: String): List<String> =
        withContext(Dispatchers.IO) {
            if (lines.isEmpty()) return@withContext emptyList()
            val cacheKey = "$targetLang:${lines.hashCode()}"
            cache[cacheKey]?.let { return@withContext it }

            return@withContext try {
                val joined = lines.joinToString("\n")
                val encoded = URLEncoder.encode(joined, "UTF-8")
                val url =
                    "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=$encoded"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0")
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext lines
                    val raw = resp.body?.string() ?: return@withContext lines
                    val root = JSONArray(raw)
                    val sentences = root.optJSONArray(0) ?: return@withContext lines
                    val sb = StringBuilder()
                    for (i in 0 until sentences.length()) {
                        sb.append(sentences.optJSONArray(i)?.optString(0) ?: "")
                    }
                    val translated = sb.toString().lines()
                    val aligned = if (translated.size == lines.size) {
                        translated
                    } else {
                        // Pad or trim to match line count
                        List(lines.size) { idx -> translated.getOrElse(idx) { lines[idx] } }
                    }
                    cache[cacheKey] = aligned
                    aligned
                }
            } catch (_: Exception) {
                lines
            }
        }

    /**
     * Converts Hiragana/Katakana to Romaji; preserves Kanji/Latin characters cleanly.
     */
    fun toRomaji(input: String): String {
        if (input.isBlank()) return input
        // Normalize Katakana to Hiragana first
        val hira = buildString {
            for (ch in input) {
                if (ch in '\u30A1'..'\u30F6') {
                    append((ch.code - 0x60).toChar())
                } else {
                    append(ch)
                }
            }
        }

        val out = StringBuilder()
        var i = 0
        while (i < hira.length) {
            val ch = hira[i]
            if (ch == 'っ' && i + 1 < hira.length) {
                val next = kanaMap[hira.substring(i + 1, (i + 3).coerceAtMost(hira.length))]
                    ?: kanaMap[hira[i + 1].toString()]
                if (next != null && next.isNotEmpty()) {
                    out.append(next[0])
                    i++
                    continue
                }
            }
            if (ch == 'ー' && out.isNotEmpty()) {
                val last = out.last()
                if (last in listOf('a', 'i', 'u', 'e', 'o')) out.append(last)
                i++
                continue
            }
            val two = if (i + 1 < hira.length) hira.substring(i, i + 2) else ""
            val twoMatch = kanaMap[two]
            if (twoMatch != null) {
                out.append(twoMatch)
                i += 2
                continue
            }
            val oneMatch = kanaMap[ch.toString()]
            if (oneMatch != null) {
                out.append(oneMatch)
            } else {
                out.append(ch)
            }
            i++
        }
        return out.toString()
    }

    private val kanaMap = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o",
        "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
        "さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so",
        "た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to",
        "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
        "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
        "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
        "や" to "ya", "ゆ" to "yu", "よ" to "yo",
        "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
        "わ" to "wa", "を" to "wo", "ん" to "n",
        "が" to "ga", "ぎ" to "gi", "ぐ" to "gu", "げ" to "ge", "ご" to "go",
        "ざ" to "za", "じ" to "ji", "ず" to "zu", "ぜ" to "ze", "ぞ" to "zo",
        "だ" to "da", "ぢ" to "ji", "づ" to "zu", "で" to "de", "ど" to "do",
        "ば" to "ba", "び" to "bi", "ぶ" to "bu", "べ" to "be", "ぼ" to "bo",
        "ぱ" to "pa", "ぴ" to "pi", "ぷ" to "pu", "ぺ" to "pe", "ぽ" to "po",
        "ぁ" to "a", "ぃ" to "i", "ぅ" to "u", "ぇ" to "e", "ぉ" to "o",
        "　" to " ", "、" to ", ", "。" to "."
    )
}
