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

package com.yurimusic.discord

import com.yurimusic.data.model.DiscordOnlineStatus
import com.yurimusic.data.model.YuriTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.min
import kotlin.random.Random

sealed class DiscordRpcConnectionState {
    data object Disconnected : DiscordRpcConnectionState()
    data object Connecting : DiscordRpcConnectionState()
    data class Connected(val username: String) : DiscordRpcConnectionState()
    data class Error(val message: String) : DiscordRpcConnectionState()
}

data class DiscordRpcConfig(
    val enabled: Boolean = false,
    val token: String = "",
    val onlineStatus: DiscordOnlineStatus = DiscordOnlineStatus.ONLINE,
    val appName: String = "YuriMusic",
    val applicationId: String = "",
    val showTimestamps: Boolean = true,
    val hideWhenPaused: Boolean = false,
    val showAlbumAndMode: Boolean = true,
    val showCoverAndIcon: Boolean = true,
    val showGetYuriButton: Boolean = true
)

/**
 * Discord Gateway v10 WebSocket Rich Presence client ("Listening to YuriMusic")
 * with External Asset proxying for song cover art, app icon, and "Get YuriMusic" button.
 */
object DiscordRpcManager {

    private const val GATEWAY_URL = "wss://gateway.discord.gg/?v=10&encoding=json"
    private const val API_BASE = "https://discord.com/api/v9"
    private const val ACTIVITY_TYPE_LISTENING = 2
    private const val YURI_ICON_URL =
        "https://raw.githubusercontent.com/myzert/YuriMusic/main/app/src/main/res/drawable-nodpi/ic_yuri_launcher.jpg"
    private const val YURI_RELEASES_URL = "https://github.com/myzert/YuriMusic/releases"
    private const val FALLBACK_APP_ID = "1576880641528569907"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val NON_RETRYABLE_CODES = setOf(4004, 4010, 4011, 4012, 4013, 4014)

