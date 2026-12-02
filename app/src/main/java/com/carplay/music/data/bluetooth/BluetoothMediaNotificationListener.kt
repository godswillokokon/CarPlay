package com.carplay.music.data.bluetooth

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Unlocks [android.media.session.MediaSessionManager.getActiveSessions] and, when possible,
 * captures cover art from media-style notifications (common on OEM Bluetooth Music apps).
 */
class BluetoothMediaNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        if (!looksLikeMedia(notification)) return

        val title = notification.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val artwork = extractArtwork(notification) ?: return
        NotificationArtworkBridge.publish(
            packageName = sbn.packageName,
            artwork = artwork,
            title = title,
            elapsedRealtime = SystemClock.elapsedRealtime(),
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        // Keep last art briefly; session source ages it out. Clear only exact package match.
        NotificationArtworkBridge.clear(sbn.packageName)
    }

    private fun looksLikeMedia(notification: Notification): Boolean {
        val extras = notification.extras ?: return false
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return true
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        if (template.contains("MediaStyle", ignoreCase = true)) return true
        val category = notification.category
        return category == Notification.CATEGORY_TRANSPORT ||
            category == Notification.CATEGORY_SERVICE
    }

    private fun extractArtwork(notification: Notification): Bitmap? {
        val extras = notification.extras
        val fromExtras = extras?.getParcelableCompat<Bitmap>(Notification.EXTRA_PICTURE)
            ?: extras?.getParcelableCompat<Bitmap>(Notification.EXTRA_LARGE_ICON_BIG)
            ?: extras?.getParcelableCompat<Bitmap>(Notification.EXTRA_LARGE_ICON)
        if (fromExtras != null && !fromExtras.isRecycled) return fromExtras

        val largeIcon = notification.getLargeIcon()
        return largeIcon?.loadBitmap()
    }

    private fun Icon.loadBitmap(): Bitmap? {
        return runCatching {
            val drawable = loadDrawable(applicationContext) ?: return null
            when (drawable) {
                is BitmapDrawable -> drawable.bitmap?.takeUnless { it.isRecycled }
                else -> {
                    if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return null
                    val bitmap = Bitmap.createBitmap(
                        drawable.intrinsicWidth.coerceAtMost(512),
                        drawable.intrinsicHeight.coerceAtMost(512),
                        Bitmap.Config.ARGB_8888,
                    )
                    val canvas = android.graphics.Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bitmap
                }
            }
        }.getOrNull()
    }

    private inline fun <reified T> android.os.Bundle.getParcelableCompat(key: String): T? {
        return if (Build.VERSION.SDK_INT >= 33) {
            getParcelable(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelable(key) as? T
        }
    }
}
