package com.carplay.music.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.Track
import com.carplay.music.playback.PlayerController
import kotlinx.coroutines.flow.StateFlow

class PlayerViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val controller = PlayerController.get(application)

    val playerState: StateFlow<PlayerState> = controller.playerState

    fun setQueue(tracks: List<Track>, startIndex: Int = 0, autoPlay: Boolean = true) {
        controller.setQueue(tracks, startIndex, autoPlay)
    }

    fun togglePlayPause() = controller.togglePlayPause()

    fun skipNext() = controller.skipNext()

    fun skipPrevious() = controller.skipPrevious()

    fun seekTo(positionMs: Long) = controller.seekTo(positionMs)

    fun refreshConnection() {
        controller.refreshConnection()
    }
}
