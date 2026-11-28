package com.carplay.music.domain

import android.graphics.Bitmap
import com.carplay.music.data.bluetooth.MediaKeyDispatcher
import com.carplay.music.data.bluetooth.MediaKeys
import com.carplay.music.data.bluetooth.RemotePlaybackSnapshot
import com.carplay.music.data.bluetooth.RemoteSessionSource
import com.carplay.music.data.bluetooth.clampedPositionMs
import com.carplay.music.data.bluetooth.toTrack
import com.carplay.music.playback.ArtworkBitmap
import com.carplay.music.playback.PlayerStateDedupe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private val artworkDispatcher: CoroutineDispatcher = Dispatchers.Default,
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
    private var artJob: Job? = null
    private var artGeneration: Int = 0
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
        artJob?.cancel()
        artJob = null
        artGeneration++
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
            resolveArtwork(snapshot.artwork)
        } else {
            clearArtwork()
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
            if (PlayerStateDedupe.shouldPublishPosition(previous.positionMs, position)) {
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

    /**
     * Cache hit returns immediately. On miss: copy on this thread, decode on
     * [artworkDispatcher], then patch [PlayerState.artwork] when ready.
     */
    private fun resolveArtwork(source: Bitmap?): Bitmap? {
        if (source == null || source.isRecycled) {
            clearArtwork()
            return null
        }
        val identity = ArtworkBitmap.identity(source)
        val cached = cachedArtwork
        if (identity == lastSourceArtIdentity && cached != null && !cached.isRecycled) {
            return cached
        }

        // Own a software copy before the OEM session recycles the buffer.
        val owned = ArtworkBitmap.takeSoftwareCopy(source)
        if (owned == null) {
            clearArtwork()
            return null
        }

        val generation = ++artGeneration
        lastSourceArtIdentity = identity
        artJob?.cancel()
        artJob = scope.launch {
            val prepared = try {
                withContext(artworkDispatcher) {
                    ArtworkBitmap.downsampleOwned(owned)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                // Decode aborted — free the software copy if it was never published.
                recycleOrphanArtwork(owned)
                throw cancelled
            }
            if (generation != artGeneration) {
                recycleOrphanArtwork(prepared)
                return@launch
            }
            cachedArtwork = prepared
            val current = _state.value
            if (current.artwork !== prepared) {
                _state.value = current.copy(artwork = prepared)
            }
        }

        // Keep prior cover until the new one is ready (avoids blank flash on track change).
        return cached?.takeUnless { it.isRecycled }
    }

    private fun clearArtwork() {
        artJob?.cancel()
        artJob = null
        artGeneration++
        // Leave prior bitmaps to GC — they may still be bound in Compose/notification.
        cachedArtwork = null
        lastSourceArtIdentity = 0
    }

    /** Recycle a bitmap that was never published to [cachedArtwork] / player state. */
    private fun recycleOrphanArtwork(bitmap: Bitmap?) {
        if (bitmap == null || bitmap.isRecycled) return
        if (bitmap === cachedArtwork) return
        if (bitmap === _state.value.artwork) return
        runCatching { bitmap.recycle() }
    }
}
