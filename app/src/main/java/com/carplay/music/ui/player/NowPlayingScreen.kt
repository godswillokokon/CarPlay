package com.carplay.music.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carplay.music.domain.PlayerState
import com.carplay.music.domain.Track
import com.carplay.music.ui.theme.CarGlassScrim
import com.carplay.music.ui.theme.CarPlayTextStyles
import com.carplay.music.ui.theme.OutfitFamily

@Composable
fun NowPlayingScreen(
    viewModel: PlayerViewModel,
    dancingCatEnabled: Boolean,
    onToggleDancingCat: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.playerState.collectAsStateWithLifecycle()

    NowPlayingContent(
        state = state,
        dancingCatEnabled = dancingCatEnabled,
        onToggleDancingCat = onToggleDancingCat,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSkipPrevious = viewModel::skipPrevious,
        onSkipNext = viewModel::skipNext,
        onSeek = viewModel::seekTo,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
fun NowPlayingContent(
    state: PlayerState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    dancingCatEnabled: Boolean = false,
    onToggleDancingCat: () -> Unit = {},
) {
    val track = state.currentTrack
    val artwork = state.artwork
    val palette = remember(track?.id, track?.title) { coverPaletteFor(track) }
    val context = LocalContext.current
    val allowBlur = remember(context) { DeviceCapabilities.allowsBackdropBlur(context) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        AmbientCoverBackground(palette = palette, artwork = artwork, allowBlur = allowBlur)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val metrics = remember(maxWidth, maxHeight) {
                nowPlayingMetrics(maxWidth, maxHeight)
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(metrics.settingsHit)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = if (dancingCatEnabled) {
                                "Turn dancing cat off"
                            } else {
                                "Turn dancing cat on"
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, radius = 18.dp),
                            role = Role.Button,
                            onClick = onToggleDancingCat,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CatToggleGlyph(
                        enabled = dancingCatEnabled,
                        palette = palette,
                        artwork = artwork,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(metrics.settingsHit)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, radius = 18.dp),
                            role = Role.Button,
                            onClick = onOpenSettings,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (metrics.landscape) {
                LandscapeNowPlaying(
                    state = state,
                    track = track,
                    palette = palette,
                    artwork = artwork,
                    metrics = metrics,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeek = onSeek,
                )
            } else {
                PortraitNowPlaying(
                    state = state,
                    track = track,
                    palette = palette,
                    artwork = artwork,
                    metrics = metrics,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeek = onSeek,
                )
            }

            if (dancingCatEnabled) {
                GenreDancingCat(
                    genre = track?.genre,
                    isPlaying = state.isPlaying,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    trackId = track?.id,
                    palette = palette,
                    artwork = artwork,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun LandscapeNowPlaying(
    state: PlayerState,
    track: Track?,
    palette: CoverPalette,
    artwork: Bitmap?,
    metrics: NowPlayingMetrics,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = metrics.insetHorizontal,
                end = metrics.insetHorizontal,
                top = metrics.topBar,
                bottom = metrics.insetBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(metrics.contentGap.coerceAtMost(12.dp)),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(metrics.contentGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArt(
                track = track,
                palette = palette,
                artwork = artwork,
                metrics = metrics,
                modifier = Modifier
                    .size(metrics.coverSize)
                    .aspectRatio(1f),
            )
            MetadataBlock(
                state = state,
                metrics = metrics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
        PlaybackControls(
            state = state,
            metrics = metrics,
            onTogglePlayPause = onTogglePlayPause,
            onSkipPrevious = onSkipPrevious,
            onSkipNext = onSkipNext,
            onSeek = onSeek,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PortraitNowPlaying(
    state: PlayerState,
    track: Track?,
    palette: CoverPalette,
    artwork: Bitmap?,
    metrics: NowPlayingMetrics,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = metrics.insetHorizontal,
                end = metrics.insetHorizontal,
                top = metrics.topBar,
                bottom = metrics.insetBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(metrics.contentGap.coerceAtMost(14.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CoverArt(
            track = track,
            palette = palette,
            artwork = artwork,
            metrics = metrics,
            modifier = Modifier
                .size(metrics.coverSize)
                .aspectRatio(1f),
        )
        MetadataBlock(
            state = state,
            metrics = metrics,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.weight(1f))
        PlaybackControls(
            state = state,
            metrics = metrics,
            onTogglePlayPause = onTogglePlayPause,
            onSkipPrevious = onSkipPrevious,
            onSkipNext = onSkipNext,
            onSeek = onSeek,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AmbientCoverBackground(
    palette: CoverPalette,
    artwork: Bitmap?,
    allowBlur: Boolean,
) {
    val image = remember(artwork) { artwork?.takeUnless { it.isRecycled }?.asImageBitmap() }
    Box(modifier = Modifier.fillMaxSize()) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (allowBlur) Modifier.blur(88.dp) else Modifier),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (allowBlur) Modifier.blur(88.dp) else Modifier)
                    .background(palette.ambientBrush),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CarGlassScrim),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (allowBlur) 0.08f else 0.18f)),
        )
    }
}

@Composable
private fun CoverArt(
    track: Track?,
    palette: CoverPalette,
    artwork: Bitmap?,
    metrics: NowPlayingMetrics,
    modifier: Modifier = Modifier,
) {
    val image = remember(artwork) { artwork?.takeUnless { it.isRecycled }?.asImageBitmap() }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(metrics.coverRadius))
            .background(palette.coverBrush),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = track?.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val title = track?.title.orEmpty()
            if (title.isNotEmpty()) {
                Text(
                    text = title.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = metrics.titleSize,
                        lineHeight = metrics.titleLineHeight,
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(metrics.playIcon),
                )
            }
        }
    }
}

@Composable
private fun MetadataBlock(
    state: PlayerState,
    metrics: NowPlayingMetrics,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    val title = when {
        track == null -> "Nothing playing"
        else -> track.title
    }
    val artist = when {
        track == null && state.isBluetooth ->
            "Play on your phone — grant media access in Settings for title & cover"
        track == null -> "Connect a phone over Bluetooth media audio"
        else -> track.artist
    }
    val statusHint = when {
        track != null && state.isBluetooth && state.sessionActive &&
            track.album.isBlank() && track.title == "Bluetooth audio" ->
            "Session active but metadata missing — common on some head units"
        track != null && state.isBluetooth && state.sessionActive && state.artwork == null ->
            "Cover not provided by the phone session"
        else -> null
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = CarPlayTextStyles.songTitle.copy(
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = metrics.titleSize,
                lineHeight = metrics.titleLineHeight,
            ),
            color = onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = artist,
            style = CarPlayTextStyles.artist.copy(fontSize = metrics.metaSize),
            color = muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!track?.album.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track?.album.orEmpty(),
                style = CarPlayTextStyles.album.copy(fontSize = metrics.metaSize * 0.9f),
                color = muted.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (statusHint != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusHint,
                style = CarPlayTextStyles.album.copy(fontSize = metrics.metaSize * 0.85f),
                color = muted.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaybackControls(
    state: PlayerState,
    metrics: NowPlayingMetrics,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(metrics.controlsSpacing),
    ) {
        TransportRow(
            isPlaying = state.isPlaying,
            metrics = metrics,
            onTogglePlayPause = onTogglePlayPause,
            onSkipPrevious = onSkipPrevious,
            onSkipNext = onSkipNext,
            enabled = track != null,
        )
        SeekSection(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            seekHeight = metrics.seekHeight,
            onSeek = onSeek,
            enabled = track != null && state.durationMs > 0L &&
                (state.seekEnabled || state.sessionActive),
        )
    }
}

@Composable
private fun SeekSection(
    positionMs: Long,
    durationMs: Long,
    seekHeight: androidx.compose.ui.unit.Dp,
    onSeek: (Long) -> Unit,
    enabled: Boolean,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val interactionSource = remember { MutableInteractionSource() }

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
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(seekHeight)
                .semantics { contentDescription = "Seek" },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White.copy(alpha = 0.92f),
                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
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
    metrics: NowPlayingMetrics,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    enabled: Boolean,
) {
    val tint = MaterialTheme.colorScheme.onSurface

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxWidth(),
    ) {
        IconButton(
            onClick = onSkipPrevious,
            enabled = enabled,
            modifier = Modifier.size(metrics.transportHit),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = "Previous",
                tint = tint,
                modifier = Modifier.size(metrics.transportIcon),
            )
        }
        IconButton(
            onClick = onTogglePlayPause,
            enabled = enabled,
            modifier = Modifier.size(metrics.playHit),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = tint,
                modifier = Modifier.size(metrics.playIcon),
            )
        }
        IconButton(
            onClick = onSkipNext,
            enabled = enabled,
            modifier = Modifier.size(metrics.transportHit),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = "Next",
                tint = tint,
                modifier = Modifier.size(metrics.transportIcon),
            )
        }
    }
}
