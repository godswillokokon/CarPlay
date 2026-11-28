package com.carplay.music.overlay

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.carplay.music.domain.PlayerState
import com.carplay.music.playback.ArtworkBitmap
import com.carplay.music.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shows the translucent mini player over other apps while playback is active
 * and this process is in the background (permission-gated).
 * After pause, stays visible for [PAUSE_GRACE_MS] before hiding.
 */
class FloatingMiniPlayerCoordinator(
    private val app: Application,
    private val controller: PlayerController,
    private val preferences: FloatingMiniPreferences = FloatingMiniPreferences(app),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val window = FloatingMiniPlayerWindow(app)

    @Volatile
    private var appInForeground = true

    @Volatile
    private var userDismissed = false

    @Volatile
    private var withinPauseGrace = false

    private var wasPlaying = false
    private var pauseHideJob: Job? = null
    private var lastVisualKey: OverlayVisualKey? = null

    init {
        window.onTogglePlayPause = { controller.togglePlayPause() }
        window.onSkipNext = { controller.skipNext() }
        window.onDismiss = {
            userDismissed = true
            withinPauseGrace = false
            pauseHideJob?.cancel()
            pauseHideJob = null
            lastVisualKey = null
            window.hide()
        }

        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    appInForeground = true
                    withinPauseGrace = false
                    pauseHideJob?.cancel()
                    pauseHideJob = null
                    lastVisualKey = null
                    applyWindow(controller.playerState.value)
                }

                override fun onStop(owner: LifecycleOwner) {
                    appInForeground = false
                    lastVisualKey = null
                    applyWindow(controller.playerState.value)
                }
            },
        )

        scope.launch {
            controller.playerState.collect { state ->
                onPlaybackEdge(state)
                applyWindow(state)
            }
        }
    }

    fun refreshPermissionAndPrefs() {
        lastVisualKey = null
        applyWindow(controller.playerState.value)
    }

    fun setEnabled(enabled: Boolean) {
        preferences.enabled = enabled
        if (!enabled) {
            withinPauseGrace = false
            pauseHideJob?.cancel()
            pauseHideJob = null
            lastVisualKey = null
            window.hide()
        } else {
            lastVisualKey = null
            applyWindow(controller.playerState.value)
        }
    }

    fun isPreferenceEnabled(): Boolean = preferences.enabled

    private fun onPlaybackEdge(state: PlayerState) {
        when {
            state.isPlaying -> {
                if (!wasPlaying) {
                    userDismissed = false
                }
                withinPauseGrace = false
                pauseHideJob?.cancel()
                pauseHideJob = null
            }
            wasPlaying && !state.isPlaying && state.currentTrack != null -> {
                withinPauseGrace = true
                pauseHideJob?.cancel()
                pauseHideJob = scope.launch {
                    delay(PAUSE_GRACE_MS)
                    withinPauseGrace = false
                    lastVisualKey = null
                    applyWindow(controller.playerState.value)
                }
            }
        }
        wasPlaying = state.isPlaying
    }

    private fun applyWindow(state: PlayerState) {
        val show = shouldShowFloatingMini(
            FloatingMiniVisibilityInput(
                appInForeground = appInForeground,
                overlayGranted = OverlayPermission.isGranted(app),
                preferenceEnabled = preferences.enabled,
                isPlaying = state.isPlaying,
                withinPauseGrace = withinPauseGrace,
                hasTrack = state.currentTrack != null,
                userDismissed = userDismissed,
            ),
        )
        val visual = OverlayVisualKey(
            show = show,
            title = state.currentTrack?.title,
            artist = state.currentTrack?.artist,
            isPlaying = state.isPlaying,
            artId = ArtworkBitmap.identity(state.artwork),
            trackId = state.currentTrack?.id,
        )
        if (visual == lastVisualKey) return
        lastVisualKey = visual

        if (show) {
            if (window.isShowing) {
                window.update(state)
            } else {
                runCatching { window.show(state) }
            }
        } else if (window.isShowing) {
            window.hide()
        }
    }

    private data class OverlayVisualKey(
        val show: Boolean,
        val title: String?,
        val artist: String?,
        val isPlaying: Boolean,
        val artId: Int,
        val trackId: String?,
    )

    companion object {
        const val PAUSE_GRACE_MS = 30_000L
    }
}
