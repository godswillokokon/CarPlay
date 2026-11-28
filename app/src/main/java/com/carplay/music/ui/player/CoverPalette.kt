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
    val coverBrush: Brush
        get() = Brush.linearGradient(listOf(primary, secondary, tertiary))

    val ambientBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(
                primary.copy(alpha = 0.85f),
                secondary.copy(alpha = 0.55f),
                tertiary.copy(alpha = 0.35f),
                Color.Black.copy(alpha = 0.9f),
            ),
        )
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
        primary = Color.hsl(hue, 0.42f, 0.28f),
        secondary = Color.hsl((hue + 40f) % 360f, 0.36f, 0.18f),
        tertiary = Color.hsl((hue + 200f) % 360f, 0.30f, 0.12f),
    )
}
