package com.carplay.music.ui.player

/** Dance most of the track; milk rest near the end, then ease back in on the next song. */
enum class CatEnergyPhase {
    Dancing,
    Resting,
}

object CatEnergy {
    /** Rest (milk) for the last N ms of a track. */
    const val END_OF_TRACK_REST_MS = 20L * 1_000L

    /** After an end-of-track rest, keep resting until this far into the next track. */
    const val RESUME_INTO_TRACK_MS = 10L * 1_000L

    /**
     * Pure phase from playback clocks.
     *
     * @param carryRestAcrossTrack true after we've entered end-of-track rest; cleared once
     * the cat has danced again past [RESUME_INTO_TRACK_MS] on a following track.
     */
    fun phase(
        positionMs: Long,
        durationMs: Long,
        carryRestAcrossTrack: Boolean,
    ): CatEnergyPhase {
        val position = positionMs.coerceAtLeast(0L)
        if (durationMs > END_OF_TRACK_REST_MS) {
            val remaining = (durationMs - position).coerceAtLeast(0L)
            if (remaining <= END_OF_TRACK_REST_MS) {
                return CatEnergyPhase.Resting
            }
        }
        if (carryRestAcrossTrack && position < RESUME_INTO_TRACK_MS) {
            return CatEnergyPhase.Resting
        }
        return CatEnergyPhase.Dancing
    }

    /** Enter / keep the cross-track rest latch when ending a song or already resting into the next. */
    fun shouldCarryRest(
        positionMs: Long,
        durationMs: Long,
        carryRestAcrossTrack: Boolean,
    ): Boolean {
        val position = positionMs.coerceAtLeast(0L)
        if (durationMs > END_OF_TRACK_REST_MS) {
            val remaining = (durationMs - position).coerceAtLeast(0L)
            if (remaining <= END_OF_TRACK_REST_MS) return true
        }
        if (carryRestAcrossTrack && position < RESUME_INTO_TRACK_MS) return true
        // Cleared once we've danced past the intro window (or never entered rest).
        return false
    }
}
