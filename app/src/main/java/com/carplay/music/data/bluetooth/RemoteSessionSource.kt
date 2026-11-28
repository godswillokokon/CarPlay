package com.carplay.music.data.bluetooth

import kotlinx.coroutines.flow.StateFlow

/**
 * Observes the active remote media session (phone / OEM Bluetooth music).
 * Seeking is optional — only when the session advertises ACTION_SEEK_TO.
 */
interface RemoteSessionSource {
    val snapshot: StateFlow<RemotePlaybackSnapshot>

    fun start()

    fun stop()

    fun seekTo(positionMs: Long)
}
