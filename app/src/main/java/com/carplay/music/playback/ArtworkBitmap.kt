package com.carplay.music.playback

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.roundToInt

/** Owns a bounded software copy of session/demo artwork for UI + notification. */
object ArtworkBitmap {
    const val MAX_EDGE_PX = 512

    /**
     * Fast defensive ARGB copy of an OEM/session bitmap.
     * Call on the receiving thread **before** hopping to [kotlinx.coroutines.Dispatchers.Default]
     * so the source cannot be recycled mid-decode.
     */
    fun takeSoftwareCopy(source: Bitmap?): Bitmap? {
        if (source == null || source.isRecycled) return null
        return runCatching {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull()
    }

    /**
     * Scales an **owned** software bitmap to longest edge ≤ [MAX_EDGE_PX].
     * Safe on [kotlinx.coroutines.Dispatchers.Default]. Recycles [owned] when a smaller
     * bitmap is produced so low-RAM head units don't keep both copies.
     */
    fun downsampleOwned(owned: Bitmap?): Bitmap? {
        if (owned == null || owned.isRecycled) return null
        val edge = max(owned.width, owned.height)
        if (edge <= MAX_EDGE_PX) return owned
        val scale = MAX_EDGE_PX.toFloat() / edge.toFloat()
        val w = (owned.width * scale).roundToInt().coerceAtLeast(1)
        val h = (owned.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = runCatching {
            Bitmap.createScaledBitmap(owned, w, h, true)
        }.getOrNull() ?: return owned
        if (scaled !== owned) {
            runCatching { owned.recycle() }
        }
        return scaled
    }

    /**
     * Convenience: software copy + downsample. Prefer the two-step async path in playback code.
     */
    fun downsample(source: Bitmap?): Bitmap? {
        val copy = takeSoftwareCopy(source) ?: return null
        return downsampleOwned(copy)
    }

    fun identity(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.isRecycled) return 0
        return System.identityHashCode(bitmap)
    }
}
