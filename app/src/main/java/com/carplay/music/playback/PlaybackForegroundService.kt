package com.carplay.music.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.carplay.music.domain.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground MediaStyle notification that mirrors [PlayerController] state.
 * Transport actions remote the active facade (FakePlayer or Bluetooth) — no local audio stream.
 */
class PlaybackForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null
    private var mediaSession: MediaSessionCompat? = null
    private lateinit var controller: PlayerController

    private var lastMetaKey: String? = null
    private var lastNotifyAtMs = 0L
    private var lastPlaying: Boolean? = null

    private val sessionCallback = object : MediaSessionCompat.Callback() {
        override fun onPlay() = controller.play()
        override fun onPause() = controller.pause()
        override fun onSkipToNext() = controller.skipNext()
        override fun onSkipToPrevious() = controller.skipPrevious()
        override fun onSeekTo(pos: Long) = controller.seekTo(pos)
    }

    override fun onCreate() {
        super.onCreate()
        controller = PlayerController.get(application)
        ensureChannel()
        mediaSession = MediaSessionCompat(this, SESSION_TAG).apply {
            setCallback(sessionCallback)
            isActive = true
        }
        val initial = controller.playerState.value
        startAsForeground(initial)
        collectJob = scope.launch {
            controller.playerState.collectLatest { state ->
                publish(state)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> controller.play()
            ACTION_PAUSE -> controller.pause()
            ACTION_TOGGLE -> controller.togglePlayPause()
            ACTION_NEXT -> controller.skipNext()
            ACTION_PREV -> controller.skipPrevious()
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        startAsForeground(controller.playerState.value)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        collectJob?.cancel()
        collectJob = null
        scope.cancel()
        mediaSession?.apply {
            isActive = false
            setCallback(null)
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun startAsForeground(state: PlayerState) {
        val session = mediaSession ?: return
        lastMetaKey = null
        lastNotifyAtMs = 0L
        val notification = PlaybackNotificationFactory.build(this, state, session.sessionToken)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                PlaybackNotificationFactory.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(PlaybackNotificationFactory.NOTIFICATION_ID, notification)
        }
        publish(state, forceNotification = true)
    }

    private fun publish(state: PlayerState, forceNotification: Boolean = false) {
        val session = mediaSession ?: return
        val track = state.currentTrack
        val metaKey = buildString {
            append(track?.id)
            append('|')
            append(track?.title)
            append('|')
            append(track?.artist)
            append('|')
            append(track?.album)
            append('|')
            append(state.durationMs)
            append('|')
            append(ArtworkBitmap.identity(state.artwork))
            append('|')
            append(state.isBluetooth)
        }
        val metaChanged = metaKey != lastMetaKey
        if (metaChanged) {
            lastMetaKey = metaKey
            val metadata = MediaMetadataCompat.Builder()
                .putString(
                    MediaMetadataCompat.METADATA_KEY_TITLE,
                    track?.title?.takeIf { it.isNotBlank() }
                        ?: if (state.isBluetooth) "Bluetooth audio" else "Nothing playing",
                )
                .putString(
                    MediaMetadataCompat.METADATA_KEY_ARTIST,
                    track?.artist?.takeIf { it.isNotBlank() }
                        ?: if (state.isBluetooth) "Phone" else "",
                )
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, track?.album.orEmpty())
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, state.durationMs.coerceAtLeast(0L))
                .apply {
                    state.artwork?.takeUnless { it.isRecycled }?.let { bitmap ->
                        putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bitmap)
                    }
                }
                .build()
            session.setMetadata(metadata)
        }

        session.setPlaybackState(PlaybackNotificationFactory.playbackState(state))

        val playingChanged = lastPlaying != state.isPlaying
        lastPlaying = state.isPlaying
        val now = SystemClock.elapsedRealtime()
        val dueForUiRefresh = now - lastNotifyAtMs >= NOTIFY_MIN_INTERVAL_MS
        if (forceNotification || metaChanged || playingChanged || dueForUiRefresh) {
            val notification = PlaybackNotificationFactory.build(this, state, session.sessionToken)
            runCatching {
                NotificationManagerCompat.from(this)
                    .notify(PlaybackNotificationFactory.NOTIFICATION_ID, notification)
            }
            lastNotifyAtMs = now
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            PlaybackNotificationFactory.CHANNEL_ID,
            "Now Playing",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows the current track and transport controls"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val SESSION_TAG = "CarPlayMusic"
        private const val NOTIFY_MIN_INTERVAL_MS = 1_000L

        const val ACTION_PLAY = "com.carplay.music.playback.PLAY"
        const val ACTION_PAUSE = "com.carplay.music.playback.PAUSE"
        const val ACTION_TOGGLE = "com.carplay.music.playback.TOGGLE"
        const val ACTION_NEXT = "com.carplay.music.playback.NEXT"
        const val ACTION_PREV = "com.carplay.music.playback.PREV"
        const val ACTION_STOP = "com.carplay.music.playback.STOP"

        fun start(context: Context) {
            val app = context.applicationContext
            val intent = Intent(app, PlaybackForegroundService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    app.startForegroundService(intent)
                } else {
                    app.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val app = context.applicationContext
            runCatching {
                app.stopService(Intent(app, PlaybackForegroundService::class.java))
            }
        }
    }
}
