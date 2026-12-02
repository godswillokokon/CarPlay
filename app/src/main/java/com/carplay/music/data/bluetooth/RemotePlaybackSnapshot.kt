package com.carplay.music.data.bluetooth

import android.graphics.Bitmap
import android.net.Uri
import com.carplay.music.domain.Track

/**
 * Normalized view of whatever the phone (or OEM BT stack) exposes via a media session.
 */
data class RemotePlaybackSnapshot(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val canSeek: Boolean = false,
    /** True when PlaybackState advertises ACTION_SEEK_TO (absolute seek may work). */
    val actionsAllowSeek: Boolean = false,
    val sessionActive: Boolean = false,
    val packageName: String? = null,
    val artwork: Bitmap? = null,
    /** When the session only exposes a URI (common); decode off-main. */
    val artworkUri: Uri? = null,
)

fun RemotePlaybackSnapshot.toTrack(fallbackTitle: String = "Bluetooth audio"): Track {
    val resolvedTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackTitle
    val resolvedArtist = artist?.trim()?.takeIf { it.isNotEmpty() } ?: "Phone"
    val resolvedDuration = durationMs.coerceAtLeast(0L)
    return Track(
        id = "bt-remote",
        title = resolvedTitle,
        artist = resolvedArtist,
        durationMs = resolvedDuration,
        album = album?.trim().orEmpty(),
        genre = "Bluetooth",
    )
}

fun RemotePlaybackSnapshot.clampedPositionMs(): Long {
    val duration = durationMs
    val position = positionMs.coerceAtLeast(0L)
    return if (duration > 0L) position.coerceAtMost(duration) else position
}
