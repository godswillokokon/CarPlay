package com.carplay.music.data.auth

sealed class AuthStatus {
    data object NotConfigured : AuthStatus()
    data object LoggedOut : AuthStatus()
    data object Connected : AuthStatus()
    data class Error(val message: String) : AuthStatus()
}

sealed class AuthLaunchResult {
    data class Launch(val intent: android.content.Intent) : AuthLaunchResult()
    data class Failed(val message: String) : AuthLaunchResult()
}

sealed class AuthParseResult {
    data class Success(val musicUserToken: String) : AuthParseResult()
    data class Failed(val message: String) : AuthParseResult()
}
