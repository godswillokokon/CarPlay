package com.carplay.music.overlay

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.carplay.music.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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

    init {
        window.onTogglePlayPause = { controller.togglePlayPause() }
        window.onSkipNext = { controller.skipNext() }
        window.onDismiss = {
            userDismissed = true
            withinPauseGrace = false
            pauseHideJob?.cancel()
            pauseHideJob = null
            window.hide()
        }

        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    appInForeground = true
                    withinPauseGrace = false
                    pauseHideJob?.cancel()
                    pauseHideJob = null
                    sync()
                }

                override fun onStop(owner: LifecycleOwner) {
                    appInForeground = false
                    sync()
                }
            },
        )

        scope.launch {
            controller.playerState.collectLatest { state ->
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
                            sync()
                        }
                    }
                }
                wasPlaying = state.isPlaying
                sync()
            }
        }
    }

    fun refreshPermissionAndPrefs() {
        sync()
    }

    fun setEnabled(enabled: Boolean) {
        preferences.enabled = enabled
        if (!enabled) {
            withinPauseGrace = false
            pauseHideJob?.cancel()
            pauseHideJob = null
            window.hide()
        }
        sync()
    }

    fun isPreferenceEnabled(): Boolean = preferences.enabled

    private fun sync() {
        val state = controller.playerState.value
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

    companion object {
        const val PAUSE_GRACE_MS = 30_000L
    }
}
