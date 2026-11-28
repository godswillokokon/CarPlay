package com.carplay.music.data.auth

import android.content.Context
import android.content.Intent
import com.carplay.music.BuildConfig
import com.carplay.music.data.musickit.MusicKitAuthClient
import com.carplay.music.data.musickit.MusicKitAuthFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthRepository(
    context: Context,
    private val tokenStore: TokenStore = TokenStore(context),
    private val authClient: MusicKitAuthClient = MusicKitAuthFactory.create(context),
) {
    private val _status = MutableStateFlow(resolveInitialStatus())
    val status: StateFlow<AuthStatus> = _status.asStateFlow()

    fun musicUserToken(): String? = tokenStore.getMusicUserToken()

    fun beginSignIn(): AuthLaunchResult {
        if (!BuildConfig.MUSICKIT_AVAILABLE) {
            val failed = AuthLaunchResult.Failed(StubReason)
            _status.value = AuthStatus.NotConfigured
            return failed
        }
        val launch = authClient.createSignInIntent()
        if (launch is AuthLaunchResult.Failed) {
            _status.value = AuthStatus.Error(launch.message)
        }
        return launch
    }

    fun completeSignIn(data: Intent?) {
        when (val parsed = authClient.parseResult(data)) {
            is AuthParseResult.Success -> {
                tokenStore.saveMusicUserToken(parsed.musicUserToken)
                _status.value = AuthStatus.Connected
            }
            is AuthParseResult.Failed -> {
                _status.value = AuthStatus.Error(parsed.message)
            }
        }
    }

    fun signOut() {
        tokenStore.clear()
        _status.value = if (BuildConfig.MUSICKIT_AVAILABLE) {
            AuthStatus.LoggedOut
        } else {
            AuthStatus.NotConfigured
        }
    }

    fun refreshStatus() {
        _status.value = resolveInitialStatus()
    }

    private fun resolveInitialStatus(): AuthStatus = when {
        !BuildConfig.MUSICKIT_AVAILABLE -> AuthStatus.NotConfigured
        DeveloperTokenProvider.getOrNull() == null -> AuthStatus.NotConfigured
        tokenStore.hasMusicUserToken() -> AuthStatus.Connected
        else -> AuthStatus.LoggedOut
    }

    companion object {
        private const val StubReason =
            "MusicKit SDK not configured. Add AARs to vendor/musickit/ and set MUSICKIT_DEVELOPER_TOKEN in local.properties. See docs/SETUP_APPLE_MUSIC.md."
    }
}
