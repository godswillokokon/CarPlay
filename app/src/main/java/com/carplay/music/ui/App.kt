package com.carplay.music.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.carplay.music.CarPlayMusicApp
import com.carplay.music.data.bluetooth.MediaSessionArtProbe
import com.carplay.music.data.bluetooth.NotificationAccess
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.SampleTracks
import com.carplay.music.overlay.OverlayPermission
import com.carplay.music.ui.bluetooth.BluetoothViewModel
import com.carplay.music.ui.navigation.AppRoutes
import com.carplay.music.ui.player.DancingCatPreferences
import com.carplay.music.ui.player.NowPlayingContent
import com.carplay.music.ui.player.NowPlayingScreen
import com.carplay.music.ui.player.PlayerViewModel
import com.carplay.music.ui.settings.SettingsScreen
import com.carplay.music.ui.theme.CarPlayTheme

@Composable
fun App(
    playerViewModel: PlayerViewModel = viewModel(),
    bluetoothViewModel: BluetoothViewModel = viewModel(),
) {
    CarPlayTheme {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val navController = rememberNavController()
        val bluetoothState by bluetoothViewModel.state.collectAsStateWithLifecycle()
        val floatingMini = remember(context) {
            (context.applicationContext as? CarPlayMusicApp)?.floatingMiniCoordinator
        }
        val dancingCatPrefs = remember(context) { DancingCatPreferences(context) }
        var notificationAccessGranted by remember {
            mutableStateOf(NotificationAccess.isGranted(context))
        }
        var overlayPermissionGranted by remember {
            mutableStateOf(OverlayPermission.isGranted(context))
        }
        var floatingMiniEnabled by remember {
            mutableStateOf(floatingMini?.isPreferenceEnabled() ?: true)
        }
        var dancingCatEnabled by remember {
            mutableStateOf(dancingCatPrefs.enabled)
        }
        var artProbeText by remember { mutableStateOf<String?>(null) }

        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) {
            bluetoothViewModel.refresh()
            playerViewModel.refreshConnection()
        }

        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) {
            // Notification may already be posted; grant lets future updates show on API 33+.
        }

        DisposableEffect(Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onDispose { }
        }

        fun requestBluetoothPermission() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                bluetoothViewModel.refresh()
                playerViewModel.refreshConnection()
            }
        }

        fun openSystemBluetooth() {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure {
                Toast.makeText(context, "Could not open Bluetooth settings", Toast.LENGTH_SHORT).show()
            }
        }

        fun openNotificationAccess() {
            runCatching {
                context.startActivity(NotificationAccess.settingsIntent())
            }.onFailure {
                Toast.makeText(context, "Could not open notification access", Toast.LENGTH_SHORT).show()
            }
        }

        fun openOverlayPermission() {
            runCatching {
                context.startActivity(OverlayPermission.settingsIntent(context))
            }.onFailure {
                Toast.makeText(context, "Could not open overlay settings", Toast.LENGTH_SHORT).show()
            }
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    bluetoothViewModel.refresh()
                    playerViewModel.refreshConnection()
                    notificationAccessGranted = NotificationAccess.isGranted(context)
                    overlayPermissionGranted = OverlayPermission.isGranted(context)
                    floatingMiniEnabled = floatingMini?.isPreferenceEnabled() ?: true
                    dancingCatEnabled = dancingCatPrefs.enabled
                    floatingMini?.refreshPermissionAndPrefs()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        NavHost(
            navController = navController,
            startDestination = AppRoutes.NowPlaying,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(AppRoutes.NowPlaying) {
                NowPlayingScreen(
                    viewModel = playerViewModel,
                    dancingCatEnabled = dancingCatEnabled,
                    onToggleDancingCat = {
                        val next = !dancingCatEnabled
                        dancingCatPrefs.enabled = next
                        dancingCatEnabled = next
                    },
                    onOpenSettings = {
                        navController.navigate(AppRoutes.Settings) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(AppRoutes.Settings) {
                SettingsScreen(
                    bluetoothState = bluetoothState,
                    notificationAccessGranted = notificationAccessGranted,
                    overlayPermissionGranted = overlayPermissionGranted,
                    floatingMiniEnabled = floatingMiniEnabled,
                    dancingCatEnabled = dancingCatEnabled,
                    artProbeText = artProbeText,
                    onRequestPermission = { requestBluetoothPermission() },
                    onOpenSystemBluetooth = { openSystemBluetooth() },
                    onOpenNotificationAccess = { openNotificationAccess() },
                    onOpenOverlayPermission = { openOverlayPermission() },
                    onFloatingMiniEnabledChange = { enabled ->
                        floatingMini?.setEnabled(enabled)
                        floatingMiniEnabled = enabled
                    },
                    onDancingCatEnabledChange = { enabled ->
                        dancingCatPrefs.enabled = enabled
                        dancingCatEnabled = enabled
                    },
                    onDumpArtProbe = {
                        val probe = playerViewModel.artProbe()
                        val text = probe.format()
                        artProbeText = text.trimEnd()
                        Log.i(MediaSessionArtProbe.LOG_TAG, text)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                            as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("CarPlayArtProbe", text),
                        )
                        Toast.makeText(
                            context,
                            probe.verdict(),
                            Toast.LENGTH_LONG,
                        ).show()
                    },
                    onRefresh = {
                        bluetoothViewModel.refresh()
                        playerViewModel.refreshConnection()
                        notificationAccessGranted = NotificationAccess.isGranted(context)
                        overlayPermissionGranted = OverlayPermission.isGranted(context)
                        floatingMiniEnabled = floatingMini?.isPreferenceEnabled() ?: true
                        dancingCatEnabled = dancingCatPrefs.enabled
                        floatingMini?.refreshPermissionAndPrefs()
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 480)
@Composable
private fun NowPlayingLandscapePreview() {
    CarPlayTheme {
        NowPlayingContent(
            state = PlayerState(
                queue = SampleTracks.demoQueue,
                currentIndex = 0,
                positionMs = 84_000L,
                isPlaying = true,
            ),
            onTogglePlayPause = {},
            onSkipPrevious = {},
            onSkipNext = {},
            onSeek = {},
            onOpenSettings = {},
        )
    }
}
