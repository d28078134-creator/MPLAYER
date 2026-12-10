package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.R
import com.google.common.collect.ImmutableList

@OptIn(UnstableApi::class)
class MediaPlaybackService : MediaSessionService() {

    companion object {
        private const val TAG = "MediaPlaybackService"
        const val CHANNEL_ID = "mplayer_playback_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP_SERVICE = "com.example.mplayer.ACTION_STOP_SERVICE"

        fun startService(context: Context) {
            try {
                val intent = Intent(context, MediaPlaybackService::class.java)
                context.startService(intent)
                Log.d(TAG, "MPLAYER: Playback service start requested")
            } catch (e: Exception) {
                Log.e(TAG, "MPLAYER: Failed to start playback service: ${e.message}", e)
            }
        }

        fun stopService(context: Context) {
            try {
                val intent = Intent(context, MediaPlaybackService::class.java).apply {
                    action = ACTION_STOP_SERVICE
                }
                context.stopService(intent)
                Log.d(TAG, "MPLAYER: Playback service stop requested")
            } catch (e: Exception) {
                Log.e(TAG, "MPLAYER: Failed to stop playback service: ${e.message}", e)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "MPLAYER: MediaPlaybackService onCreate()")
        createNotificationChannel()

        val notificationProvider = MPlayerNotificationProvider(this)
        setMediaNotificationProvider(notificationProvider)

        val playerManager = PlayerManager.getInstance(applicationContext)
        playerManager.mediaSession?.let { session ->
            if (!isSessionAdded(session)) {
                addSession(session)
                Log.d(TAG, "MPLAYER: MediaSession added in onCreate()")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            Log.d(TAG, "MPLAYER: ACTION_STOP_SERVICE received in onStartCommand")
            cleanupAndStopService()
            return START_NOT_STICKY
        }

        val playerManager = PlayerManager.getInstance(applicationContext)
        playerManager.mediaSession?.let { session ->
            if (!isSessionAdded(session)) {
                addSession(session)
                Log.d(TAG, "MPLAYER: MediaSession added in onStartCommand()")
            }
        }
        super.onStartCommand(intent, flags, startId)
        return START_NOT_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val session = PlayerManager.getInstance(applicationContext).mediaSession
        if (session != null && !isSessionAdded(session)) {
            addSession(session)
        }
        return session
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.d(TAG, "MPLAYER: onTaskRemoved invoked (app swiped from recents) - stopping audio & service")
        try {
            val playerManager = PlayerManager.getInstanceIfExists()
            playerManager?.release()
            cleanupAndStopService()
        } catch (e: Exception) {
            Log.e(TAG, "MPLAYER: Error in onTaskRemoved: ${e.message}", e)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        Log.d(TAG, "MPLAYER: MediaPlaybackService onDestroy()")
        cleanupAndStopService()
        super.onDestroy()
    }

    private fun cleanupAndStopService() {
        try {
            val playerManager = PlayerManager.getInstanceIfExists()
            playerManager?.mediaSession?.let { session ->
                if (isSessionAdded(session)) {
                    removeSession(session)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.cancel(NOTIFICATION_ID)
            stopSelf()
        } catch (e: Exception) {
            Log.e(TAG, "MPLAYER: Error in cleanupAndStopService: ${e.message}", e)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java) ?: return
            val existing = notificationManager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.playback_notification_channel_desc)
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                notificationManager.createNotificationChannel(channel)
                Log.d(TAG, "MPLAYER: Notification channel created: $CHANNEL_ID")
            }
        }
    }

    private class MPlayerNotificationProvider(
        private val context: Context
    ) : DefaultMediaNotificationProvider(
        context,
        { NOTIFICATION_ID },
        CHANNEL_ID,
        R.string.playback_notification_channel_name
    ) {
        init {
            setSmallIcon(R.drawable.ic_music_note)
        }

        override fun getMediaButtons(
            session: MediaSession,
            playerCommands: Player.Commands,
            customLayout: ImmutableList<CommandButton>,
            showWhenClosed: Boolean
        ): ImmutableList<CommandButton> {
            val buttons = ImmutableList.builder<CommandButton>()

            // 1. Previous Track button (shown in compact view)
            val prevBundle = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 0)
            }
            buttons.add(
                CommandButton.Builder(CommandButton.ICON_PREVIOUS)
                    .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .setDisplayName(context.getString(androidx.media3.session.R.string.media3_controls_seek_to_previous_description))
                    .setExtras(prevBundle)
                    .setEnabled(true)
                    .build()
            )

            // 2. Play / Pause button (shown in compact view)
            val playPauseBundle = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 1)
            }
            val isPlaying = session.player.isPlaying
            val playPauseIcon = if (isPlaying) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY
            val playPauseDesc = if (isPlaying) {
                context.getString(androidx.media3.session.R.string.media3_controls_pause_description)
            } else {
                context.getString(androidx.media3.session.R.string.media3_controls_play_description)
            }
            buttons.add(
                CommandButton.Builder(playPauseIcon)
                    .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
                    .setDisplayName(playPauseDesc)
                    .setExtras(playPauseBundle)
                    .setEnabled(true)
                    .build()
            )

            // 3. Next Track button (shown in compact view)
            val nextBundle = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 2)
            }
            buttons.add(
                CommandButton.Builder(CommandButton.ICON_NEXT)
                    .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
                    .setDisplayName(context.getString(androidx.media3.session.R.string.media3_controls_seek_to_next_description))
                    .setExtras(nextBundle)
                    .setEnabled(true)
                    .build()
            )

            // 4. Seek backward 10s (expanded notification view)
            buttons.add(
                CommandButton.Builder(CommandButton.ICON_SKIP_BACK_10)
                    .setPlayerCommand(Player.COMMAND_SEEK_BACK)
                    .setDisplayName(context.getString(androidx.media3.session.R.string.media3_controls_seek_back_description))
                    .setEnabled(true)
                    .build()
            )

            // 5. Seek forward 10s (expanded notification view)
            buttons.add(
                CommandButton.Builder(CommandButton.ICON_SKIP_FORWARD_10)
                    .setPlayerCommand(Player.COMMAND_SEEK_FORWARD)
                    .setDisplayName(context.getString(androidx.media3.session.R.string.media3_controls_seek_forward_description))
                    .setEnabled(true)
                    .build()
            )

            return buttons.build()
        }
    }
}
