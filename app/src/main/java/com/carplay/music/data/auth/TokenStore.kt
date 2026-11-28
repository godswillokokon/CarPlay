package com.carplay.music.data.auth

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

class TokenStore(context: Context) {

    private val prefs = EncryptedSharedPreferences.create(
        PREFS_NAME,
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        context.applicationContext,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun getMusicUserToken(): String? =
        prefs.getString(KEY_MUSIC_USER_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun saveMusicUserToken(token: String) {
        prefs.edit().putString(KEY_MUSIC_USER_TOKEN, token).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_MUSIC_USER_TOKEN).apply()
    }

    fun hasMusicUserToken(): Boolean = getMusicUserToken() != null

    companion object {
        private const val PREFS_NAME = "carplay_music_auth"
        private const val KEY_MUSIC_USER_TOKEN = "music_user_token"
    }
}
