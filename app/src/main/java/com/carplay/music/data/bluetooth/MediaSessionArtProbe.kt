package com.carplay.music.data.bluetooth

/**
 * Field-proof dump of what Android exposes for Now Playing artwork.
 * Cover Art over AVRCP BIP only appears here if the system Bluetooth
 * Controller already published bitmap/URI metadata.
 */
data class MediaSessionArtProbe(
    val notificationAccessGranted: Boolean,
    val sessionActive: Boolean,
    val packageName: String?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val hasAlbumArtBitmap: Boolean,
    val hasArtBitmap: Boolean,
    val hasDisplayIconBitmap: Boolean,
    val albumArtUri: String?,
    val artUri: String?,
    val displayIconUri: String?,
    val snapshotHasArtwork: Boolean,
    val snapshotArtworkUri: String?,
    val canSeek: Boolean,
    val actionsAllowSeek: Boolean = false,
    val otherSessionPackages: List<String> = emptyList(),
) {
    fun format(): String = buildString {
        appendLine("CarPlayArtProbe")
        appendLine("nls=$notificationAccessGranted session=$sessionActive playing=$isPlaying")
        appendLine("pkg=${packageName ?: "-"}")
        appendLine("title=${title ?: "-"}")
        appendLine("artist=${artist ?: "-"}")
        appendLine("album=${album ?: "-"}")
        appendLine(
            "durationMs=$durationMs positionMs=$positionMs canSeek=$canSeek " +
                "actionsAllowSeek=$actionsAllowSeek",
        )
        appendLine("bitmap albumArt=$hasAlbumArtBitmap art=$hasArtBitmap displayIcon=$hasDisplayIconBitmap")
        appendLine("uri albumArt=${albumArtUri ?: "-"}")
        appendLine("uri art=${artUri ?: "-"}")
        appendLine("uri displayIcon=${displayIconUri ?: "-"}")
        appendLine("snapshotArtwork=$snapshotHasArtwork uri=${snapshotArtworkUri ?: "-"}")
        if (otherSessionPackages.isNotEmpty()) {
            appendLine("otherSessions=${otherSessionPackages.joinToString(",")}")
        }
        appendLine(verdict())
        if (!actionsAllowSeek && canSeek) {
            appendLine(
                "NOTE: ACTION_SEEK_TO not advertised — scrub may no-op on iPhone/AVRCP CT",
            )
        }
    }

    fun verdict(): String {
        if (!notificationAccessGranted) {
            return "VERDICT: grant media access (notification listener) first"
        }
        if (!sessionActive || packageName.isNullOrBlank()) {
            return "VERDICT: no remote media session — title/art cannot appear"
        }
        val hasBitmap = hasAlbumArtBitmap || hasArtBitmap || hasDisplayIconBitmap
        val hasUri = !albumArtUri.isNullOrBlank() || !artUri.isNullOrBlank() ||
            !displayIconUri.isNullOrBlank()
        return when {
            hasBitmap || snapshotHasArtwork ->
                "VERDICT: APP_SUFFICIENT — stack published bitmap art; app should show cover"
            hasUri ->
                "VERDICT: APP_SUFFICIENT — stack published art URI; app should decode cover"
            !title.isNullOrBlank() || !artist.isNullOrBlank() ->
                "VERDICT: SYSTEM_BT_REQUIRED — metadata without art (Cover Art CT / BIP missing or not negotiated)"
            else ->
                "VERDICT: SYSTEM_BT_REQUIRED — session present but empty metadata"
        }
    }

    companion object {
        const val LOG_TAG = "CarPlayArtProbe"

        fun empty(notificationAccessGranted: Boolean): MediaSessionArtProbe =
            MediaSessionArtProbe(
                notificationAccessGranted = notificationAccessGranted,
                sessionActive = false,
                packageName = null,
                title = null,
                artist = null,
                album = null,
                durationMs = 0L,
                positionMs = 0L,
                isPlaying = false,
                hasAlbumArtBitmap = false,
                hasArtBitmap = false,
                hasDisplayIconBitmap = false,
                albumArtUri = null,
                artUri = null,
                displayIconUri = null,
                snapshotHasArtwork = false,
                snapshotArtworkUri = null,
                canSeek = false,
            )
    }
}
