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
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Application-scoped holder so SurahAudioPlayer survives Activity destruction
 * and app swipe-away from Recents while audio continues in the background.
 */
object SurahAudioPlayerHolder {
    @Volatile
    private var instance: SurahAudioPlayer? = null

    fun get(context: Context): SurahAudioPlayer {
        return instance ?: synchronized(this) {
            instance ?: SurahAudioPlayer(context.applicationContext).also { instance = it }
        }
    }
}

/**
 * Coordinates callbacks and state between SurahAudioPlayer / DeenViewModel and
 * the foreground SurahPlaybackService lock-screen & notification controls.
 */
object SurahPlaybackBridge {
    const val ACTION_PLAY_PAUSE = "com.example.deenspace.ACTION_PLAY_PAUSE"
    const val ACTION_PREVIOUS = "com.example.deenspace.ACTION_PREVIOUS"
    const val ACTION_NEXT = "com.example.deenspace.ACTION_NEXT"
    const val ACTION_STOP = "com.example.deenspace.ACTION_STOP"
    const val EXTRA_OPEN_PLAYER = "deen_open_player"

    @Volatile
    var onTogglePlayPause: (() -> Unit)? = null

    @Volatile
    var onPrevious: (() -> Unit)? = null

    @Volatile
    var onNext: (() -> Unit)? = null

    @Volatile
    var onSeekTo: ((Long) -> Unit)? = null

    @Volatile
    var onStop: (() -> Unit)? = null

    @Volatile
    var currentSurahTitle: String = "Qur'an Recitation"

    @Volatile
    var currentReciterName: String = ""

    @Volatile
    var currentIsPlaying: Boolean = false

    @Volatile
    var currentDurationMs: Long = 0L

    @Volatile
    var currentPositionMs: Long = 0L

    fun updateNotification(
        context: Context,
        surahTitle: String,
        reciterName: String,
        isPlaying: Boolean,
        positionMs: Long = 0L,
        durationMs: Long = 0L
    ) {
        currentSurahTitle = surahTitle
        currentReciterName = reciterName
        currentIsPlaying = isPlaying
        currentPositionMs = positionMs
        currentDurationMs = durationMs

        val intent = Intent(context.applicationContext, SurahPlaybackService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } else {
                context.applicationContext.startService(intent)
            }
        } catch (_: Exception) {
            // Gracefully ignore if OS denies background FGS start.
        }
    }

    fun stopService(context: Context) {
        currentIsPlaying = false
        try {
            context.applicationContext.stopService(
                Intent(context.applicationContext, SurahPlaybackService::class.java)
            )
        } catch (_: Exception) {
            // Safe to ignore.
        }
    }
}

/**
 * Foreground mediaPlayback service keeping full-Surah recitation (both online & offline)
 * active while the screen is off, the user switches apps, or swipes the app away from Recents.
 */
class SurahPlaybackService : Service() {

    companion object {
        private const val CHANNEL_ID = "deen_space_recitation"
        private const val NOTIFICATION_ID = 4107
    }

    private var mediaSession: MediaSession? = null
    private var artworkBitmap: Bitmap? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        artworkBitmap = runCatching {
            BitmapFactory.decodeResource(resources, R.drawable.ic_deen_space_logo)
        }.getOrNull()

