package com.carplay.music.playback

import com.carplay.music.domain.PlayerState

/** Pure mapping from [PlayerState] to notification / session playback fields. */
data class NotificationPlaybackMirror(
    val isPlaying: Boolean,
    val positionMs: Long,
    val seekEnabled: Boolean,
)

fun PlayerState.toNotificationPlaybackMirror(): NotificationPlaybackMirror =
    NotificationPlaybackMirror(
        isPlaying = isPlaying,
        positionMs = positionMs.coerceAtLeast(0L),
        seekEnabled = seekEnabled && durationMs > 0L,
    )
