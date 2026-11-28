package com.carplay.music.domain

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * In-memory player for UI development without a Bluetooth phone session.
 * Advances position at ~1 Hz while playing (enough for scrubber + cat energy on HUs).
 */
class FakePlayer(
    private val scope: CoroutineScope,
    private val tickMs: Long = 1_000L,
    private val random: Random = Random.Default,
) : PlayerFacade {

    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var shuffleOrder: List<Int> = emptyList()

    override fun setQueue(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) {
            stopTicker()
            _state.value = PlayerState()
            shuffleOrder = emptyList()
            return
        }
        val index = startIndex.coerceIn(0, tracks.lastIndex)
        _state.value = PlayerState(
            queue = tracks,
            currentIndex = index,
            positionMs = 0L,
            isPlaying = false,
            shuffle = _state.value.shuffle,
            repeatMode = _state.value.repeatMode,
        )
        rebuildShuffleOrder(preferCurrent = true)
    }

    override fun play() {
        if (_state.value.currentTrack == null) return
        _state.update { it.copy(isPlaying = true) }
        ensureTicker()
    }

    override fun pause() {
        _state.update { it.copy(isPlaying = false) }
        stopTicker()
    }

    override fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    override fun skipNext() {
        val current = _state.value
        if (current.queue.isEmpty()) return

        when (current.repeatMode) {
            RepeatMode.One -> {
                seekTo(0L)
                return
            }
            RepeatMode.Off, RepeatMode.All -> Unit
        }

        val nextIndex = nextIndex(current)
        if (nextIndex == null) {
            pause()
            _state.update { it.copy(positionMs = it.durationMs) }
            return
        }
        moveToIndex(nextIndex, autoplay = current.isPlaying)
    }

    override fun skipPrevious() {
        val current = _state.value
        if (current.queue.isEmpty()) return

        if (current.positionMs > PREV_RESTART_THRESHOLD_MS) {
            seekTo(0L)
            return
        }

        val prevIndex = previousIndex(current)
        moveToIndex(prevIndex, autoplay = current.isPlaying)
    }

    override fun seekTo(positionMs: Long) {
        val duration = _state.value.durationMs
        if (duration <= 0L) return
        val clamped = positionMs.coerceIn(0L, duration)
        _state.update { it.copy(positionMs = clamped) }
    }

    override fun skipToIndex(index: Int) {
        val current = _state.value
        if (index !in current.queue.indices) return
        moveToIndex(index, autoplay = current.isPlaying)
    }

    override fun playNext(track: Track) {
        _state.update { current ->
            if (current.queue.isEmpty() || current.currentIndex < 0) {
                current.copy(
                    queue = listOf(track),
                    currentIndex = 0,
                    positionMs = 0L,
                )
            } else {
                val insertAt = current.currentIndex + 1
                val newQueue = current.queue.toMutableList().apply {
                    add(insertAt, track)
                }
                current.copy(queue = newQueue)
            }
        }
        rebuildShuffleOrder(preferCurrent = true)
    }

    override fun toggleShuffle() {
        _state.update { it.copy(shuffle = !it.shuffle) }
        rebuildShuffleOrder(preferCurrent = true)
    }

    override fun toggleRepeat() {
        _state.update { current ->
            val next = when (current.repeatMode) {
                RepeatMode.Off -> RepeatMode.All
                RepeatMode.All -> RepeatMode.One
                RepeatMode.One -> RepeatMode.Off
            }
            current.copy(repeatMode = next)
        }
    }

    override fun release() {
        stopTicker()
    }

    private fun moveToIndex(index: Int, autoplay: Boolean) {
        _state.update {
            it.copy(
                currentIndex = index,
                positionMs = 0L,
                isPlaying = autoplay,
            )
        }
        if (autoplay) ensureTicker() else stopTicker()
    }

    private fun nextIndex(current: PlayerState): Int? {
        if (current.queue.isEmpty()) return null
        if (current.shuffle) {
            val pos = shuffleOrder.indexOf(current.currentIndex)
            if (pos >= 0 && pos < shuffleOrder.lastIndex) {
                return shuffleOrder[pos + 1]
            }
            return if (current.repeatMode == RepeatMode.All) {
                rebuildShuffleOrder(preferCurrent = false)
                shuffleOrder.firstOrNull()
            } else {
                null
            }
        }

        val linearNext = current.currentIndex + 1
        return when {
            linearNext <= current.queue.lastIndex -> linearNext
            current.repeatMode == RepeatMode.All -> 0
            else -> null
        }
    }

    private fun previousIndex(current: PlayerState): Int {
        if (current.queue.isEmpty()) return 0
        if (current.shuffle) {
            val pos = shuffleOrder.indexOf(current.currentIndex)
            return if (pos > 0) shuffleOrder[pos - 1] else shuffleOrder.first()
        }
        return if (current.currentIndex > 0) current.currentIndex - 1 else 0
    }

    private fun rebuildShuffleOrder(preferCurrent: Boolean) {
        val current = _state.value
        if (current.queue.isEmpty()) {
            shuffleOrder = emptyList()
            return
        }
        val indices = current.queue.indices.toMutableList()
        indices.shuffle(random)
        if (preferCurrent && current.currentIndex in indices) {
            indices.remove(current.currentIndex)
            indices.add(0, current.currentIndex)
        }
        shuffleOrder = indices
    }

    private fun ensureTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                delay(tickMs)
                val snapshot = _state.value
                if (!snapshot.isPlaying) continue
                val track = snapshot.currentTrack ?: continue
                val nextPos = snapshot.positionMs + tickMs
                if (nextPos >= track.durationMs) {
                    onTrackEnded()
                } else {
                    _state.update { it.copy(positionMs = nextPos) }
                }
            }
        }
    }

    private fun onTrackEnded() {
        val current = _state.value
        when (current.repeatMode) {
            RepeatMode.One -> {
                _state.update { it.copy(positionMs = 0L) }
            }
            RepeatMode.Off, RepeatMode.All -> {
                val next = nextIndex(current)
                if (next == null) {
                    pause()
                    _state.update { it.copy(positionMs = it.durationMs) }
                } else {
                    moveToIndex(next, autoplay = true)
                }
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    companion object {
        const val PREV_RESTART_THRESHOLD_MS = 3_000L
    }
}
