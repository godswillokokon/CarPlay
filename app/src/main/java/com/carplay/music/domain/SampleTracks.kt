package com.carplay.music.domain

/** Fake catalog with varied genres for later dancing-cat mapping. */
object SampleTracks {
    val demoQueue: List<Track> = listOf(
        Track(
            id = "1",
            title = "Neon Highways",
            artist = "Night Driver",
            album = "After Dark",
            durationMs = 210_000L,
            genre = "Pop",
        ),
        Track(
            id = "2",
            title = "Bassline Diary",
            artist = "Block Cipher",
            album = "Late Shift",
            durationMs = 198_000L,
            genre = "Hip-Hop",
        ),
        Track(
            id = "3",
            title = "Overdrive",
            artist = "Chrome Valley",
            album = "Rust & Chrome",
            durationMs = 245_000L,
            genre = "Rock",
        ),
        Track(
            id = "4",
            title = "Harbor Lights",
            artist = "Soft Radar",
            album = "Quiet Hours",
            durationMs = 260_000L,
            genre = "Jazz",
        ),
        Track(
            id = "5",
            title = "Idle Circuit",
            artist = "Analog Moss",
            album = "Warm Static",
            durationMs = 230_000L,
            genre = "Ambient",
        ),
    )
}
