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

package com.yurimusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.widget.RemoteViews
import androidx.media3.common.Player
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.transform.RoundedCornersTransformation
import com.yurimusic.MainActivity
import com.yurimusic.R
import com.yurimusic.player.YuriMediaService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home-screen music widget: cover art, title/artist and prev · play/pause · next.
 * The last song is remembered, so the widget still shows it after a reboot.
 */
class YuriMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = loadState(context)
        for (id in appWidgetIds) {
            pushViews(context, appWidgetManager, id, state, cachedArt)
        }
        if (cachedArt == null && state.artUrl.isNotBlank()) loadArt(context, state)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                val player = YuriMediaService.sharedPlayer
                if (player != null && player.mediaItemCount > 0) {
                    // playWhenReady, not isPlaying: isPlaying is false while buffering
                    if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) player.pause()
                    else player.play()
                }
            }
            ACTION_WIDGET_NEXT -> YuriMediaService.actionDelegate?.onNotificationNext()
            ACTION_WIDGET_PREV -> YuriMediaService.actionDelegate?.onNotificationPrevious()
        }
    }

    private data class WidgetState(
        val title: String,
        val artist: String,
        val artUrl: String,
        val isPlaying: Boolean
    )

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.yurimusic.WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.yurimusic.WIDGET_NEXT"
        const val ACTION_WIDGET_PREV = "com.yurimusic.WIDGET_PREV"

        private const val PREFS = "yuri_widget"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        private var artJob: Job? = null

        @Volatile
        private var cachedArt: Bitmap? = null

        @Volatile
        private var cachedArtUrl: String = ""

        /** Update every widget. Pass [artUrl] to change the cover; null keeps the current one. */
        fun refreshAll(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean,
            artUrl: String? = null
        ) {
            val app = context.applicationContext
            val previous = loadState(app)
            val state = WidgetState(title, artist, artUrl ?: previous.artUrl, isPlaying)
            saveState(app, state)
            pushAll(app, state, if (state.artUrl == cachedArtUrl) cachedArt else null)
            if (state.artUrl.isNotBlank() && state.artUrl != cachedArtUrl) loadArt(app, state)
        }

        private fun loadArt(context: Context, state: WidgetState) {
            artJob?.cancel()
            artJob = scope.launch {
                val request = ImageRequest.Builder(context)
                    .data(state.artUrl)
                    .size(256)
                    .allowHardware(false) // RemoteViews needs a software bitmap
                    .transformations(RoundedCornersTransformation(28f))
                    .build()
                val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
                val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap ?: return@launch
                cachedArt = bmp
                cachedArtUrl = state.artUrl
                pushAll(context, loadState(context), bmp)
            }
        }

        private fun pushAll(context: Context, state: WidgetState, art: Bitmap?) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, YuriMusicWidgetProvider::class.java))
            for (id in ids) pushViews(context, manager, id, state, art)
        }

        private fun pushViews(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            state: WidgetState,
            art: Bitmap?
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_yuri_music)
            views.setTextViewText(R.id.widget_track_title, state.title)
            views.setTextViewText(R.id.widget_track_artist, state.artist)
            views.setImageViewResource(
                R.id.widget_btn_play,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            if (art != null) views.setImageViewBitmap(R.id.widget_art, art)
            else views.setImageViewResource(R.id.widget_art, R.drawable.art_manga_duo)

            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_art, openAppIntent)
            // With no player running (app closed / after reboot) the play button opens the app
            val playerReady = YuriMediaService.sharedPlayer?.mediaItemCount?.let { it > 0 } == true
            views.setOnClickPendingIntent(
                R.id.widget_btn_play,
                if (playerReady) broadcastIntent(context, ACTION_WIDGET_PLAY_PAUSE, 1) else openAppIntent
            )
            views.setOnClickPendingIntent(R.id.widget_btn_next, broadcastIntent(context, ACTION_WIDGET_NEXT, 2))
            views.setOnClickPendingIntent(R.id.widget_btn_prev, broadcastIntent(context, ACTION_WIDGET_PREV, 3))

            manager.updateAppWidget(widgetId, views)
        }

        private fun loadState(context: Context): WidgetState {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return WidgetState(
                title = prefs.getString("title", null) ?: "YuriMusic",
                artist = prefs.getString("artist", null) ?: "Tap to start listening",
                artUrl = prefs.getString("art", null).orEmpty(),
                // After a reboot nothing is playing, whatever was saved
                isPlaying = prefs.getBoolean("playing", false) && YuriMediaService.sharedPlayer != null
            )
        }

        private fun saveState(context: Context, state: WidgetState) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("title", state.title)
                .putString("artist", state.artist)
                .putString("art", state.artUrl)
                .putBoolean("playing", state.isPlaying)
                .apply()
        }

        private fun broadcastIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, YuriMusicWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
