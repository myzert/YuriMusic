/*
 * YuriMusic - an Android music player for YouTube Music
 * Copyright (C) 2026 myzert
 *
 * Parametric EQ engine built on Equalizer314 by bearinmindcat
 * (https://github.com/bearinmindcat/Equalizer314, GPL-3.0). The DynamicsProcessing
 * setup and band writing below are adapted from Equalizer314's
 * DynamicsProcessingManager; the DSP math lives unchanged in ./eq314/.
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

package com.yurimusic.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import com.yurimusic.audio.eq314.BiquadFilter
import com.yurimusic.audio.eq314.ParametricEqualizer
import com.yurimusic.audio.eq314.ParametricToDpConverter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * YuriMusic's equalizer: a parametric EQ (bell / low shelf / high shelf bands with
 * frequency, gain and Q) rendered through Android's 128-band DynamicsProcessing on
 * YuriMusic's own audio session only, so other apps are never affected.
 *
 * The curve → DynamicsProcessing conversion is Equalizer314's ParametricToDpConverter,
 * which places the 128 cutoffs adaptively along the curve so narrow bands stay accurate.
 * If a phone can't create DynamicsProcessing, a basic android Equalizer follows the curve.
 */
object YuriEqEngine {

    private const val TAG = "YuriEqEngine"
    private const val PREFS = "yuri_eq314"

    /** Low latency is what a music/video player needs (Equalizer314's 40 ms setting). */
    private const val FRAME_MS = 40f

    enum class BandType(val label: String, val filter: BiquadFilter.FilterType) {
        BELL("Bell", BiquadFilter.FilterType.BELL),
        LOW_SHELF("Low shelf", BiquadFilter.FilterType.LOW_SHELF),
        HIGH_SHELF("High shelf", BiquadFilter.FilterType.HIGH_SHELF)
    }

    data class Band(val type: BandType, val freq: Float, val gainDb: Float, val q: Double)

