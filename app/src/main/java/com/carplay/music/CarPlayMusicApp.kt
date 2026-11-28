package com.carplay.music

import android.app.Application
import com.carplay.music.overlay.FloatingMiniPlayerCoordinator
import com.carplay.music.playback.PlayerController

class CarPlayMusicApp : Application() {
    lateinit var playerController: PlayerController
        private set

    lateinit var floatingMiniCoordinator: FloatingMiniPlayerCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        playerController = PlayerController.get(this)
        floatingMiniCoordinator = FloatingMiniPlayerCoordinator(this, playerController)
    }
}
