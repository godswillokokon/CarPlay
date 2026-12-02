package com.carplay.music.data.bluetooth

import android.graphics.Bitmap
import java.util.concurrent.atomic.AtomicReference

/**
 * Latest media-notification artwork captured by [BluetoothMediaNotificationListener].
 * Many HU stacks put cover in the shade notification even when MediaMetadata art keys are empty.
 */
object NotificationArtworkBridge {
    data class Entry(
        val packageName: String,
        val artwork: Bitmap,
        val title: String?,
        val updatedAtElapsedMs: Long,
    )

    private val latest = AtomicReference<Entry?>(null)

    fun publish(packageName: String, artwork: Bitmap, title: String?, elapsedRealtime: Long) {
        if (packageName.isBlank() || artwork.isRecycled) return
        val copy = runCatching {
            if (artwork.config == null) {
                artwork.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                artwork.copy(artwork.config!!, false)
            }
        }.getOrNull() ?: return
        val previous = latest.getAndSet(
            Entry(
                packageName = packageName,
                artwork = copy,
                title = title,
                updatedAtElapsedMs = elapsedRealtime,
            ),
        )
        recycleIfOrphan(previous?.artwork, copy)
    }

    fun clear(packageName: String? = null) {
        val current = latest.get() ?: return
        if (packageName != null && current.packageName != packageName) return
        if (latest.compareAndSet(current, null)) {
            recycleIfOrphan(current.artwork, keep = null)
        }
    }

    fun artworkFor(packageName: String?, maxAgeMs: Long = 120_000L, nowElapsedMs: Long): Bitmap? {
        val entry = latest.get() ?: return null
        if (entry.artwork.isRecycled) return null
        if (nowElapsedMs - entry.updatedAtElapsedMs > maxAgeMs) return null
        val exact = packageName != null &&
            packageName.equals(entry.packageName, ignoreCase = true)
        val bluetoothSide = packageName != null && looksLikeBluetooth(packageName)
        val bluetoothEntry = looksLikeBluetooth(entry.packageName)
        // Accept exact package, or any recent Bluetooth Music shade art for a BT session.
        if (!exact && !(bluetoothSide || bluetoothEntry || packageName == null)) {
            return null
        }
        return entry.artwork.takeUnless { it.isRecycled }
    }

    private fun looksLikeBluetooth(packageName: String): Boolean =
        packageName.contains("bluetooth", ignoreCase = true) ||
            packageName.contains("btmusic", ignoreCase = true) ||
            packageName.contains("a2dp", ignoreCase = true)

    private fun recycleIfOrphan(old: Bitmap?, keep: Bitmap?) {
        if (old == null || old.isRecycled || old === keep) return
        runCatching { old.recycle() }
    }
}
