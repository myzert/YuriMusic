package com.yurimusic

import android.app.Application
import com.yurimusic.data.api.YouTubeMusicClient

class YuriMusicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        YouTubeMusicClient.ensureInit()
    }
}
