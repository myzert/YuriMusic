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

package com.yurimusic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class YuriPalette(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val accent: Color,
    val accentBright: Color,
    val onAccent: Color,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val shadow: Color,
    val halftoneDot: Color,
    val alertRed: Color
)

object AccentColorPresets {
    val presets: List<Pair<String, Long>> = listOf(
        "Manga Lime" to 0xFFA6FA04,
        "Classic Green" to 0xFF1ED760,
        "Acid Lime" to 0xFF8AE800,
        "Electric Blue" to 0xFF00B4FF,
        "Cyber Pink" to 0xFFFF2E93,
        "Crimson Red" to 0xFFFF3B30,
        "Royal Purple" to 0xFF9D4EDD,
        "Solar Orange" to 0xFFFF9500,
        "Mint Cyan" to 0xFF00F5D4,
        "Pure Gold" to 0xFFFFD60A
    )
}

fun buildYuriPalette(isLight: Boolean, accentArgb: Long): YuriPalette {
    val accent = Color(accentArgb)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0D0D0D) else Color(0xFFFFFFFF)
    return if (isLight) {
        YuriPalette(
            isLight = true,
            // "Manga paper": clean white page, black ink, lime highlighter
            background = Color(0xFFFCFCF8),
            surface = Color(0xFFF2F3EC),
            surfaceElevated = Color(0xFFE6E8DE),
            accent = accent,
            accentBright = accent,
            onAccent = onAccent,
            ink = Color(0xFF111111),
            muted = Color(0xFF63665C),
            border = Color(0xFFD9DBD0),
            shadow = Color.Transparent,
            halftoneDot = Color(0xFF111111).copy(alpha = 0.07f),
            alertRed = Color(0xFFE22134)
        )
    } else {
        // Calm, Spotify-like dark layers with a faint ink-green tint (manga screentone at night).
        YuriPalette(
            isLight = false,
            background = Color(0xFF101110),
            surface = Color(0xFF181A17),
            surfaceElevated = Color(0xFF262923),
            accent = accent,
            accentBright = accent,
            onAccent = onAccent,
            ink = Color(0xFFFFFFFF),
            muted = Color(0xFFADB1A6),
            border = Color(0xFF2E312B),
            shadow = Color.Transparent,
            halftoneDot = accent.copy(alpha = 0.10f),
            alertRed = Color(0xFFF15E6C)
        )
    }
}

val DarkAcidPalette = buildYuriPalette(isLight = false, accentArgb = 0xFFA6FA04)

val LocalYuriPalette = staticCompositionLocalOf { DarkAcidPalette }

object YuriColors {
    val PitchBlack: Color @Composable get() = LocalYuriPalette.current.background
    val DeepForest: Color @Composable get() = LocalYuriPalette.current.surface
    val CardGreen: Color @Composable get() = LocalYuriPalette.current.surface
    val CardGreenElevated: Color @Composable get() = LocalYuriPalette.current.surfaceElevated
    val NeonYuriGreen: Color @Composable get() = LocalYuriPalette.current.accent
    val AcidGreen: Color @Composable get() = LocalYuriPalette.current.accentBright
    val MintHighlight: Color @Composable get() = LocalYuriPalette.current.accentBright
    val MutedGreen: Color @Composable get() = LocalYuriPalette.current.muted
    val BorderDimGreen: Color @Composable get() = LocalYuriPalette.current.border.copy(alpha = 0.45f)
    val PureBlack: Color = Color(0xFF0D0D0D)
    val CrispWhite: Color @Composable get() = LocalYuriPalette.current.ink
    val AlertRed: Color @Composable get() = LocalYuriPalette.current.alertRed
}

val YuriTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun YuriMusicTheme(
    isMangaLight: Boolean = false,
    accentColorArgb: Long = 0xFFA6FA04,
    content: @Composable () -> Unit
) {
    val palette = buildYuriPalette(isLight = isMangaLight, accentArgb = accentColorArgb)
    val scheme = if (isMangaLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.ink,
            onSecondary = palette.surface,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.alertRed
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentBright,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.alertRed
        )
    }

    CompositionLocalProvider(LocalYuriPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = YuriTypography,
            content = content
        )
    }
}
