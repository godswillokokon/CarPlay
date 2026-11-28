package com.carplay.music.ui.player

internal fun formatMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

/** Remaining time as shown in the sample UI, e.g. `-2:14`. */
internal fun formatRemainingMs(positionMs: Long, durationMs: Long): String {
    if (durationMs <= 0L) return "-0:00"
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    return "-${formatMs(remaining)}"
}
