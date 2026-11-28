package com.carplay.music.data.musickit

import android.content.Context
import android.content.Intent
import com.carplay.music.BuildConfig
import com.carplay.music.data.auth.AuthLaunchResult
import com.carplay.music.data.auth.AuthParseResult
import com.carplay.music.data.auth.DeveloperTokenProvider

interface MusicKitAuthClient {
    fun createSignInIntent(): AuthLaunchResult
    fun parseResult(data: Intent?): AuthParseResult
}

class StubMusicKitAuthClient(
    private val reason: String = DEFAULT_REASON,
) : MusicKitAuthClient {
    override fun createSignInIntent(): AuthLaunchResult = AuthLaunchResult.Failed(reason)

    override fun parseResult(data: Intent?): AuthParseResult =
        AuthParseResult.Failed(reason)

    companion object {
        const val DEFAULT_REASON =
            "MusicKit SDK not configured. Add AARs to vendor/musickit/ and set MUSICKIT_DEVELOPER_TOKEN in local.properties. See docs/SETUP_APPLE_MUSIC.md."
    }
}

object MusicKitAuthFactory {
    fun create(context: Context): MusicKitAuthClient {
        if (!BuildConfig.MUSICKIT_AVAILABLE) {
            return StubMusicKitAuthClient()
        }
        if (DeveloperTokenProvider.getOrNull() == null) {
            return StubMusicKitAuthClient(
                "Developer token missing. Set MUSICKIT_DEVELOPER_TOKEN in local.properties and rebuild.",
            )
        }
        return try {
            val clazz = Class.forName("com.carplay.music.data.musickit.MusicKitAuthClientImpl")
            clazz.getConstructor(Context::class.java)
                .newInstance(context.applicationContext) as MusicKitAuthClient
        } catch (error: Throwable) {
            StubMusicKitAuthClient(
                "MusicKit auth classes failed to load: ${error.message ?: error::class.java.simpleName}",
            )
        }
    }
}
