package com.carplay.music.ui.player

import android.content.Context

class DancingCatPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Default OFF — safer on low-end head units. */
    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    companion object {
        private const val PREFS = "dancing_cat"
        private const val KEY_ENABLED = "enabled"
    }
}
