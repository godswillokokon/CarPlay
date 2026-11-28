package com.carplay.music.data.musickit

import com.carplay.music.BuildConfig

/**
 * Reflects whether MusicKit AARs were present under vendor/musickit at build time.
 * Runtime auth/playback still requires tokens and device setup (see docs/SETUP_APPLE_MUSIC.md).
 */
object MusicKitAvailability {
    val isSdkOnClasspath: Boolean
        get() = BuildConfig.MUSICKIT_AVAILABLE
}
