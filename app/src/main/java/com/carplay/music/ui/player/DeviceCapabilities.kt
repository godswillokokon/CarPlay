package com.carplay.music.ui.player

import android.app.ActivityManager
import android.content.Context

object DeviceCapabilities {
    /** Skip expensive backdrop blur on low-RAM / small heap devices. */
    fun allowsBackdropBlur(context: Context): Boolean {
        val am = context.getSystemService(ActivityManager::class.java) ?: return true
        if (am.isLowRamDevice) return false
        // ~2 GB head units often report a tight app heap; keep blur off under ~192 MB.
        return am.memoryClass >= 192
    }
}
