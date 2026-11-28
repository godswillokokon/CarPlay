package com.carplay.music.ui.player

/** Dance until tired, rest with milk, then dance again. */
enum class CatEnergyPhase {
    Dancing,
    Resting,
}

object CatEnergy {
    /** Active dancing time before the cat needs a milk break. */
    const val DANCE_BEFORE_REST_MS = 10L * 60L * 1_000L

    /** How long the milk rest lasts. */
    const val REST_WITH_MILK_MS = 40L * 1_000L

    fun nextPhase(current: CatEnergyPhase): CatEnergyPhase =
        when (current) {
            CatEnergyPhase.Dancing -> CatEnergyPhase.Resting
            CatEnergyPhase.Resting -> CatEnergyPhase.Dancing
        }

    fun durationMs(phase: CatEnergyPhase): Long =
        when (phase) {
            CatEnergyPhase.Dancing -> DANCE_BEFORE_REST_MS
            CatEnergyPhase.Resting -> REST_WITH_MILK_MS
        }
}