    data class State(
        val enabled: Boolean = true,
        val bands: List<Band> = defaultBands(),
        val preampDb: Float = 0f,
        val presetName: String = "Flat",
        /** "DynamicsProcessing · 128 bands", "Basic equalizer" or "Not attached". */
        val engineLabel: String = "Not attached"
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    const val MIN_GAIN = -12f
    const val MAX_GAIN = 12f
    const val MIN_FREQ = 20f
    const val MAX_FREQ = 20000f

    /** Five bands at the classic 60 · 230 · 910 · 3.6k · 14k positions. */
    fun defaultBands(): List<Band> = listOf(
        Band(BandType.LOW_SHELF, 60f, 0f, 0.707),
        Band(BandType.BELL, 230f, 0f, 1.0),
        Band(BandType.BELL, 910f, 0f, 1.0),
        Band(BandType.BELL, 3600f, 0f, 1.0),
        Band(BandType.HIGH_SHELF, 14000f, 0f, 0.707)
    )

    /** Same positions as [defaultBands], gains in dB. */
    fun bandsFromGains(gains: List<Float>): List<Band> =
        defaultBands().mapIndexed { i, b -> b.copy(gainDb = gains.getOrElse(i) { 0f }) }

    // ------------------------------------------------------------------ engine

    private var appContext: Context? = null
    private var sessionId = 0
    private var dp: DynamicsProcessing? = null
    private var dpBandCount = 0
    private var fallback: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var normalizerEnabled = false
    private var normalizerGainMb = 600
    private var sampleRate = 48000

    private val worker = HandlerThread("YuriEqWorker").apply { start() }
    private val workerHandler = Handler(worker.looper)
    @Volatile private var pendingWrite: Runnable? = null

    /** Load saved settings (call once, early). */
    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val bands = prefs.getString("bands", null)?.let { decodeBands(it) } ?: defaultBands()
        _state.value = State(
            enabled = prefs.getBoolean("enabled", true),
            bands = bands,
            preampDb = prefs.getFloat("preamp", 0f),
            presetName = prefs.getString("preset", null) ?: "Flat"
        )
        val store = com.yurimusic.data.local.LocalLibraryStore(context)
        normalizerEnabled = store.getFlag("audio_normalizer", false)
        normalizerGainMb = store.getAudioNormalizerLevel().gainMb
        sampleRate = (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
            ?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
            ?.takeIf { it in 8000..384000 } ?: 48000
    }

    /** Attach to the player's audio session (again whenever the session id changes). */
    fun attach(context: Context, audioSessionId: Int) {
        init(context)
        if (audioSessionId <= 0) return
        workerHandler.post {
            if (audioSessionId == sessionId && (dp != null || fallback != null)) return@post
            releaseEffects()
            sessionId = audioSessionId
            if (!createDynamicsProcessing()) createFallback()
            createOrUpdateNormalizer()
            writeNow()
        }
    }

    fun release() {
        workerHandler.post {
            releaseEffects()
            sessionId = 0
            updateLabel("Not attached")
        }
    }

    // ------------------------------------------------------------------ edits (from the UI)

    fun setEnabled(enabled: Boolean) = edit { it.copy(enabled = enabled) }

    fun setPreamp(db: Float) = edit { it.copy(preampDb = db.coerceIn(-12f, 6f)) }

    fun setBand(index: Int, band: Band) = edit { s ->
        if (index !in s.bands.indices) return@edit s
        val clean = band.copy(
            freq = band.freq.coerceIn(MIN_FREQ, MAX_FREQ),
            gainDb = band.gainDb.coerceIn(MIN_GAIN, MAX_GAIN),
            q = band.q.coerceIn(0.2, 8.0)
        )
        s.copy(bands = s.bands.toMutableList().also { it[index] = clean }, presetName = "Custom")
    }

    fun loadPreset(name: String, bands: List<Band>) = edit { it.copy(bands = bands, presetName = name) }

    fun reset() = edit { it.copy(bands = defaultBands(), preampDb = 0f, presetName = "Flat") }

    private inline fun edit(change: (State) -> State) {
        val next = change(_state.value)
        _state.value = next
        save(next)
        scheduleWrite()
    }

    // ------------------------------------------------------------------ graph

    /** Curve in dB at [freq] for the UI graph (same math the audio uses). */
    fun responseDb(bands: List<Band>, freqs: FloatArray): FloatArray {
        val eq = buildEq(bands)
        return FloatArray(freqs.size) { eq.getFrequencyResponse(freqs[it]) }
    }

    private fun buildEq(bands: List<Band>): ParametricEqualizer =
        ParametricEqualizer(sampleRate).apply {
            clearBands()
            bands.forEach { addBand(it.freq, it.gainDb, it.type.filter, it.q) }
        }

    // ------------------------------------------------------------------ DynamicsProcessing

    private fun createDynamicsProcessing(): Boolean {
        ParametricToDpConverter.deviceSampleRateHz = sampleRate.toFloat()
        ParametricToDpConverter.frameDurationMs = FRAME_MS
        // 128 = AIDL ceiling; 127 and 32 for HALs that refuse more (as in Equalizer314)
        for (count in intArrayOf(128, 127, 32)) {
            ParametricToDpConverter.setNumBands(count)
            val bands = ParametricToDpConverter.numBands
            try {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,          // stereo
                    true, bands, // pre-EQ: the curve
                    true, 1,     // MBC allocated with one passthrough band (Wavelet / Equalizer314 pattern)
                    false, 0,    // no post-EQ
                    true         // limiter: keeps boosts from clipping
                ).setPreferredFrameDuration(FRAME_MS).build()
                val effect = DynamicsProcessing(0, sessionId, config)
                val passthrough = DynamicsProcessing.MbcBand(false, 20000f, 1f, 100f, 1f, 0f, 0f, -120f, 1f, 0f, 0f)
                effect.setMbcBandByChannelIndex(0, 0, passthrough)
                effect.setMbcBandByChannelIndex(1, 0, passthrough)
                val limiter = DynamicsProcessing.Limiter(true, true, 0, 1f, 60f, 10f, -1f, 0f)
                effect.setLimiterByChannelIndex(0, limiter)
                effect.setLimiterByChannelIndex(1, limiter)
                dp = effect
                dpBandCount = bands
                updateLabel("DynamicsProcessing · $bands bands")
                return true
            } catch (e: Throwable) {
                Log.w(TAG, "DynamicsProcessing with $bands bands failed", e)
            }
        }
        return false
    }