    private val wsClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
    }

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val executor = Executors.newSingleThreadScheduledExecutor()
    private val assetExecutor = Executors.newSingleThreadExecutor()
    private val externalAssetCache = ConcurrentHashMap<String, String>()

    private val _connectionState = MutableStateFlow<DiscordRpcConnectionState>(DiscordRpcConnectionState.Disconnected)
    val connectionState: StateFlow<DiscordRpcConnectionState> = _connectionState.asStateFlow()

    private var webSocket: WebSocket? = null
    private var heartbeatFuture: ScheduledFuture<*>? = null
    private var reconnectFuture: ScheduledFuture<*>? = null
    private var awaitingAck = false
    private var seq: Int? = null
    private var sessionId: String? = null
    private var resumeGatewayUrl: String? = null
    private var reconnectAttempt = 0
    private var intentionalClose = false
    private var isReady = false

    private var resolvedAutoAppId: String? = null
    private var cachedTokenForAppId: String? = null

    private var config = DiscordRpcConfig()
    private var currentTrack: YuriTrack? = null
    private var isPlaying = false
    private var positionMs = 0L
    private var durationMs = 0L
    private var privateSession = false

    /**
     * Basic structural verification for a Discord token (3 base64/signature segments separated by dots).
     */
    fun isValidTokenFormat(raw: String): Boolean {
        val token = raw.trim().removeSurrounding("\"")
        if (token.length < 40 || token.contains(" ")) return false
        val parts = token.split('.')
        return parts.size == 3 && parts.all { it.length >= 6 }
    }

    /**
     * Opens a temporary Gateway handshake to verify that [rawToken] authenticates cleanly.
     * Returns the authenticated Discord username on success, or an error message on failure.
     */
    suspend fun verifyConnection(rawToken: String): Result<String> = withContext(Dispatchers.IO) {
        val token = rawToken.trim().removeSurrounding("\"")
        if (!isValidTokenFormat(token)) {
            return@withContext Result.failure(IllegalArgumentException("Format token Discord tidak valid."))
        }

        suspendCancellableCoroutine { cont ->
            var finished = false
            var testWs: WebSocket? = null
            val timeoutFuture = executor.schedule({
                if (!finished) {
                    finished = true
                    runCatching { testWs?.close(1000, "Verify timeout") }
                    if (cont.isActive) {
                        cont.resume(Result.failure(IllegalStateException("Timeout saat menghubungi Discord Gateway.")))
                    }
                }
            }, 12, TimeUnit.SECONDS)

            val req = Request.Builder().url(GATEWAY_URL).build()
            testWs = wsClient.newWebSocket(req, object : WebSocketListener() {
                override fun onMessage(ws: WebSocket, text: String) {
                    val obj = runCatching { JSONObject(text) }.getOrNull() ?: return
                    when (obj.optInt("op", -1)) {
                        10 -> {
                            val identify = JSONObject().apply {
                                put("op", 2)
                                put("d", JSONObject().apply {
                                    put("token", token)
                                    put("properties", JSONObject().apply {
                                        put("os", "Android")
                                        put("browser", "Discord Android")
                                        put("device", "Discord Android")
                                    })
                                })
                            }
                            ws.send(identify.toString())
                        }
                        0 -> {
                            if (obj.optString("t") == "READY" && !finished) {
                                finished = true
                                timeoutFuture.cancel(false)
                                val username = obj.optJSONObject("d")
                                    ?.optJSONObject("user")
                                    ?.optString("username")
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Discord User"
                                ws.close(1000, "Verified")
                                if (cont.isActive) cont.resume(Result.success(username))
                            }
                        }
                    }
                }

                override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                    if (!finished) {
                        finished = true
                        timeoutFuture.cancel(false)
                        val msg = if (code == 4004) "Token ditolak Discord (4004 Authentication failed)."
                        else "Koneksi ditutup ($code): $reason"
                        if (cont.isActive) cont.resume(Result.failure(IllegalStateException(msg)))
                    }
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    if (!finished) {
                        finished = true
                        timeoutFuture.cancel(false)
                        val msg = t.message ?: "Gagal terhubung ke Discord Gateway."
                        if (cont.isActive) cont.resume(Result.failure(IllegalStateException(msg)))
                    }
                }
            })

            cont.invokeOnCancellation {
                timeoutFuture.cancel(false)
                runCatching { testWs?.close(1000, "Cancelled") }
            }
        }
    }

    fun applyConfig(newConfig: DiscordRpcConfig) {
        executor.execute {
            val cleaned = newConfig.copy(
                token = newConfig.token.trim().removeSurrounding("\""),
                appName = newConfig.appName.trim().ifBlank { "YuriMusic" },
                applicationId = newConfig.applicationId.trim()
            )
            val tokenChanged = cleaned.token != config.token
            config = cleaned
            if (tokenChanged) {
                resolvedAutoAppId = null
                cachedTokenForAppId = null
                externalAssetCache.clear()
            }

            if (!cleaned.enabled || cleaned.token.isBlank() || privateSession) {
                disconnectInternal(clearSession = tokenChanged)
                return@execute
            }

            if (!isValidTokenFormat(cleaned.token)) {
                disconnectInternal(clearSession = true)
                _connectionState.value = DiscordRpcConnectionState.Error("Format token tidak valid")
                return@execute
            }

            if (tokenChanged || webSocket == null) {
                disconnectInternal(clearSession = tokenChanged)
                connectInternal()
            } else if (isReady) {
                sendPresenceUpdateInternal()
                prefetchAssetsForCurrentTrack()
            }
        }
    }

    fun updatePlayback(
        track: YuriTrack?,
        playing: Boolean,
        posMs: Long,
        durMs: Long,
        isPrivateSession: Boolean
    ) {
        executor.execute {
            val privateChanged = privateSession != isPrivateSession
            val trackChanged = currentTrack?.id != track?.id
            currentTrack = track
            isPlaying = playing
            positionMs = posMs.coerceAtLeast(0L)
            durationMs = durMs.coerceAtLeast(0L)
            privateSession = isPrivateSession

            if (privateChanged) {
                if (privateSession) {
                    disconnectInternal(clearSession = false)
                } else if (config.enabled && isValidTokenFormat(config.token)) {
                    connectInternal()
                }
                return@execute
            }

            if (config.enabled && !privateSession && isReady) {
                sendPresenceUpdateInternal()
                if (trackChanged || (config.showCoverAndIcon && track != null && needsAssetFetch(track))) {
                    prefetchAssetsForCurrentTrack()
                }
            }
        }
    }

    fun shutdown() {
        executor.execute {
            disconnectInternal(clearSession = true)
        }
    }

    private fun needsAssetFetch(track: YuriTrack): Boolean {
        if (effectiveAppId(allowNetwork = false).isNullOrBlank()) return true
        if (!externalAssetCache.containsKey(YURI_ICON_URL)) return true
        val cover = resolveCoverCandidateUrl(track)
        return cover != null && !externalAssetCache.containsKey(cover)
    }

    private fun resolveCoverCandidateUrl(track: YuriTrack): String? {
        val primary = track.highResThumbnail.trim()
        if (primary.startsWith("http://") || primary.startsWith("https://")) return primary
        return if (track.id.isNotBlank() && !track.id.startsWith("http")) {
            "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg"
        } else null
    }

    private fun effectiveAppId(allowNetwork: Boolean): String? {
        config.applicationId.takeIf { it.isNotBlank() }?.let { return it }
        if (cachedTokenForAppId == config.token && !resolvedAutoAppId.isNullOrBlank()) {
            return resolvedAutoAppId
        }
        if (!allowNetwork || config.token.isBlank()) return resolvedAutoAppId

        val fetched = runCatching {
            val req = Request.Builder()
                .url("$API_BASE/applications")
                .header("Authorization", config.token)
                .get()
                .build()
            apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONArray(resp.body?.string().orEmpty())
                var fallbackId: String? = null
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name")
                    if (name.equals("YuriMusic", ignoreCase = true)) return@use id
                    if (fallbackId == null) fallbackId = id
                }
                fallbackId
            }
        }.getOrNull() ?: FALLBACK_APP_ID

        cachedTokenForAppId = config.token
        resolvedAutoAppId = fetched
        return fetched
    }

    private fun prefetchAssetsForCurrentTrack() {
        val snapToken = config.token
        val snapTrack = currentTrack
        val wantAssets = config.showCoverAndIcon
        val wantButtons = config.showGetYuriButton
        if (snapToken.isBlank() || (!wantAssets && !wantButtons)) return

        assetExecutor.execute {
            if (!config.enabled || config.token != snapToken || privateSession) return@execute
            val appId = effectiveAppId(allowNetwork = true) ?: return@execute

            var updated = false
            if (wantAssets) {
                val urlsToFetch = buildList {
                    if (!externalAssetCache.containsKey(YURI_ICON_URL)) add(YURI_ICON_URL)
                    snapTrack?.let { t ->
                        val cover = resolveCoverCandidateUrl(t)
                        if (cover != null && !externalAssetCache.containsKey(cover)) add(cover)
                    }
                }
                if (urlsToFetch.isNotEmpty()) {
                    updated = fetchExternalAssets(appId, snapToken, urlsToFetch)
                }

                // Fallback to hqdefault.jpg if maxresdefault wasn't accepted by Discord proxy
                if (snapTrack != null) {
                    val primaryCover = resolveCoverCandidateUrl(snapTrack)
                    if (primaryCover != null && !externalAssetCache.containsKey(primaryCover) &&
                        !snapTrack.id.startsWith("http")
                    ) {
                        val hqUrl = "https://i.ytimg.com/vi/${snapTrack.id}/hqdefault.jpg"
                        if (hqUrl != primaryCover && !externalAssetCache.containsKey(hqUrl)) {
                            if (fetchExternalAssets(appId, snapToken, listOf(hqUrl))) {
                                externalAssetCache[hqUrl]?.let { externalAssetCache[primaryCover] = it }
                                updated = true
                            }
                        }
                    }
                }
            }

            if (updated || wantButtons) {
                executor.execute {
                    if (isReady && config.enabled && !privateSession && currentTrack?.id == snapTrack?.id) {
                        sendPresenceUpdateInternal()
                    }
                }
            }
        }
    }

    private fun fetchExternalAssets(appId: String, token: String, urls: List<String>): Boolean {
        val bodyJson = JSONObject().apply {
            put("urls", JSONArray(urls))
        }
        val req = Request.Builder()
            .url("$API_BASE/applications/$appId/external-assets")
            .header("Authorization", token)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
            .build()

        return runCatching {
            apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val arr = JSONArray(resp.body?.string().orEmpty())
                var anyAdded = false
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val origUrl = item.optString("url")
                    val path = item.optString("external_asset_path")
                    if (origUrl.isNotBlank() && path.isNotBlank()) {
                        val normalized = if (path.startsWith("mp:")) path else "mp:$path"
                        externalAssetCache[origUrl] = normalized
                        anyAdded = true
                    }
                }
                anyAdded
            }
        }.getOrDefault(false)
    }

    private fun connectInternal() {
        if (!config.enabled || config.token.isBlank() || privateSession) return
        intentionalClose = false
        cancelTimers()
        isReady = false
        _connectionState.value = DiscordRpcConnectionState.Connecting

        val url = if (sessionId != null && seq != null && !resumeGatewayUrl.isNullOrBlank()) {
            val base = resumeGatewayUrl!!.trimEnd('/')
            "$base/?v=10&encoding=json"
        } else {
            GATEWAY_URL
        }

        val request = Request.Builder().url(url).build()
        val ws = wsClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                executor.execute {
                    reconnectAttempt = 0
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                executor.execute {
                    if (this@DiscordRpcManager.webSocket === webSocket) {
                        handleMessage(text)
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
                executor.execute {
                    if (this@DiscordRpcManager.webSocket === webSocket) {
                        handleSocketClosed(code, reason)
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                executor.execute {
                    if (this@DiscordRpcManager.webSocket === webSocket) {
                        handleSocketClosed(code, reason)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                executor.execute {
                    if (this@DiscordRpcManager.webSocket === webSocket) {
                        handleSocketClosed(1006, t.message ?: "Network error")
                    }
                }
            }
        })
        webSocket = ws
    }

    private fun disconnectInternal(clearSession: Boolean) {
        intentionalClose = true
        cancelTimers()
        val ws = webSocket
        webSocket = null
        if (ws != null) {
            if (isReady) {
                runCatching {
                    ws.send(buildPresenceFrameJson(clearActivity = true).toString())
                }
            }
            runCatching { ws.close(1000, "Disabled") }
        }
        isReady = false
        if (clearSession) {
            sessionId = null
            seq = null
            resumeGatewayUrl = null
        }
        _connectionState.value = DiscordRpcConnectionState.Disconnected
    }

    private fun handleMessage(raw: String) {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (!obj.isNull("s")) {
            seq = obj.optInt("s")
        }
        when (obj.optInt("op", -1)) {
            10 -> {
                val intervalMs = obj.optJSONObject("d")?.optLong("heartbeat_interval", 41_250L) ?: 41_250L
                startHeartbeat(intervalMs)
                if (sessionId != null && seq != null) {
                    sendResume()
                } else {
                    sendIdentify()
                }
            }
            1 -> sendHeartbeat()
            11 -> awaitingAck = false
            0 -> handleDispatch(obj.optString("t"), obj.optJSONObject("d"))
            7 -> webSocket?.close(4000, "Reconnect requested")
            9 -> {
                val resumable = obj.optBoolean("d", false)
                if (!resumable) {
                    sessionId = null
                    seq = null
                    resumeGatewayUrl = null
                }
                webSocket?.close(4000, "Invalid session")
            }
        }
    }

    private fun handleDispatch(eventName: String, data: JSONObject?) {
        when (eventName) {
            "READY" -> {
                sessionId = data?.optString("session_id")?.takeIf { it.isNotBlank() }
                resumeGatewayUrl = data?.optString("resume_gateway_url")?.takeIf { it.isNotBlank() }
                val user = data?.optJSONObject("user")?.optString("username")?.takeIf { it.isNotBlank() } ?: "Discord"
                isReady = true
                _connectionState.value = DiscordRpcConnectionState.Connected(user)
                sendPresenceUpdateInternal()
                prefetchAssetsForCurrentTrack()
            }
            "RESUMED" -> {
                isReady = true
                val prev = (_connectionState.value as? DiscordRpcConnectionState.Connected)?.username ?: "Discord"
                _connectionState.value = DiscordRpcConnectionState.Connected(prev)
                sendPresenceUpdateInternal()
                prefetchAssetsForCurrentTrack()
            }
        }
    }

    private fun sendIdentify() {
        val payload = JSONObject().apply {
            put("op", 2)
            put("d", JSONObject().apply {
                put("token", config.token)
                put("properties", JSONObject().apply {
                    put("os", "Android")
                    put("browser", "Discord Android")
                    put("device", "Discord Android")
                })
                put("presence", buildPresenceDataJson(clearActivity = false))
            })
        }
        webSocket?.send(payload.toString())
    }

    private fun sendResume() {
        val payload = JSONObject().apply {
            put("op", 6)
            put("d", JSONObject().apply {
                put("token", config.token)
                put("session_id", sessionId)
                put("seq", seq)
            })
        }
        webSocket?.send(payload.toString())
    }

    private fun startHeartbeat(intervalMs: Long) {
        heartbeatFuture?.cancel(false)
        awaitingAck = false
        val jitter = (intervalMs * Random.nextDouble(0.15, 0.85)).toLong().coerceAtLeast(250L)
        heartbeatFuture = executor.scheduleWithFixedDelay({
            if (awaitingAck) {
                webSocket?.close(4000, "Heartbeat timeout")
                return@scheduleWithFixedDelay
            }
            sendHeartbeat()
        }, jitter, intervalMs, TimeUnit.MILLISECONDS)
    }

    private fun sendHeartbeat() {
        awaitingAck = true
        val payload = JSONObject().apply {
            put("op", 1)
            put("d", seq ?: JSONObject.NULL)
        }
        webSocket?.send(payload.toString())
    }

    private fun sendPresenceUpdateInternal() {
        if (!isReady || webSocket == null) return
        webSocket?.send(buildPresenceFrameJson(clearActivity = false).toString())
    }

    private fun buildPresenceFrameJson(clearActivity: Boolean): JSONObject = JSONObject().apply {
        put("op", 3)
        put("d", buildPresenceDataJson(clearActivity))
    }

    private fun buildTrackListenUrl(track: YuriTrack): String = when {
        track.id.startsWith("http://", ignoreCase = true) ||
            track.id.startsWith("https://", ignoreCase = true) -> track.id
        track.isGeneralVideo || track.isVideo -> "https://www.youtube.com/watch?v=${track.id}"
        else -> "https://music.youtube.com/watch?v=${track.id}"
    }

    private fun buildPresenceDataJson(clearActivity: Boolean): JSONObject {
        val now = System.currentTimeMillis()
        val statusStr = config.onlineStatus.gatewayValue
        val activities = JSONArray()

        val track = currentTrack
        val shouldShow = !clearActivity && track != null && (!config.hideWhenPaused || isPlaying)
        if (shouldShow && track != null) {
            val appName = config.appName.ifBlank { "YuriMusic" }
            val appId = effectiveAppId(allowNetwork = false)

            val activity = JSONObject().apply {
                put("name", appName)
                put("type", ACTIVITY_TYPE_LISTENING)
                if (!appId.isNullOrBlank()) {
                    put("application_id", appId)
                }
                put("details", track.title.take(128))
                val stateText = if (isPlaying) {
                    track.artist.ifBlank { appName }
                } else {
                    "${track.artist.ifBlank { appName }} (Paused)"
                }
                put("state", stateText.take(128))

                val effectiveDuration = durationMs.takeIf { it > 0L } ?: (track.durationSeconds * 1000L)
                if (config.showTimestamps && isPlaying && effectiveDuration > 0L) {
                    val start = (now - positionMs).coerceAtLeast(0L)
                    val end = start + effectiveDuration
                    put("timestamps", JSONObject().apply {
                        put("start", start)
                        put("end", end)
                    })
                }

                val assets = JSONObject()
                if (config.showCoverAndIcon) {
                    val iconAsset = externalAssetCache[YURI_ICON_URL]
                    val coverUrl = resolveCoverCandidateUrl(track)
                    val coverAsset = coverUrl?.let { externalAssetCache[it] } ?: iconAsset
                    if (!coverAsset.isNullOrBlank()) {
                        assets.put("large_image", coverAsset)
                    }
                    if (!iconAsset.isNullOrBlank()) {
                        assets.put("small_image", iconAsset)
                        assets.put("small_text", appName.take(128))
                    }
                }
                if (config.showAlbumAndMode) {
                    val largeText = buildString {
                        if (track.album.isNotBlank()) {
                            append(track.album)
                        } else {
                            append("Listening on ")
                            append(appName)
                        }
                        if (track.isVideo) append(" • Video")
                    }
                    assets.put("large_text", largeText.take(128))
                }
                if (assets.length() > 0) {
                    put("assets", assets)
                }

                if (config.showGetYuriButton && !appId.isNullOrBlank()) {
                    val listenLabel = "Listen on $appName".take(32)
                    val listenUrl = buildTrackListenUrl(track)
                    put("buttons", JSONArray().apply {
                        put(listenLabel)
                        put("Get YuriMusic")
                    })
                    put("metadata", JSONObject().apply {
                        put("button_urls", JSONArray().apply {
                            put(listenUrl)
                            put(YURI_RELEASES_URL)
                        })
                    })
                }
            }
            activities.put(activity)
        }

        return JSONObject().apply {
            put("since", if (statusStr == "idle") now else 0)
            put("activities", activities)
            put("status", statusStr)
            put("afk", statusStr == "idle")
        }
    }

    private fun handleSocketClosed(code: Int, reason: String) {
        isReady = false
        heartbeatFuture?.cancel(false)
        heartbeatFuture = null
        webSocket = null

        if (intentionalClose || !config.enabled || privateSession) {
            _connectionState.value = DiscordRpcConnectionState.Disconnected
            return
        }

        if (code in NON_RETRYABLE_CODES) {
            sessionId = null
            seq = null
            resumeGatewayUrl = null
            _connectionState.value = DiscordRpcConnectionState.Error(
                if (code == 4004) "Token Discord tidak valid (4004)" else "Gateway error ($code)"
            )
            return
        }

        val delaySec = min(1L shl reconnectAttempt.coerceAtMost(5), 30L)
        reconnectAttempt++
        _connectionState.value = DiscordRpcConnectionState.Error("Terputus ($reason), coba lagi ${delaySec}d...")
        reconnectFuture?.cancel(false)
        reconnectFuture = executor.schedule({
            connectInternal()
        }, delaySec, TimeUnit.SECONDS)
    }

    private fun cancelTimers() {
        heartbeatFuture?.cancel(false)
        heartbeatFuture = null
        reconnectFuture?.cancel(false)
        reconnectFuture = null
    }
}
