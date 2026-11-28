package com.carplay.music.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.carplay.music.data.auth.AuthLaunchResult
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.SampleTracks
import com.carplay.music.ui.auth.AuthViewModel
import com.carplay.music.ui.library.LibraryScreen
import com.carplay.music.ui.navigation.AppRoutes
import com.carplay.music.ui.player.NowPlayingContent
import com.carplay.music.ui.player.NowPlayingScreen
import com.carplay.music.ui.player.PlayerViewModel
import com.carplay.music.ui.settings.SettingsScreen
import com.carplay.music.ui.theme.CarPlayTheme

private data class TopLevelDest(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDest(AppRoutes.Library, "Library", Icons.Filled.LibraryMusic),
    TopLevelDest(AppRoutes.NowPlaying, "Playing", Icons.Filled.PlayCircle),
    TopLevelDest(AppRoutes.Settings, "Settings", Icons.Filled.Settings),
)

@Composable
fun App(
    playerViewModel: PlayerViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
) {
    CarPlayTheme {
        val context = LocalContext.current
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val authStatus by authViewModel.status.collectAsStateWithLifecycle()

        val signInLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            authViewModel.onSignInResult(result.data)
        }

        fun startAppleSignIn() {
            when (val launch = authViewModel.beginSignIn()) {
                is AuthLaunchResult.Launch -> signInLauncher.launch(launch.intent)
                is AuthLaunchResult.Failed -> {
                    Toast.makeText(context, launch.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    topLevelDestinations.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = AppRoutes.Library,
                modifier = Modifier.padding(padding),
            ) {
                composable(AppRoutes.Library) {
                    LibraryScreen(
                        authStatus = authStatus,
                        onPlaylistClick = { playlist ->
                            playerViewModel.setQueue(playlist.tracks, startIndex = 0, autoPlay = true)
                            navController.navigate(AppRoutes.NowPlaying) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSettings = {
                            navController.navigate(AppRoutes.Settings) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable(AppRoutes.NowPlaying) {
                    NowPlayingScreen(viewModel = playerViewModel)
                }
                composable(AppRoutes.Settings) {
                    SettingsScreen(
                        authStatus = authStatus,
                        onConnectClick = { startAppleSignIn() },
                        onSignOutClick = { authViewModel.signOut() },
                    )
                }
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
            onToggleShuffle = {},
            onToggleRepeat = {},
            onOpenUpNext = {},
        )
    }
}
