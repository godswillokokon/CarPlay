package com.carplay.music.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.RepeatMode
import com.carplay.music.domain.Track
import com.carplay.music.ui.theme.CarGlassScrim
import com.carplay.music.ui.theme.CarPillActive
import com.carplay.music.ui.theme.CarPlayTextStyles

private val CoverRadius = 18.dp
private val TransportHit = 56.dp
private val PlayHit = 68.dp

@Composable
fun NowPlayingScreen(
    viewModel: PlayerViewModel,
) {
    val state by viewModel.playerState.collectAsStateWithLifecycle()
    var showUpNext by remember { mutableStateOf(false) }

    NowPlayingContent(
        state = state,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSkipPrevious = viewModel::skipPrevious,
        onSkipNext = viewModel::skipNext,
        onSeek = viewModel::seekTo,
        onToggleShuffle = viewModel::toggleShuffle,
        onToggleRepeat = viewModel::toggleRepeat,
        onOpenUpNext = { showUpNext = true },
    )

    if (showUpNext && state.upNextAvailable) {
        UpNextSheet(
            items = state.upNextItems(),
            onDismiss = { showUpNext = false },
            onTrackClick = { index ->
                viewModel.skipToIndex(index)
                showUpNext = false
            },
        )
    }
}

@Composable
fun NowPlayingContent(
    state: PlayerState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenUpNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack
    val palette = remember(track?.id, track?.title) { coverPaletteFor(track) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        AmbientCoverBackground(palette = palette)

        val landscape = maxWidth > maxHeight
        if (landscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArt(
                    track = track,
                    palette = palette,
                    modifier = Modifier
                        .fillMaxHeight(0.88f)
                        .aspectRatio(1f)
                        .weight(1f, fill = false),
                )
                ControlsColumn(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeek = onSeek,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    onOpenUpNext = onOpenUpNext,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CoverArt(
                    track = track,
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(1f),
                )
                ControlsColumn(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeek = onSeek,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    onOpenUpNext = onOpenUpNext,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AmbientCoverBackground(palette: CoverPalette) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(72.dp)
                .background(palette.ambientBrush),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CarGlassScrim),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f)),
        )
    }
}

@Composable
private fun CoverArt(
    track: Track?,
    palette: CoverPalette,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(CoverRadius))
            .background(palette.coverBrush),
        contentAlignment = Alignment.Center,
    ) {
        val title = track?.title.orEmpty()
        if (title.isNotEmpty()) {
            Text(
                text = title.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

@Composable
private fun ControlsColumn(
    state: PlayerState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenUpNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.upNextAvailable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(onClick = onOpenUpNext) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Up Next",
                            tint = muted,
                        )
                    }
                }
            }

            Text(
                text = track?.title ?: "Nothing playing",
                style = CarPlayTextStyles.songTitle,
                color = onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track?.artist.orEmpty(),
                style = CarPlayTextStyles.artist,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!track?.album.isNullOrBlank()) {
                Text(
                    text = track?.album.orEmpty(),
                    style = CarPlayTextStyles.album,
                    color = muted.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            TransportRow(
                isPlaying = state.isPlaying,
                onTogglePlayPause = onTogglePlayPause,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                enabled = track != null,
            )

            SeekSection(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                onSeek = onSeek,
                enabled = track != null && state.seekEnabled && state.durationMs > 0L,
            )

            SecondaryRow(
                shuffle = state.shuffle,
                repeatMode = state.repeatMode,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                enabled = track != null,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun SeekSection(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    enabled: Boolean,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    val sliderValue = if (dragging) {
        dragValue
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val displayMs = if (dragging && durationMs > 0L) {
        (dragValue * durationMs).toLong()
    } else {
        positionMs
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderValue,
            onValueChange = { value ->
                if (!enabled) return@Slider
                dragging = true
                dragValue = value
            },
            onValueChangeFinished = {
                if (enabled && durationMs > 0L) {
                    onSeek((dragValue * durationMs).toLong())
                }
                dragging = false
            },
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White.copy(alpha = 0.92f),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                disabledThumbColor = Color.White.copy(alpha = 0.35f),
                disabledActiveTrackColor = Color.White.copy(alpha = 0.35f),
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.12f),
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMs(displayMs),
                style = CarPlayTextStyles.time,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatRemainingMs(displayMs, durationMs),
                style = CarPlayTextStyles.time,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    enabled: Boolean,
) {
    val tint = MaterialTheme.colorScheme.onSurface

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        IconButton(
            onClick = onSkipPrevious,
            enabled = enabled,
            modifier = Modifier.size(TransportHit),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = "Previous",
                tint = tint,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        IconButton(
            onClick = onTogglePlayPause,
            enabled = enabled,
            modifier = Modifier.size(PlayHit),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = tint,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        IconButton(
            onClick = onSkipNext,
            enabled = enabled,
            modifier = Modifier.size(TransportHit),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = "Next",
                tint = tint,
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

@Composable
private fun SecondaryRow(
    shuffle: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    enabled: Boolean,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val activeTint = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillIconButton(
            active = shuffle,
            onClick = onToggleShuffle,
            enabled = enabled,
        ) {
            Icon(
                imageVector = Icons.Filled.Shuffle,
                contentDescription = "Shuffle",
                tint = if (shuffle) activeTint else tint,
                modifier = Modifier.size(22.dp),
            )
        }
        PillIconButton(
            active = repeatMode != RepeatMode.Off,
            onClick = onToggleRepeat,
            enabled = enabled,
        ) {
            Icon(
                imageVector = when (repeatMode) {
                    RepeatMode.One -> Icons.Filled.RepeatOne
                    RepeatMode.Off, RepeatMode.All -> Icons.Filled.Repeat
                },
                contentDescription = "Repeat",
                tint = if (repeatMode == RepeatMode.Off) tint else activeTint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PillIconButton(
    active: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 40.dp)
            .clip(CircleShape)
            .then(
                if (active) {
                    Modifier.background(CarPillActive)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
        ) {
            content()
        }
    }
}
