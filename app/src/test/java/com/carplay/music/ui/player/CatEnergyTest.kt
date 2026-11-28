package com.carplay.music.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class CatEnergyTest {

    @Test
    fun cyclesDanceToRestToDance() {
        assertEquals(CatEnergyPhase.Resting, CatEnergy.nextPhase(CatEnergyPhase.Dancing))
        assertEquals(CatEnergyPhase.Dancing, CatEnergy.nextPhase(CatEnergyPhase.Resting))
    }

    @Test
    fun durationsMatchSpec() {
        assertEquals(10L * 60L * 1_000L, CatEnergy.durationMs(CatEnergyPhase.Dancing))
        assertEquals(40L * 1_000L, CatEnergy.durationMs(CatEnergyPhase.Resting))
    }
}
