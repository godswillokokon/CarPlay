package com.carplay.music.data.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothConnectionStateTest {

    @Test
    fun bannerMessage_permissionRequired() {
        assertEquals(
            "Allow Bluetooth to show paired phones and connection status",
            BluetoothConnectionState.PermissionRequired.bannerMessage(),
        )
    }

    @Test
    fun bannerMessage_connectedDevice() {
        val state = BluetoothConnectionState.Ready(
            pairedDevices = listOf(
                BluetoothDeviceInfo("Pixel", "AA:BB", isConnected = true),
            ),
            connectedDevice = BluetoothDeviceInfo("Pixel", "AA:BB", isConnected = true),
        )
        assertEquals(
            "Connected to Pixel — play music on your phone",
            state.bannerMessage(),
        )
        assertTrue(state.isMediaConnected())
    }

    @Test
    fun bannerMessage_pairedButDisconnected() {
        val state = BluetoothConnectionState.Ready(
            pairedDevices = listOf(
                BluetoothDeviceInfo("iPhone", "CC:DD", isConnected = false),
            ),
            connectedDevice = null,
        )
        assertEquals(
            "Paired, not connected — reconnect media audio on the phone, then Refresh",
            state.bannerMessage(),
        )
        assertFalse(state.isMediaConnected())
    }

    @Test
    fun bannerMessage_noPairedDevices() {
        val state = BluetoothConnectionState.Ready(
            pairedDevices = emptyList(),
            connectedDevice = null,
        )
        assertEquals(
            "No paired phones — open System Bluetooth, pair, enable media audio",
            state.bannerMessage(),
        )
    }
}
