package com.carplay.music.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.carplay.music.MainActivity
import com.carplay.music.R
import com.carplay.music.domain.PlayerState

object PlaybackNotificationFactory {
    const val CHANNEL_ID = "now_playing"
    const val NOTIFICATION_ID = 1001

    fun build(
        context: Context,
        state: PlayerState,
        sessionToken: MediaSessionCompat.Token,
    ): Notification {
        val track = state.currentTrack
        val title = track?.title?.takeIf { it.isNotBlank() }
            ?: if (state.isBluetooth) "Bluetooth audio" else "Nothing playing"
        val artist = track?.artist?.takeIf { it.isNotBlank() }
            ?: if (state.isBluetooth) "Phone" else context.getString(R.string.app_name)

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val playPauseIcon = if (state.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseAction = if (state.isPlaying) {
            PlaybackForegroundService.ACTION_PAUSE
        } else {
            PlaybackForegroundService.ACTION_PLAY
        }
        val playPauseLabel = if (state.isPlaying) "Pause" else "Play"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(state.isPlaying)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(action(context, android.R.drawable.ic_media_previous, "Previous", PlaybackForegroundService.ACTION_PREV))
            .addAction(action(context, playPauseIcon, playPauseLabel, playPauseAction))
            .addAction(action(context, android.R.drawable.ic_media_next, "Next", PlaybackForegroundService.ACTION_NEXT))
            .setStyle(
                MediaStyle()
                    .setMediaSession(sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )

        state.artwork?.takeUnless { it.isRecycled }?.let { builder.setLargeIcon(it) }

        return builder.build()
    }

    fun playbackState(state: PlayerState): PlaybackStateCompat {
        val mirror = state.toNotificationPlaybackMirror()
        var actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
        if (mirror.seekEnabled) {
            actions = actions or PlaybackStateCompat.ACTION_SEEK_TO
        }
        val playback = if (mirror.isPlaying) {
            PlaybackStateCompat.STATE_PLAYING
        } else {
            PlaybackStateCompat.STATE_PAUSED
        }
        return PlaybackStateCompat.Builder()
            .setActions(actions)
            .setState(playback, mirror.positionMs, if (mirror.isPlaying) 1f else 0f)
            .build()
    }

    private fun action(
        context: Context,
        icon: Int,
        title: String,
        action: String,
    ): NotificationCompat.Action {
        val intent = Intent(context, PlaybackForegroundService::class.java).setAction(action)
        val pending = PendingIntent.getService(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Action(icon, title, pending)
    }
}
