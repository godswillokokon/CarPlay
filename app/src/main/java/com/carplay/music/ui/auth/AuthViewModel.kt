package com.carplay.music.ui.auth

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.carplay.music.data.auth.AuthLaunchResult
import com.carplay.music.data.auth.AuthRepository
import com.carplay.music.data.auth.AuthStatus
import kotlinx.coroutines.flow.StateFlow

class AuthViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)

    val status: StateFlow<AuthStatus> = repository.status

    fun musicUserToken(): String? = repository.musicUserToken()

    fun beginSignIn(): AuthLaunchResult = repository.beginSignIn()

    fun onSignInResult(data: Intent?) = repository.completeSignIn(data)

    fun signOut() = repository.signOut()

    fun refresh() = repository.refreshStatus()
}
