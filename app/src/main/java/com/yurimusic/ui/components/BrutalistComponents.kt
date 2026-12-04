package com.yurimusic.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yurimusic.data.model.YuriTrack
import com.yurimusic.ui.theme.LocalYuriPalette
import com.yurimusic.ui.theme.YuriColors

@Composable
fun BrutalistBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalYuriPalette.current.surface,
    borderColor: Color = LocalYuriPalette.current.border,
    shadowColor: Color = LocalYuriPalette.current.shadow,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(shadowColor, shape)
                    .border(1.dp, borderColor.copy(alpha = 0.35f), shape)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(backgroundColor, shape)
                .border(borderWidth, borderColor, shape)
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
            content = content
        )
    }
}

@Composable
fun BrutalistSticker(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = LocalYuriPalette.current.accent,
    textColor: Color = LocalYuriPalette.current.onAccent
) {
    Box(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(3.dp))
            .border(1.5.dp, YuriColors.PureBlack, RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text.uppercase(),
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
fun BrutalistChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    val bg = if (selected) p.accent else p.surface
    val fg = if (selected) p.onAccent else p.ink
    val border = if (selected) YuriColors.PureBlack else p.border.copy(alpha = 0.7f)
    val shadow = if (selected) YuriColors.PureBlack else p.shadow

    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.5.dp, y = 2.5.dp)
                .background(shadow, RoundedCornerShape(6.dp))
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(bg, RoundedCornerShape(6.dp))
                .border(1.8.dp, border, RoundedCornerShape(6.dp))
                .clickable { onClick() }
                .padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GreenYuriMangaBackground(modifier: Modifier = Modifier) {
    val p = LocalYuriPalette.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(p.background)
        val step = 24.dp.toPx()
        val dotRadius = 1.2.dp.toPx()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawCircle(
                    color = p.halftoneDot,
                    radius = dotRadius,
                    center = Offset(x, y)
                )
                x += step
            }
            y += step
        }
    }
}

@Composable
fun GreenYuriVinylEmblem(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    val infinite = rememberInfiniteTransition(label = "vinyl_mini")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
        label = "rot"
    )
    Canvas(
        modifier = modifier
            .size(36.dp)
            .graphicsLayer { rotationZ = if (isPlaying) angle else 0f }
    ) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = p.accent, radius = r, center = center)
        drawCircle(color = YuriColors.PureBlack, radius = r * 0.85f, center = center)
        drawCircle(
            color = p.accent.copy(alpha = 0.55f),
            radius = r * 0.60f,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(color = p.accent, radius = r * 0.30f, center = center)
        drawCircle(color = YuriColors.PureBlack, radius = r * 0.10f, center = center)
    }
}

/**
 * Full-size 3D Spinning Vinyl Disc (no square background) + pivoting turntable tonearm.
 */
@Composable
fun SpinningVinyl3D(
    artworkUrl: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    val rotation = remember { Animatable(0f) }
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 4f,
        animationSpec = tween(durationMillis = 450),
        label = "tonearm"
    )

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val target = rotation.value + 360f
            rotation.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 7500, easing = LinearEasing)
            )
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Full-size 3D Spinning Vinyl Disc (no background box)
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .graphicsLayer {
                    rotationZ = rotation.value
                    cameraDistance = 14f * density
                    rotationX = if (isPlaying) 6f else 0f
                }
                .clip(CircleShape)
                .background(YuriColors.PureBlack)
                .border(3.dp, p.accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Vinyl Grooves + Glossy Reflection
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                listOf(0.92f, 0.84f, 0.76f, 0.68f, 0.60f).forEach { frac ->
                    drawCircle(
                        color = p.accent.copy(alpha = 0.22f),
                        radius = (size.minDimension / 2f) * frac,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = size.minDimension / 2f,
                    center = c
                )
            }

            // Center Artwork Label
            Box(
                modifier = Modifier
                    .fillMaxSize(0.50f)
                    .clip(CircleShape)
                    .border(3.dp, p.accent, CircleShape)
                    .background(YuriColors.PureBlack),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = "Disc Art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                        .border(2.5.dp, YuriColors.PureBlack, CircleShape)
                )
            }
        }

        // Turntable Tonearm ("pemutar nya") at top-right pivoting onto the vinyl
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(115.dp)
                .graphicsLayer {
                    rotationZ = tonearmAngle
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.78f, 0.20f)
                }
        ) {
            val pivot = Offset(size.width * 0.78f, size.height * 0.20f)
            val elbow = Offset(size.width * 0.56f, size.height * 0.68f)
            val head = Offset(size.width * 0.36f, size.height * 0.82f)

            // Tonearm shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.45f),
                start = pivot + Offset(3f, 3f),
                end = elbow + Offset(3f, 3f),
                strokeWidth = 6.dp.toPx()
            )
            // Tonearm metallic rod
            drawLine(
                color = Color(0xFFD8DDD8),
                start = pivot,
                end = elbow,
                strokeWidth = 5.dp.toPx()
            )
            drawLine(
                color = Color(0xFFD8DDD8),
                start = elbow,
                end = head,
                strokeWidth = 4.5.dp.toPx()
            )
            // Cartridge headshell in Acid Lime
            drawCircle(
                color = p.accent,
                radius = 7.dp.toPx(),
                center = head
            )
            drawCircle(
                color = YuriColors.PureBlack,
                radius = 3.dp.toPx(),
                center = head
            )
            // Pivot base
            drawCircle(
                color = YuriColors.PureBlack,
                radius = 15.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = p.accent,
                radius = 12.dp.toPx(),
                center = pivot,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
    }
}

@Composable
fun BrutalistVisualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    val infinite = rememberInfiniteTransition(label = "viz")
    val bar1 by infinite.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse), label = "b1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.9f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(440), RepeatMode.Reverse), label = "b2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.4f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(300), RepeatMode.Reverse), label = "b3"
    )
    val bar4 by infinite.animateFloat(
        initialValue = 0.8f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "b4"
    )
    val heights = if (isPlaying) listOf(bar1, bar2, bar3, bar4) else listOf(0.25f, 0.45f, 0.3f, 0.2f)

    Row(
        modifier = modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(4.5.dp)
                    .height((20 * frac).dp)
                    .background(p.accent)
                    .border(1.dp, YuriColors.PureBlack)
            )
        }
    }
}

@Composable
fun TrackRowItem(
    track: YuriTrack,
    isCurrent: Boolean,
    isLiked: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalYuriPalette.current
    BrutalistBox(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp, end = 4.dp),
        backgroundColor = if (isCurrent) p.surfaceElevated else p.surface,
        borderColor = if (isCurrent) p.accent else p.border.copy(alpha = 0.4f),
        shadowColor = if (isCurrent) p.accent else p.shadow,
        borderWidth = if (isCurrent) 2.dp else 1.5.dp,
        shadowOffset = if (isCurrent) 3.dp else 2.dp,
        cornerRadius = 6.dp,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.5.dp, p.border, RoundedCornerShape(4.dp))
                    .background(YuriColors.PureBlack)
            ) {
                AsyncImage(
                    model = track.highResThumbnail,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (track.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(p.accent)
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "MV",
                            tint = p.onAccent,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent) {
                        BrutalistSticker(
                            text = "NOW",
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                    Text(
                        text = track.title,
                        color = if (isCurrent && !p.isLight) p.accent else p.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(track.artist)
                        if (track.durationText.isNotBlank()) {
                            append(" • ")
                            append(track.durationText)
                        }
                    },
                    color = p.muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleLike, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) p.accent else p.muted,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(onClick = onMoreClick, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = p.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
