package com.carplay.music.playback

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.roundToInt

/** Owns a bounded software copy of session/demo artwork for UI + notification. */
object ArtworkBitmap {
    const val MAX_EDGE_PX = 512

    /**
     * Returns an ARGB_8888 bitmap with longest edge ≤ [MAX_EDGE_PX].
     * Caller should treat the result as owned for caching; do not recycle OEM sources.
     */
    fun downsample(source: Bitmap?): Bitmap? {
        if (source == null || source.isRecycled) return null
        val software = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
        } else {
            source
        }
        val edge = max(software.width, software.height)
        if (edge <= MAX_EDGE_PX) {
            return if (software !== source || software.config != Bitmap.Config.ARGB_8888) {
                software
            } else {
                // Same instance — copy so PlayerState isn't tied to OEM-recycled buffers.
                software.copy(Bitmap.Config.ARGB_8888, false) ?: software
            }
        }
        val scale = MAX_EDGE_PX.toFloat() / edge.toFloat()
        val w = (software.width * scale).roundToInt().coerceAtLeast(1)
        val h = (software.height * scale).roundToInt().coerceAtLeast(1)
        return runCatching {
            Bitmap.createScaledBitmap(software, w, h, true)
        }.getOrNull()
    }

    fun identity(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.isRecycled) return 0
        return System.identityHashCode(bitmap)
    }
}
