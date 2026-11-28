package com.carplay.music.ui.player

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

data class CatCoverColors(
    val fur: Color,
    val accent: Color,
)

/**
 * Fur/belly colors from session artwork when present, otherwise the track cover palette.
 */
fun catColorsFromCover(artwork: Bitmap?, palette: CoverPalette): CatCoverColors {
    val sampled = artwork?.takeUnless { it.isRecycled }?.let { sampleCoverColors(it) }
    val furBase = sampled?.first ?: palette.primary
    val accentBase = sampled?.second ?: palette.secondary
    return CatCoverColors(
        fur = furBase.boostForCatFur(),
        accent = accentBase.boostForCatAccent(furBase),
    )
}

private fun sampleCoverColors(source: Bitmap): Pair<Color, Color>? {
    val software = if (source.config == Bitmap.Config.HARDWARE) {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    } else {
        source
    }
    val w = software.width
    val h = software.height
    if (w < 4 || h < 4) return null

    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0
    var brightR = 0L
    var brightG = 0L
    var brightB = 0L
    var brightCount = 0

    val stepsX = 6
    val stepsY = 6
    for (iy in 0 until stepsY) {
        for (ix in 0 until stepsX) {
            val x = ((ix + 0.5f) / stepsX * (w - 1)).roundToInt().coerceIn(0, w - 1)
            val y = ((iy + 0.5f) / stepsY * (h - 1)).roundToInt().coerceIn(0, h - 1)
            val pixel = software.getPixel(x, y)
            val r = android.graphics.Color.red(pixel)
            val g = android.graphics.Color.green(pixel)
            val b = android.graphics.Color.blue(pixel)
            rSum += r
            gSum += g
            bSum += b
            count++
            val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
            if (lum > 90f) {
                brightR += r
                brightG += g
                brightB += b
                brightCount++
            }
        }
    }
    if (count == 0) return null
    val fur = Color(
        red = (rSum / count) / 255f,
        green = (gSum / count) / 255f,
        blue = (bSum / count) / 255f,
        alpha = 1f,
    )
    val accent = if (brightCount > 0) {
        Color(
            red = (brightR / brightCount) / 255f,
            green = (brightG / brightCount) / 255f,
            blue = (brightB / brightCount) / 255f,
            alpha = 1f,
        )
    } else {
        fur.lighten(0.22f)
    }
    return fur to accent
}

private fun Color.boostForCatFur(): Color {
    // Keep recognizable cover hue but readable on dark glass UI.
    val lit = if (luminance() < 0.18f) lighten(0.28f) else this
    return lit.copy(alpha = 1f).saturate(1.15f)
}

private fun Color.boostForCatAccent(fur: Color): Color {
    val base = if (luminance() < 0.35f) lighten(0.35f) else this
    return if (base.luminance() < fur.luminance() + 0.08f) {
        Color.White.copy(alpha = 0.88f)
    } else {
        base.copy(alpha = 0.92f)
    }
}

private fun Color.lighten(amount: Float): Color {
    return Color(
        red = (red + (1f - red) * amount).coerceIn(0f, 1f),
        green = (green + (1f - green) * amount).coerceIn(0f, 1f),
        blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
        alpha = alpha,
    )
}

private fun Color.saturate(factor: Float): Color {
    val gray = luminance()
    return Color(
        red = (gray + (red - gray) * factor).coerceIn(0f, 1f),
        green = (gray + (green - gray) * factor).coerceIn(0f, 1f),
        blue = (gray + (blue - gray) * factor).coerceIn(0f, 1f),
        alpha = alpha,
    )
}

/** Debug / tests: ARGB of boosted fur for a palette. */
fun CoverPalette.catFurArgb(): Int = catColorsFromCover(null, this).fur.toArgb()
