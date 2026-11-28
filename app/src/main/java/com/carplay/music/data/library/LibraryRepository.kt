package com.carplay.music.data.library

import com.carplay.music.domain.Playlist
import com.carplay.music.domain.SampleTracks
import com.carplay.music.domain.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Demo catalog only. Phone library browsing over Bluetooth is not available;
 * playback control of the phone lands in later Bluetooth steps.
 */
class LibraryRepository {
    suspend fun loadPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        SampleTracks.playlists
    }

    suspend fun loadPlaylistTracks(playlist: Playlist): List<Track> = withContext(Dispatchers.IO) {
        playlist.tracks
    }
}
