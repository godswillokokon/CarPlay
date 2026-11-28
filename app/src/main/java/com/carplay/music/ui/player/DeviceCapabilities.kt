package com.carplay.music.ui.player

import android.app.ActivityManager
import android.content.Context

object DeviceCapabilities {
    private const val TWO_POINT_EIGHT_GB = 2_800L * 1024L * 1024L

    /** Skip expensive backdrop blur on low-RAM / ~2 GB head units. */
    fun allowsBackdropBlur(context: Context): Boolean {
        val am = context.getSystemService(ActivityManager::class.java) ?: return false
        if (am.isLowRamDevice) return false
        val info = ActivityManager.MemoryInfo()
        runCatching { am.getMemoryInfo(info) }
        if (info.totalMem > 0L && info.totalMem < TWO_POINT_EIGHT_GB) return false
        // Prefer flat wash unless the process heap is comfortably large.
        return am.memoryClass >= 256
    }
}
