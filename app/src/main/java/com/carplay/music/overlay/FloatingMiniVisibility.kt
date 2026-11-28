package com.carplay.music.overlay

/** Pure rules for when the translucent mini player may appear over other apps. */
data class FloatingMiniVisibilityInput(
    val appInForeground: Boolean,
    val overlayGranted: Boolean,
    val preferenceEnabled: Boolean,
    val isPlaying: Boolean,
    /** True for a short window after pause so the bar can linger. */
    val withinPauseGrace: Boolean,
    val hasTrack: Boolean,
    val userDismissed: Boolean,
)

fun shouldShowFloatingMini(input: FloatingMiniVisibilityInput): Boolean =
    !input.appInForeground &&
        input.overlayGranted &&
        input.preferenceEnabled &&
        input.hasTrack &&
        !input.userDismissed &&
        (input.isPlaying || input.withinPauseGrace)
