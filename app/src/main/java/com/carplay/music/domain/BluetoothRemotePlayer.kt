package com.carplay.music.domain

import android.graphics.Bitmap
import com.carplay.music.data.bluetooth.MediaKeyDispatcher
import com.carplay.music.data.bluetooth.MediaKeys
import com.carplay.music.data.bluetooth.RemotePlaybackSnapshot
import com.carplay.music.data.bluetooth.RemoteSessionSource
import com.carplay.music.data.bluetooth.clampedPositionMs
import com.carplay.music.data.bluetooth.toTrack
import com.carplay.music.playback.ArtworkBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Controls phone playback over Bluetooth AVRCP (media keys) and mirrors metadata
 * from an active media session when the system exposes one.
 *
 * Queue / shuffle / repeat live on the phone — local mutations are no-ops.
 */
class BluetoothRemotePlayer(
    private val scope: CoroutineScope,
    private val keys: MediaKeyDispatcher,
    private val sessions: RemoteSessionSource,
    private val fallbackTitle: String = "Bluetooth audio",
) : PlayerFacade {

    private val _state = MutableStateFlow(
        PlayerState(
            seekEnabled = false,
            upNextAvailable = false,
            isBluetooth = true,
        ),
    )
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var sessionJob: Job? = null
    private var lastSourceArtIdentity = 0
    private var cachedArtwork: Bitmap? = null

    fun start() {
        if (sessionJob != null) return
        sessions.start()
        sessionJob = sessions.snapshot
            .onEach { snapshot -> applySnapshot(snapshot) }
            .launchIn(scope)
    }

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        // Phone owns the queue.
    }

    override fun play() {
        keys.dispatch(MediaKeys.PLAY)
    }

    override fun pause() {
        keys.dispatch(MediaKeys.PAUSE)
    }

    override fun togglePlayPause() {
        keys.dispatch(MediaKeys.PLAY_PAUSE)
    }

    override fun skipNext() {
        keys.dispatch(MediaKeys.NEXT)
    }

    override fun skipPrevious() {
        keys.dispatch(MediaKeys.PREVIOUS)
    }

    override fun seekTo(positionMs: Long) {
        if (!_state.value.seekEnabled) return
        sessions.seekTo(positionMs)
    }

    override fun skipToIndex(index: Int) {
        // No remote queue index API over AVRCP.
    }

    override fun playNext(track: Track) {
        // Phone owns the queue.
    }

    override fun toggleShuffle() {
        // Phone owns shuffle.
    }

    override fun toggleRepeat() {
        // Phone owns repeat.
    }

    override fun release() {
        sessionJob?.cancel()
        sessionJob = null
        sessions.stop()
        cachedArtwork = null
        lastSourceArtIdentity = 0
    }

    private fun applySnapshot(snapshot: RemotePlaybackSnapshot) {
        val track = if (snapshot.sessionActive) {
            snapshot.toTrack(fallbackTitle)
        } else {
            Track(
                id = "bt-remote",
                title = fallbackTitle,
                artist = "Phone",
                durationMs = 0L,
                genre = "Bluetooth",
            )
        }
        val artwork = if (snapshot.sessionActive) {
            artworkFor(snapshot.artwork)
        } else {
            cachedArtwork = null
            lastSourceArtIdentity = 0
            null
        }
        val previous = _state.value
        // Avoid reallocating identical metadata shells on pure position ticks.
        val sameMeta = previous.sessionActive == snapshot.sessionActive &&
            previous.isPlaying == snapshot.isPlaying &&
            previous.seekEnabled == (snapshot.sessionActive && snapshot.canSeek) &&
            previous.currentTrack?.title == track.title &&
            previous.currentTrack?.artist == track.artist &&
            previous.currentTrack?.album == track.album &&
            previous.currentTrack?.durationMs == track.durationMs &&
            previous.artwork === artwork

        if (sameMeta) {
            val position = if (snapshot.sessionActive) snapshot.clampedPositionMs() else 0L
            if (previous.positionMs != position) {
                _state.value = previous.copy(positionMs = position)
            }
            return
        }

        _state.value = PlayerState(
            queue = listOf(track),
            currentIndex = 0,
            positionMs = if (snapshot.sessionActive) snapshot.clampedPositionMs() else 0L,
            isPlaying = snapshot.isPlaying,
            shuffle = false,
            repeatMode = RepeatMode.Off,
            seekEnabled = snapshot.sessionActive && snapshot.canSeek,
            upNextAvailable = false,
            isBluetooth = true,
            sessionActive = snapshot.sessionActive,
            artwork = artwork,
        )
    }

    private fun artworkFor(source: Bitmap?): Bitmap? {
        if (source == null || source.isRecycled) {
            cachedArtwork = null
            lastSourceArtIdentity = 0
            return null
        }
        val identity = ArtworkBitmap.identity(source)
        val cached = cachedArtwork
        if (identity == lastSourceArtIdentity && cached != null && !cached.isRecycled) {
            return cached
        }
        val next = ArtworkBitmap.downsample(source)
        cachedArtwork = next
        lastSourceArtIdentity = identity
        return next
    }
}
