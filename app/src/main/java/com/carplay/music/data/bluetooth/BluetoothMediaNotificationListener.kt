package com.carplay.music.data.bluetooth

import android.service.notification.NotificationListenerService

/**
 * Enables [android.media.session.MediaSessionManager.getActiveSessions] for this app
 * so we can read phone Now Playing metadata. User must grant notification access
 * in system settings; the service itself does not read notification content.
 */
class BluetoothMediaNotificationListener : NotificationListenerService()
