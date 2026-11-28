package com.carplay.music.ui.bluetooth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.carplay.music.data.bluetooth.BluetoothConnectionMonitor
import com.carplay.music.data.bluetooth.BluetoothConnectionState
import kotlinx.coroutines.flow.StateFlow

class BluetoothViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val monitor = BluetoothConnectionMonitor(
        context = application,
        scope = viewModelScope,
    )

    val state: StateFlow<BluetoothConnectionState> = monitor.state

    init {
        monitor.start()
    }

    fun refresh() {
        monitor.refresh()
    }

    fun hasConnectPermission(): Boolean = monitor.hasConnectPermission()

    override fun onCleared() {
        monitor.stop()
        super.onCleared()
    }
}
