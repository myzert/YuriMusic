/*
 * YuriMusic - an Android music player for YouTube Music
 * Copyright (C) 2026 myzert
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.yurimusic.util

import com.yurimusic.BuildConfig

/** Share URLs intentionally contain only the content type and stable YouTube ID. */
object ShareLinks {
    fun track(id: String): String {
        val contentId = when {
            id.startsWith("http://", ignoreCase = true) || id.startsWith("https://", ignoreCase = true) ->
                Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{6,})").find(id)?.groupValues?.getOrNull(1) ?: id
            else -> id
        }
        return if (contentId.startsWith("http://") || contentId.startsWith("https://")) contentId
        else "${BuildConfig.SHARE_BASE_URL}/track/$contentId"
    }
}
