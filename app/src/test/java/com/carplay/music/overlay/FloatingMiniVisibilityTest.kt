package com.carplay.music.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingMiniVisibilityTest {

    private val base = FloatingMiniVisibilityInput(
        appInForeground = false,
        overlayGranted = true,
        preferenceEnabled = true,
        isPlaying = true,
        withinPauseGrace = false,
        hasTrack = true,
        userDismissed = false,
    )

    @Test
    fun showsWhenBackgroundPlayingWithPermission() {
        assertTrue(shouldShowFloatingMini(base))
    }

    @Test
    fun hidesWhenAppForeground() {
        assertFalse(shouldShowFloatingMini(base.copy(appInForeground = true)))
    }

    @Test
    fun hidesWhenPausedWithoutGrace() {
        assertFalse(shouldShowFloatingMini(base.copy(isPlaying = false, withinPauseGrace = false)))
    }

    @Test
    fun staysDuringPauseGrace() {
        assertTrue(shouldShowFloatingMini(base.copy(isPlaying = false, withinPauseGrace = true)))
    }

    @Test
    fun hidesWithoutOverlayPermission() {
        assertFalse(shouldShowFloatingMini(base.copy(overlayGranted = false)))
    }

    @Test
    fun hidesWhenUserDismissed() {
        assertFalse(shouldShowFloatingMini(base.copy(userDismissed = true)))
    }

    @Test
    fun hidesWhenPreferenceOff() {
        assertFalse(shouldShowFloatingMini(base.copy(preferenceEnabled = false)))
    }
}
