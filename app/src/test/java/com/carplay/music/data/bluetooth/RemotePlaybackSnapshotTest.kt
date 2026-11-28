package com.carplay.music.data.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemotePlaybackSnapshotTest {

    @Test
    fun toTrack_usesMetadataWhenPresent() {
        val track = RemotePlaybackSnapshot(
            title = "  Hello  ",
            artist = "Artist",
            album = "Album",
            durationMs = 120_000L,
        ).toTrack()

        assertEquals("bt-remote", track.id)
        assertEquals("Hello", track.title)
        assertEquals("Artist", track.artist)
        assertEquals("Album", track.album)
        assertEquals(120_000L, track.durationMs)
        assertEquals("Bluetooth", track.genre)
    }

    @Test
    fun toTrack_fallsBackWhenMetadataMissing() {
        val track = RemotePlaybackSnapshot().toTrack(fallbackTitle = "Car Bluetooth")
        assertEquals("Car Bluetooth", track.title)
        assertEquals("Phone", track.artist)
        assertEquals(0L, track.durationMs)
    }

    @Test
    fun clampedPositionMs_respectsDuration() {
        val snapshot = RemotePlaybackSnapshot(
            durationMs = 1000L,
            positionMs = 5000L,
        )
        assertEquals(1000L, snapshot.clampedPositionMs())
    }

    @Test
    fun canSeek_defaultsFalse() {
        assertFalse(RemotePlaybackSnapshot().canSeek)
        assertTrue(RemotePlaybackSnapshot(canSeek = true).canSeek)
    }
}
