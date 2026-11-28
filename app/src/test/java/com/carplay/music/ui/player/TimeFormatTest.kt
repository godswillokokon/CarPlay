package com.carplay.music.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun formatRemainingMs_matchesSampleStyle() {
        assertEquals("-2:14", formatRemainingMs(positionMs = 75_000L, durationMs = 209_000L))
        assertEquals("-0:00", formatRemainingMs(positionMs = 1000L, durationMs = 1000L))
        assertEquals("-0:00", formatRemainingMs(positionMs = 0L, durationMs = 0L))
    }
}
