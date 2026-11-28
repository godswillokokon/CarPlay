package com.carplay.music.playback

import com.carplay.music.domain.PlayerState
import kotlin.math.abs

/**
 * Keys / gates so 250–500ms position ticks don't fan out to notification,
 * MediaSession, or overlay when only the scrubber clock moved.
 */
object PlayerStateDedupe {
    /** MediaSession / shade progress sync — clients extrapolate between updates while playing. */
    const val SESSION_POSITION_BUCKET_MS = 1_000L

    /** Skip no-op position-only StateFlow emits under this delta (seeks still publish). */
    const val POSITION_PUBLISH_MIN_DELTA_MS = 1_000L

    fun sessionTransportKey(state: PlayerState): String {
        val track = state.currentTrack
        return buildString {
            append(track?.id)
            append('|')
            append(state.isPlaying)
            append('|')
            append(state.seekEnabled)
            append('|')
            append(state.durationMs)
            append('|')
            append(state.positionMs / SESSION_POSITION_BUCKET_MS)
        }
    }

    fun notificationContentKey(state: PlayerState): String {
        val track = state.currentTrack
        return buildString {
            append(track?.id)
            append('|')
            append(track?.title)
            append('|')
            append(track?.artist)
            append('|')
            append(track?.album)
            append('|')
            append(state.durationMs)
            append('|')
            append(ArtworkBitmap.identity(state.artwork))
            append('|')
            append(state.isBluetooth)
            append('|')
            append(state.isPlaying)
        }
    }

    fun overlayVisualKey(state: PlayerState, show: Boolean): OverlayVisualKey =
        OverlayVisualKey(
            show = show,
            title = state.currentTrack?.title,
            artist = state.currentTrack?.artist,
            isPlaying = state.isPlaying,
            artId = ArtworkBitmap.identity(state.artwork),
            trackId = state.currentTrack?.id,
        )

    /**
     * Whether a position-only update should hit StateFlow.
     * Large jumps (seek / track boundaries) always publish.
     */
    fun shouldPublishPosition(previousMs: Long, nextMs: Long): Boolean {
        if (nextMs == previousMs) return false
        if (abs(nextMs - previousMs) >= POSITION_PUBLISH_MIN_DELTA_MS) return true
        return nextMs / SESSION_POSITION_BUCKET_MS != previousMs / SESSION_POSITION_BUCKET_MS
    }
}

data class OverlayVisualKey(
    val show: Boolean,
    val title: String?,
    val artist: String?,
    val isPlaying: Boolean,
    val artId: Int,
    val trackId: String?,
)

/** Track identity for playback-edge detectors (ignore position). */
data class PlaybackEdgeKey(
    val isPlaying: Boolean,
    val trackId: String?,
)

fun PlayerState.playbackEdgeKey(): PlaybackEdgeKey =
    PlaybackEdgeKey(isPlaying = isPlaying, trackId = currentTrack?.id)
