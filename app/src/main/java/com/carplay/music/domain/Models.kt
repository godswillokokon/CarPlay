package com.carplay.music.domain

enum class RepeatMode {
    Off,
    All,
    One,
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val album: String = "",
    val artworkUrl: String? = null,
    val genre: String = "",
)

data class PlayerState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.Off,
    /** False when the remote session does not advertise seek. */
    val seekEnabled: Boolean = true,
    /** False for Bluetooth AVRCP — phone queue is not exposed. */
    val upNextAvailable: Boolean = true,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)

    val durationMs: Long
        get() = currentTrack?.durationMs ?: 0L

    /** Tracks after the current item (Up Next). */
    val upNext: List<Track>
        get() = if (!upNextAvailable || currentIndex < 0) {
            emptyList()
        } else {
            queue.drop(currentIndex + 1)
        }
}
