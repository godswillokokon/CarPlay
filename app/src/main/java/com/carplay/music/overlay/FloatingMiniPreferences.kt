package com.carplay.music.overlay

import android.content.Context

class FloatingMiniPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    companion object {
        private const val PREFS = "floating_mini"
        private const val KEY_ENABLED = "enabled"
    }
}
