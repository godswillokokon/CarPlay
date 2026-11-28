package com.carplay.music.ui.player

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.carplay.music.domain.Track

/** Stable tonal palette from track identity for placeholder cover + ambient wash. */
data class CoverPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
) {
    val coverBrush: Brush by lazy(LazyThreadSafetyMode.NONE) {
        Brush.linearGradient(listOf(primary, secondary, tertiary))
    }

    val ambientBrush: Brush by lazy(LazyThreadSafetyMode.NONE) {
        Brush.verticalGradient(
            colors = listOf(
                primary.copy(alpha = 0.95f),
                secondary.copy(alpha = 0.75f),
                tertiary.copy(alpha = 0.55f),
                Color.Black.copy(alpha = 0.45f),
            ),
        )
    }
}

fun coverPaletteFor(track: Track?): CoverPalette {
    if (track == null) {
        return CoverPalette(
            primary = Color(0xFF2A3038),
            secondary = Color(0xFF161A20),
            tertiary = Color(0xFF0A0C10),
        )
    }
    val seed = (track.id.hashCode() * 31 + track.title.hashCode()).toUInt()
    val hue = (seed % 360u).toFloat()
    return CoverPalette(
        primary = Color.hsl(hue, 0.48f, 0.38f),
        secondary = Color.hsl((hue + 40f) % 360f, 0.40f, 0.26f),
        tertiary = Color.hsl((hue + 200f) % 360f, 0.34f, 0.18f),
    )
}
