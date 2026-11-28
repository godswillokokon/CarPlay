package com.carplay.music.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.SampleTracks
import com.carplay.music.ui.player.NowPlayingContent
import com.carplay.music.ui.player.NowPlayingScreen
import com.carplay.music.ui.theme.CarPlayTheme

@Composable
fun App() {
    CarPlayTheme {
        NowPlayingScreen()
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 480)
@Composable
private fun NowPlayingLandscapePreview() {
    CarPlayTheme {
        NowPlayingContent(
            state = PlayerState(
                queue = SampleTracks.demoQueue,
                currentIndex = 0,
                positionMs = 84_000L,
                isPlaying = true,
            ),
            onTogglePlayPause = {},
            onSkipPrevious = {},
            onSkipNext = {},
            onSeek = {},
            onToggleShuffle = {},
            onToggleRepeat = {},
            onOpenUpNext = {},
        )
    }
}
