package com.carplay.music.ui.bluetooth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.carplay.music.data.bluetooth.BluetoothConnectionState
import com.carplay.music.playback.PlayerController
import kotlinx.coroutines.flow.StateFlow

/** Settings Bluetooth panel — shares the process-scoped [PlayerController] monitor. */
class BluetoothViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val controller = PlayerController.get(application)

    val state: StateFlow<BluetoothConnectionState> = controller.connectionState

    fun refresh() {
        controller.refreshConnection()
    }

    fun hasConnectPermission(): Boolean = controller.hasConnectPermission()
}
