package com.carplay.music.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.Track
import com.carplay.music.playback.ArtworkBitmap
import kotlin.math.roundToInt

/** Builds a software bitmap for the mini overlay cover (session art or letter placeholder). */
object MiniCoverArt {
    private var cacheKey: String? = null
    private var cacheBitmap: Bitmap? = null

    fun forState(state: PlayerState, sizePx: Int): Bitmap {
        val size = sizePx.coerceAtLeast(48)
        val track = state.currentTrack
        val artId = ArtworkBitmap.identity(state.artwork)
        val key = "${track?.id}|${track?.title}|$artId|$size"
        val cached = cacheBitmap
        if (key == cacheKey && cached != null && !cached.isRecycled) {
            return cached
        }
        val next = state.artwork?.takeUnless { it.isRecycled }?.let { toSoftwareCover(it, size) }
            ?: placeholder(track, size)
        cacheKey = key
        cacheBitmap = next
        return next
    }

    private fun toSoftwareCover(source: Bitmap, size: Int): Bitmap {
        val software = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return placeholder(null, size)
        } else {
            source
        }
        return runCatching {
            Bitmap.createScaledBitmap(software, size, size, true)
        }.getOrElse {
            placeholder(null, size)
        }
    }

    private fun placeholder(track: Track?, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val (start, end) = gradientColors(track)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                size.toFloat(),
                size.toFloat(),
                start,
                end,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

        val letter = track?.title?.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString()
            ?: "♪"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = size * 0.42f
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD,
            )
        }
        val x = size / 2f
        val y = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(letter, x, y, textPaint)
        return bitmap
    }

    private fun gradientColors(track: Track?): Pair<Int, Int> {
        if (track == null) return Color.parseColor("#2A3038") to Color.parseColor("#0A0C10")
        val seed = (track.id.hashCode() * 31 + track.title.hashCode()).toUInt()
        val hue = (seed % 360u).toFloat()
        return hsl(hue, 0.48f, 0.38f) to hsl((hue + 40f) % 360f, 0.40f, 0.26f)
    }

    private fun hsl(hue: Float, saturation: Float, lightness: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f / 360f
        val q = if (lightness < 0.5f) {
            lightness * (1f + saturation)
        } else {
            lightness + saturation - lightness * saturation
        }
        val p = 2f * lightness - q
        val r = hueToRgb(p, q, h + 1f / 3f)
        val g = hueToRgb(p, q, h)
        val b = hueToRgb(p, q, h - 1f / 3f)
        return Color.rgb(
            (r * 255f).roundToInt().coerceIn(0, 255),
            (g * 255f).roundToInt().coerceIn(0, 255),
            (b * 255f).roundToInt().coerceIn(0, 255),
        )
    }

    private fun hueToRgb(p: Float, q: Float, tIn: Float): Float {
        var t = tIn
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 1f / 2f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }
}
