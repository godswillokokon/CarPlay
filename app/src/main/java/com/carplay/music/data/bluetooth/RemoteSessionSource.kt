package com.carplay.music.data.bluetooth

import kotlinx.coroutines.flow.StateFlow

/**
 * Observes the active remote media session (phone / OEM Bluetooth music).
 * Seeking is optional — only when the session advertises ACTION_SEEK_TO.
 * Transport prefers [android.media.session.MediaController.TransportControls] when a
 * controller exists; callers may fall back to media keys when these return false.
 */
interface RemoteSessionSource {
    val snapshot: StateFlow<RemotePlaybackSnapshot>

    fun start()

    fun stop()

    /** Re-query active sessions (e.g. after notification access is granted). */
    fun refresh()

    fun seekTo(positionMs: Long)

    /** @return true if a session controller handled the command. */
    fun play(): Boolean = false

    fun pause(): Boolean = false

    fun togglePlayPause(): Boolean = false

    fun skipNext(): Boolean = false

    fun skipPrevious(): Boolean = false

    /** Raw MediaMetadata art keys for HU Cover Art field proof. */
    fun artProbe(notificationAccessGranted: Boolean): MediaSessionArtProbe =
        MediaSessionArtProbe.empty(notificationAccessGranted)
}
