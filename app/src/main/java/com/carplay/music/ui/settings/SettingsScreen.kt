package com.carplay.music.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carplay.music.data.bluetooth.BluetoothConnectionState
import com.carplay.music.data.bluetooth.BluetoothDeviceInfo
import com.carplay.music.data.bluetooth.bannerMessage
import com.carplay.music.data.bluetooth.isMediaConnected
import com.carplay.music.ui.theme.CarPillActive
import com.carplay.music.ui.theme.CarPlayTextStyles

private val PanelShape = RoundedCornerShape(16.dp)
private val ContentMaxWidth = 920.dp

@Composable
fun SettingsScreen(
    bluetoothState: BluetoothConnectionState,
    notificationAccessGranted: Boolean,
    overlayPermissionGranted: Boolean,
    floatingMiniEnabled: Boolean,
    dancingCatEnabled: Boolean,
    artProbeText: String?,
    onRequestPermission: () -> Unit,
    onOpenSystemBluetooth: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onFloatingMiniEnabledChange: (Boolean) -> Unit,
    onDancingCatEnabledChange: (Boolean) -> Unit,
    onDumpArtProbe: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ContentMaxWidth)
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            SettingsHeader(onBack = onBack)

            Spacer(modifier = Modifier.height(20.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val landscape = maxWidth > maxHeight
                if (landscape) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        ConnectionPanel(
                            bluetoothState = bluetoothState,
                            notificationAccessGranted = notificationAccessGranted,
                            overlayPermissionGranted = overlayPermissionGranted,
                            floatingMiniEnabled = floatingMiniEnabled,
                            dancingCatEnabled = dancingCatEnabled,
                            artProbeText = artProbeText,
                            onRequestPermission = onRequestPermission,
                            onOpenSystemBluetooth = onOpenSystemBluetooth,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            onOpenOverlayPermission = onOpenOverlayPermission,
                            onFloatingMiniEnabledChange = onFloatingMiniEnabledChange,
                            onDancingCatEnabledChange = onDancingCatEnabledChange,
                            onDumpArtProbe = onDumpArtProbe,
                            onRefresh = onRefresh,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                        )
                        DevicesPanel(
                            bluetoothState = bluetoothState,
                            onOpenSystemBluetooth = onOpenSystemBluetooth,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ConnectionPanel(
                            bluetoothState = bluetoothState,
                            notificationAccessGranted = notificationAccessGranted,
                            overlayPermissionGranted = overlayPermissionGranted,
                            floatingMiniEnabled = floatingMiniEnabled,
                            dancingCatEnabled = dancingCatEnabled,
                            artProbeText = artProbeText,
                            onRequestPermission = onRequestPermission,
                            onOpenSystemBluetooth = onOpenSystemBluetooth,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            onOpenOverlayPermission = onOpenOverlayPermission,
                            onFloatingMiniEnabledChange = onFloatingMiniEnabledChange,
                            onDancingCatEnabledChange = onDancingCatEnabledChange,
                            onDumpArtProbe = onDumpArtProbe,
                            onRefresh = onRefresh,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DevicesPanel(
                            bluetoothState = bluetoothState,
                            onOpenSystemBluetooth = onOpenSystemBluetooth,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConnectionPanel(
    bluetoothState: BluetoothConnectionState,
    notificationAccessGranted: Boolean,
    overlayPermissionGranted: Boolean,
    floatingMiniEnabled: Boolean,
    dancingCatEnabled: Boolean,
    artProbeText: String?,
    onRequestPermission: () -> Unit,
    onOpenSystemBluetooth: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onFloatingMiniEnabledChange: (Boolean) -> Unit,
    onDancingCatEnabledChange: (Boolean) -> Unit,
    onDumpArtProbe: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(PanelShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CarPillActive),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Bluetooth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bluetooth",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Pair or forget phones in system Bluetooth, then Refresh",
                    style = CarPlayTextStyles.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        StatusChip(bluetoothState)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (bluetoothState) {
                BluetoothConnectionState.PermissionRequired -> {
                    SoftPrimaryButton(
                        label = "Allow Bluetooth",
                        onClick = onRequestPermission,
                        modifier = Modifier.weight(1f),
                    )
                }
                else -> {
                    SoftPrimaryButton(
                        label = "Pair / manage",
                        onClick = onOpenSystemBluetooth,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Refresh")
            }
        }

        SoftPrimaryButton(
            label = if (notificationAccessGranted) {
                "Media access on"
            } else {
                "Allow media access"
            },
            onClick = onOpenNotificationAccess,
            modifier = Modifier.fillMaxWidth(),
            emphasized = !notificationAccessGranted,
        )

        Text(
            text = if (notificationAccessGranted) {
                "Notification access is on — title, artist, and artwork can appear on Playing."
            } else {
                "Enable notification access so Playing can show the phone’s Now Playing title and cover. Transport still works without it."
            },
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SoftPrimaryButton(
            label = if (overlayPermissionGranted) {
                "Overlay permission on"
            } else {
                "Allow display over apps"
            },
            onClick = onOpenOverlayPermission,
            modifier = Modifier.fillMaxWidth(),
            emphasized = !overlayPermissionGranted,
        )

        Text(
            text = if (overlayPermissionGranted) {
                "Floating mini player can appear over other apps while music is playing."
            } else {
                "Optional. Without it, use the media notification only when the app is in the background."
            },
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SoftPrimaryButton(
            label = if (floatingMiniEnabled) {
                "Floating mini on"
            } else {
                "Floating mini off"
            },
            onClick = { onFloatingMiniEnabledChange(!floatingMiniEnabled) },
            modifier = Modifier.fillMaxWidth(),
            emphasized = floatingMiniEnabled,
        )

        Text(
            text = "Off by default. When on (and overlay permission granted), a small translucent bar appears over other apps while playing. After pause it stays ~30s; dismiss hides it immediately.",
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SoftPrimaryButton(
            label = if (dancingCatEnabled) {
                "Dancing cat on"
            } else {
                "Dancing cat off"
            },
            onClick = { onDancingCatEnabledChange(!dancingCatEnabled) },
            modifier = Modifier.fillMaxWidth(),
            emphasized = dancingCatEnabled,
        )

        Text(
            text = "Optional genre cat on Playing only (default off). Skips when the app is backgrounded — not on the mini player.",
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SoftPrimaryButton(
            label = "Dump now-playing metadata",
            onClick = onDumpArtProbe,
            modifier = Modifier.fillMaxWidth(),
            emphasized = true,
        )

        Text(
            text = "Copies MediaMetadata art keys to the clipboard and logcat (tag CarPlayArtProbe). Use while Apple Music is playing to see if the system Bluetooth stack published cover art.",
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!artProbeText.isNullOrBlank()) {
            Text(
                text = artProbeText,
                style = CarPlayTextStyles.time,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(12.dp),
            )
        }

        HelpCopy()
    }
}

@Composable
private fun DevicesPanel(
    bluetoothState: BluetoothConnectionState,
    onOpenSystemBluetooth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(PanelShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Paired devices",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = "Pair a new phone or forget one in system Bluetooth. This list refreshes when you return.",
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (bluetoothState) {
            is BluetoothConnectionState.Ready -> {
                if (bluetoothState.pairedDevices.isEmpty()) {
                    EmptyDevicesHint(onOpenSystemBluetooth)
                } else {
                    bluetoothState.pairedDevices.forEach { device ->
                        PairedDeviceRow(
                            device = device,
                            onManage = onOpenSystemBluetooth,
                        )
                    }
                }
            }
            BluetoothConnectionState.PermissionRequired -> {
                Text(
                    text = "Allow Bluetooth access to list paired phones.",
                    style = CarPlayTextStyles.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BluetoothConnectionState.AdapterOff -> {
                SoftPrimaryButton(
                    label = "Turn on Bluetooth",
                    onClick = onOpenSystemBluetooth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            BluetoothConnectionState.Unsupported -> {
                Text(
                    text = "Bluetooth is not available on this device.",
                    style = CarPlayTextStyles.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyDevicesHint(onOpenSystemBluetooth: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "No phones paired yet",
            style = CarPlayTextStyles.songTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Open system Bluetooth, pair your phone, enable media audio, then tap Refresh.",
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SoftPrimaryButton(
            label = "Pair a phone",
            onClick = onOpenSystemBluetooth,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HelpCopy() {
    Text(
        text = "Pair or unpair in system Bluetooth (media audio on). Play on the phone — this app remotes transport, title, and cover from Playing. Grant media access for artwork. Transport still works without it on many units.",
        style = CarPlayTextStyles.artist,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SoftPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (emphasized) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.White.copy(alpha = 0.08f)
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun StatusChip(state: BluetoothConnectionState) {
    val connected = state.isMediaConnected()
    val label = state.bannerMessage()
    val tone = statusColor(state)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(
                width = 1.dp,
                color = tone.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(tone),
        )
        Text(
            text = if (connected) "Connected" else "Status",
            style = MaterialTheme.typography.labelLarge,
            color = tone,
        )
        Text(
            text = label,
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PairedDeviceRow(
    device: BluetoothDeviceInfo,
    onManage: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                text = if (device.isConnected) {
                    "Connected · ${device.address}"
                } else {
                    "Paired · tap Manage to forget"
                },
                style = CarPlayTextStyles.artist,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onManage,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Text(
                text = "Manage",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun statusColor(state: BluetoothConnectionState) = when (state) {
    is BluetoothConnectionState.Ready -> {
        if (state.connectedDevice != null) {
            Color(0xFF7DFFB2)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    BluetoothConnectionState.PermissionRequired,
    BluetoothConnectionState.AdapterOff,
    BluetoothConnectionState.Unsupported,
    -> Color(0xFFFF8E8E)
}
