package com.carplay.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carplay.music.data.auth.AuthStatus
import com.carplay.music.ui.theme.CarPlayTextStyles

@Composable
fun SettingsScreen(
    authStatus: AuthStatus,
    onConnectClick: () -> Unit,
    onSignOutClick: () -> Unit,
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
            text = "Apple Music",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = statusMessage(authStatus),
            style = CarPlayTextStyles.artist,
            color = when (authStatus) {
                is AuthStatus.Error -> MaterialTheme.colorScheme.error
                AuthStatus.Connected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )

        when (authStatus) {
            AuthStatus.Connected -> {
                Button(
                    onClick = onSignOutClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text("Sign out")
                }
            }
            else -> {
                Button(
                    onClick = onConnectClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        when (authStatus) {
                            AuthStatus.NotConfigured -> "Setup required"
                            else -> "Connect Apple Music"
                        },
                    )
                }
            }
        }

        Text(
            text = "Sign in on this head unit. Library and playback use the internet (not phone Bluetooth).",
            style = CarPlayTextStyles.time,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun statusMessage(status: AuthStatus): String = when (status) {
    AuthStatus.NotConfigured ->
        "MusicKit is not configured yet. Add vendor AARs and MUSICKIT_DEVELOPER_TOKEN (see docs/SETUP_APPLE_MUSIC.md). Fake playlists still work."
    AuthStatus.LoggedOut ->
        "Not connected. Connect to use your Apple Music library on this device."
    AuthStatus.Connected ->
        "Connected. Your Apple Music account is signed in on this head unit."
    is AuthStatus.Error -> status.message
}
