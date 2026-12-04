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

package com.yurimusic.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Spotify-style background colour taken from the cover art: the most saturated common
 * colour, toned down so white text stays readable (dark theme) or kept pastel (light theme).
 */
@Composable
fun rememberArtworkColor(url: String, fallback: Color, isLight: Boolean): Color {
    val context = LocalContext.current
    var target by remember(url) { mutableStateOf(fallback) }
    LaunchedEffect(url, isLight) {
        if (url.isBlank()) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(64)
            .allowHardware(false) // we need to read pixels
            .build()
        val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
        val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap ?: return@LaunchedEffect
        target = withContext(Dispatchers.Default) { pickColor(bitmap, isLight) } ?: fallback
    }
    val animated by animateColorAsState(target, animationSpec = tween(600), label = "artwork_color")
    return animated
}

private fun pickColor(bitmap: Bitmap, isLight: Boolean): Color? {
    val w = bitmap.width
    val h = bitmap.height
    if (w == 0 || h == 0) return null
    // Bucket hues (12 buckets), weight by saturation so vivid colours win over grey/black.
    val weight = FloatArray(12)
    val sumS = FloatArray(12)
    val sumV = FloatArray(12)
    val sumH = FloatArray(12)
    val hsv = FloatArray(3)
    val step = maxOf(1, minOf(w, h) / 32)
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            android.graphics.Color.colorToHSV(bitmap.getPixel(x, y), hsv)
            if (hsv[2] > 0.15f && hsv[1] > 0.12f) {
                val b = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                val wgt = hsv[1] * hsv[2]
                weight[b] += wgt
                sumH[b] += hsv[0] * wgt
                sumS[b] += hsv[1] * wgt
                sumV[b] += hsv[2] * wgt
            }
            x += step
        }
        y += step
    }
    val best = weight.indices.maxByOrNull { weight[it] } ?: return null
    if (weight[best] <= 0f) {
        // Black & white art (e.g. manga covers): neutral grey
        return if (isLight) Color(0xFFE3E3DC) else Color(0xFF3A3A3A)
    }
    val hue = sumH[best] / weight[best]
    val sat = sumS[best] / weight[best]
    val out = if (isLight) {
        floatArrayOf(hue, (sat * 0.45f).coerceIn(0.15f, 0.45f), 0.92f)
    } else {
        floatArrayOf(hue, (sat * 0.9f).coerceIn(0.35f, 0.75f), 0.42f)
    }
    return Color(android.graphics.Color.HSVToColor(out))
}
