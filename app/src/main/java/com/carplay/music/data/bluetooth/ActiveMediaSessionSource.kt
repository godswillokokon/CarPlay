package com.carplay.music.data.bluetooth

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads Now Playing from [MediaSessionManager] when notification-listener access
 * (or privileged media control) is granted. Without it, snapshot stays empty and
 * transport still works via media keys.
 */
class ActiveMediaSessionSource(
    context: Context,
    private val listenerComponent: ComponentName,
) : RemoteSessionSource {

    private val appContext = context.applicationContext
    private val sessionManager =
        appContext.getSystemService(MediaSessionManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _snapshot = MutableStateFlow(RemotePlaybackSnapshot())
    override val snapshot: StateFlow<RemotePlaybackSnapshot> = _snapshot.asStateFlow()

    private var activeController: MediaController? = null
    private var started = false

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
        mainHandler.removeCallbacks(positionTicker)
        runCatching {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        detachController()
        _snapshot.value = RemotePlaybackSnapshot()
    }

    override fun seekTo(positionMs: Long) {
        val controller = activeController ?: return
        if (!_snapshot.value.canSeek) return
        runCatching {
            controller.transportControls.seekTo(positionMs.coerceAtLeast(0L))
        }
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
        return (if (playing) 4 else 0) + (if (hasTitle) 2 else 0) +
            (if (controller.playbackState != null) 1 else 0)
    }

    private fun publishFrom(controller: MediaController?) {
        mainHandler.removeCallbacks(positionTicker)
        if (controller == null) {
            _snapshot.value = RemotePlaybackSnapshot()
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING ||
            playback?.state == PlaybackState.STATE_BUFFERING
        val canSeek = ((playback?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
            ?: 0L
        val position = estimatePositionMs(playback)

        val artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        _snapshot.value = RemotePlaybackSnapshot(
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM),
            durationMs = duration,
            positionMs = position,
            isPlaying = isPlaying,
            canSeek = canSeek,
            sessionActive = true,
            artwork = artwork,
        )

        if (isPlaying) {
            mainHandler.postDelayed(positionTicker, POSITION_TICK_MS)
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
