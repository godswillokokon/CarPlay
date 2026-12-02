package com.carplay.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.carplay.music.ui.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Some head-unit ROMs throw on edge-to-edge / inset APIs — never block launch.
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            enableEdgeToEdge()
        }
        setContent {
            App()
        }
    }
}
