package com.carplay.music.data.bluetooth

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isConnected: Boolean,
)

sealed class BluetoothConnectionState {
    data object Unsupported : BluetoothConnectionState()

    data object PermissionRequired : BluetoothConnectionState()

    data object AdapterOff : BluetoothConnectionState()

    data class Ready(
        val pairedDevices: List<BluetoothDeviceInfo>,
        val connectedDevice: BluetoothDeviceInfo?,
    ) : BluetoothConnectionState()
}

fun BluetoothConnectionState.bannerMessage(): String = when (this) {
    BluetoothConnectionState.Unsupported ->
        "Bluetooth is not available on this device"
    BluetoothConnectionState.PermissionRequired ->
        "Bluetooth permission needed to show phone connection"
    BluetoothConnectionState.AdapterOff ->
        "Bluetooth is off — turn it on in system settings"
    is BluetoothConnectionState.Ready -> {
        val connected = connectedDevice
        if (connected != null) {
            "Connected to ${connected.name} — play music on your phone"
        } else if (pairedDevices.isEmpty()) {
            "No paired phones — pair in system Bluetooth settings"
        } else {
            "Paired, not connected — connect your phone for media audio"
        }
    }
}

fun BluetoothConnectionState.isMediaConnected(): Boolean =
    this is BluetoothConnectionState.Ready && connectedDevice != null
