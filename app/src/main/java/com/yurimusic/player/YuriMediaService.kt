package com.yurimusic.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.yurimusic.MainActivity

class YuriMediaService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    interface NotificationActionDelegate {
        fun onNotificationNext()
        fun onNotificationPrevious()
        fun onNotificationToggleShuffle(): Boolean
        fun onNotificationCycleRepeat(): Int
    }

    companion object {
        const val ACTION_SHUFFLE = "com.yurimusic.ACTION_SHUFFLE"
        const val ACTION_REPEAT = "com.yurimusic.ACTION_REPEAT"

        @Volatile
        var sharedPlayer: ExoPlayer? = null
            private set

        @Volatile
        var actionDelegate: NotificationActionDelegate? = null
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        sharedPlayer = exoPlayer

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

        val shuffleBtn = buildShuffleButton(isOn = false)
        val repeatBtn = buildRepeatButton(mode = 0)

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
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
                        val isOn = actionDelegate?.onNotificationToggleShuffle() ?: false
                        session.setCustomLayout(
                            ImmutableList.of(
                                buildShuffleButton(isOn),
                                buildRepeatButton(0)
                            )
                        )
                    }
                    ACTION_REPEAT -> {
                        val mode = actionDelegate?.onNotificationCycleRepeat() ?: 0
                        session.setCustomLayout(
                            ImmutableList.of(
                                buildShuffleButton(false),
                                buildRepeatButton(mode)
                            )
                        )
                    }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
        }

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(sessionActivityIntent)
            .setCallback(callback)
            .setCustomLayout(ImmutableList.of(shuffleBtn, repeatBtn))
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun buildShuffleButton(isOn: Boolean): CommandButton {
        return CommandButton.Builder()
            .setDisplayName(if (isOn) "Shuffle ON" else "Shuffle")
            .setIconResId(android.R.drawable.ic_menu_sort_by_size)
            .setSessionCommand(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun buildRepeatButton(mode: Int): CommandButton {
        val label = when (mode) {
            1 -> "Repeat All"
            2 -> "Repeat 1"
            else -> "Repeat"
        }
        return CommandButton.Builder()
            .setDisplayName(label)
            .setIconResId(android.R.drawable.ic_menu_rotate)
            .setSessionCommand(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player != null && (!player.playWhenReady || player.mediaItemCount == 0)) {
            stopSelf()
        }
    }

    override fun onDestroy() {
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
