package com.carplay.music.data.bluetooth

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

/** Sends AVRCP / media key events to the active phone player. */
fun interface MediaKeyDispatcher {
    fun dispatch(keyCode: Int)
}

class AudioManagerMediaKeyDispatcher(
    context: Context,
) : MediaKeyDispatcher {
    private val audioManager =
        context.applicationContext.getSystemService(AudioManager::class.java)

    override fun dispatch(keyCode: Int) {
        val manager = audioManager ?: return
        val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        manager.dispatchMediaKeyEvent(down)
        manager.dispatchMediaKeyEvent(up)
    }
}

object MediaKeys {
    const val PLAY = KeyEvent.KEYCODE_MEDIA_PLAY
    const val PAUSE = KeyEvent.KEYCODE_MEDIA_PAUSE
    const val PLAY_PAUSE = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
    const val NEXT = KeyEvent.KEYCODE_MEDIA_NEXT
    const val PREVIOUS = KeyEvent.KEYCODE_MEDIA_PREVIOUS
}
