package com.carplay.music.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carplay.music.data.library.LibraryRepository
import com.carplay.music.domain.Playlist
import com.carplay.music.domain.SampleTracks
import com.carplay.music.domain.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val playlists: List<Playlist> = SampleTracks.playlists,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isOpeningPlaylist: Boolean = false,
)

class LibraryViewModel(
    private val repository: LibraryRepository = LibraryRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        refresh(userInitiated = false)
    }

    fun refresh(userInitiated: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !userInitiated,
                    isRefreshing = userInitiated,
                )
            }
            val playlists = repository.loadPlaylists()
            _uiState.value = LibraryUiState(playlists = playlists)
        }
    }

    fun openPlaylist(
        playlist: Playlist,
        onReady: (List<Track>) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isOpeningPlaylist = true) }
            try {
                val tracks = repository.loadPlaylistTracks(playlist)
                if (tracks.isEmpty()) {
                    onError("This playlist has no songs.")
                } else {
                    onReady(tracks)
                }
            } catch (error: Exception) {
                onError(error.message ?: "Could not open playlist")
            } finally {
                _uiState.update { it.copy(isOpeningPlaylist = false) }
            }
        }
    }
}
