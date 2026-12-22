package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Foreground media playback service displaying a full Android notification bar & lock-screen player
 * with Shuffle, Previous, Play/Pause, Next, Loop (Off / All / One), and Stop controls.
 */
class MvPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var engine: PlaybackEngine
    private lateinit var mediaSession: MediaSession
    private lateinit var notificationManager: NotificationManager
    private var logoBitmap: Bitmap? = null
    private var isForegroundStarted = false

    override fun onCreate() {
        super.onCreate()
        engine = PlaybackEngineHolder.get(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
        logoBitmap = loadLogoBitmap()

        mediaSession = MediaSession(this, "MV_PLAYER_SESSION").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = engine.play()
                override fun onPause() = engine.pause()
                override fun onSkipToNext() = engine.skipToNext()
                override fun onSkipToPrevious() = engine.skipToPrevious()
                override fun onSeekTo(pos: Long) = engine.seekTo(pos)
                override fun onStop() {
                    engine.stopPlayback()
                    stopForegroundAndSelf()
                }

                override fun onCustomAction(action: String, extras: android.os.Bundle?) {
                    when (action) {
                        ACTION_TOGGLE_SHUFFLE -> engine.toggleShuffle()
                        ACTION_CYCLE_REPEAT -> engine.cycleRepeatMode()
                        ACTION_STOP -> {
                            engine.stopPlayback()
                            stopForegroundAndSelf()
                        }
                    }
                }
            })
            isActive = true
        }

        serviceScope.launch {
            engine.state
                .map {
                    NotificationSnapshot(
                        trackId = it.currentTrack?.id,
                        title = it.currentTrack?.title,
                        isVideo = it.currentTrack?.isVideo == true,
                        isPlaying = it.isPlaying,
                        isBuffering = it.isBuffering,
                        durationMs = it.durationMs,
                        positionBucketMs = it.positionMs,
                        isShuffle = it.isShuffleEnabled,
                        repeatMode = it.repeatMode,
                        boostPercent = it.boostActivePercent
                    )
                }
                .distinctUntilChanged { old, new ->
                    old.trackId == new.trackId &&
                        old.title == new.title &&
                        old.isPlaying == new.isPlaying &&
                        old.isBuffering == new.isBuffering &&
                        old.durationMs == new.durationMs &&
                        old.isShuffle == new.isShuffle &&
                        old.repeatMode == new.repeatMode &&
                        old.boostPercent == new.boostPercent &&
                        kotlin.math.abs(old.positionBucketMs - new.positionBucketMs) < 1500L
                }
                .collect { snap ->
                    if (snap.trackId == null) {
                        stopForegroundAndSelf()
                    } else {
                        updateSessionAndNotification(snap)
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> engine.togglePlayPause()
            ACTION_NEXT -> engine.skipToNext()
            ACTION_PREVIOUS -> engine.skipToPrevious()
            ACTION_TOGGLE_SHUFFLE -> engine.toggleShuffle()
            ACTION_CYCLE_REPEAT -> engine.cycleRepeatMode()
            ACTION_STOP -> {
                engine.stopPlayback()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                val st = engine.state.value
                val track = st.currentTrack
                if (track != null) {
                    updateSessionAndNotification(
                        NotificationSnapshot(
                            trackId = track.id,
                            title = track.title,
                            isVideo = track.isVideo,
                            isPlaying = st.isPlaying,
                            isBuffering = st.isBuffering,
                            durationMs = st.durationMs,
                            positionBucketMs = st.positionMs,
                            isShuffle = st.isShuffleEnabled,
                            repeatMode = st.repeatMode,
                            boostPercent = st.boostActivePercent
                        )
                    )
                } else {
                    stopForegroundAndSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!engine.state.value.isPlaying) {
            stopForegroundAndSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession.isActive = false
        mediaSession.release()
        super.onDestroy()
    }

    private fun updateSessionAndNotification(snap: NotificationSnapshot) {
        val subtitle = buildString {
            append(if (snap.isVideo) "HD MP4 • Offline" else "Audio • Offline")
            if (snap.boostPercent != 100) {
                append(" • Boost ")
                append(snap.boostPercent)
                append("%")
            }
            if (snap.isShuffle) append(" • Shuffle")
            when (snap.repeatMode) {
                RepeatModeState.ALL -> append(" • Loop All")
                RepeatModeState.ONE -> append(" • Loop 1")
                RepeatModeState.OFF -> Unit
            }
        }

        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snap.title ?: "MV PLAYER")
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "MV PLAYER")
            .putString(MediaMetadata.METADATA_KEY_ALBUM, subtitle)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snap.durationMs.coerceAtLeast(0L))
            .apply { logoBitmap?.let { putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) } }
            .build()
        mediaSession.setMetadata(metadata)

        val shuffleIconRes = if (snap.isShuffle) R.drawable.ic_notif_shuffle_on else R.drawable.ic_notif_shuffle
        val shuffleLabel = if (snap.isShuffle) "Shuffle On" else "Shuffle"

        val (repeatIconRes, repeatLabel) = when (snap.repeatMode) {
            RepeatModeState.OFF -> R.drawable.ic_notif_repeat to "Loop Off"
            RepeatModeState.ALL -> R.drawable.ic_notif_repeat_all to "Loop All"
            RepeatModeState.ONE -> R.drawable.ic_notif_repeat_one to "Loop 1"
        }

        val playbackStateInt = when {
            snap.isBuffering -> PlaybackState.STATE_BUFFERING
            snap.isPlaying -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }

        val playbackState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_SEEK_TO or
                    PlaybackState.ACTION_STOP
            )
            .addCustomAction(
                PlaybackState.CustomAction.Builder(
                    ACTION_TOGGLE_SHUFFLE,
                    shuffleLabel,
                    shuffleIconRes
                ).build()
            )
            .addCustomAction(
                PlaybackState.CustomAction.Builder(
                    ACTION_CYCLE_REPEAT,
                    repeatLabel,
                    repeatIconRes
                ).build()
            )
            .addCustomAction(
                PlaybackState.CustomAction.Builder(
                    ACTION_STOP,
                    "Stop",
                    R.drawable.ic_notif_stop
                ).build()
            )
            .setState(
                playbackStateInt,
                snap.positionBucketMs.coerceAtLeast(0L),
                if (snap.isPlaying) 1.0f else 0.0f
            )
            .build()
        mediaSession.setPlaybackState(playbackState)

        val notification = buildNotification(
            title = snap.title ?: "MV PLAYER",
            subtitle = subtitle,
            isPlaying = snap.isPlaying,
            shuffleIconRes = shuffleIconRes,
            shuffleLabel = shuffleLabel,
            repeatIconRes = repeatIconRes,
            repeatLabel = repeatLabel
        )

        if (!isForegroundStarted) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isForegroundStarted = true
            } catch (e: Exception) {
                Log.w(TAG, "Unable to promote playback service to foreground", e)
                runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
            }
        } else {
            runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
        }
    }

    private fun buildNotification(
        title: String,
        subtitle: String,
        isPlaying: Boolean,
        shuffleIconRes: Int,
        shuffleLabel: String,
        repeatIconRes: Int,
        repeatLabel: String
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shuffleAction = Notification.Action.Builder(
            Icon.createWithResource(this, shuffleIconRes),
            shuffleLabel,
            servicePendingIntent(ACTION_TOGGLE_SHUFFLE, 1)
        ).build()

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_notif_prev),
            "Previous",
            servicePendingIntent(ACTION_PREVIOUS, 2)
        ).build()

        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(
                this,
                if (isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            ),
            if (isPlaying) "Pause" else "Play",
            servicePendingIntent(ACTION_PLAY_PAUSE, 3)
        ).build()

        val nextAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_notif_next),
            "Next",
            servicePendingIntent(ACTION_NEXT, 4)
        ).build()

        val repeatAction = Notification.Action.Builder(
            Icon.createWithResource(this, repeatIconRes),
            repeatLabel,
            servicePendingIntent(ACTION_CYCLE_REPEAT, 5)
        ).build()

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(R.drawable.ic_mv_notification)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText("MV PLAYER")
            .setLargeIcon(logoBitmap)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(servicePendingIntent(ACTION_STOP, 6))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setShowWhen(false)
            .addAction(shuffleAction)    // 0: Shuffle
            .addAction(prevAction)       // 1: Previous
            .addAction(playPauseAction)  // 2: Play/Pause
            .addAction(nextAction)       // 3: Next
            .addAction(repeatAction)     // 4: Loop (Off / All / 1)
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(1, 2, 3)
            )
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MvPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MV PLAYER Playback Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media notification bar with Shuffle, Previous, Play/Pause, Next, and Loop controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun loadLogoBitmap(): Bitmap? {
        return runCatching {
            val raw = BitmapFactory.decodeResource(resources, R.drawable.mv_player_logo) ?: return null
            Bitmap.createScaledBitmap(raw, 256, 256, true)
        }.getOrNull()
    }

    private fun stopForegroundAndSelf() {
        isForegroundStarted = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private data class NotificationSnapshot(
        val trackId: String?,
        val title: String?,
        val isVideo: Boolean,
        val isPlaying: Boolean,
        val isBuffering: Boolean,
        val durationMs: Long,
        val positionBucketMs: Long,
        val isShuffle: Boolean,
        val repeatMode: RepeatModeState,
        val boostPercent: Int
    )

    companion object {
        private const val TAG = "MvPlaybackService"
        const val CHANNEL_ID = "mv_player_media_controls"
        const val NOTIFICATION_ID = 7861

        const val ACTION_START = "com.aistudio.mvplayer.ACTION_START"
        const val ACTION_PLAY_PAUSE = "com.aistudio.mvplayer.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.aistudio.mvplayer.ACTION_NEXT"
        const val ACTION_PREVIOUS = "com.aistudio.mvplayer.ACTION_PREVIOUS"
        const val ACTION_TOGGLE_SHUFFLE = "com.aistudio.mvplayer.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "com.aistudio.mvplayer.ACTION_CYCLE_REPEAT"
        const val ACTION_STOP = "com.aistudio.mvplayer.ACTION_STOP"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, MvPlaybackService::class.java).apply { action = ACTION_START }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure {
                runCatching { context.startService(intent) }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MvPlaybackService::class.java).apply { action = ACTION_STOP }
            runCatching { context.stopService(intent) }
        }
    }
}
