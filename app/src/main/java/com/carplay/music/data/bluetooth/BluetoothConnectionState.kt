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
        "Bluetooth unavailable — demo Playing still works without a phone"
    BluetoothConnectionState.PermissionRequired ->
        "Allow Bluetooth to show paired phones and connection status"
    BluetoothConnectionState.AdapterOff ->
        "Bluetooth is off — turn it on in system settings, then Refresh"
    is BluetoothConnectionState.Ready -> {
        val connected = connectedDevice
        if (connected != null) {
            "Connected to ${connected.name} — play music on your phone"
        } else if (pairedDevices.isEmpty()) {
            "No paired phones — open System Bluetooth, pair, enable media audio"
        } else {
            "Paired, not connected — reconnect media audio on the phone, then Refresh"
        }
    }
}

fun BluetoothConnectionState.isMediaConnected(): Boolean =
    this is BluetoothConnectionState.Ready && connectedDevice != null
