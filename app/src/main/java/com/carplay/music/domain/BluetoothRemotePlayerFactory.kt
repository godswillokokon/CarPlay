package com.carplay.music.domain

import android.content.ComponentName
import android.content.Context
import com.carplay.music.data.bluetooth.ActiveMediaSessionSource
import com.carplay.music.data.bluetooth.AudioManagerMediaKeyDispatcher
import com.carplay.music.data.bluetooth.BluetoothMediaNotificationListener
import kotlinx.coroutines.CoroutineScope

object BluetoothRemotePlayerFactory {
    fun create(context: Context, scope: CoroutineScope): BluetoothRemotePlayer {
        val appContext = context.applicationContext
        val listener = ComponentName(appContext, BluetoothMediaNotificationListener::class.java)
        return BluetoothRemotePlayer(
            scope = scope,
            keys = AudioManagerMediaKeyDispatcher(appContext),
            sessions = ActiveMediaSessionSource(appContext, listener),
        )
    }
}
