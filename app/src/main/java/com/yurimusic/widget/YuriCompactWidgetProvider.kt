/*
 * YuriMusic - an Android music player for YouTube Music
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.yurimusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Compact dark player widget (4x2): album art, title, artist, status/lyrics line,
 * and clean bottom prev / play-pause / next bar.
 */
class YuriCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val title = prefs.getString("title", "Song name").orEmpty().ifBlank { "Song name" }
        val artist = prefs.getString("artist", "Artist name").orEmpty().ifBlank { "Artist name" }
        val artUrl = prefs.getString("artUrl", "").orEmpty()
        val isPlaying = prefs.getBoolean("isPlaying", false)
        val bgColor = prefs.getInt("bgColor", 0xFF1E1E1E.toInt())

        for (id in appWidgetIds) {
            val views = buildViews(context, title, artist, isPlaying, bgColor, cachedArt.takeIf { cachedArtUrl == artUrl })
            appWidgetManager.updateAppWidget(id, views)
        }

        if (artUrl.isNotBlank() && artUrl != cachedArtUrl) {
            scope.launch {
                val bmp = fetchRoundedArt(context.applicationContext, artUrl)
                if (bmp != null) {
                    cachedArtUrl = artUrl
                    cachedArt = bmp
                    for (id in appWidgetIds) {
                        appWidgetManager.updateAppWidget(
                            id,
                            buildViews(context, title, artist, isPlaying, bgColor, bmp)
                        )
                    }
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            YuriMusicWidgetProvider.ACTION_WIDGET_PLAY_PAUSE -> {
                val player = YuriMediaService.sharedPlayer
                if (player != null && player.mediaItemCount > 0) {
                    if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) player.pause()
                    else player.play()
                }
            }
            YuriMusicWidgetProvider.ACTION_WIDGET_NEXT -> YuriMediaService.actionDelegate?.onNotificationNext()
            YuriMusicWidgetProvider.ACTION_WIDGET_PREV -> YuriMediaService.actionDelegate?.onNotificationPrevious()
        }
    }

    private fun buildViews(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        bgColor: Int,
        art: Bitmap?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_yuri_music_compact)
        views.setTextViewText(R.id.widget_track_title, title)
        views.setTextViewText(R.id.widget_track_artist, artist)
        views.setTextViewText(R.id.widget_lyrics_line, if (isPlaying) "Now playing" else "Paused")
        views.setInt(R.id.widget_bg, "setColorFilter", bgColor)
        if (art != null) {
            views.setImageViewBitmap(R.id.widget_art, art)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.art_manga_duo)
        }
        views.setImageViewResource(
            R.id.widget_btn_play,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )

        val openIntent = PendingIntent.getActivity(
            context,
            201,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openIntent)
        views.setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, YuriMusicWidgetProvider.ACTION_WIDGET_PREV, 202))
        views.setOnClickPendingIntent(R.id.widget_btn_play, actionIntent(context, YuriMusicWidgetProvider.ACTION_WIDGET_PLAY_PAUSE, 203))
        views.setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, YuriMusicWidgetProvider.ACTION_WIDGET_NEXT, 204))
        return views
    }

    private fun actionIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, YuriCompactWidgetProvider::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun fetchRoundedArt(context: Context, url: String): Bitmap? {
        return try {
            val req = ImageRequest.Builder(context)
                .data(url)
                .size(160, 160)
                .transformations(RoundedCornersTransformation(16f))
                .allowHardware(false)
                .build()
            val res = context.imageLoader.execute(req)
            if (res is SuccessResult) (res.drawable as? BitmapDrawable)?.bitmap else null
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS = "yuri_widget"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var cachedArtUrl: String = ""
        private var cachedArt: Bitmap? = null
    }
}
