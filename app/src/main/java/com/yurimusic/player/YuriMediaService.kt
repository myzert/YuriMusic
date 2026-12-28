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

package com.yurimusic.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.yurimusic.MainActivity
import com.yurimusic.R

class YuriMediaService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    // Current notification button state, so toggling one never resets the other.
    private var shuffleOn = false
    private var repeatMode = 0 // 0 = off, 1 = all, 2 = one
    private var likedOn = false

    interface NotificationActionDelegate {
        fun onNotificationNext()
        fun onNotificationPrevious()
        fun onNotificationToggleShuffle(): Boolean
        fun onNotificationCycleRepeat(): Int
        /** Toggle "Liked Songs" for the current song; returns the new liked state. */
        fun onNotificationToggleLike(): Boolean
    }

    companion object {
        const val ACTION_SHUFFLE = "com.yurimusic.ACTION_SHUFFLE"
        const val ACTION_REPEAT = "com.yurimusic.ACTION_REPEAT"
        const val ACTION_LIKE = "com.yurimusic.ACTION_LIKE"

        @Volatile
        var sharedPlayer: ExoPlayer? = null
            private set

        @Volatile
        var actionDelegate: NotificationActionDelegate? = null

        @Volatile
        private var instance: YuriMediaService? = null

        @Volatile
        private var mediaCache: SimpleCache? = null

        private val streamHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .retryOnConnectionFailure(true)
                .build()
        }

        @OptIn(UnstableApi::class)
        private fun getOrCreateMediaCache(context: Context): SimpleCache {
            mediaCache?.let { return it }
            return synchronized(this) {
                mediaCache ?: SimpleCache(
                    File(context.applicationContext.cacheDir, "exo_media_cache"),
                    LeastRecentlyUsedCacheEvictor(256L * 1024L * 1024L),
                    StandaloneDatabaseProvider(context.applicationContext)
                ).also { mediaCache = it }
            }
        }

        @OptIn(UnstableApi::class)
        private fun buildDataSourceFactory(context: Context): DataSource.Factory {
            val okHttpFactory = OkHttpDataSource.Factory(streamHttpClient)
            val upstreamFactory = DefaultDataSource.Factory(context.applicationContext, okHttpFactory)
            return CacheDataSource.Factory()
                .setCache(getOrCreateMediaCache(context))
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        }

        /** Turn phone sound effects (vivo DeepField, Dolby, Dirac…) on/off for our audio. */
        fun setPhoneEffectsEnabled(enabled: Boolean) {
            val service = instance ?: return
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                service.phoneEffectsEnabled = enabled
                if (enabled) service.openEffectSession(sharedPlayer?.audioSessionId ?: 0)
                else service.closeEffectSession()
            }
        }

        /** Keep the notification heart in sync with the current song's liked state. */
        fun syncLiked(isLiked: Boolean) {
            val service = instance ?: return
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (service.likedOn != isLiked) {
                    service.likedOn = isLiked
                    service.refreshCustomLayout()
                }
            }
        }

        /** Called by the app when shuffle/repeat change in-app, so the notification stays in sync. */
        fun syncModes(isShuffle: Boolean, repeatMode: Int) {
            val service = instance ?: return
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                service.shuffleOn = isShuffle
                service.repeatMode = repeatMode
                service.refreshCustomLayout()
                com.yurimusic.widget.YuriMusicWidgetProvider.setModes(service, isShuffle, repeatMode)
            }
        }

        /**
         * Plays an adaptive HD video-only stream merged with a separate audio stream
         * (used for 720p/1080p HD YouTube playback). Returns false if service isn't ready.
         */
        @OptIn(UnstableApi::class)
        fun playMergedMedia(
            videoMediaItem: androidx.media3.common.MediaItem,
            audioUrl: String,
            startPositionMs: Long
        ): Boolean {
            val service = instance ?: return false
            val player = sharedPlayer ?: return false
            val factory = DefaultMediaSourceFactory(buildDataSourceFactory(service))
            val videoSource = factory.createMediaSource(videoMediaItem)
            val audioItem = androidx.media3.common.MediaItem.fromUri(audioUrl)
            val audioSource = factory.createMediaSource(audioItem)
            val merged = MergingMediaSource(videoSource, audioSource)
            player.setMediaSource(merged, startPositionMs)
            player.prepare()
            player.play()
            return true
        }
    }

    // --- System audio effects (vivo DeepField, Dolby Atmos, Dirac, Samsung SoundAlive…) ---
    // Android only lets the phone's effect engine attach to an app's audio when the app
    // announces its audio session. Spotify does this; without it DeepField can't apply.
    private var phoneEffectsEnabled = true
    private var openSessionId = 0

    private fun openEffectSession(sessionId: Int) {
        if (!phoneEffectsEnabled || sessionId <= 0 || sessionId == openSessionId) return
        closeEffectSession()
        sendBroadcast(
            Intent(android.media.audiofx.AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
                .putExtra(android.media.audiofx.AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                .putExtra(android.media.audiofx.AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                .putExtra(
                    android.media.audiofx.AudioEffect.EXTRA_CONTENT_TYPE,
                    android.media.audiofx.AudioEffect.CONTENT_TYPE_MUSIC
                )
        )
        openSessionId = sessionId
    }

    private fun closeEffectSession() {
        if (openSessionId <= 0) return
        sendBroadcast(
            Intent(android.media.audiofx.AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
                .putExtra(android.media.audiofx.AudioEffect.EXTRA_AUDIO_SESSION, openSessionId)
                .putExtra(android.media.audiofx.AudioEffect.EXTRA_PACKAGE_NAME, packageName)
        )
        openSessionId = 0
    }

    private val widgetHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private val widgetTicker = object : Runnable {
        override fun run() {
            pushWidgetProgress()
            if (sharedPlayer?.isPlaying == true) widgetHandler.postDelayed(this, 1000L)
        }
    }

    private fun pushWidgetProgress() {
        val player = sharedPlayer ?: return
        if (!com.yurimusic.widget.YuriMusicWidgetProvider.hasWidgets(this)) return
        val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
        com.yurimusic.widget.YuriMusicWidgetProvider.updateProgress(this, player.currentPosition, dur)
    }

    @OptIn(UnstableApi::class)
    private fun refreshNotification() {
        val session = mediaSession ?: return
        if (session.player.mediaItemCount == 0) return
        onUpdateNotification(session, /* startInForegroundRequired = */ session.player.playWhenReady)
    }

    private fun refreshCustomLayout() {
        mediaSession?.setCustomLayout(currentLayout())
    }

    /** Spotify order: ♥ first, then shuffle and repeat (Android 13+ shows the first two). */
    private fun currentLayout(): ImmutableList<CommandButton> =
        ImmutableList.of(buildLikeButton(likedOn), buildShuffleButton(shuffleOn), buildRepeatButton(repeatMode))

    @OptIn(UnstableApi::class)
    private fun buildLikeButton(isLiked: Boolean): CommandButton {
        return CommandButton.Builder()
            .setDisplayName(if (isLiked) "Remove from Liked Songs" else "Save to Liked Songs")
            .setIconResId(if (isLiked) R.drawable.ic_notif_favorite_on else R.drawable.ic_notif_favorite)
            .setSessionCommand(SessionCommand(ACTION_LIKE, Bundle.EMPTY))
            .build()
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        instance = this
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply {
                setSmallIcon(R.drawable.ic_notif_small)
            }
        )
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000,
                50_000,
                500,
                1_500
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(buildDataSourceFactory(this))

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        sharedPlayer = exoPlayer
        com.yurimusic.util.DeviceSupport.applyPreferredOutput(exoPlayer)

        phoneEffectsEnabled = com.yurimusic.data.local.LocalLibraryStore(this).getFlag("phone_effects", true)
        openEffectSession(exoPlayer.audioSessionId)
        // Parametric EQ (Equalizer314 engine) on our own audio session only
        com.yurimusic.audio.YuriEqEngine.attach(this, exoPlayer.audioSessionId)
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                openEffectSession(audioSessionId)
                com.yurimusic.audio.YuriEqEngine.attach(this@YuriMediaService, audioSessionId)
            }

            // New song (or its title/cover arrived): redraw the notification right away so it
            // never keeps showing the previous track.
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                refreshNotification()
                pushWidgetProgress()
            }

            // Widget progress bar / minutes: tick every second only while playing.
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                widgetHandler.removeCallbacks(widgetTicker)
                pushWidgetProgress()
                if (isPlaying) widgetHandler.postDelayed(widgetTicker, 1000L)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                pushWidgetProgress() // seek
            }

            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
                refreshNotification()
            }
        })

        val forwardingPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(COMMAND_SEEK_TO_NEXT)
                    .add(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(COMMAND_SEEK_TO_PREVIOUS)
                    .add(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() {
                actionDelegate?.onNotificationNext() ?: super.seekToNext()
            }

            override fun seekToNextMediaItem() {
                actionDelegate?.onNotificationNext() ?: super.seekToNextMediaItem()
            }

            override fun seekToPrevious() {
                actionDelegate?.onNotificationPrevious() ?: super.seekToPrevious()
            }

            override fun seekToPreviousMediaItem() {
                actionDelegate?.onNotificationPrevious() ?: super.seekToPreviousMediaItem()
            }
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )


        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_LIKE, Bundle.EMPTY))
                    .build()
                val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .setAvailablePlayerCommands(playerCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    ACTION_SHUFFLE -> {
                        shuffleOn = actionDelegate?.onNotificationToggleShuffle() ?: !shuffleOn
                        refreshCustomLayout()
                    }
                    ACTION_LIKE -> {
                        likedOn = actionDelegate?.onNotificationToggleLike() ?: !likedOn
                        refreshCustomLayout()
                    }
                    ACTION_REPEAT -> {
                        repeatMode = actionDelegate?.onNotificationCycleRepeat() ?: ((repeatMode + 1) % 3)
                        refreshCustomLayout()
                    }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
        }

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(sessionActivityIntent)
            .setCallback(callback)
            .setCustomLayout(currentLayout())
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun buildShuffleButton(isOn: Boolean): CommandButton {
        return CommandButton.Builder()
            .setDisplayName(if (isOn) "Shuffle on" else "Shuffle off")
            .setIconResId(if (isOn) R.drawable.ic_notif_shuffle_on else R.drawable.ic_notif_shuffle)
            .setSessionCommand(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun buildRepeatButton(mode: Int): CommandButton {
        val label = when (mode) {
            1 -> "Repeat all"
            2 -> "Repeat one"
            else -> "Repeat off"
        }
        val icon = when (mode) {
            1 -> R.drawable.ic_notif_repeat_on
            2 -> R.drawable.ic_notif_repeat_one_on
            else -> R.drawable.ic_notif_repeat
        }
        return CommandButton.Builder()
            .setDisplayName(label)
            .setIconResId(icon)
            .setSessionCommand(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        // Keep the media notification standby when a track is loaded, even if paused.
        if (player == null || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        widgetHandler.removeCallbacksAndMessages(null)
        com.yurimusic.audio.YuriEqEngine.release()
        closeEffectSession()
        instance = null
        actionDelegate = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        sharedPlayer = null
        super.onDestroy()
    }
}
