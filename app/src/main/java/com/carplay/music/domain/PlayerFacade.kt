package com.carplay.music.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * UI-facing playback contract. FakePlayer and Bluetooth remote backends implement this.
 */
interface PlayerFacade {
    val state: StateFlow<PlayerState>

    fun setQueue(tracks: List<Track>, startIndex: Int = 0)

    fun play()

    fun pause()

    fun togglePlayPause()

    fun skipNext()

    /** Restart current if past 3s; otherwise go to previous track. */
    fun skipPrevious()

    fun seekTo(positionMs: Long)

    fun skipToIndex(index: Int)

    fun playNext(track: Track)

    fun toggleShuffle()

    /** Cycles Off → All → One → Off. */
    fun toggleRepeat()

    fun release()
}
