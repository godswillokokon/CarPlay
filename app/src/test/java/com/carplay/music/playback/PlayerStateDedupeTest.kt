package com.carplay.music.playback

import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerStateDedupeTest {

    private val track = Track("1", "Song", "Artist", durationMs = 120_000L)

    @Test
    fun shouldPublishPosition_skipsSubSecondNoise() {
        assertFalse(PlayerStateDedupe.shouldPublishPosition(1_000L, 1_200L))
        assertFalse(PlayerStateDedupe.shouldPublishPosition(1_000L, 1_500L))
    }

    @Test
    fun shouldPublishPosition_onSecondBoundaryOrLargeJump() {
        assertTrue(PlayerStateDedupe.shouldPublishPosition(1_000L, 2_000L))
        assertTrue(PlayerStateDedupe.shouldPublishPosition(1_000L, 5_000L))
        assertTrue(PlayerStateDedupe.shouldPublishPosition(5_000L, 500L))
    }

    @Test
    fun notificationKey_ignoresPosition() {
        val base = PlayerState(
            queue = listOf(track),
            currentIndex = 0,
            positionMs = 1_000L,
            isPlaying = true,
        )
        val moved = base.copy(positionMs = 8_000L)
        assertEquals(
            PlayerStateDedupe.notificationContentKey(base),
            PlayerStateDedupe.notificationContentKey(moved),
        )
    }

    @Test
    fun sessionTransportKey_bucketsPositionBySecond() {
        val base = PlayerState(
            queue = listOf(track),
            currentIndex = 0,
            positionMs = 1_100L,
            isPlaying = true,
        )
        assertEquals(
            PlayerStateDedupe.sessionTransportKey(base),
            PlayerStateDedupe.sessionTransportKey(base.copy(positionMs = 1_800L)),
        )
        assertTrue(
            PlayerStateDedupe.sessionTransportKey(base) !=
                PlayerStateDedupe.sessionTransportKey(base.copy(positionMs = 2_100L)),
        )
    }

    @Test
    fun overlayVisualKey_ignoresPosition() {
        val playing = PlayerState(
            queue = listOf(track),
            currentIndex = 0,
            positionMs = 0L,
            isPlaying = true,
        )
        assertEquals(
            PlayerStateDedupe.overlayVisualKey(playing, show = true),
            PlayerStateDedupe.overlayVisualKey(playing.copy(positionMs = 9_000L), show = true),
        )
    }
}
