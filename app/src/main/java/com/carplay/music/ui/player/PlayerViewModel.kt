package com.carplay.music.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carplay.music.domain.FakePlayer
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.SampleTracks
import kotlinx.coroutines.flow.StateFlow

class PlayerViewModel : ViewModel() {

    private val player = FakePlayer(viewModelScope)

    val playerState: StateFlow<PlayerState> = player.state

    init {
        player.setQueue(SampleTracks.demoQueue, startIndex = 0)
    }

    fun togglePlayPause() = player.togglePlayPause()

    fun skipNext() = player.skipNext()

    fun skipPrevious() = player.skipPrevious()

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun toggleShuffle() = player.toggleShuffle()

    fun toggleRepeat() = player.toggleRepeat()

    fun skipToIndex(index: Int) = player.skipToIndex(index)

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
