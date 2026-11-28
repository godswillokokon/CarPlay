package com.carplay.music.playback

import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.Track
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControllerForegroundPolicyTest {

    private val track = Track(
        id = "1",
        title = "Demo",
        artist = "Artist",
        durationMs = 120_000L,
    )

    @Test
    fun demoPaused_doesNotNeedService() {
        assertFalse(
            PlayerController.shouldRunForegroundService(
                PlayerState(queue = listOf(track), currentIndex = 0, isPlaying = false),
            ),
        )
    }

    @Test
    fun demoPlaying_needsService() {
        assertTrue(
            PlayerController.shouldRunForegroundService(
                PlayerState(queue = listOf(track), currentIndex = 0, isPlaying = true),
            ),
        )
    }

    @Test
    fun bluetoothWithActiveSession_keepsServiceEvenWhenPaused() {
        assertTrue(
            PlayerController.shouldRunForegroundService(
                PlayerState(
                    queue = listOf(track),
                    currentIndex = 0,
                    isPlaying = false,
                    isBluetooth = true,
                    sessionActive = true,
                ),
            ),
        )
    }

    @Test
    fun bluetoothIdleLink_withoutSession_doesNotNeedService() {
        assertFalse(
            PlayerController.shouldRunForegroundService(
                PlayerState(
                    queue = listOf(track),
                    currentIndex = 0,
                    isPlaying = false,
                    isBluetooth = true,
                    sessionActive = false,
                ),
            ),
        )
    }

    @Test
    fun empty_doesNotNeedService() {
        assertFalse(PlayerController.shouldRunForegroundService(PlayerState()))
    }
}
