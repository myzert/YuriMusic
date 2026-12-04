package com.yurimusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.yurimusic.MainActivity
import com.yurimusic.R
import com.yurimusic.player.YuriMediaService

class YuriMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, "Ready to spin", "YuriMusic", false)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                val player = YuriMediaService.sharedPlayer
                if (player != null) {
                    if (player.isPlaying) player.pause() else player.play()
                }
            }
            ACTION_WIDGET_NEXT -> YuriMediaService.actionDelegate?.onNotificationNext()
            ACTION_WIDGET_PREV -> YuriMediaService.actionDelegate?.onNotificationPrevious()
        }
    }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.yurimusic.WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.yurimusic.WIDGET_NEXT"
        const val ACTION_WIDGET_PREV = "com.yurimusic.WIDGET_PREV"

        fun refreshAll(context: Context, title: String, artist: String, isPlaying: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, YuriMusicWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id, title, artist, isPlaying)
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            title: String,
            artist: String,
            isPlaying: Boolean
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_yuri_music)
            views.setTextViewText(R.id.widget_track_title, title)
            views.setTextViewText(R.id.widget_track_artist, artist)
            views.setImageViewResource(
                R.id.widget_btn_play,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_btn_play, broadcastIntent(context, ACTION_WIDGET_PLAY_PAUSE, 1))
            views.setOnClickPendingIntent(R.id.widget_btn_next, broadcastIntent(context, ACTION_WIDGET_NEXT, 2))
            views.setOnClickPendingIntent(R.id.widget_btn_prev, broadcastIntent(context, ACTION_WIDGET_PREV, 3))

            manager.updateAppWidget(widgetId, views)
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
