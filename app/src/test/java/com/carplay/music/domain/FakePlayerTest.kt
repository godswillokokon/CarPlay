package com.carplay.music.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class FakePlayerTest {

    private val tracks = listOf(
        Track("a", "Alpha", "Artist", durationMs = 10_000L, genre = "Pop"),
        Track("b", "Beta", "Artist", durationMs = 10_000L, genre = "Rock"),
        Track("c", "Gamma", "Artist", durationMs = 10_000L, genre = "Jazz"),
    )

    @Test
    fun setQueue_play_advancesPosition_pauseStops() = runTest {
        val player = createPlayer()
        player.setQueue(tracks, startIndex = 0)
        player.play()
        runCurrent()

        advanceTimeBy(1_000L)
        runCurrent()
        assertTrue(player.state.value.isPlaying)
        assertEquals(1_000L, player.state.value.positionMs)

        player.pause()
        runCurrent()
        val pausedAt = player.state.value.positionMs
        advanceTimeBy(1_000L)
        runCurrent()
        assertFalse(player.state.value.isPlaying)
        assertEquals(pausedAt, player.state.value.positionMs)

        player.release()
    }

    @Test
    fun skipNext_changesTrack() = runTest {
        val player = createPlayer()
        player.setQueue(tracks, startIndex = 0)
        player.skipNext()
        assertEquals("b", player.state.value.currentTrack?.id)
        player.release()
    }

    @Test
    fun skipPrevious_restartsWhenPastThreeSeconds() = runTest {
        val player = createPlayer()
        player.setQueue(tracks, startIndex = 1)
        player.seekTo(4_000L)
        player.skipPrevious()
        assertEquals("b", player.state.value.currentTrack?.id)
        assertEquals(0L, player.state.value.positionMs)
        player.release()
    }

    @Test
    fun skipPrevious_goesToPreviousWhenUnderThreeSeconds() = runTest {
        val player = createPlayer()
        player.setQueue(tracks, startIndex = 1)
        player.seekTo(1_000L)
        player.skipPrevious()
        assertEquals("a", player.state.value.currentTrack?.id)
        player.release()
    }

    @Test
    fun toggleRepeat_cyclesOffAllOne() = runTest {
        val player = createPlayer()
        assertEquals(RepeatMode.Off, player.state.value.repeatMode)
        player.toggleRepeat()
        assertEquals(RepeatMode.All, player.state.value.repeatMode)
        player.toggleRepeat()
        assertEquals(RepeatMode.One, player.state.value.repeatMode)
        player.toggleRepeat()
        assertEquals(RepeatMode.Off, player.state.value.repeatMode)
        player.release()
    }

    @Test
    fun seekTo_clampsWithinDuration() = runTest {
        val player = createPlayer()
        player.setQueue(tracks, startIndex = 0)
        player.seekTo(50_000L)
        assertEquals(10_000L, player.state.value.positionMs)
        player.seekTo(-10L)
        assertEquals(0L, player.state.value.positionMs)
        player.release()
    }

    @Test
    fun upNext_listsRemainingTracks() = runTest {
        val player = createPlayer()
        player.setQueue(tracks, startIndex = 0)
        assertEquals(listOf("b", "c"), player.state.value.upNext.map { it.id })
        player.release()
    }

    @Test
    fun sampleTracks_includeVariedGenres() {
        val genres = SampleTracks.demoQueue.map { it.genre }.toSet()
        assertTrue(genres.containsAll(listOf("Pop", "Hip-Hop", "Rock", "Jazz", "Ambient")))
    }

    private fun TestScope.createPlayer(): FakePlayer {
        return FakePlayer(
            scope = backgroundScope,
            tickMs = 200L,
            random = Random(0),
        )
    }
}
