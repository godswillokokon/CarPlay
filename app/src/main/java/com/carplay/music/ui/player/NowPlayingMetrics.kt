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
        short -> 32.dp
        else -> 36.dp
    }
    // Keep controls usable, but leave most of the frame for art.
    val controlsBlock = when {
        short -> 100.dp
        else -> 112.dp
    }
    val insetH = when {
        compactWidth -> 8.dp
        maxWidth < 1000.dp -> 12.dp
        else -> 16.dp
    }
    val insetBottom = if (short) 4.dp else 8.dp
    val contentGap = if (short) 4.dp else 8.dp
    val rowGap = when {
        compactWidth -> 12.dp
        ultrawide -> 24.dp
        else -> 18.dp
    }

    val heightBudget = (maxHeight - topBar - controlsBlock - insetBottom - contentGap)
        .coerceAtLeast(140.dp)
    val widthFraction = when {
        !landscape -> 0.92f
        ultrawide -> 0.46f
        compactWidth -> 0.58f
        else -> 0.62f
    }
    val widthBudget = maxWidth * widthFraction
    val coverCap = when {
        short -> 340.dp
        ultrawide -> 560.dp
        else -> 640.dp
    }
    val coverFloor = if (short) 140.dp else 200.dp
    // Prefer the larger budget so art dominates; still clamp to the smaller side so it fits.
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
        // Tall enough for finger scrubbing on HU glass; track/thumb stay visually compact.
        seekHeight = if (short) 40.dp else 48.dp,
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
