package com.carplay.music.domain

import com.carplay.music.data.bluetooth.MediaKeyDispatcher
import com.carplay.music.data.bluetooth.MediaKeys
import com.carplay.music.data.bluetooth.RemotePlaybackSnapshot
import com.carplay.music.data.bluetooth.RemoteSessionSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BluetoothRemotePlayerTest {

    private fun player(
        scope: kotlinx.coroutines.CoroutineScope,
        keys: MediaKeyDispatcher = RecordingMediaKeyDispatcher(),
        sessions: RemoteSessionSource = FakeRemoteSessionSource(),
    ) = BluetoothRemotePlayer(
        scope = scope,
        keys = keys,
        sessions = sessions,
        artworkDispatcher = Dispatchers.Unconfined,
    )

    @Test
    fun start_appliesSessionSnapshotToPlayerState() = runTest {
        val sessions = FakeRemoteSessionSource(
            RemotePlaybackSnapshot(
                title = "Song",
                artist = "Band",
                durationMs = 200_000L,
                positionMs = 12_000L,
                isPlaying = true,
                canSeek = true,
                sessionActive = true,
            ),
        )
        val keys = RecordingMediaKeyDispatcher()
        val player = player(this, keys, sessions)

        player.start()
        runCurrent()
        advanceUntilIdle()

        val state = player.state.value
        assertEquals("Song", state.currentTrack?.title)
        assertEquals("Band", state.currentTrack?.artist)
        assertEquals(12_000L, state.positionMs)
        assertTrue(state.isPlaying)
        assertTrue(state.seekEnabled)
        assertFalse(state.upNextAvailable)
        assertTrue(state.upNext.isEmpty())
        assertTrue(state.isBluetooth)
        assertTrue(state.sessionActive)

        player.release()
    }

    @Test
    fun transport_usesSessionControlsWhenAvailable() = runTest {
        val sessions = FakeRemoteSessionSource(
            RemotePlaybackSnapshot(sessionActive = true, isPlaying = false),
            handleTransport = true,
        )
        val keys = RecordingMediaKeyDispatcher()
        val player = player(this, keys, sessions)
        player.start()
        runCurrent()

        player.play()
        player.pause()
        player.skipNext()
        player.skipPrevious()

        assertEquals(listOf("play", "pause", "next", "previous"), sessions.transportCalls)
        assertEquals(emptyList<Int>(), keys.codes)

        player.release()
    }

    @Test
    fun transport_fallsBackToMediaKeysWithoutController() = runTest {
        val keys = RecordingMediaKeyDispatcher()
        val player = player(this, keys)
        player.start()

        player.play()
        player.pause()
        player.togglePlayPause()
        player.skipNext()
        player.skipPrevious()

        assertEquals(
            listOf(
                MediaKeys.PLAY,
                MediaKeys.PAUSE,
                MediaKeys.PLAY_PAUSE,
                MediaKeys.NEXT,
                MediaKeys.PREVIOUS,
            ),
            keys.codes,
        )

        player.release()
    }

    @Test
    fun seekTo_whenDurationKnown_updatesOptimisticallyAndDispatches() = runTest {
        val sessions = FakeRemoteSessionSource(
            RemotePlaybackSnapshot(
                title = "Song",
                canSeek = false,
                durationMs = 1000L,
                positionMs = 0L,
                sessionActive = true,
            ),
        )
        val player = player(this, sessions = sessions)
        player.start()
        runCurrent()
        advanceUntilIdle()

        assertTrue(player.state.value.seekEnabled)

        player.seekTo(500L)
        assertEquals(listOf(500L), sessions.seekCalls)
        assertEquals(500L, player.state.value.positionMs)

        // Stale remote position must not snap the scrubber back while seek is pending.
        sessions.emit(
            RemotePlaybackSnapshot(
                title = "Song",
                durationMs = 1000L,
                positionMs = 100L,
                sessionActive = true,
            ),
        )
        runCurrent()
        assertEquals(500L, player.state.value.positionMs)

        player.release()
    }

    @Test
    fun seekTo_ignoredWithoutDuration() = runTest {
        val sessions = FakeRemoteSessionSource(
            RemotePlaybackSnapshot(
                title = "Live",
                durationMs = 0L,
                sessionActive = true,
            ),
        )
        val player = player(this, sessions = sessions)
        player.start()
        runCurrent()
        advanceUntilIdle()

        assertFalse(player.state.value.seekEnabled)
        player.seekTo(500L)
        assertEquals(emptyList<Long>(), sessions.seekCalls)

        player.release()
    }

    @Test
    fun inactiveSession_clearsTrackForEmptyIdle() = runTest {
        val player = player(
            this,
            sessions = FakeRemoteSessionSource(RemotePlaybackSnapshot(sessionActive = false)),
        )
        player.start()
        runCurrent()
        advanceUntilIdle()

        val state = player.state.value
        assertTrue(state.isBluetooth)
        assertFalse(state.sessionActive)
        assertNull(state.currentTrack)
        assertFalse(state.seekEnabled)
        assertEquals(0L, state.positionMs)

        player.release()
    }

    @Test
    fun setQueue_isNoOp() = runTest {
        val sessions = FakeRemoteSessionSource(
            RemotePlaybackSnapshot(title = "Remote", sessionActive = true),
        )
        val player = player(this, sessions = sessions)
        player.start()
        runCurrent()

        player.setQueue(
            listOf(Track("x", "Local", "A", durationMs = 1000L)),
            startIndex = 0,
        )
        runCurrent()

        assertEquals("Remote", player.state.value.currentTrack?.title)
        player.release()
    }

    private class RecordingMediaKeyDispatcher : MediaKeyDispatcher {
        val codes = mutableListOf<Int>()
        override fun dispatch(keyCode: Int) {
            codes += keyCode
        }
    }

    private class FakeRemoteSessionSource(
        initial: RemotePlaybackSnapshot = RemotePlaybackSnapshot(),
        private val handleTransport: Boolean = false,
    ) : RemoteSessionSource {
        private val _snapshot = MutableStateFlow(initial)
        override val snapshot: StateFlow<RemotePlaybackSnapshot> = _snapshot
        val seekCalls = mutableListOf<Long>()
        val transportCalls = mutableListOf<String>()
        var started = false
            private set

        override fun start() {
            started = true
        }

        override fun stop() {
            started = false
        }

        override fun refresh() {
            // no-op in tests
        }

        override fun seekTo(positionMs: Long) {
            seekCalls += positionMs
        }

        override fun play(): Boolean {
            if (!handleTransport) return false
            transportCalls += "play"
            return true
        }

        override fun pause(): Boolean {
            if (!handleTransport) return false
            transportCalls += "pause"
            return true
        }

        override fun togglePlayPause(): Boolean {
            if (!handleTransport) return false
            transportCalls += "toggle"
            return true
        }

        override fun skipNext(): Boolean {
            if (!handleTransport) return false
            transportCalls += "next"
            return true
        }

        override fun skipPrevious(): Boolean {
            if (!handleTransport) return false
            transportCalls += "previous"
            return true
        }

        fun emit(snapshot: RemotePlaybackSnapshot) {
            _snapshot.value = snapshot
        }
    }
}