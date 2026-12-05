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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap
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

    private const val ENDPOINT = "https://translate.googleapis.com/translate_a/single"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** Whole-song results, keyed by mode + lines. */
    private val cache = ConcurrentHashMap<String, List<String>>()

    /** Per-line romanizations, shared across songs (choruses repeat a lot). */
    private val lineRomanCache = ConcurrentHashMap<String, String>()

    // ------------------------------------------------------------------ romanization

    /**
     * Romanizes every line (Japanese → romaji, Korean → romaja, Chinese → pinyin,
     * Cyrillic/Thai/Arabic/… → Latin). Always returns exactly one entry per input line;
     * lines that are blank or already Latin come back unchanged.
     */
    suspend fun romajiLines(lines: List<String>): List<String> =
        withContext(Dispatchers.IO) {
            if (lines.isEmpty()) return@withContext emptyList()
            val cacheKey = "rm:${lines.hashCode()}"
            cache[cacheKey]?.let { return@withContext it }

            // Only lines with non-Latin script need work; everything else passes through.
            val todo = lines.indices.filter { needsRomanization(lines[it]) }
            if (todo.isEmpty()) return@withContext lines.also { cache[cacheKey] = it }

            val result = lines.toMutableList()
            val remote = mutableListOf<Int>()
            for (i in todo) {
                val line = lines[i]
                val cached = lineRomanCache[line.trim()]
                when {
                    cached != null -> result[i] = cached
                    // Pure kana and pure Hangul can be romanized offline, exactly.
                    isKanaOnly(line) -> result[i] = toRomaji(line)
                    isHangulOnly(line) -> result[i] = hangulToRoman(line)
                    else -> remote += i
                }
            }

            if (remote.isNotEmpty()) {
                val unique = remote.map { lines[it].trim() }.distinct()
                val romanized = romanizeRemote(unique)
                for (i in remote) {
                    val r = romanized[lines[i].trim()]
                    result[i] = r ?: localFallback(lines[i])
                }
            }

            // Only cache when every line was actually resolved remotely or locally.
            if (remote.all { lineRomanCache.containsKey(lines[it].trim()) }) cache[cacheKey] = result
            result
        }

    /**
     * Tries one batched request first; if Google's romanization doesn't keep one line per
     * input line, falls back to one small request per line (few at a time).
     */
    private suspend fun romanizeRemote(unique: List<String>): Map<String, String> {
        val out = HashMap<String, String>()
        val batched = runCatching { fetchRomanization(unique.joinToString("\n")) }.getOrNull()
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            // Offline or rate-limited: don't hammer the server line by line, use local fallback.
            ?: return out
        if (batched.size == unique.size) {
            unique.forEachIndexed { idx, line -> out[line] = batched[idx] }
        }
        if (out.size < unique.size) {
            val missing = unique.filter { it !in out }
            val gate = Semaphore(4)
            coroutineScope {
                missing.map { line ->
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            line to runCatching { fetchRomanization(line) }.getOrNull()
                        }
                    }
                }.awaitAll()
            }.forEach { (line, r) ->
                if (!r.isNullOrBlank()) out[line] = r.replace('\n', ' ').trim()
            }
        }
        out.forEach { (k, v) -> lineRomanCache[k] = v }
        return out
    }

    /** Returns the source-language transliteration Google gives for [text], or null. */
    private fun fetchRomanization(text: String): String? {
        val root = post(text, tl = "en", romanize = true) ?: return null
        val sentences = root.optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until sentences.length()) {
            val item = sentences.optJSONArray(i) ?: continue
            // Transliteration entries are [null, null, targetTranslit, sourceTranslit].
            if (!item.isNull(0)) continue
            val src = item.optStringOrNull(3)
            if (!src.isNullOrBlank()) sb.append(src)
        }
        return sb.toString().takeIf { it.isNotBlank() }
    }

    private fun localFallback(line: String): String =
        if (line.any { it.isHangul() }) hangulToRoman(toRomaji(line)) else toRomaji(line)

    // ------------------------------------------------------------------ translation

    suspend fun translateLines(lines: List<String>, targetLang: String): List<String> =
        withContext(Dispatchers.IO) {
            if (lines.isEmpty()) return@withContext emptyList()
            val cacheKey = "$targetLang:${lines.hashCode()}"
            cache[cacheKey]?.let { return@withContext it }

            // Translate only non-blank lines, then put the results back where they belong.
            val idx = lines.indices.filter { lines[it].isNotBlank() }
            if (idx.isEmpty()) return@withContext lines
            val src = idx.map { lines[it].trim() }

            val translated = runCatching { fetchTranslation(src, targetLang) }.getOrNull()
                ?: return@withContext lines
            val result = lines.toMutableList()
            idx.forEachIndexed { k, i -> result[i] = translated.getOrNull(k) ?: lines[i] }
            cache[cacheKey] = result
            result
        }

    /**
     * Translates [lines] in one request and splits the answer back into lines using the
     * original text Google echoes for each sentence, so the output stays line-aligned even
     * when Google splits a line into several sentences.
     */
    private fun fetchTranslation(lines: List<String>, targetLang: String): List<String>? {
        val root = post(lines.joinToString("\n"), tl = targetLang, romanize = false) ?: return null
        val sentences = root.optJSONArray(0) ?: return null
        val out = mutableListOf<String>()
        val current = StringBuilder()
        for (i in 0 until sentences.length()) {
            val item = sentences.optJSONArray(i) ?: continue
            val trans = item.optStringOrNull(0) ?: continue
            val orig = item.optStringOrNull(1).orEmpty()
            current.append(trans.replace('\n', ' '))
            // A newline in the source (or the translation) closes the current lyric line.
            if (orig.endsWith("\n") || trans.endsWith("\n")) {
                out += current.toString().trim()
                current.clear()
            }
        }
        if (current.isNotBlank()) out += current.toString().trim()
        return if (out.size == lines.size) out else {
            // Last resort: Google merged lines somewhere. Use plain newline splitting if it fits.
            val flat = (0 until sentences.length())
                .mapNotNull { sentences.optJSONArray(it)?.optStringOrNull(0) }
                .joinToString("")
                .split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            if (flat.size == lines.size) flat else List(lines.size) { out.getOrNull(it) ?: lines[it] }
        }
    }

    // ------------------------------------------------------------------ http

    /** POST so long lyrics never hit URL-length limits. */
    private fun post(text: String, tl: String, romanize: Boolean): JSONArray? {
        val url = buildString {
            append(ENDPOINT).append("?client=gtx&sl=auto&tl=").append(tl).append("&dt=t")
            if (romanize) append("&dt=rm")
        }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0")
            .post(FormBody.Builder().add("q", text).build())
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string() ?: return null
            if (!raw.startsWith("[")) return null // HTML "sorry" page when rate limited
            return JSONArray(raw)
        }
    }

    private fun JSONArray.optStringOrNull(i: Int): String? =
        if (i >= length() || isNull(i)) null else (opt(i) as? String)

    // ------------------------------------------------------------------ script detection

    private fun Char.isKana() = this in '\u3040'..'\u30FF' || this in '\u31F0'..'\u31FF' || this == 'ー'
    private fun Char.isHan() = this in '\u4E00'..'\u9FFF' || this in '\u3400'..'\u4DBF' || this == '々'
    private fun Char.isHangul() = this in '\uAC00'..'\uD7A3'

    /** True if the line contains letters outside basic/extended Latin. */
    private fun needsRomanization(line: String): Boolean =
        line.any { it.isLetter() && it.code > 0x24F }

    private fun isKanaOnly(line: String) =
        line.any { it.isKana() } && line.none { it.isHan() || it.isHangul() || (it.isLetter() && it.code > 0x24F && !it.isKana()) }

    private fun isHangulOnly(line: String) =
        line.any { it.isHangul() } && line.none { it.isLetter() && it.code > 0x24F && !it.isHangul() }

    // ------------------------------------------------------------------ Hangul (offline)

    private val choseong = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
    private val jungseong = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
    private val jongseong = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")

    /** Revised Romanization of Korean, syllable by syllable (no sound-change rules). */
    fun hangulToRoman(input: String): String = buildString {
        for (ch in input) {
            if (ch.isHangul()) {
                val s = ch.code - 0xAC00
                val l = s / (21 * 28)
                val v = (s % (21 * 28)) / 28
                val t = s % 28
                append(choseong[l]).append(jungseong[v]).append(jongseong[t])
            } else append(ch)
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
        // Extended combos (mostly from katakana loanwords, which are normalized to hiragana)
        "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
        "てぃ" to "ti", "でぃ" to "di", "とぅ" to "tu", "どぅ" to "du",
        "うぃ" to "wi", "うぇ" to "we", "うぉ" to "wo",
        "しぇ" to "she", "じぇ" to "je", "ちぇ" to "che", "いぇ" to "ye",
        "ゔぁ" to "va", "ゔぃ" to "vi", "ゔぇ" to "ve", "ゔぉ" to "vo", "ゔ" to "vu",
        "ぢゃ" to "ja", "ぢゅ" to "ju", "ぢょ" to "jo",
        "ゃ" to "ya", "ゅ" to "yu", "ょ" to "yo", "ゎ" to "wa", "ゐ" to "i", "ゑ" to "e",
        "っ" to "", "・" to " ", "「" to "\"", "」" to "\"", "！" to "!", "？" to "?",
        "　" to " ", "、" to ", ", "。" to "."
    )
}
