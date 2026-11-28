package com.carplay.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carplay.music.data.bluetooth.BluetoothConnectionState
import com.carplay.music.data.bluetooth.BluetoothDeviceInfo
import com.carplay.music.data.bluetooth.bannerMessage
import com.carplay.music.ui.theme.CarPlayTextStyles

@Composable
fun SettingsScreen(
    bluetoothState: BluetoothConnectionState,
    onRequestPermission: () -> Unit,
    onOpenSystemBluetooth: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Text(
            text = "Bluetooth",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = bluetoothState.bannerMessage(),
            style = CarPlayTextStyles.artist,
            color = statusColor(bluetoothState),
        )

        when (bluetoothState) {
            BluetoothConnectionState.PermissionRequired -> {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Allow Bluetooth")
                }
            }
            BluetoothConnectionState.AdapterOff,
            BluetoothConnectionState.Unsupported,
            is BluetoothConnectionState.Ready,
            -> {
                Button(
                    onClick = onOpenSystemBluetooth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Open system Bluetooth")
                }
            }
        }

        TextButton(onClick = onRefresh) {
            Text("Refresh status")
        }

        if (bluetoothState is BluetoothConnectionState.Ready) {
            Text(
                text = if (bluetoothState.pairedDevices.isEmpty()) {
                    "Paired devices"
                } else {
                    "Paired devices (${bluetoothState.pairedDevices.size})"
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (bluetoothState.pairedDevices.isEmpty()) {
                Text(
                    text = "None yet. Pair your phone in system Bluetooth settings, then enable media audio.",
                    style = CarPlayTextStyles.time,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                bluetoothState.pairedDevices.forEach { device ->
                    PairedDeviceRow(device)
                }
            }
        }

        Text(
            text = "Play music on the phone after it is connected. Playing shows a demo track when no phone session is active. Pair here, then control playback from the Playing tab.",
            style = CarPlayTextStyles.time,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PairedDeviceRow(device: BluetoothDeviceInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = CarPlayTextStyles.songTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = device.address,
                style = CarPlayTextStyles.time,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (device.isConnected) "Connected" else "Paired",
            style = CarPlayTextStyles.time,
            color = if (device.isConnected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun statusColor(state: BluetoothConnectionState) = when (state) {
    is BluetoothConnectionState.Ready -> {
        if (state.connectedDevice != null) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    BluetoothConnectionState.PermissionRequired,
    BluetoothConnectionState.AdapterOff,
    BluetoothConnectionState.Unsupported,
    -> MaterialTheme.colorScheme.error
}