    private fun createFallback() {
        fallback = runCatching { Equalizer(0, sessionId) }.getOrNull()
        updateLabel(if (fallback != null) "Basic equalizer" else "Not available")
    }

    fun setNormalizer(enabled: Boolean, gainMb: Int) {
        normalizerEnabled = enabled
        normalizerGainMb = gainMb.coerceIn(0, 1500)
        workerHandler.post { createOrUpdateNormalizer() }
    }

    private fun createOrUpdateNormalizer() {
        if (sessionId <= 0) return
        if (loudnessEnhancer == null && normalizerEnabled) {
            loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        }
        loudnessEnhancer?.let { le ->
            runCatching {
                le.setTargetGain(normalizerGainMb)
                le.enabled = normalizerEnabled
            }
        }
    }

    private fun releaseEffects() {
        pendingWrite?.let { workerHandler.removeCallbacks(it) }
        pendingWrite = null
        runCatching { dp?.enabled = false; dp?.release() }
        runCatching { fallback?.enabled = false; fallback?.release() }
        runCatching { loudnessEnhancer?.enabled = false; loudnessEnhancer?.release() }
        dp = null
        fallback = null
        loudnessEnhancer = null
        dpBandCount = 0
    }

    /** Coalesce slider drags: only the latest state is converted and written. */
    private fun scheduleWrite() {
        pendingWrite?.let { workerHandler.removeCallbacks(it) }
        val job = Runnable { writeNow() }
        pendingWrite = job
        workerHandler.postDelayed(job, 40L)
    }

    /** Runs on the worker thread. */
    private fun writeNow() {
        pendingWrite = null
        val s = _state.value
        dp?.let { effect ->
            try {
                if (!s.enabled) {
                    effect.enabled = false
                    return
                }
                ParametricToDpConverter.setNumBands(dpBandCount)
                val converted = ParametricToDpConverter.convertFeatureAware(buildEq(s.bands), null, false)
                // Equalizer314's auto-gain: lower everything so the loudest band sits at ≤ 0 dB
                val peak = converted.gains.maxOrNull() ?: 0f
                val autoGain = if (peak > 0f) -peak else 0f
                effect.setInputGainbyChannel(0, s.preampDb + autoGain)
                effect.setInputGainbyChannel(1, s.preampDb + autoGain)
                val n = converted.cutoffs.size
                val eqObj = DynamicsProcessing.Eq(true, true, n)
                for (i in 0 until n) {
                    eqObj.setBand(i, DynamicsProcessing.EqBand(true, converted.cutoffs[i], converted.gains[i]))
                }
                effect.setPreEqByChannelIndex(0, eqObj)
                effect.setPreEqByChannelIndex(1, eqObj)
                effect.enabled = true
            } catch (e: Throwable) {
                Log.w(TAG, "DynamicsProcessing write failed", e)
            }
            return
        }
        fallback?.let { eq ->
            try {
                eq.enabled = s.enabled
                if (!s.enabled) return
                // Sample the parametric curve at each fixed band's centre
                val range = eq.bandLevelRange
                val centres = FloatArray(eq.numberOfBands.toInt()) { eq.getCenterFreq(it.toShort()) / 1000f }
                val curve = responseDb(s.bands, centres)
                for (i in centres.indices) {
                    val mB = ((curve[i] + s.preampDb) * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                    eq.setBandLevel(i.toShort(), mB.toShort())
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Fallback equalizer write failed", e)
            }
        }
    }

    private fun updateLabel(label: String) {
        _state.value = _state.value.copy(engineLabel = label)
    }

    // ------------------------------------------------------------------ persistence

    private fun save(s: State) {
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("enabled", s.enabled)
            ?.putFloat("preamp", s.preampDb)
            ?.putString("preset", s.presetName)
            ?.putString("bands", encodeBands(s.bands))
            ?.apply()
    }

    private fun encodeBands(bands: List<Band>) =
        bands.joinToString(";") { "${it.type.name},${it.freq},${it.gainDb},${it.q}" }

    private fun decodeBands(raw: String): List<Band>? = runCatching {
        raw.split(";").map { part ->
            val (t, f, g, q) = part.split(",")
            Band(BandType.valueOf(t), f.toFloat(), g.toFloat(), q.toDouble())
        }
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}
