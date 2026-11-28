package com.carplay.music.domain

data class Playlist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
    val trackCount: Int? = null,
    val artworkUrl: String? = null,
)
