package com.carplay.music.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatEnergyTest {

    private val duration = 210_000L

    @Test
    fun midTrack_dances() {
        assertEquals(
            CatEnergyPhase.Dancing,
            CatEnergy.phase(positionMs = 60_000L, durationMs = duration, carryRestAcrossTrack = false),
        )
        assertFalse(CatEnergy.shouldCarryRest(60_000L, duration, false))
    }

    @Test
    fun lastTwentySeconds_restsAndSetsCarry() {
        assertEquals(
            CatEnergyPhase.Resting,
            CatEnergy.phase(positionMs = 190_000L, durationMs = duration, carryRestAcrossTrack = false),
        )
        assertTrue(CatEnergy.shouldCarryRest(190_000L, duration, false))
        assertEquals(
            CatEnergyPhase.Resting,
            CatEnergy.phase(positionMs = 209_000L, durationMs = duration, carryRestAcrossTrack = true),
        )
    }

    @Test
    fun nextTrack_restsUntilTenSecondsThenDances() {
        assertEquals(
            CatEnergyPhase.Resting,
            CatEnergy.phase(positionMs = 0L, durationMs = duration, carryRestAcrossTrack = true),
        )
        assertEquals(
            CatEnergyPhase.Resting,
            CatEnergy.phase(positionMs = 9_999L, durationMs = duration, carryRestAcrossTrack = true),
        )
        assertTrue(CatEnergy.shouldCarryRest(9_999L, duration, true))

        assertEquals(
            CatEnergyPhase.Dancing,
            CatEnergy.phase(positionMs = 10_000L, durationMs = duration, carryRestAcrossTrack = true),
        )
        assertFalse(CatEnergy.shouldCarryRest(10_000L, duration, true))
    }

    @Test
    fun newTrackWithoutCarry_dancesFromStart() {
        assertEquals(
            CatEnergyPhase.Dancing,
            CatEnergy.phase(positionMs = 0L, durationMs = duration, carryRestAcrossTrack = false),
        )
    }

    @Test
    fun shortOrUnknownDuration_skipsEndRest() {
        assertEquals(
            CatEnergyPhase.Dancing,
            CatEnergy.phase(positionMs = 5_000L, durationMs = 15_000L, carryRestAcrossTrack = false),
        )
        assertEquals(
            CatEnergyPhase.Dancing,
            CatEnergy.phase(positionMs = 0L, durationMs = 0L, carryRestAcrossTrack = false),
        )
        // Carry from a prior track still honors the intro rest window.
        assertEquals(
            CatEnergyPhase.Resting,
            CatEnergy.phase(positionMs = 2_000L, durationMs = 0L, carryRestAcrossTrack = true),
        )
    }
}
