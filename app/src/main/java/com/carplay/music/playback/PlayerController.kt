package com.carplay.music.playback

import android.app.Application
import com.carplay.music.data.bluetooth.BluetoothConnectionMonitor
import com.carplay.music.data.bluetooth.BluetoothConnectionState
import com.carplay.music.data.bluetooth.MediaSessionArtProbe
import com.carplay.music.data.bluetooth.NotificationAccess
import com.carplay.music.domain.BluetoothRemotePlayerFactory
import com.carplay.music.domain.PlayerFacade
import com.carplay.music.domain.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Process-scoped playback bridge shared by the UI and the media notification service.
 * Always remotes the phone via [com.carplay.music.domain.BluetoothRemotePlayer] — no demo queue.
 */
class PlayerController private constructor(
    private val app: Application,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val bluetoothPlayer = BluetoothRemotePlayerFactory
        .create(app, scope)
        .also { it.start() }

    private val connectionMonitor = BluetoothConnectionMonitor(
        context = app,
        scope = scope,
    ).also { it.start() }

    val connectionState: StateFlow<BluetoothConnectionState> = connectionMonitor.state

    /** Live Bluetooth remote state (empty until a phone session / AVRCP metadata appears). */
    val playerState: StateFlow<PlayerState> = bluetoothPlayer.state

    init {
        scope.launch {
            playerState
                .map { state -> shouldRunForegroundService(state) }
                .distinctUntilChanged()
                .collect { runService ->
                    if (runService) {
                        PlaybackForegroundService.start(app)
                    } else {
                        PlaybackForegroundService.stop(app)
                    }
                }
        }
    }

    fun play() = activePlayer().play()

    fun pause() = activePlayer().pause()

    fun togglePlayPause() = activePlayer().togglePlayPause()

    fun skipNext() = activePlayer().skipNext()

    fun skipPrevious() = activePlayer().skipPrevious()

    fun seekTo(positionMs: Long) = activePlayer().seekTo(positionMs)

    fun refreshConnection() {
        connectionMonitor.refresh()
        bluetoothPlayer.refreshSessions()
    }

    /** Field proof of MediaMetadata art keys (AVRCP Cover Art only if system published them). */
    fun artProbe(): MediaSessionArtProbe {
        bluetoothPlayer.refreshSessions()
        return bluetoothPlayer.artProbe(NotificationAccess.isGranted(app))
    }

    private fun activePlayer(): PlayerFacade = bluetoothPlayer

    companion object {
        @Volatile
        private var instance: PlayerController? = null

        fun get(app: Application): PlayerController {
            return instance ?: synchronized(this) {
                instance ?: PlayerController(app).also { instance = it }
            }
        }

        internal fun shouldRunForegroundService(state: PlayerState): Boolean {
            if (state.currentTrack == null) return false
            return state.isPlaying || (state.isBluetooth && state.sessionActive)
        }
    }
}
