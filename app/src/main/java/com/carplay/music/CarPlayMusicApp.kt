package com.carplay.music

import android.app.Application
import android.os.StrictMode
import com.carplay.music.overlay.FloatingMiniPlayerCoordinator
import com.carplay.music.playback.PlayerController

class CarPlayMusicApp : Application() {
    lateinit var playerController: PlayerController
        private set

    /** Null if overlay init fails on a quirky OEM — Playing still works. */
    var floatingMiniCoordinator: FloatingMiniPlayerCoordinator? = null
        private set

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build(),
            )
        }
        super.onCreate()
        playerController = PlayerController.get(this)
        floatingMiniCoordinator = runCatching {
            FloatingMiniPlayerCoordinator(this, playerController)
        }.getOrNull()
    }
}