        mediaSession = MediaSession(this, "DeenSpaceRecitation").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (!SurahPlaybackBridge.currentIsPlaying) {
                        SurahPlaybackBridge.onTogglePlayPause?.invoke()
                    }
                }

                override fun onPause() {
                    if (SurahPlaybackBridge.currentIsPlaying) {
                        SurahPlaybackBridge.onTogglePlayPause?.invoke()
                    }
                }

                override fun onSkipToNext() {
                    SurahPlaybackBridge.onNext?.invoke()
                }

                override fun onSkipToPrevious() {
                    SurahPlaybackBridge.onPrevious?.invoke()
                }

                override fun onSeekTo(pos: Long) {
                    SurahPlaybackBridge.currentPositionMs = pos.coerceAtLeast(0L)
                    SurahPlaybackBridge.onSeekTo?.invoke(pos.coerceAtLeast(0L))
                    updateMediaSessionState()
                }

                override fun onStop() {
                    SurahPlaybackBridge.onStop?.invoke()
                    stopForegroundAndSelf()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            SurahPlaybackBridge.ACTION_PLAY_PAUSE -> SurahPlaybackBridge.onTogglePlayPause?.invoke()
            SurahPlaybackBridge.ACTION_PREVIOUS -> SurahPlaybackBridge.onPrevious?.invoke()
            SurahPlaybackBridge.ACTION_NEXT -> SurahPlaybackBridge.onNext?.invoke()
            SurahPlaybackBridge.ACTION_STOP -> {
                SurahPlaybackBridge.onStop?.invoke()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
        }

        updateMediaSessionState()
        val notification = buildNotification()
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
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep playing & showing lock-screen media controls when the app is swiped away.
        // Only dismiss the service if playback is neither playing nor active.
        val player = SurahAudioPlayerHolder.get(applicationContext)
        if (!player.isPlaying.value && player.playingSurahNumber.value == null) {
            stopForegroundAndSelf()
        } else {
            updateMediaSessionState()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mediaSession?.let {
            it.isActive = false
            it.release()
        }
        mediaSession = null
        artworkBitmap = null
        super.onDestroy()
    }

    private fun stopForegroundAndSelf() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, SurahPlaybackBridge.currentSurahTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, SurahPlaybackBridge.currentReciterName)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "Deen Space")
            .apply {
                artworkBitmap?.let { putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) }
                if (SurahPlaybackBridge.currentDurationMs > 0L) {
                    putLong(MediaMetadata.METADATA_KEY_DURATION, SurahPlaybackBridge.currentDurationMs)
                }
            }
            .build()
        session.setMetadata(metadata)

        val stateCode = if (SurahPlaybackBridge.currentIsPlaying) {
            PlaybackState.STATE_PLAYING
        } else {
            PlaybackState.STATE_PAUSED
        }
        val playbackState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SEEK_TO or
                    PlaybackState.ACTION_STOP
            )
            .setState(
                stateCode,
                SurahPlaybackBridge.currentPositionMs.coerceAtLeast(0L),
                if (SurahPlaybackBridge.currentIsPlaying) 1f else 0f
            )
            .build()
        session.setPlaybackState(playbackState)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SurahPlaybackBridge.EXTRA_OPEN_PLAYER, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(SurahPlaybackBridge.ACTION_PREVIOUS, 1)
        val playPauseIntent = servicePendingIntent(SurahPlaybackBridge.ACTION_PLAY_PAUSE, 2)
        val nextIntent = servicePendingIntent(SurahPlaybackBridge.ACTION_NEXT, 3)
        val stopIntent = servicePendingIntent(SurahPlaybackBridge.ACTION_STOP, 4)

        val playPauseIcon = if (SurahPlaybackBridge.currentIsPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (SurahPlaybackBridge.currentIsPlaying) "Pause" else "Play"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val mediaStyle = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { token ->
            mediaStyle.setMediaSession(token)
        }

        @Suppress("DEPRECATION")
        return builder
            .setSmallIcon(R.drawable.ic_notification_quran)
            .apply {
                artworkBitmap?.let { setLargeIcon(it) }
            }
            .setContentTitle(SurahPlaybackBridge.currentSurahTitle)
            .setContentText(SurahPlaybackBridge.currentReciterName.ifBlank { "Qur'an Recitation" })
            .setContentIntent(contentPendingIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(SurahPlaybackBridge.currentIsPlaying)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setDeleteIntent(stopIntent)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    playPauseIcon,
                    playPauseLabel,
                    playPauseIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    stopIntent
                ).build()
            )
            .setStyle(mediaStyle)
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, SurahPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Qur'an Recitation",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Lock-screen and background playback controls for Surah recitation"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
