package com.carplay.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carplay.music.ui.theme.CarPlayTextStyles

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
            text = "Pair your phone in system Bluetooth settings, enable media audio, and play music on the phone. Connection status and remote controls land in the next steps.",
            style = CarPlayTextStyles.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = "See docs/SETUP_BLUETOOTH.md. Demo playlists on Library still work without a phone.",
            style = CarPlayTextStyles.time,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
