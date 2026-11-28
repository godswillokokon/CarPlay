package com.carplay.music.data.bluetooth

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils

object NotificationAccess {
    fun isGranted(context: Context): Boolean {
        val appContext = context.applicationContext
        val flat = Settings.Secure.getString(
            appContext.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        if (TextUtils.isEmpty(flat)) return false

        val expected = ComponentName(appContext, BluetoothMediaNotificationListener::class.java)
        return flat.split(':').any { entry ->
            val component = ComponentName.unflattenFromString(entry) ?: return@any false
            component == expected || component.packageName == appContext.packageName
        }
    }

    fun settingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
