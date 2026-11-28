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
    fun transport_dispatchesMediaKeys() = runTest {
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
    fun seekTo_onlyWhenSessionAllows() = runTest {
        val sessions = FakeRemoteSessionSource(
            RemotePlaybackSnapshot(canSeek = false, durationMs = 1000L, sessionActive = true),
        )
        val player = player(this, sessions = sessions)
        player.start()
        runCurrent()

        player.seekTo(500L)
        assertEquals(emptyList<Long>(), sessions.seekCalls)

        sessions.emit(
            RemotePlaybackSnapshot(
                canSeek = true,
                durationMs = 1000L,
                positionMs = 0L,
                sessionActive = true,
            ),
        )
        runCurrent()
        advanceUntilIdle()

        player.seekTo(500L)
        assertEquals(listOf(500L), sessions.seekCalls)

        player.release()
    }

    @Test
    fun inactiveSession_keepsTransportPlaceholderWithoutSeek() = runTest {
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
        assertEquals("Bluetooth audio", state.currentTrack?.title)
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
    ) : RemoteSessionSource {
        private val _snapshot = MutableStateFlow(initial)
        override val snapshot: StateFlow<RemotePlaybackSnapshot> = _snapshot
        val seekCalls = mutableListOf<Long>()
        var started = false
            private set

        override fun start() {
            started = true
        }

        override fun stop() {
            started = false
        }

        override fun seekTo(positionMs: Long) {
            seekCalls += positionMs
        }

        fun emit(snapshot: RemotePlaybackSnapshot) {
            _snapshot.value = snapshot
        }
    }
}
