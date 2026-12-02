package com.carplay.music.data.bluetooth

import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionArtProbeTest {

    @Test
    fun verdict_requiresNotificationAccess() {
        val probe = MediaSessionArtProbe.empty(notificationAccessGranted = false)
        assertTrue(probe.verdict().contains("grant media access"))
    }

    @Test
    fun verdict_appSufficient_whenBitmapPresent() {
        val probe = MediaSessionArtProbe.empty(notificationAccessGranted = true).copy(
            sessionActive = true,
            packageName = "com.google.android.bluetooth",
            title = "Song",
            hasAlbumArtBitmap = true,
        )
        assertTrue(probe.verdict().contains("APP_SUFFICIENT"))
        assertTrue(probe.format().contains("bitmap albumArt=true"))
    }

    @Test
    fun verdict_appSufficient_whenUriPresent() {
        val probe = MediaSessionArtProbe.empty(notificationAccessGranted = true).copy(
            sessionActive = true,
            packageName = "com.google.android.bluetooth",
            title = "Song",
            albumArtUri = "content://com.android.bluetooth.avrcpcontroller.AvrcpCoverArtProvider/img",
        )
        assertTrue(probe.verdict().contains("APP_SUFFICIENT"))
        assertTrue(probe.verdict().contains("art URI"))
    }

    @Test
    fun verdict_systemRequired_whenMetadataWithoutArt() {
        val probe = MediaSessionArtProbe.empty(notificationAccessGranted = true).copy(
            sessionActive = true,
            packageName = "com.google.android.bluetooth",
            title = "Song",
            artist = "Artist",
        )
        assertTrue(probe.verdict().contains("SYSTEM_BT_REQUIRED"))
        assertTrue(probe.verdict().contains("without art"))
    }
}
