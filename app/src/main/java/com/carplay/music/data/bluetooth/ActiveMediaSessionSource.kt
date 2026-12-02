package com.carplay.music.data.bluetooth

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.carplay.music.playback.ArtworkBitmap
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads Now Playing from [MediaSessionManager] when notification-listener access
 * is granted. Transport prefers [MediaController.TransportControls]; without a
 * controller, callers fall back to media keys.
 */
class ActiveMediaSessionSource(
    context: Context,
    private val listenerComponent: ComponentName,
) : RemoteSessionSource {

    private val appContext = context.applicationContext
    private val sessionManager =
        appContext.getSystemService(MediaSessionManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val artExecutor = Executors.newSingleThreadExecutor()

    private val _snapshot = MutableStateFlow(RemotePlaybackSnapshot())
    override val snapshot: StateFlow<RemotePlaybackSnapshot> = _snapshot.asStateFlow()

    private var activeController: MediaController? = null
    private var started = false
    private var artDecodeGeneration = 0

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachBestController(controllers.orEmpty())
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFrom(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFrom(activeController)
        }

        override fun onSessionDestroyed() {
            activeController = null
            _snapshot.value = RemotePlaybackSnapshot()
            refreshControllers()
        }
    }

    private val positionTicker = object : Runnable {
        override fun run() {
            val controller = activeController
            if (controller != null && _snapshot.value.isPlaying) {
                publishFrom(controller)
                mainHandler.postDelayed(this, POSITION_TICK_MS)
            }
        }
    }

    override fun start() {
        if (started) return
        started = true
        runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                listenerComponent,
                mainHandler,
            )
        }
        refreshControllers()
    }

    override fun stop() {
        started = false
        artDecodeGeneration++
        mainHandler.removeCallbacks(positionTicker)
        runCatching {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        detachController()
        _snapshot.value = RemotePlaybackSnapshot()
    }

    override fun refresh() {
        if (!started) {
            start()
            return
        }
        refreshControllers()
    }

    override fun seekTo(positionMs: Long) {
        val controller = activeController ?: return
        val duration = _snapshot.value.durationMs
        val clamped = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        // Absolute seek only works when the AVRCP CT / phone TG actually implement it.
        // Still dispatch — some OEM stacks seek without advertising ACTION_SEEK_TO.
        runCatching {
            controller.transportControls.seekTo(clamped)
        }
    }

    override fun play(): Boolean = dispatchTransport { it.play() }

    override fun pause(): Boolean = dispatchTransport { it.pause() }

    override fun togglePlayPause(): Boolean {
        val playing = _snapshot.value.isPlaying
        return if (playing) pause() else play()
    }

    override fun skipNext(): Boolean = dispatchTransport { it.skipToNext() }

    override fun skipPrevious(): Boolean = dispatchTransport { it.skipToPrevious() }

    override fun artProbe(notificationAccessGranted: Boolean): MediaSessionArtProbe {
        val controller = activeController
        val snap = _snapshot.value
        if (controller == null) {
            return MediaSessionArtProbe.empty(notificationAccessGranted).copy(
                sessionActive = snap.sessionActive,
                snapshotHasArtwork = snap.artwork != null && !snap.artwork.isRecycled,
                snapshotArtworkUri = snap.artworkUri?.toString(),
                otherSessionPackages = listOtherSessionPackages(),
            )
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING ||
            playback?.state == PlaybackState.STATE_BUFFERING
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
            ?: snap.durationMs
        val actionsAllowSeek =
            ((playback?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L
        val canSeek = duration > 0L && (actionsAllowSeek || playback != null)

        return MediaSessionArtProbe(
            notificationAccessGranted = notificationAccessGranted,
            sessionActive = true,
            packageName = controller.packageName,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: snap.title,
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: snap.artist,
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: snap.album,
            durationMs = duration,
            positionMs = estimatePositionMs(playback).takeIf { it > 0L } ?: snap.positionMs,
            isPlaying = isPlaying,
            hasAlbumArtBitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) != null,
            hasArtBitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART) != null,
            hasDisplayIconBitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) != null,
            albumArtUri = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI),
            artUri = metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI),
            displayIconUri = metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI),
            snapshotHasArtwork = snap.artwork != null && !snap.artwork.isRecycled,
            snapshotArtworkUri = snap.artworkUri?.toString(),
            canSeek = canSeek,
            actionsAllowSeek = actionsAllowSeek,
            otherSessionPackages = listOtherSessionPackages(exclude = controller.packageName),
        )
    }

    private fun listOtherSessionPackages(exclude: String? = null): List<String> {
        val controllers = runCatching {
            sessionManager?.getActiveSessions(listenerComponent).orEmpty()
        }.getOrDefault(emptyList())
        return controllers
            .mapNotNull { it.packageName }
            .filter { it != appContext.packageName && it != exclude }
            .distinct()
    }

    private fun dispatchTransport(block: (MediaController.TransportControls) -> Unit): Boolean {
        val controller = activeController ?: return false
        return runCatching {
            block(controller.transportControls)
            true
        }.getOrDefault(false)
    }

    private fun refreshControllers() {
        val controllers = runCatching {
            sessionManager?.getActiveSessions(listenerComponent).orEmpty()
        }.getOrDefault(emptyList())
        attachBestController(controllers)
    }

    private fun attachBestController(controllers: List<MediaController>) {
        val preferred = controllers
            .filter { it.packageName != appContext.packageName }
            .maxWithOrNull(
                compareBy<MediaController> { score(it) }
                    .thenBy { it.packageName },
            )

        if (preferred?.sessionToken == activeController?.sessionToken) {
            publishFrom(preferred)
            return
        }

        detachController()
        activeController = preferred
        preferred?.registerCallback(controllerCallback, mainHandler)
        publishFrom(preferred)
    }

    private fun detachController() {
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
    }

    private fun score(controller: MediaController): Int {
        val state = controller.playbackState?.state
        val playing = state == PlaybackState.STATE_PLAYING ||
            state == PlaybackState.STATE_BUFFERING ||
            state == PlaybackState.STATE_FAST_FORWARDING ||
            state == PlaybackState.STATE_REWINDING
        val hasTitle = !controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            .isNullOrBlank()
        val pkg = controller.packageName.orEmpty()
        val bluetoothish = pkg.contains("bluetooth", ignoreCase = true) ||
            pkg.contains("btmusic", ignoreCase = true) ||
            pkg.contains("a2dp", ignoreCase = true)
        val hasArt = controller.metadata?.let { meta ->
            meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) != null ||
                meta.getBitmap(MediaMetadata.METADATA_KEY_ART) != null ||
                !meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI).isNullOrBlank() ||
                !meta.getString(MediaMetadata.METADATA_KEY_ART_URI).isNullOrBlank()
        } == true
        return (if (playing) 8 else 0) +
            (if (hasTitle) 4 else 0) +
            (if (bluetoothish) 6 else 0) +
            (if (hasArt) 3 else 0) +
            (if (controller.playbackState != null) 1 else 0)
    }

    private fun publishFrom(controller: MediaController?) {
        mainHandler.removeCallbacks(positionTicker)
        if (controller == null) {
            artDecodeGeneration++
            _snapshot.value = RemotePlaybackSnapshot()
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING ||
            playback?.state == PlaybackState.STATE_BUFFERING
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
            ?: 0L
        val actionsAllowSeek =
            ((playback?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L
        // Keep scrubber enabled with duration; transport may still no-op without ACTION_SEEK_TO.
        val canSeek = duration > 0L
        val position = estimatePositionMs(playback)

        val bitmapArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: NotificationArtworkBridge.artworkFor(
                packageName = controller.packageName,
                nowElapsedMs = android.os.SystemClock.elapsedRealtime(),
            )

        val artUri = if (bitmapArt == null) metadata?.artUri() else null

        _snapshot.value = RemotePlaybackSnapshot(
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM),
            durationMs = duration,
            positionMs = position,
            isPlaying = isPlaying,
            canSeek = canSeek,
            actionsAllowSeek = actionsAllowSeek,
            sessionActive = true,
            packageName = controller.packageName,
            artwork = bitmapArt,
            artworkUri = artUri,
        )

        if (bitmapArt == null && artUri != null) {
            decodeArtworkUriAsync(artUri)
        }

        if (isPlaying) {
            mainHandler.postDelayed(positionTicker, POSITION_TICK_MS)
        }
    }

    private fun decodeArtworkUriAsync(uri: Uri) {
        val generation = ++artDecodeGeneration
        artExecutor.execute {
            val decoded = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
            val finalArt = runCatching {
                val software = ArtworkBitmap.takeSoftwareCopy(decoded) ?: return@runCatching null
                if (decoded != null && decoded !== software && !decoded.isRecycled) {
                    runCatching { decoded.recycle() }
                }
                ArtworkBitmap.downsampleOwned(software)
            }.getOrNull()
            if (finalArt == null) return@execute
            mainHandler.post {
                if (generation != artDecodeGeneration) {
                    runCatching { if (!finalArt.isRecycled) finalArt.recycle() }
                    return@post
                }
                val current = _snapshot.value
                if (!current.sessionActive || current.artwork != null) {
                    runCatching { if (!finalArt.isRecycled) finalArt.recycle() }
                    return@post
                }
                _snapshot.value = current.copy(artwork = finalArt, artworkUri = null)
            }
        }
    }

    private fun estimatePositionMs(playback: PlaybackState?): Long {
        if (playback == null) return 0L
        val base = playback.position.coerceAtLeast(0L)
        if (playback.state != PlaybackState.STATE_PLAYING) return base
        val updatedAt = playback.lastPositionUpdateTime
        if (updatedAt <= 0L) return base
        val elapsed = android.os.SystemClock.elapsedRealtime() - updatedAt
        return (base + elapsed).coerceAtLeast(0L)
    }

    companion object {
        private const val POSITION_TICK_MS = 1_000L
    }
}

private fun MediaMetadata.artUri(): Uri? {
    val raw = getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
        ?: getString(MediaMetadata.METADATA_KEY_ART_URI)
        ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        ?: return null
    return runCatching { Uri.parse(raw) }.getOrNull()
}
