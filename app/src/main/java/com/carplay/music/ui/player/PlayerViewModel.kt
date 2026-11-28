package com.carplay.music.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.carplay.music.data.bluetooth.BluetoothConnectionMonitor
import com.carplay.music.data.bluetooth.isMediaConnected
import com.carplay.music.domain.BluetoothRemotePlayerFactory
import com.carplay.music.domain.FakePlayer
import com.carplay.music.domain.PlayerFacade
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.SampleTracks
import com.carplay.music.domain.Track
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class PlayerViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val fakePlayer = FakePlayer(viewModelScope).also { player ->
        player.setQueue(SampleTracks.demoQueue, startIndex = 0)
        player.play()
    }

    private val bluetoothPlayer = BluetoothRemotePlayerFactory
        .create(application, viewModelScope)
        .also { it.start() }

    private val connectionMonitor = BluetoothConnectionMonitor(
        context = application,
        scope = viewModelScope,
    ).also { it.start() }

    private val useBluetooth: StateFlow<Boolean> = combine(
        connectionMonitor.state,
        bluetoothPlayer.state,
    ) { connection, btState ->
        connection.isMediaConnected() || btState.sessionActive
    }.stateIn(
        scope = viewModelScope,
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
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = fakePlayer.state.value,
    )

    fun setQueue(tracks: List<Track>, startIndex: Int = 0, autoPlay: Boolean = true) {
        if (useBluetooth.value) return
        fakePlayer.setQueue(tracks, startIndex)
        if (autoPlay && tracks.isNotEmpty()) {
            fakePlayer.play()
        }
    }

    fun togglePlayPause() = activePlayer().togglePlayPause()

    fun skipNext() = activePlayer().skipNext()

    fun skipPrevious() = activePlayer().skipPrevious()

    fun seekTo(positionMs: Long) = activePlayer().seekTo(positionMs)

    fun refreshConnection() {
        connectionMonitor.refresh()
    }

    private fun activePlayer(): PlayerFacade =
        if (useBluetooth.value) bluetoothPlayer else fakePlayer

    override fun onCleared() {
        fakePlayer.release()
        bluetoothPlayer.release()
        connectionMonitor.stop()
        super.onCleared()
    }
}
