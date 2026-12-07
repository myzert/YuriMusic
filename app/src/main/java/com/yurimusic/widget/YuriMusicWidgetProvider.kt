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
import android.os.Build
import android.os.Bundle
import android.util.SizeF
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
import kotlinx.coroutines.withContext

/**
 * Home-screen music widget, Spotify / YouTube Music style.
 *  - 4x2 and bigger: cover, title/artist + ♥, progress with times,
 *                    shuffle · prev · play · next · repeat
 *  - 2x2 / 3x2:      full-bleed cover with title, progress, prev · play · next
 *  - 4x1 (short):    small cover, title/artist, prev · play · next, progress line
 * The card takes its colour from the cover art. The last song is remembered,
 * so the widget still shows it after a reboot.
 */
class YuriMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = loadState(context)
        val art = if (state.artUrl == cachedArtUrl) cachedArt else null
        for (id in appWidgetIds) pushViews(context, appWidgetManager, id, state, art)
        if (art == null && state.artUrl.isNotBlank()) loadArt(context.applicationContext, state)
    }

    /** Widget resized: switch between the slim and the large layout. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val state = loadState(context)
        pushViews(context, appWidgetManager, appWidgetId, state, if (state.artUrl == cachedArtUrl) cachedArt else null)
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
            ACTION_WIDGET_SHUFFLE -> YuriMediaService.actionDelegate?.onNotificationToggleShuffle()
            ACTION_WIDGET_REPEAT -> YuriMediaService.actionDelegate?.onNotificationCycleRepeat()
            ACTION_WIDGET_LIKE -> {
                val liked = YuriMediaService.actionDelegate?.onNotificationToggleLike() ?: return
                setLiked(context, liked)
            }
        }
    }

    private data class WidgetState(
        val title: String,
        val artist: String,
        val artUrl: String,
        val isPlaying: Boolean,
        val isLiked: Boolean,
        val bgColor: Int,
        val shuffle: Boolean,
        val repeatMode: Int // 0 = off, 1 = all, 2 = one
    )

    private enum class Size { SLIM, SQUARE, LARGE }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.yurimusic.WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.yurimusic.WIDGET_NEXT"
        const val ACTION_WIDGET_PREV = "com.yurimusic.WIDGET_PREV"
        const val ACTION_WIDGET_LIKE = "com.yurimusic.WIDGET_LIKE"
        const val ACTION_WIDGET_SHUFFLE = "com.yurimusic.WIDGET_SHUFFLE"
        const val ACTION_WIDGET_REPEAT = "com.yurimusic.WIDGET_REPEAT"
        const val EXTRA_WIDGET_RESUME_PLAY = "com.yurimusic.EXTRA_WIDGET_RESUME_PLAY"

        private const val PREFS = "yuri_widget"
        private const val DEFAULT_BG = 0xFF2A2A2A.toInt()
        private const val LIKED_TINT = 0xFF1ED760.toInt()

        /** Below this height (dp) the slim one-row layout is used (covers 4x1 and 5x1 widgets). */
        private const val SLIM_MAX_HEIGHT_DP = 104

        /** Below this width (dp) the square cover layout is used. */
        private const val SQUARE_MAX_WIDTH_DP = 220

        // Playback position lives in memory only (it changes every second).
        @Volatile private var positionMs: Long = 0L
        @Volatile private var durationMs: Long = 0L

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
            val newArt = artUrl ?: previous.artUrl
            val state = previous.copy(
                title = title,
                artist = artist,
                artUrl = newArt,
                isPlaying = isPlaying,
                // Keep the old colour until the new cover has loaded (no grey flash)
            )
            saveState(app, state)
            pushAll(app, state, if (state.artUrl == cachedArtUrl) cachedArt else null)
            if (state.artUrl.isNotBlank() && state.artUrl != cachedArtUrl) loadArt(app, state)
        }

        /** Keep the widget ♥ in sync with the current song's liked state. */
        fun setLiked(context: Context, isLiked: Boolean) {
            val app = context.applicationContext
            val previous = loadState(app)
            if (previous.isLiked == isLiked) return
            val state = previous.copy(isLiked = isLiked)
            saveState(app, state)
            pushAll(app, state, if (state.artUrl == cachedArtUrl) cachedArt else null)
        }

        /** Shuffle / repeat changed (in the app, notification or widget). */
        fun setModes(context: Context, shuffle: Boolean, repeatMode: Int) {
            val app = context.applicationContext
            val previous = loadState(app)
            if (previous.shuffle == shuffle && previous.repeatMode == repeatMode) return
            val state = previous.copy(shuffle = shuffle, repeatMode = repeatMode)
            saveState(app, state)
            pushAll(app, state, if (state.artUrl == cachedArtUrl) cachedArt else null)
        }

        /** True if at least one widget is on the home screen (so the ticker can stay idle). */
        fun hasWidgets(context: Context): Boolean =
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, YuriMusicWidgetProvider::class.java))
                .isNotEmpty()

        /**
         * Cheap per-second update: only the progress bar and the times change
         * (partiallyUpdateAppWidget keeps everything else as it is).
         */
        fun updateProgress(context: Context, position: Long, duration: Long) {
            positionMs = position.coerceAtLeast(0L)
            durationMs = duration.coerceAtLeast(0L)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, YuriMusicWidgetProvider::class.java))
            if (ids.isEmpty()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val slim = RemoteViews(context.packageName, R.layout.widget_yuri_music_small).also { bindProgress(it) }
                val square = RemoteViews(context.packageName, R.layout.widget_yuri_music_square).also { bindProgress(it) }
                val large = RemoteViews(context.packageName, R.layout.widget_yuri_music).also { bindProgress(it) }
                val responsive = RemoteViews(
                    mapOf(
                        SizeF(110f, 48f) to slim,
                        SizeF(110f, 108f) to square,
                        SizeF(220f, 108f) to large
                    )
                )
                for (id in ids) manager.partiallyUpdateAppWidget(id, responsive)
            } else {
                for (id in ids) {
                    val views = RemoteViews(context.packageName, layoutFor(sizeOf(manager, id)))
                    bindProgress(views)
                    manager.partiallyUpdateAppWidget(id, views)
                }
            }
        }

        private fun bindProgress(views: RemoteViews) {
            val dur = durationMs
            val pos = positionMs.coerceAtMost(if (dur > 0) dur else Long.MAX_VALUE)
            val permille = if (dur > 0) ((pos * 1000) / dur).toInt() else 0
            views.setProgressBar(R.id.widget_progress, 1000, permille, false)
            views.setTextViewText(R.id.widget_time_elapsed, formatTime(pos))
            views.setTextViewText(R.id.widget_time_total, if (dur > 0) formatTime(dur) else "--:--")
        }

        private fun formatTime(ms: Long): String {
            val total = ms / 1000
            val h = total / 3600
            val m = (total % 3600) / 60
            val sec = total % 60
            return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
        }

        private fun loadArt(context: Context, state: WidgetState) {
            artJob?.cancel()
            artJob = scope.launch {
                val request = ImageRequest.Builder(context)
                    .data(state.artUrl)
                    .size(384)
                    .allowHardware(false) // RemoteViews needs a software bitmap
                    .transformations(RoundedCornersTransformation(36f))
                    .build()
                val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
                val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap ?: return@launch
                val color = withContext(Dispatchers.Default) { pickWidgetColor(bmp) }
                cachedArt = bmp
                cachedArtUrl = state.artUrl
                val latest = loadState(context).copy(bgColor = color)
                saveState(context, latest)
                pushAll(context, latest, bmp)
            }
        }

        private fun pushAll(context: Context, state: WidgetState, art: Bitmap?) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, YuriMusicWidgetProvider::class.java))
            for (id in ids) pushViews(context, manager, id, state, art)
        }

        private fun sizeOf(manager: AppWidgetManager, widgetId: Int): Size {
            val opts = manager.getAppWidgetOptions(widgetId) ?: return Size.LARGE
            // Prefer MIN_HEIGHT on portrait launchers so 4x1 / 5x1 rows select SLIM instead of LARGE!
            val w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
                .takeIf { it > 0 } ?: opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            return when {
                h in 1 until SLIM_MAX_HEIGHT_DP -> Size.SLIM
                w in 1 until SQUARE_MAX_WIDTH_DP -> Size.SQUARE
                else -> Size.LARGE
            }
        }

        private fun layoutFor(size: Size) = when (size) {
            Size.SLIM -> R.layout.widget_yuri_music_small
            Size.SQUARE -> R.layout.widget_yuri_music_square
            Size.LARGE -> R.layout.widget_yuri_music
        }

        private fun buildRemoteViewsForSize(
            context: Context,
            size: Size,
            state: WidgetState,
            art: Bitmap?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutFor(size))
            bindProgress(views)
            views.setTextViewText(R.id.widget_track_title, state.title)
            views.setTextViewText(R.id.widget_track_artist, state.artist)
            views.setInt(R.id.widget_bg, "setColorFilter", state.bgColor)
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
            val resumePlayIntent = PendingIntent.getActivity(
                context,
                10,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(EXTRA_WIDGET_RESUME_PLAY, true)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_art, openAppIntent)
            val playerReady = YuriMediaService.sharedPlayer?.mediaItemCount?.let { it > 0 } == true
            val appAlive = YuriMediaService.actionDelegate != null
            views.setOnClickPendingIntent(
                R.id.widget_btn_play,
                if (playerReady) broadcastIntent(context, ACTION_WIDGET_PLAY_PAUSE, 1) else resumePlayIntent
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                if (appAlive) broadcastIntent(context, ACTION_WIDGET_NEXT, 2) else resumePlayIntent
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                if (appAlive) broadcastIntent(context, ACTION_WIDGET_PREV, 3) else resumePlayIntent
            )

            if (size == Size.LARGE) {
                val modeTint = { on: Boolean -> if (on) LIKED_TINT else 0xFFFFFFFF.toInt() }
                views.setImageViewResource(
                    R.id.widget_btn_shuffle,
                    if (state.shuffle) R.drawable.ic_notif_shuffle_on else R.drawable.ic_notif_shuffle
                )
                views.setInt(R.id.widget_btn_shuffle, "setColorFilter", modeTint(state.shuffle))
                views.setImageViewResource(
                    R.id.widget_btn_repeat,
                    when (state.repeatMode) {
                        1 -> R.drawable.ic_notif_repeat_on
                        2 -> R.drawable.ic_notif_repeat_one_on
                        else -> R.drawable.ic_notif_repeat
                    }
                )
                views.setInt(R.id.widget_btn_repeat, "setColorFilter", modeTint(state.repeatMode != 0))
                views.setOnClickPendingIntent(
                    R.id.widget_btn_shuffle,
                    if (appAlive) broadcastIntent(context, ACTION_WIDGET_SHUFFLE, 5) else openAppIntent
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_repeat,
                    if (appAlive) broadcastIntent(context, ACTION_WIDGET_REPEAT, 6) else openAppIntent
                )
            }
            if (size != Size.SLIM) {
                views.setImageViewResource(
                    R.id.widget_btn_like,
                    if (state.isLiked) R.drawable.ic_notif_favorite_on else R.drawable.ic_notif_favorite
                )
                views.setInt(R.id.widget_btn_like, "setColorFilter", if (state.isLiked) LIKED_TINT else 0xFFFFFFFF.toInt())
                views.setContentDescription(
                    R.id.widget_btn_like,
                    if (state.isLiked) "Remove from Liked Songs" else "Save to Liked Songs"
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_like,
                    if (appAlive) broadcastIntent(context, ACTION_WIDGET_LIKE, 4) else openAppIntent
                )
            }
            return views
        }

        private fun pushViews(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            state: WidgetState,
            art: Bitmap?
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val slim = buildRemoteViewsForSize(context, Size.SLIM, state, art)
                val square = buildRemoteViewsForSize(context, Size.SQUARE, state, art)
                val large = buildRemoteViewsForSize(context, Size.LARGE, state, art)
                val responsive = RemoteViews(
                    mapOf(
                        SizeF(110f, 48f) to slim,
                        SizeF(110f, 108f) to square,
                        SizeF(220f, 108f) to large
                    )
                )
                manager.updateAppWidget(widgetId, responsive)
            } else {
                val size = sizeOf(manager, widgetId)
                manager.updateAppWidget(widgetId, buildRemoteViewsForSize(context, size, state, art))
            }
        }

        /** A deep, saturated colour from the cover (like Spotify's widget background). */
        private fun pickWidgetColor(bitmap: Bitmap): Int {
            val w = bitmap.width
            val h = bitmap.height
            if (w == 0 || h == 0) return DEFAULT_BG
            val weight = FloatArray(12)
            val sumH = FloatArray(12)
            val sumS = FloatArray(12)
            val hsv = FloatArray(3)
            val step = maxOf(1, minOf(w, h) / 32)
            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    val px = bitmap.getPixel(x, y)
                    if (android.graphics.Color.alpha(px) > 200) {
                        android.graphics.Color.colorToHSV(px, hsv)
                        if (hsv[2] > 0.15f && hsv[1] > 0.12f) {
                            val b = (hsv[0] / 30f).toInt().coerceIn(0, 11)
                            val wgt = hsv[1] * hsv[2]
                            weight[b] += wgt
                            sumH[b] += hsv[0] * wgt
                            sumS[b] += hsv[1] * wgt
                        }
                    }
                    x += step
                }
                y += step
            }
            val best = weight.indices.maxByOrNull { weight[it] } ?: return DEFAULT_BG
            if (weight[best] <= 0f) return DEFAULT_BG // black & white cover
            val hue = sumH[best] / weight[best]
            val sat = (sumS[best] / weight[best] * 0.9f).coerceIn(0.35f, 0.75f)
            return android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 0.40f))
        }

        private fun loadState(context: Context): WidgetState {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return WidgetState(
                title = prefs.getString("title", null) ?: "YuriMusic",
                artist = prefs.getString("artist", null) ?: "Tap to start listening",
                artUrl = prefs.getString("art", null).orEmpty(),
                // After a reboot nothing is playing, whatever was saved
                isPlaying = prefs.getBoolean("playing", false) && YuriMediaService.sharedPlayer != null,
                isLiked = prefs.getBoolean("liked", false),
                bgColor = prefs.getInt("bg", DEFAULT_BG),
                shuffle = prefs.getBoolean("shuffle", false),
                repeatMode = prefs.getInt("repeat", 0)
            )
        }

        private fun saveState(context: Context, state: WidgetState) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("title", state.title)
                .putString("artist", state.artist)
                .putString("art", state.artUrl)
                .putBoolean("playing", state.isPlaying)
                .putBoolean("liked", state.isLiked)
                .putInt("bg", state.bgColor)
                .putBoolean("shuffle", state.shuffle)
                .putInt("repeat", state.repeatMode)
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
