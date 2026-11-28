package com.carplay.music.playback

import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPlaybackMirrorTest {

    @Test
    fun playingWithSeekEnabled() {
        val mirror = PlayerState(
            queue = listOf(
                Track(id = "1", title = "Demo", artist = "Artist", durationMs = 120_000L),
            ),
            currentIndex = 0,
            positionMs = 10_000L,
            isPlaying = true,
            seekEnabled = true,
        ).toNotificationPlaybackMirror()

        assertTrue(mirror.isPlaying)
        assertEquals(10_000L, mirror.positionMs)
        assertTrue(mirror.seekEnabled)
    }

    @Test
    fun omitsSeekWhenDisabled() {
        val mirror = PlayerState(
            queue = listOf(
                Track(id = "1", title = "BT", artist = "Phone", durationMs = 120_000L),
            ),
            currentIndex = 0,
            isPlaying = false,
            seekEnabled = false,
            isBluetooth = true,
        ).toNotificationPlaybackMirror()

        assertFalse(mirror.isPlaying)
        assertFalse(mirror.seekEnabled)
    }

    @Test
    fun omitsSeekWhenDurationMissing() {
        val mirror = PlayerState(
            queue = listOf(
                Track(id = "1", title = "BT", artist = "Phone", durationMs = 0L),
            ),
            currentIndex = 0,
            isPlaying = true,
            seekEnabled = true,
        ).toNotificationPlaybackMirror()

        assertFalse(mirror.seekEnabled)
    }
}
