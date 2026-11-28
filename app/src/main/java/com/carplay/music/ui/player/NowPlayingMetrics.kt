package com.carplay.music.ui.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp

/**
 * Scales Now Playing chrome from available width/height so short, tall,
 * and ultrawide landscape head units all keep cover + controls on-screen.
 */
@Immutable
data class NowPlayingMetrics(
    val landscape: Boolean,
    val insetHorizontal: Dp,
    val insetBottom: Dp,
    val topBar: Dp,
    val contentGap: Dp,
    val coverSize: Dp,
    val coverRadius: Dp,
    val transportHit: Dp,
    val playHit: Dp,
    val transportIcon: Dp,
    val playIcon: Dp,
    val controlsSpacing: Dp,
    val seekHeight: Dp,
    val titleSize: TextUnit,
    val titleLineHeight: TextUnit,
    val metaSize: TextUnit,
    val settingsHit: Dp,
)

fun nowPlayingMetrics(maxWidth: Dp, maxHeight: Dp): NowPlayingMetrics {
    val landscape = maxWidth > maxHeight
    val short = maxHeight < 420.dp
    val compactWidth = maxWidth < 720.dp
    val ultrawide = landscape && maxWidth / maxHeight > 2.15f

    val topBar = when {
        short -> 44.dp
        else -> 56.dp
    }
    // Room for large hit targets; visible icon glyphs stay smaller.
    val controlsBlock = when {
        short -> 120.dp
        else -> 140.dp
    }
    val insetH = when {
        compactWidth -> 12.dp
        maxWidth < 1000.dp -> 20.dp
        else -> 28.dp
    }
    val insetBottom = if (short) 8.dp else 12.dp
    val contentGap = if (short) 8.dp else 12.dp
    val rowGap = when {
        compactWidth -> 16.dp
        ultrawide -> 36.dp
        else -> 28.dp
    }

    val heightBudget = (maxHeight - topBar - controlsBlock - insetBottom - contentGap)
        .coerceAtLeast(96.dp)
    val widthFraction = when {
        !landscape -> 0.78f
        ultrawide -> 0.30f
        compactWidth -> 0.38f
        else -> 0.40f
    }
    val widthBudget = maxWidth * widthFraction
    val coverCap = when {
        short -> 220.dp
        ultrawide -> 320.dp
        else -> 360.dp
    }
    val coverFloor = if (short) 96.dp else 120.dp
    val coverSize = min(heightBudget, widthBudget).coerceIn(coverFloor, coverCap)

    return NowPlayingMetrics(
        landscape = landscape,
        insetHorizontal = insetH,
        insetBottom = insetBottom,
        topBar = topBar,
        contentGap = if (landscape) rowGap else contentGap,
        coverSize = coverSize,
        coverRadius = if (coverSize < 160.dp) 14.dp else 18.dp,
        transportHit = if (short) 72.dp else 80.dp,
        playHit = if (short) 80.dp else 88.dp,
        transportIcon = if (short) 30.dp else 36.dp,
        playIcon = if (short) 38.dp else 44.dp,
        controlsSpacing = if (short) 2.dp else 4.dp,
        seekHeight = if (short) 18.dp else 22.dp,
        titleSize = when {
            short -> 20.sp
            coverSize < 180.dp -> 22.sp
            else -> 26.sp
        },
        titleLineHeight = when {
            short -> 24.sp
            coverSize < 180.dp -> 28.sp
            else -> 32.sp
        },
        metaSize = if (short) 14.sp else 16.sp,
        settingsHit = if (short) 40.dp else 44.dp,
    )
}
