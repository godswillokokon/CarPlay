package com.carplay.music.domain

import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import com.carplay.music.data.bluetooth.MediaKeyDispatcher
import com.carplay.music.data.bluetooth.MediaKeys
import com.carplay.music.data.bluetooth.MediaSessionArtProbe
import com.carplay.music.data.bluetooth.RemotePlaybackSnapshot
import com.carplay.music.data.bluetooth.RemoteSessionSource
import com.carplay.music.data.bluetooth.clampedPositionMs
import com.carplay.music.data.bluetooth.toTrack
import com.carplay.music.playback.ArtworkBitmap
import com.carplay.music.playback.PlayerStateDedupe
import kotlin.math.abs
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
 * Controls phone playback over Bluetooth (MediaController when available, else AVRCP
 * media keys) and mirrors metadata from an active media session.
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
    private var lastArtworkUri: Uri? = null
    private var cachedArtwork: Bitmap? = null
    /** Hold optimistic scrub position until the phone session catches up (or times out). */
    private var pendingSeekMs: Long? = null
    private var pendingSeekDeadlineElapsed: Long = 0L

    fun start() {
        if (sessionJob != null) return
        sessions.start()
        sessionJob = sessions.snapshot
            .onEach { snapshot -> applySnapshot(snapshot) }
            .launchIn(scope)
    }

    fun refreshSessions() {
        sessions.refresh()
    }

    fun artProbe(notificationAccessGranted: Boolean): MediaSessionArtProbe =
        sessions.artProbe(notificationAccessGranted)

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        // Phone owns the queue.
    }

    override fun play() {
        if (!sessions.play()) keys.dispatch(MediaKeys.PLAY)
    }

    override fun pause() {
        if (!sessions.pause()) keys.dispatch(MediaKeys.PAUSE)
    }

    override fun togglePlayPause() {
        if (!sessions.togglePlayPause()) keys.dispatch(MediaKeys.PLAY_PAUSE)
    }

    override fun skipNext() {
        if (!sessions.skipNext()) keys.dispatch(MediaKeys.NEXT)
    }

    override fun skipPrevious() {
        if (!sessions.skipPrevious()) keys.dispatch(MediaKeys.PREVIOUS)
    }

    override fun seekTo(positionMs: Long) {
        val current = _state.value
        if (!current.seekEnabled) return
        val duration = current.durationMs
        val clamped = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        pendingSeekMs = clamped
        pendingSeekDeadlineElapsed = elapsedNowMs() + SEEK_HOLD_MS
        // Optimistic UI so the scrubber jumps immediately; session ticks reconcile.
        _state.value = current.copy(positionMs = clamped)
        sessions.seekTo(clamped)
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
        lastArtworkUri = null
    }

    private fun applySnapshot(snapshot: RemotePlaybackSnapshot) {
        if (!snapshot.sessionActive) {
            clearArtwork()
            pendingSeekMs = null
            val previous = _state.value
            if (previous.sessionActive || previous.currentTrack != null || previous.isPlaying) {
                _state.value = PlayerState(
                    seekEnabled = false,
                    upNextAvailable = false,
                    isBluetooth = true,
                    sessionActive = false,
                )
            }
            return
        }

        val track = snapshot.toTrack(fallbackTitle)
        val artwork = resolveArtwork(snapshot.artwork, snapshot.artworkUri)
        val previous = _state.value
        val seekEnabled = snapshot.sessionActive && track.durationMs > 0L
        val sameMeta = previous.sessionActive == snapshot.sessionActive &&
            previous.isPlaying == snapshot.isPlaying &&
            previous.seekEnabled == seekEnabled &&
            previous.currentTrack?.title == track.title &&
            previous.currentTrack?.artist == track.artist &&
            previous.currentTrack?.album == track.album &&
            previous.currentTrack?.durationMs == track.durationMs &&
            previous.artwork === artwork

        if (!sameMeta && previous.currentTrack?.title != track.title) {
            pendingSeekMs = null
        }

        if (sameMeta) {
            val position = reconcilePosition(snapshot.clampedPositionMs())
            if (PlayerStateDedupe.shouldPublishPosition(previous.positionMs, position)) {
                _state.value = previous.copy(positionMs = position)
            }
            return
        }

        _state.value = PlayerState(
            queue = listOf(track),
            currentIndex = 0,
            positionMs = reconcilePosition(snapshot.clampedPositionMs()),
            isPlaying = snapshot.isPlaying,
            shuffle = false,
            repeatMode = RepeatMode.Off,
            seekEnabled = seekEnabled,
            upNextAvailable = false,
            isBluetooth = true,
            sessionActive = true,
            artwork = artwork,
        )
    }

    /**
     * Keep the scrubbed position until the remote session reports a nearby position
     * (seek succeeded) or [SEEK_HOLD_MS] elapses (seek ignored by phone / AVRCP CT).
     */
    private fun reconcilePosition(remoteMs: Long): Long {
        val pending = pendingSeekMs ?: return remoteMs
        val now = elapsedNowMs()
        if (now >= pendingSeekDeadlineElapsed) {
            pendingSeekMs = null
            return remoteMs
        }
        if (abs(remoteMs - pending) <= SEEK_ACCEPT_DELTA_MS) {
            pendingSeekMs = null
            return remoteMs
        }
        return pending
    }

    /** SystemClock on device; wall clock fallback for JVM unit tests. */
    private fun elapsedNowMs(): Long =
        runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }

    private fun resolveArtwork(source: Bitmap?, artworkUri: Uri?): Bitmap? {
        if (source != null && !source.isRecycled) {
            lastArtworkUri = null
            return resolveBitmapArtwork(source)
        }
        if (artworkUri != null) {
            // URI art is decoded in ActiveMediaSessionSource; wait for bitmap on a later snapshot.
            if (artworkUri == lastArtworkUri) {
                val cached = cachedArtwork
                if (cached != null && !cached.isRecycled) return cached
            }
            lastArtworkUri = artworkUri
            return cachedArtwork?.takeUnless { it.isRecycled }
        }
        clearArtwork()
        return null
    }

    private fun resolveBitmapArtwork(source: Bitmap): Bitmap? {
        val identity = ArtworkBitmap.identity(source)
        val cached = cachedArtwork
        if (identity == lastSourceArtIdentity && cached != null && !cached.isRecycled) {
            return cached
        }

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

        return cached?.takeUnless { it.isRecycled }
    }

    private fun clearArtwork() {
        artJob?.cancel()
        artJob = null
        artGeneration++
        cachedArtwork = null
        lastSourceArtIdentity = 0
        lastArtworkUri = null
    }

    private fun recycleOrphanArtwork(bitmap: Bitmap?) {
        if (bitmap == null || bitmap.isRecycled) return
        if (bitmap === cachedArtwork) return
        if (bitmap === _state.value.artwork) return
        runCatching { bitmap.recycle() }
    }

    companion object {
        /** How long to hold optimistic scrub before accepting remote position again. */
        private const val SEEK_HOLD_MS = 3_500L
        /** Remote position within this of the scrub target counts as seek success. */
        private const val SEEK_ACCEPT_DELTA_MS = 2_500L
    }
}
