package com.carplay.music.playback

import android.app.Application
import com.carplay.music.data.bluetooth.BluetoothConnectionMonitor
import com.carplay.music.data.bluetooth.BluetoothConnectionState
import com.carplay.music.data.bluetooth.isMediaConnected
import com.carplay.music.domain.BluetoothRemotePlayerFactory
import com.carplay.music.domain.FakePlayer
import com.carplay.music.domain.PlayerFacade
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.SampleTracks
import com.carplay.music.domain.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Process-scoped playback bridge shared by the UI and the media notification service.
 * Owns FakePlayer + BluetoothRemotePlayer; does not decode audio itself.
 */
class PlayerController private constructor(
    private val app: Application,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val fakePlayer = FakePlayer(scope).also { player ->
        // Seed UI with a demo queue, but do not auto-play in production.
        player.setQueue(SampleTracks.demoQueue, startIndex = 0)
    }

    private val bluetoothPlayer = BluetoothRemotePlayerFactory
        .create(app, scope)
        .also { it.start() }

    private val connectionMonitor = BluetoothConnectionMonitor(
        context = app,
        scope = scope,
    ).also { it.start() }

    val connectionState: StateFlow<BluetoothConnectionState> = connectionMonitor.state

    private val useBluetooth: StateFlow<Boolean> = combine(
        connectionMonitor.state,
        bluetoothPlayer.state,
    ) { connection, btState ->
        connection.isMediaConnected() || btState.sessionActive
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = false,
    )

    val playerState: StateFlow<PlayerState> = combine(
        useBluetooth,
        bluetoothPlayer.state,
        fakePlayer.state,
    ) { bluetooth, btState, fakeState ->
        if (bluetooth) btState else fakeState
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = fakePlayer.state.value,
    )

    init {
        // Stop demo ticker while Bluetooth owns the UI — saves CPU on low-end HUs.
        scope.launch {
            useBluetooth.collect { bluetooth ->
                if (bluetooth) {
                    fakePlayer.pause()
                }
            }
        }
        // Foreground service only while useful: playing demo, or Bluetooth session present.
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

    fun setQueue(tracks: List<Track>, startIndex: Int = 0, autoPlay: Boolean = true) {
        if (useBluetooth.value) return
        fakePlayer.setQueue(tracks, startIndex)
        if (autoPlay && tracks.isNotEmpty()) {
            fakePlayer.play()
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
    }

    fun hasConnectPermission(): Boolean = connectionMonitor.hasConnectPermission()

    private fun activePlayer(): PlayerFacade =
        if (useBluetooth.value) bluetoothPlayer else fakePlayer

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
            return state.isPlaying || state.isBluetooth
        }
    }
}
