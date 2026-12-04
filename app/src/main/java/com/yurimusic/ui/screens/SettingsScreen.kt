package com.yurimusic.ui.screens

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yurimusic.data.model.AudioQuality
import com.yurimusic.data.model.VideoQuality
import com.yurimusic.ui.components.BrutalistBox
import com.yurimusic.ui.components.BrutalistChip
import com.yurimusic.ui.components.BrutalistSticker
import com.yurimusic.ui.theme.AccentColorPresets
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    isMangaLight: Boolean,
    accentColorArgb: Long,
    useStaticCover: Boolean,
    audioQuality: AudioQuality,
    videoQuality: VideoQuality,
    isAutoplay: Boolean,
    onBack: () -> Unit,
    onSetMangaLight: (Boolean) -> Unit,
    onSetAccentColor: (Long) -> Unit,
    onSetStaticCover: (Boolean) -> Unit,
    onEditTaste: () -> Unit,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onSelectVideoQuality: (VideoQuality) -> Unit,
    onToggleAutoplay: () -> Unit
) {
    val p = LocalYuriPalette.current
    val context = LocalContext.current
    var hexInput by remember {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and accentColorArgb.toInt())))
    }
    var iconStatusMsg by remember { mutableStateOf<String?>(null) }

    fun switchLauncherIcon(aliasSuffix: String, label: String) {
        try {
            val pm = context.packageManager
            val pkg = context.packageName
            val aliases = listOf(".LauncherDefault", ".LauncherGreen", ".LauncherRound")
            aliases.forEach { alias ->
                val state = if (alias == aliasSuffix) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, "$pkg$alias"),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
            iconStatusMsg = "App icon changed to $label!"
        } catch (_: Exception) {
            iconStatusMsg = "Icon switch not supported on this launcher"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = p.ink
                    )
                }
                Column {
                    Text(
                        text = "SETTINGS // YURIMUSIC",
                        color = p.ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "THEME, CUSTOM COLOR, ICON, PLAYER & AUDIO",
                        color = p.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // 1. Theme Mode
        item {
            SettingsCard(title = "THEME MODE") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalistChip(
                        label = "Dark Mode",
                        selected = !isMangaLight,
                        onClick = { onSetMangaLight(false) }
                    )
                    BrutalistChip(
                        label = "Light Manga Zine",
                        selected = isMangaLight,
                        onClick = { onSetMangaLight(true) }
                    )
                }
            }
        }

        // 2. 100% Custom Accent Color
        item {
            SettingsCard(title = "CUSTOM ACCENT COLOR (100% FULL UI)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentColorPresets.presets.forEach { (name, argb) ->
                        val selected = accentColorArgb == argb
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                onSetAccentColor(argb)
                                hexInput = String.format("#%06X", (0xFFFFFF and argb.toInt()))
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 3.dp else 1.5.dp,
                                        color = if (selected) p.ink else YuriColors.PureBlack,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = name,
                                        tint = YuriColors.PureBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = name.substringBefore(" "),
                                color = p.muted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(p.background)
                            .border(1.5.dp, p.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        BasicTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = p.ink,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            cursorBrush = SolidColor(p.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BrutalistBox(
                        backgroundColor = p.accent,
                        borderColor = YuriColors.PureBlack,
                        shadowOffset = 2.dp,
                        onClick = {
                            val clean = hexInput.trim().removePrefix("#")
                            val parsed = clean.toLongOrNull(16)
                            if (parsed != null && (clean.length == 6 || clean.length == 8)) {
                                val argb = if (clean.length == 6) (0xFF000000L or parsed) else parsed
                                onSetAccentColor(argb)
                            }
                        }
                    ) {
                        Text(
                            text = "APPLY HEX",
                            color = p.onAccent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // 3. Player Artwork Style (SAMPUL | PIRINGAN HITAM)
        item {
            SettingsCard(title = "PLAYER ARTWORK STYLE") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalistChip(
                        label = "Piringan Hitam (3D)",
                        selected = !useStaticCover,
                        onClick = { onSetStaticCover(false) }
                    )
                    BrutalistChip(
                        label = "Sampul (Cover)",
                        selected = useStaticCover,
                        onClick = { onSetStaticCover(true) }
                    )
                }
            }
        }

        // 4. App Launcher Icon
        item {
            SettingsCard(title = "APP LAUNCHER ICON") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrutalistChip(
                        label = "Default Logo",
                        selected = false,
                        onClick = { switchLauncherIcon(".LauncherDefault", "Default Logo") }
                    )
                    BrutalistChip(
                        label = "Green Yuri",
                        selected = false,
                        onClick = { switchLauncherIcon(".LauncherGreen", "Green Yuri") }
                    )
                    BrutalistChip(
                        label = "Round Logo",
                        selected = false,
                        onClick = { switchLauncherIcon(".LauncherRound", "Round Logo") }
                    )
                }
                iconStatusMsg?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    BrutalistSticker(text = msg)
                }
            }
        }

        // 5. Favorite Artist Channels & Genres
        item {
            SettingsCard(title = "ARTIST CHANNELS & GENRES") {
                BrutalistBox(
                    backgroundColor = p.surfaceElevated,
                    borderColor = p.border,
                    shadowOffset = 2.dp,
                    onClick = onEditTaste
                ) {
                    Text(
                        text = "EDIT FAVORITE ARTIST CHANNELS & GENRES ›",
                        color = p.ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 6. Audio & Video Quality + Autoplay
        item {
            SettingsCard(title = "STREAM QUALITY & RADIO") {
                Text(
                    text = "AUDIO QUALITY",
                    color = p.muted,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioQuality.entries.forEach { q ->
                        BrutalistChip(
                            label = q.label,
                            selected = audioQuality == q,
                            onClick = { onSelectAudioQuality(q) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "VIDEO QUALITY",
                    color = p.muted,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoQuality.entries.forEach { vq ->
                        BrutalistChip(
                            label = vq.label,
                            selected = videoQuality == vq,
                            onClick = { onSelectVideoQuality(vq) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YT MUSIC AUTOPLAY RADIO",
                        color = p.ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = isAutoplay,
                        onCheckedChange = { onToggleAutoplay() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = p.onAccent,
                            checkedTrackColor = p.accent
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val p = LocalYuriPalette.current
    BrutalistBox(
        backgroundColor = p.surface,
        borderColor = p.border.copy(alpha = 0.65f),
        shadowColor = p.shadow,
        shadowOffset = 3.dp,
        cornerRadius = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                color = p.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
