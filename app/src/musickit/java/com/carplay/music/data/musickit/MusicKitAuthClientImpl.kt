package com.carplay.music.data.musickit

import android.content.Context
import android.content.Intent
import com.apple.android.sdk.authentication.AuthenticationFactory
import com.carplay.music.data.auth.AuthLaunchResult
import com.carplay.music.data.auth.AuthParseResult
import com.carplay.music.data.auth.DeveloperTokenProvider

/**
 * Real MusicKit auth. Compiled only when vendor/musickit/*.aar are present.
 */
class MusicKitAuthClientImpl(
    context: Context,
) : MusicKitAuthClient {

    private val appContext = context.applicationContext
    private val authenticationManager =
        AuthenticationFactory.createAuthenticationManager(appContext)

    override fun createSignInIntent(): AuthLaunchResult {
        val developerToken = DeveloperTokenProvider.getOrNull()
            ?: return AuthLaunchResult.Failed(
                "Developer token missing. Set MUSICKIT_DEVELOPER_TOKEN in local.properties and rebuild.",
            )
        return try {
            val intent = authenticationManager
                .createIntentBuilder(developerToken)
                .setHideStartScreen(false)
                .setStartScreenMessage("Connect Apple Music on this head unit")
                .build()
            AuthLaunchResult.Launch(intent)
        } catch (error: Throwable) {
            AuthLaunchResult.Failed(
                error.message ?: "Unable to start Apple Music sign-in",
            )
        }
    }

    override fun parseResult(data: Intent?): AuthParseResult {
        return try {
            val result = authenticationManager.handleTokenResult(data)
            if (result.isError) {
                val message = result.error?.toString() ?: "Sign-in failed"
                AuthParseResult.Failed(humanizeAuthError(message))
            } else {
                val token = result.musicUserToken?.toString().orEmpty()
                if (token.isBlank()) {
                    AuthParseResult.Failed("Apple Music returned an empty user token")
                } else {
                    AuthParseResult.Success(token)
                }
            }
        } catch (error: Throwable) {
            AuthParseResult.Failed(error.message ?: "Unable to read Apple Music sign-in result")
        }
    }

    private fun humanizeAuthError(raw: String): String {
        val upper = raw.uppercase()
        return when {
            "CANCEL" in upper -> "Sign-in was cancelled"
            "TOKEN_FETCH" in upper -> "Could not verify developer token. Check MUSICKIT_DEVELOPER_TOKEN."
            "MUSIC" in upper && "APP" in upper -> "Install or update the Apple Music app, then try again"
            "SUBSCRIPTION" in upper -> "An active Apple Music subscription is required"
            else -> raw
        }
    }
}
