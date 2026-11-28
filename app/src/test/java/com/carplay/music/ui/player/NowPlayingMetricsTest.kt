package com.carplay.music.ui.player

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingMetricsTest {

    @Test
    fun shortLandscape_coverFitsUnderControlsBudget() {
        val metrics = nowPlayingMetrics(maxWidth = 800.dp, maxHeight = 400.dp)
        assertTrue(metrics.landscape)
        assertTrue(metrics.coverSize <= 340.dp)
        assertTrue(metrics.coverSize + metrics.topBar + 100.dp <= 400.dp + 16.dp)
    }

    @Test
    fun ultrawide_coverUsesNarrowerWidthFraction() {
        val metrics = nowPlayingMetrics(maxWidth = 1920.dp, maxHeight = 720.dp)
        assertTrue(metrics.landscape)
        assertTrue(metrics.coverSize <= 560.dp)
        assertTrue(metrics.coverSize >= 280.dp)
    }

    @Test
    fun portrait_stillComputesCover() {
        val metrics = nowPlayingMetrics(maxWidth = 400.dp, maxHeight = 800.dp)
        assertEquals(false, metrics.landscape)
        assertTrue(metrics.coverSize >= 200.dp)
    }
}
