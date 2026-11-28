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
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)

    val durationMs: Long
        get() = currentTrack?.durationMs ?: 0L

    /** Tracks after the current item (Up Next). */
    val upNext: List<Track>
        get() = if (currentIndex < 0) emptyList() else queue.drop(currentIndex + 1)
}
