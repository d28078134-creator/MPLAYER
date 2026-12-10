package com.example.player

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionResult
import androidx.media3.session.SimpleBitmapLoader
import coil.imageLoader
import coil.request.ImageRequest
import com.example.MainActivity
import com.example.data.local.AppDatabase
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.repository.MusicRepository
import com.example.data.sync.FirestoreSyncManager
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ResolvedQueue(
    val mediaItems: List<MediaItem>,
    val songs: List<Song>,
    val selectedIndex: Int
)

data class PlayerUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val currentPositionSeconds: Float = 0f,
    val durationSeconds: Float = 0f,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val queue: List<Song> = emptyList(),
    val isBuffering: Boolean = false,
    val errorMessage: String? = null,
    val isCastConnected: Boolean = false,
    val sleepTimerMinutesLeft: Int? = null,
    val sleepTimerTargetTime: Long? = null,
    val sleepAtEndOfSong: Boolean = false,
    val sleepTimerFormattedRemaining: String? = null
) {
    val progress: Float
        get() = if (durationSeconds > 0f) (currentPositionSeconds / durationSeconds).coerceIn(0f, 1f) else 0f

    val formattedCurrentTime: String
        get() {
            val totalSec = currentPositionSeconds.toInt()
            val m = totalSec / 60
            val s = totalSec % 60
            return "%d:%02d".format(m, s)
        }

    val formattedDurationTime: String
        get() {
            val totalSec = durationSeconds.toInt()
            val m = totalSec / 60
            val s = totalSec % 60
            return "%d:%02d".format(m, s)
        }
}

@OptIn(UnstableApi::class)
class PlayerManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val TAG = "PlayerManager"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val repository: MusicRepository
    private val syncManager: FirestoreSyncManager
    val audioEffectsManager: AudioEffectsManager = AudioEffectsManager()

    val exoPlayer: ExoPlayer
    var mediaSession: MediaSession? = null
        private set

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    // Native queue and lifecycle tracking
    private var isReleased = false
    private var currentQueueSongs: List<Song> = emptyList()
    private val failedMediaIds = mutableSetOf<String>()
    private val refreshedMediaIds = mutableSetOf<String>()
    private var queueResolutionJob: Job? = null
    private var prefetchJob: Job? = null

    private var tickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var currentEqualizerPreset = "Bass Boost + Clear Vocals"
    private var isVolumeNormalizationEnabled = true

    init {
        val db = AppDatabase.getDatabase(appContext)
        repository = MusicRepository(db.musicDao())
        syncManager = FirestoreSyncManager(db.musicDao())

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(appContext)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(10000L)
            .setSeekForwardIncrementMs(10000L)
            .build()

        ensureMediaSession()
        setupPlayerListener()
        startPositionTicker()
    }

    private fun ensureMediaSession() {
        if (mediaSession != null) return
        try {
            val sessionIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                appContext,
                0,
                sessionIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val sessionCallback = object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val connectionResult = super.onConnect(session, controller)
                    val availableSessionCommands = connectionResult.availableSessionCommands
                    val availablePlayerCommands = connectionResult.availablePlayerCommands.buildUpon()
                        .add(Player.COMMAND_PLAY_PAUSE)
                        .add(Player.COMMAND_SEEK_TO_NEXT)
                        .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                        .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                        .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                        .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                        .add(Player.COMMAND_SEEK_BACK)
                        .add(Player.COMMAND_SEEK_FORWARD)
                        .add(Player.COMMAND_STOP)
                        .build()
                    return MediaSession.ConnectionResult.accept(
                        availableSessionCommands,
                        availablePlayerCommands
                    )
                }

                override fun onPlayerCommandRequest(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    playerCommand: Int
                ): Int {
                    Log.d(TAG, "MPLAYER MediaSession: onPlayerCommandRequest command=$playerCommand")
                    when (playerCommand) {
                        Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> {
                            playNextTrack()
                            return SessionResult.RESULT_SUCCESS
                        }
                        Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> {
                            playPreviousTrack()
                            return SessionResult.RESULT_SUCCESS
                        }
                        Player.COMMAND_PLAY_PAUSE -> {
                            togglePlayPause()
                            return SessionResult.RESULT_SUCCESS
                        }
                        Player.COMMAND_STOP -> {
                            stopAndClearPlayback()
                            return SessionResult.RESULT_SUCCESS
                        }
                        Player.COMMAND_SEEK_BACK -> {
                            exoPlayer.seekBack()
                            return SessionResult.RESULT_SUCCESS
                        }
                        Player.COMMAND_SEEK_FORWARD -> {
                            exoPlayer.seekForward()
                            return SessionResult.RESULT_SUCCESS
                        }
                    }
                    return super.onPlayerCommandRequest(session, controller, playerCommand)
                }

                override fun onMediaButtonEvent(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    intent: Intent
                ): Boolean {
                    val keyEvent: KeyEvent? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN) {
                        when (keyEvent.keyCode) {
                            KeyEvent.KEYCODE_MEDIA_NEXT,
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                                playNextTrack()
                                return true
                            }
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                                playPreviousTrack()
                                return true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                if (!exoPlayer.isPlaying) togglePlayPause()
                                return true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                if (exoPlayer.isPlaying) togglePlayPause()
                                return true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                            KeyEvent.KEYCODE_HEADSETHOOK -> {
                                togglePlayPause()
                                return true
                            }
                        }
                    }
                    return super.onMediaButtonEvent(session, controller, intent)
                }
            }

            val bitmapLoader = CacheBitmapLoader(SimpleBitmapLoader())

            mediaSession = MediaSession.Builder(appContext, exoPlayer)
                .setId("MPLAYER_MediaSession")
                .setSessionActivity(pendingIntent)
                .setCallback(sessionCallback)
                .setBitmapLoader(bitmapLoader)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing MediaSession: ${e.message}", e)
        }
    }

    private fun setupPlayerListener() {
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        Log.d(TAG, "MPLAYER: STATE_BUFFERING")
                        _playerState.update { it.copy(isBuffering = true) }
                    }
                    Player.STATE_READY -> {
                        val dur = (exoPlayer.duration.coerceAtLeast(0L) / 1000L).toFloat()
                        Log.d(TAG, "MPLAYER: STATE_READY dur=$dur isPlaying=${exoPlayer.isPlaying}")
                        _playerState.update {
                            it.copy(
                                isBuffering = false,
                                durationSeconds = if (dur > 0f) dur else it.currentSong?.durationSeconds?.toFloat() ?: 0f,
                                isPlaying = exoPlayer.isPlaying
                            )
                        }
                        // Attach hardware audio effects to ExoPlayer audio session
                        val audioSessionId = exoPlayer.audioSessionId
                        if (audioSessionId > 0) {
                            audioEffectsManager.attachToAudioSession(audioSessionId)
                            audioEffectsManager.applyPreset(currentEqualizerPreset)
                            audioEffectsManager.setVolumeNormalization(isVolumeNormalizationEnabled)
                        }
                    }
                    Player.STATE_ENDED -> {
                        Log.d(TAG, "MPLAYER: STATE_ENDED (Queue finished)")
                        _playerState.update { it.copy(isBuffering = false, isPlaying = false) }
                        handleQueueFinished()
                    }
                    Player.STATE_IDLE -> {
                        Log.d(TAG, "MPLAYER: STATE_IDLE")
                        _playerState.update { it.copy(isBuffering = false) }
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                Log.d(TAG, "MPLAYER: onIsPlayingChanged: $isPlaying")
                _playerState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    MediaPlaybackService.startService(appContext)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // If Sleep Timer was set for "End of current song", stop playback when song ends/transitions
                val currentState = _playerState.value
                if (currentState.sleepAtEndOfSong && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    Log.d(TAG, "MPLAYER: Sleep Timer - End of current song reached. Stopping playback.")
                    cancelSleepTimer()
                    exoPlayer.pause()
                    _playerState.update { it.copy(isPlaying = false) }
                    return
                }

                val index = exoPlayer.currentMediaItemIndex
                val mediaId = mediaItem?.mediaId
                val song = if (mediaId != null) {
                    currentQueueSongs.find { it.id == mediaId } ?: currentQueueSongs.getOrNull(index)
                } else {
                    currentQueueSongs.getOrNull(index)
                }

                Log.d(TAG, "MPLAYER: onMediaItemTransition: index=$index reason=$reason song=${song?.title ?: mediaId}")

                if (song != null) {
                    _playerState.update {
                        it.copy(
                            currentSong = song,
                            currentPositionSeconds = 0f,
                            durationSeconds = if (song.durationSeconds > 0) song.durationSeconds.toFloat() else it.durationSeconds,
                            isBuffering = false,
                            isPlaying = exoPlayer.isPlaying,
                            errorMessage = null
                        )
                    }

                    if (song.imageUrl.isNotBlank()) {
                        loadArtworkAsync(song, index)
                    }

                    scope.launch(Dispatchers.IO) {
                        repository.recordSongPlayed(song)
                        syncManager.syncHistorySong(song)
                    }

                    // Proactively resolve URL if currently pending/unresolved
                    val currentUri = mediaItem?.localConfiguration?.uri?.toString()
                    if (song.getBestPlayableUrl().isNullOrBlank() || currentUri?.contains("pending") == true) {
                        scope.launch {
                            refreshCurrentUrl(index, song)
                        }
                    }

                    startPrefetchingUpcomingTracks(index)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val index = exoPlayer.currentMediaItemIndex
                val failedSong = currentQueueSongs.getOrNull(index)
                val mediaId = exoPlayer.currentMediaItem?.mediaId ?: failedSong?.id

                Log.e(
                    TAG,
                    "MPLAYER: onPlayerError index=$index song=${failedSong?.title} code=${error.errorCodeName}: ${error.message}",
                    error
                )

                if (mediaId != null) {
                    failedMediaIds.add(mediaId)
                }

                // Try URL refresh once for this track if not yet refreshed
                if (failedSong != null && mediaId != null && mediaId !in refreshedMediaIds) {
                    scope.launch {
                        val refreshed = refreshCurrentUrl(index, failedSong)
                        if (!refreshed) {
                            handleFailedQueueItem(index)
                        }
                    }
                } else {
                    handleFailedQueueItem(index)
                }
            }
        })
    }

    private fun handleQueueFinished() {
        val state = _playerState.value
        if (state.sleepAtEndOfSong) {
            Log.d(TAG, "MPLAYER: Sleep Timer - End of current song reached at queue end. Stopping playback.")
            cancelSleepTimer()
            _playerState.update { it.copy(isPlaying = false, currentPositionSeconds = 0f) }
            return
        }
        if (state.repeatMode == RepeatMode.OFF) {
            state.currentSong?.let { song ->
                scope.launch {
                    try {
                        val suggestions = repository.getSongSuggestions(song.id, limit = 10).getOrNull()
                        if (!suggestions.isNullOrEmpty()) {
                            Log.d(TAG, "MPLAYER: Queue completed. Auto-playing recommendations for ${song.title}")
                            playSong(suggestions.first(), suggestions)
                        } else {
                            _playerState.update { it.copy(isPlaying = false, currentPositionSeconds = 0f) }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "MPLAYER: Error fetching queue suggestions: ${e.message}")
                        _playerState.update { it.copy(isPlaying = false, currentPositionSeconds = 0f) }
                    }
                }
            } ?: _playerState.update { it.copy(isPlaying = false, currentPositionSeconds = 0f) }
        }
    }

    private fun handleFailedQueueItem(index: Int) {
        if (index < 0) return

        val failedSong = currentQueueSongs.getOrNull(index)
        Log.w(TAG, "MPLAYER: Skipping failed queue item at index=$index (${failedSong?.title})")

        _playerState.update {
            it.copy(
                errorMessage = "Skipped unavailable track: ${failedSong?.title ?: "Track"}"
            )
        }

        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
            exoPlayer.play()
        } else if (exoPlayer.repeatMode == Player.REPEAT_MODE_ALL && exoPlayer.mediaItemCount > 0) {
            exoPlayer.seekTo(0, 0L)
            exoPlayer.play()
        } else {
            Log.d(TAG, "MPLAYER: Queue exhausted, no more playable queue items")
            _playerState.update { it.copy(isPlaying = false) }
        }
    }

    private suspend fun refreshCurrentUrl(index: Int, song: Song): Boolean {
        val mediaId = song.id
        if (mediaId in refreshedMediaIds) return false
        refreshedMediaIds.add(mediaId)

        Log.d(TAG, "MPLAYER: Attempting URL refresh for ${song.title}")
        return try {
            val playableSong = repository.resolvePlayableSong(song)
            val newUrl = playableSong.getBestPlayableUrl()
            if (newUrl.isNullOrBlank()) {
                Log.w(TAG, "MPLAYER: URL refresh failed, no new URL for ${song.title}")
                false
            } else {
                val updatedItem = buildMediaItem(playableSong, newUrl)
                withContext(Dispatchers.Main) {
                    if (index in 0 until exoPlayer.mediaItemCount) {
                        exoPlayer.replaceMediaItem(index, updatedItem)
                        if (index < currentQueueSongs.size) {
                            val updatedList = currentQueueSongs.toMutableList()
                            updatedList[index] = playableSong
                            currentQueueSongs = updatedList
                        }
                        if (exoPlayer.currentMediaItemIndex == index) {
                            exoPlayer.seekTo(index, 0L)
                            exoPlayer.prepare()
                            exoPlayer.play()
                        }
                        Log.d(TAG, "MPLAYER: URL refreshed and retried successfully: ${song.title}")
                        true
                    } else {
                        false
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "MPLAYER: URL refresh exception for ${song.title}: ${e.message}", e)
            false
        }
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(500)
                if (exoPlayer.isPlaying) {
                    val currentPos = (exoPlayer.currentPosition / 1000f)
                    val dur = (exoPlayer.duration / 1000f)
                    _playerState.update {
                        it.copy(
                            currentPositionSeconds = currentPos,
                            durationSeconds = if (dur > 0f) dur else it.durationSeconds
                        )
                    }
                }
            }
        }
    }

    /**
     * Builds a single MediaItem with high-quality metadata for notification and lock screen controls.
     */
    private fun buildMediaItem(song: Song, url: String): MediaItem {
        val fallbackArtworkBytes = if (song.imageUrl.isBlank()) createFallbackArtwork() else null
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setIsPlayable(true)

        if (song.imageUrl.isNotBlank()) {
            metadataBuilder.setArtworkUri(Uri.parse(song.imageUrl))
        } else if (fallbackArtworkBytes != null) {
            metadataBuilder.setArtworkData(fallbackArtworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }

        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(Uri.parse(url))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    /**
     * Resolves all songs in sourceSongs off the main thread with individual error isolation.
     * Prevents a single failing track from breaking queue playback.
     */
    private suspend fun resolveQueue(
        sourceSongs: List<Song>,
        selectedSongId: String?
    ): ResolvedQueue = withContext(Dispatchers.IO) {
        if (sourceSongs.isEmpty()) {
            return@withContext ResolvedQueue(emptyList(), emptyList(), 0)
        }

        // Resolve all songs concurrently with individual error isolation
        val resolvedResults = coroutineScope {
            sourceSongs.map { song ->
                async(Dispatchers.IO) {
                    try {
                        val playableSong = repository.resolvePlayableSong(song)
                        val audioUrl = playableSong.getBestPlayableUrl()
                        if (!audioUrl.isNullOrBlank()) {
                            val uri = Uri.parse(audioUrl)
                            val scheme = uri.scheme?.lowercase()
                            if (uri.isAbsolute && (scheme == "http" || scheme == "https" || scheme == "content" || scheme == "file" || scheme == "android.resource")) {
                                val mediaItem = buildMediaItem(playableSong, audioUrl)
                                Pair(playableSong, mediaItem)
                            } else if (audioUrl.startsWith("/")) {
                                val localUri = "file://$audioUrl"
                                val mediaItem = buildMediaItem(playableSong, localUri)
                                Pair(playableSong, mediaItem)
                            } else {
                                Log.w(TAG, "MPLAYER: Invalid URL scheme for ${song.title}: $audioUrl")
                                null
                            }
                        } else {
                            Log.w(TAG, "MPLAYER: No playable audio URL for ${song.title}")
                            null
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "MPLAYER: Error resolving song ${song.title}: ${e.message}")
                        null
                    }
                }
            }.awaitAll()
        }

        val playableSongs = mutableListOf<Song>()
        val mediaItems = mutableListOf<MediaItem>()
        var selectedIndex = 0

        for (pair in resolvedResults) {
            if (pair != null) {
                val (song, item) = pair
                if (selectedSongId != null && song.id == selectedSongId) {
                    selectedIndex = mediaItems.size
                }
                playableSongs.add(song)
                mediaItems.add(item)
                Log.d(TAG, "MPLAYER: Added to resolved queue: ${song.title}")
            }
        }

        if (selectedIndex !in mediaItems.indices) {
            selectedIndex = 0
        }

        ResolvedQueue(
            mediaItems = mediaItems,
            songs = playableSongs,
            selectedIndex = selectedIndex
        )
    }

    /**
     * Native Media3 queue playback. Sets the real playlist into ExoPlayer.
     */
    private fun playResolvedQueue(queue: ResolvedQueue) {
        if (queue.mediaItems.isEmpty()) return

        ensureMediaSession()
        failedMediaIds.clear()
        refreshedMediaIds.clear()

        currentQueueSongs = queue.songs
        exoPlayer.setMediaItems(queue.mediaItems, queue.selectedIndex, 0L)
        exoPlayer.prepare()
        exoPlayer.play()

        // Ensure playback foreground service is active
        MediaPlaybackService.startService(appContext)

        val current = queue.songs.getOrNull(queue.selectedIndex)
        _playerState.update {
            it.copy(
                currentSong = current,
                queue = queue.songs,
                isPlaying = true,
                currentPositionSeconds = 0f,
                durationSeconds = (current?.durationSeconds ?: 0).toFloat(),
                isBuffering = false,
                errorMessage = null
            )
        }

        if (current != null) {
            if (current.imageUrl.isNotBlank()) {
                loadArtworkAsync(current, queue.selectedIndex)
            }
            scope.launch(Dispatchers.IO) {
                repository.recordSongPlayed(current)
                syncManager.syncHistorySong(current)
            }
        }

        Log.d(TAG, "MPLAYER: Loaded queue of ${queue.mediaItems.size} songs, playing index ${queue.selectedIndex} (${current?.title})")
    }

    /**
     * Proactively prefetch upcoming tracks ahead in the playlist
     * so continuous playback, next skips, and shuffle never experience playback stalls.
     */
    private fun startPrefetchingUpcomingTracks(fromIndex: Int) {
        prefetchJob?.cancel()
        prefetchJob = scope.launch(Dispatchers.IO) {
            val queue = currentQueueSongs
            if (queue.isEmpty()) return@launch

            for (idx in queue.indices) {
                if (!isActive) break
                val song = queue.getOrNull(idx) ?: continue
                if (song.getBestPlayableUrl().isNullOrBlank()) {
                    try {
                        val resolved = repository.resolvePlayableSong(song)
                        val newUrl = resolved.getBestPlayableUrl()
                        if (!newUrl.isNullOrBlank()) {
                            withContext(Dispatchers.Main) {
                                if (idx in 0 until exoPlayer.mediaItemCount && idx < currentQueueSongs.size) {
                                    val currentList = currentQueueSongs.toMutableList()
                                    currentList[idx] = resolved
                                    currentQueueSongs = currentList
                                    exoPlayer.replaceMediaItem(idx, buildMediaItem(resolved, newUrl))
                                    Log.d(TAG, "MPLAYER: Prefetched track at [$idx]: ${song.title}")
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "MPLAYER: Error prefetching track ${song.title}: ${e.message}")
                    }
                    delay(100)
                }
            }
        }
    }

    /**
     * Direct queue navigation: plays a song that is already part of the queue without clearing the queue.
     */
    fun playQueueItem(song: Song) {
        val existingIndex = currentQueueSongs.indexOfFirst { it.id == song.id }
        if (existingIndex in 0 until exoPlayer.mediaItemCount) {
            Log.d(TAG, "MPLAYER: playQueueItem seeking to index $existingIndex: ${song.title}")
            ensureMediaSession()
            exoPlayer.seekTo(existingIndex, 0L)
            exoPlayer.prepare()
            exoPlayer.play()
            MediaPlaybackService.startService(appContext)
            _playerState.update {
                it.copy(
                    currentSong = currentQueueSongs[existingIndex],
                    isPlaying = true,
                    isBuffering = false,
                    errorMessage = null
                )
            }
        } else {
            playSong(song, currentQueueSongs)
        }
    }

    /**
     * Adds a song to the end of the current play queue without disrupting current playback.
     */
    fun addToQueue(song: Song) {
        scope.launch {
            val resolved = if (song.getBestPlayableUrl() != null) song else repository.resolvePlayableSong(song)
            withContext(Dispatchers.Main) {
                val currentList = currentQueueSongs.toMutableList()
                currentList.add(resolved)
                currentQueueSongs = currentList
                _playerState.update { it.copy(queue = currentList) }
                val playableUrl = resolved.getBestPlayableUrl()
                if (!playableUrl.isNullOrBlank()) {
                    exoPlayer.addMediaItem(buildMediaItem(resolved, playableUrl))
                    Log.d(TAG, "MPLAYER: Added to queue: ${resolved.title}. Total queue: ${currentList.size}")
                }
            }
        }
    }

    /**
     * Inserts a song immediately next after the current playing track.
     */
    fun playNext(song: Song) {
        scope.launch {
            val resolved = if (song.getBestPlayableUrl() != null) song else repository.resolvePlayableSong(song)
            withContext(Dispatchers.Main) {
                val currentIndex = exoPlayer.currentMediaItemIndex
                val targetIndex = (currentIndex + 1).coerceAtMost(currentQueueSongs.size)
                val currentList = currentQueueSongs.toMutableList()
                currentList.add(targetIndex, resolved)
                currentQueueSongs = currentList
                _playerState.update { it.copy(queue = currentList) }
                val playableUrl = resolved.getBestPlayableUrl()
                if (!playableUrl.isNullOrBlank()) {
                    val exoTargetIndex = (currentIndex + 1).coerceAtMost(exoPlayer.mediaItemCount)
                    exoPlayer.addMediaItem(exoTargetIndex, buildMediaItem(resolved, playableUrl))
                    Log.d(TAG, "MPLAYER: Inserted to play next at $targetIndex: ${resolved.title}")
                }
            }
        }
    }

    /**
     * Centralized playback method for all screens (Home, Search, Playlist, Liked, History, etc.)
     * Full playlist support: all songs (10, 50, 100, 500, 1000+) are kept in the queue and loaded into ExoPlayer.
     */
    fun playSong(song: Song, newQueue: List<Song>? = null) {
        queueResolutionJob?.cancel()
        prefetchJob?.cancel()

        if (tickerJob?.isActive != true) {
            startPositionTicker()
        }

        // Fast-path: Check if the current ExoPlayer instance already has this exact queue loaded
        if (newQueue == null || (newQueue.size == currentQueueSongs.size && newQueue.map { it.id } == currentQueueSongs.map { it.id })) {
            val existingIndex = currentQueueSongs.indexOfFirst { it.id == song.id }
            if (existingIndex in 0 until exoPlayer.mediaItemCount) {
                Log.d(TAG, "MPLAYER: Song already in loaded queue, seeking to index $existingIndex: ${song.title}")
                ensureMediaSession()
                exoPlayer.seekTo(existingIndex, 0L)
                exoPlayer.prepare()
                exoPlayer.play()
                MediaPlaybackService.startService(appContext)
                _playerState.update {
                    it.copy(
                        currentSong = song,
                        isPlaying = true,
                        isBuffering = false,
                        errorMessage = null
                    )
                }
                return
            }
        }

        // New playback context: Preserve the ENTIRE playlist without artificial truncation
        val sourceList = (newQueue ?: if (currentQueueSongs.isNotEmpty()) currentQueueSongs else listOf(song)).ifEmpty { listOf(song) }
        val fullSourceList = if (sourceList.any { it.id == song.id }) {
            sourceList
        } else {
            listOf(song) + sourceList
        }

        val selectedIndex = fullSourceList.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        currentQueueSongs = fullSourceList
        _playerState.update {
            it.copy(
                isBuffering = true,
                errorMessage = null,
                currentSong = song,
                queue = fullSourceList
            )
        }

        queueResolutionJob = scope.launch {
            try {
                // 1. Prioritize resolving the selected song immediately for near-zero startup latency
                val resolvedTargetSong = if (song.getBestPlayableUrl() != null) {
                    song
                } else {
                    withContext(Dispatchers.IO) {
                        repository.resolvePlayableSong(song)
                    }
                }

                val targetUrl = resolvedTargetSong.getBestPlayableUrl()
                if (targetUrl.isNullOrBlank()) {
                    Log.w(TAG, "MPLAYER: No playable audio stream could be found for ${song.title}")
                    _playerState.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "No playable audio stream available for \"${song.title}\"."
                        )
                    }
                    return@launch
                }

                // 2. Prepare queue and pre-resolve immediate surrounding tracks
                val updatedQueueList = fullSourceList.toMutableList()
                updatedQueueList[selectedIndex] = resolvedTargetSong

                val pendingIndices = updatedQueueList.indices.filter {
                    it != selectedIndex && updatedQueueList[it].getBestPlayableUrl().isNullOrBlank()
                }
                if (pendingIndices.isNotEmpty()) {
                    coroutineScope {
                        pendingIndices.take(10).map { idx ->
                            async(Dispatchers.IO) {
                                try {
                                    val res = repository.resolvePlayableSong(updatedQueueList[idx])
                                    if (!res.getBestPlayableUrl().isNullOrBlank()) {
                                        updatedQueueList[idx] = res
                                    }
                                } catch (e: Exception) {
                                    Log.w(TAG, "MPLAYER: Pre-resolve error for ${updatedQueueList[idx].title}")
                                }
                            }
                        }.awaitAll()
                    }
                }

                // 3. Build 1-to-1 MediaItems for EVERY song in the entire playlist
                val mediaItems = ArrayList<MediaItem>(updatedQueueList.size)
                for (i in updatedQueueList.indices) {
                    val itemSong = updatedQueueList[i]
                    val url = itemSong.getBestPlayableUrl()
                    val mediaUrl = if (!url.isNullOrBlank()) {
                        url
                    } else {
                        // Safe placeholder URL: uses valid targetUrl until prefetched, avoiding DNS crash
                        targetUrl
                    }
                    mediaItems.add(buildMediaItem(itemSong, mediaUrl))
                }

                withContext(Dispatchers.Main) {
                    ensureMediaSession()
                    failedMediaIds.clear()
                    refreshedMediaIds.clear()

                    currentQueueSongs = updatedQueueList

                    exoPlayer.setMediaItems(mediaItems, selectedIndex, 0L)
                    exoPlayer.prepare()
                    exoPlayer.play()

                    MediaPlaybackService.startService(appContext)

                    _playerState.update {
                        it.copy(
                            currentSong = resolvedTargetSong,
                            queue = updatedQueueList,
                            isPlaying = true,
                            currentPositionSeconds = 0f,
                            durationSeconds = if (resolvedTargetSong.durationSeconds > 0) resolvedTargetSong.durationSeconds.toFloat() else 0f,
                            isBuffering = false,
                            errorMessage = null
                        )
                    }

                    if (resolvedTargetSong.imageUrl.isNotBlank()) {
                        loadArtworkAsync(resolvedTargetSong, selectedIndex)
                    }

                    scope.launch(Dispatchers.IO) {
                        repository.recordSongPlayed(resolvedTargetSong)
                        syncManager.syncHistorySong(resolvedTargetSong)
                    }

                    Log.d(TAG, "MPLAYER: Successfully loaded full playlist of ${mediaItems.size} songs into ExoPlayer at index $selectedIndex (${resolvedTargetSong.title})")

                    // 4. Start background prefetcher for all upcoming tracks
                    startPrefetchingUpcomingTracks(selectedIndex)
                }
            } catch (e: Exception) {
                Log.e(TAG, "MPLAYER: playSong error: ${e.message}", e)
                _playerState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Playback error: ${e.localizedMessage ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    private fun loadArtworkAsync(song: Song, targetIndex: Int) {
        scope.launch(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(appContext)
                    .data(song.imageUrl)
                    .allowHardware(false)
                    .build()
                val result = appContext.imageLoader.execute(request)
                val drawable = result.drawable
                if (drawable is BitmapDrawable) {
                    val bitmap = drawable.bitmap
                    val stream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.PNG, 90, stream)
                    val artworkBytes = stream.toByteArray()
                    withContext(Dispatchers.Main) {
                        if (targetIndex in 0 until exoPlayer.mediaItemCount &&
                            exoPlayer.getMediaItemAt(targetIndex).mediaId == song.id) {
                            val currentItem = exoPlayer.getMediaItemAt(targetIndex)
                            val updatedMetadata = currentItem.mediaMetadata.buildUpon()
                                .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                                .build()
                            val updatedItem = currentItem.buildUpon()
                                .setMediaMetadata(updatedMetadata)
                                .build()
                            exoPlayer.replaceMediaItem(targetIndex, updatedItem)
                            Log.d(TAG, "MPLAYER: Direct artwork bytes loaded for notification index=$targetIndex")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "MPLAYER: Artwork load async error: ${e.message}")
            }
        }
    }

    private fun createFallbackArtwork(): ByteArray? {
        return try {
            val size = 512
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.parseColor("#121212")
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

            paint.color = android.graphics.Color.parseColor("#1DB954")
            paint.alpha = 70
            canvas.drawCircle(size / 2f, size / 2f, size * 0.35f, paint)

            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, stream)
            bitmap.recycle()
            stream.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            _playerState.update { it.copy(isPlaying = false) }
        } else {
            val song = _playerState.value.currentSong
            if (exoPlayer.playbackState == Player.STATE_IDLE && song != null) {
                playSong(song, currentQueueSongs.ifEmpty { listOf(song) })
            } else {
                ensureMediaSession()
                MediaPlaybackService.startService(appContext)
                exoPlayer.play()
                _playerState.update { it.copy(isPlaying = true) }
            }
        }
    }

    fun seekTo(positionSeconds: Float) {
        val positionMs = (positionSeconds * 1000).toLong()
        exoPlayer.seekTo(positionMs)
        _playerState.update { it.copy(currentPositionSeconds = positionSeconds) }
    }

    fun toggleShuffle() {
        val newShuffle = !_playerState.value.isShuffle
        exoPlayer.shuffleModeEnabled = newShuffle
        _playerState.update { it.copy(isShuffle = newShuffle) }
        Log.d(TAG, "MPLAYER: Shuffle toggled to $newShuffle")
    }

    fun toggleRepeat() {
        val next = when (_playerState.value.repeatMode) {
            RepeatMode.OFF -> {
                exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
                RepeatMode.ALL
            }
            RepeatMode.ALL -> {
                exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
                RepeatMode.ONE
            }
            RepeatMode.ONE -> {
                exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
                RepeatMode.OFF
            }
        }
        _playerState.update { it.copy(repeatMode = next) }
        Log.d(TAG, "MPLAYER: Repeat mode toggled to $next")
    }

    fun playNextTrack() {
        if (exoPlayer.mediaItemCount == 0) return
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
            exoPlayer.play()
            Log.d(TAG, "MPLAYER: seekToNextMediaItem() executed")
        } else if (exoPlayer.repeatMode == Player.REPEAT_MODE_ALL && exoPlayer.mediaItemCount > 0) {
            exoPlayer.seekTo(0, 0L)
            exoPlayer.play()
            Log.d(TAG, "MPLAYER: Repeat ALL loop to start executed")
        } else {
            // Last track reached in REPEAT_MODE_OFF
            val current = _playerState.value.currentSong
            if (current != null) {
                scope.launch {
                    val suggestions = repository.getSongSuggestions(current.id, limit = 10).getOrNull()
                    if (!suggestions.isNullOrEmpty()) {
                        playSong(suggestions.first(), suggestions)
                    } else {
                        _playerState.update { it.copy(isPlaying = false, currentPositionSeconds = 0f) }
                    }
                }
            } else {
                _playerState.update { it.copy(isPlaying = false, currentPositionSeconds = 0f) }
            }
        }
    }

    fun playPreviousTrack() {
        if (exoPlayer.mediaItemCount == 0) return
        // If played more than 3 seconds, seek to beginning of current track
        if (exoPlayer.currentPosition > 3000L) {
            exoPlayer.seekTo(0L)
            return
        }
        if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
            exoPlayer.play()
            Log.d(TAG, "MPLAYER: seekToPreviousMediaItem() executed")
        } else if (exoPlayer.repeatMode == Player.REPEAT_MODE_ALL && exoPlayer.mediaItemCount > 0) {
            exoPlayer.seekTo(exoPlayer.mediaItemCount - 1, 0L)
            exoPlayer.play()
            Log.d(TAG, "MPLAYER: Repeat ALL seek to end executed")
        } else {
            exoPlayer.seekTo(0L)
        }
    }

    fun clearQueue() {
        val currentIndex = exoPlayer.currentMediaItemIndex
        val currentSong = currentQueueSongs.getOrNull(currentIndex)
        if (currentSong != null && exoPlayer.mediaItemCount > 0) {
            currentQueueSongs = listOf(currentSong)
            _playerState.update { it.copy(queue = listOf(currentSong)) }
            try {
                val count = exoPlayer.mediaItemCount
                for (i in count - 1 downTo 0) {
                    if (i != currentIndex) {
                        exoPlayer.removeMediaItem(i)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error clearing ExoPlayer queue items: ${e.message}")
            }
        } else {
            currentQueueSongs = emptyList()
            _playerState.update { it.copy(queue = emptyList()) }
            exoPlayer.clearMediaItems()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex in currentQueueSongs.indices && toIndex in currentQueueSongs.indices) {
            val currentList = currentQueueSongs.toMutableList()
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            currentQueueSongs = currentList
            _playerState.update { it.copy(queue = currentList) }
            try {
                if (fromIndex in 0 until exoPlayer.mediaItemCount && toIndex in 0 until exoPlayer.mediaItemCount) {
                    exoPlayer.moveMediaItem(fromIndex, toIndex)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error moving ExoPlayer media item: ${e.message}")
            }
        }
    }

    fun removeQueueItem(songId: String) {
        val index = currentQueueSongs.indexOfFirst { it.id == songId }
        if (index >= 0) {
            val currentList = currentQueueSongs.toMutableList()
            currentList.removeAt(index)
            currentQueueSongs = currentList
            _playerState.update { it.copy(queue = currentList) }
            try {
                if (index in 0 until exoPlayer.mediaItemCount) {
                    exoPlayer.removeMediaItem(index)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error removing ExoPlayer media item: ${e.message}")
            }
        }
    }

    fun dismissError() {
        _playerState.update { it.copy(errorMessage = null) }
    }

    fun setEqualizerPreset(presetName: String) {
        currentEqualizerPreset = presetName
        audioEffectsManager.applyPreset(presetName)
    }

    fun setVolumeNormalization(enabled: Boolean) {
        isVolumeNormalizationEnabled = enabled
        audioEffectsManager.setVolumeNormalization(enabled)
    }

    private fun formatRemainingTime(remainingMs: Long): String {
        val totalSeconds = (remainingMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun startSleepTimer(minutes: Int) {
        if (minutes == -1) {
            // End of current song mode
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            _playerState.update {
                it.copy(
                    sleepTimerMinutesLeft = -1,
                    sleepTimerTargetTime = null,
                    sleepAtEndOfSong = true,
                    sleepTimerFormattedRemaining = "End of current song"
                )
            }
            Log.d(TAG, "MPLAYER: Sleep Timer activated: End of current song")
            return
        }

        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }

        startCustomSleepTimer(hours = 0, minutes = minutes, seconds = 0)
    }

    fun startCustomSleepTimer(hours: Int, minutes: Int, seconds: Int) {
        sleepTimerJob?.cancel()
        val durationMs = (hours * 3600L + minutes * 60L + seconds) * 1000L
        if (durationMs <= 0L) {
            cancelSleepTimer()
            return
        }

        val targetTimestamp = System.currentTimeMillis() + durationMs
        val initialCeilMinutes = ((durationMs + 59999L) / 60000L).toInt().coerceAtLeast(1)

        _playerState.update {
            it.copy(
                sleepTimerMinutesLeft = initialCeilMinutes,
                sleepTimerTargetTime = targetTimestamp,
                sleepAtEndOfSong = false,
                sleepTimerFormattedRemaining = formatRemainingTime(durationMs)
            )
        }
        Log.d(TAG, "MPLAYER: Sleep Timer activated: ${hours}h ${minutes}m ${seconds}s (totalMs=$durationMs, target=$targetTimestamp)")

        sleepTimerJob = scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val remainingMs = targetTimestamp - now
                if (remainingMs <= 0L) {
                    Log.d(TAG, "MPLAYER: Sleep Timer target reached. Stopping playback.")
                    cancelSleepTimer()
                    if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                        _playerState.update { it.copy(isPlaying = false) }
                    }
                    break
                }

                val remainingMins = ((remainingMs + 59999L) / 60000L).toInt().coerceAtLeast(1)
                val formatted = formatRemainingTime(remainingMs)
                _playerState.update {
                    it.copy(
                        sleepTimerMinutesLeft = remainingMins,
                        sleepTimerFormattedRemaining = formatted
                    )
                }

                // Sleep for up to 500ms for smooth, accurate countdown display
                val sleepInterval = remainingMs.coerceAtMost(500L)
                delay(sleepInterval)
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _playerState.update {
            it.copy(
                sleepTimerMinutesLeft = null,
                sleepTimerTargetTime = null,
                sleepAtEndOfSong = false,
                sleepTimerFormattedRemaining = null
            )
        }
        Log.d(TAG, "MPLAYER: Sleep Timer cancelled/cleared")
    }

    fun updateSongLikedState(songId: String, isLiked: Boolean) {
        _playerState.update { state ->
            val updatedCurrent = if (state.currentSong?.id == songId) {
                state.currentSong.copy(isLiked = isLiked)
            } else {
                state.currentSong
            }
            val updatedQueue = state.queue.map {
                if (it.id == songId) it.copy(isLiked = isLiked) else it
            }
            state.copy(currentSong = updatedCurrent, queue = updatedQueue)
        }
    }

    /**
     * Completely stops playback, clears audio media items, releases session & effects,
     * stops foreground service and resets player UI state when the app is explicitly closed/terminated.
     */
    fun stopAndClearPlayback() {
        try {
            Log.d(TAG, "MPLAYER: stopAndClearPlayback() requested upon app termination")
            queueResolutionJob?.cancel()
            queueResolutionJob = null
            tickerJob?.cancel()
            tickerJob = null
            sleepTimerJob?.cancel()
            sleepTimerJob = null

            if (!isReleased) {
                exoPlayer.playWhenReady = false
                if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                }
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
            }
            currentQueueSongs = emptyList()
            failedMediaIds.clear()
            refreshedMediaIds.clear()

            audioEffectsManager.release()

            mediaSession?.let { session ->
                try {
                    session.release()
                } catch (e: Exception) {
                    Log.e(TAG, "Error releasing mediaSession: ${e.message}", e)
                }
            }
            mediaSession = null

            try {
                val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                notificationManager?.cancel(MediaPlaybackService.NOTIFICATION_ID)
            } catch (e: Exception) {
                Log.w(TAG, "Error canceling notification in stopAndClearPlayback: ${e.message}")
            }

            MediaPlaybackService.stopService(appContext)

            _playerState.update {
                it.copy(
                    currentSong = null,
                    isPlaying = false,
                    currentPositionSeconds = 0f,
                    durationSeconds = 0f,
                    isBuffering = false,
                    errorMessage = null,
                    sleepTimerMinutesLeft = null,
                    sleepTimerTargetTime = null,
                    sleepAtEndOfSong = false,
                    sleepTimerFormattedRemaining = null,
                    queue = emptyList()
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in stopAndClearPlayback: ${e.message}", e)
        }
    }

    fun release() {
        synchronized(this) {
            if (isReleased) return
            isReleased = true
        }
        stopAndClearPlayback()
        try {
            exoPlayer.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing ExoPlayer: ${e.message}", e)
        } finally {
            synchronized(PlayerManager::class.java) {
                if (instance === this) {
                    instance = null
                }
            }
        }
    }

    companion object {
        @Volatile
        private var instance: PlayerManager? = null

        fun getInstance(context: Context): PlayerManager {
            return instance ?: synchronized(this) {
                instance ?: PlayerManager(context.applicationContext).also { instance = it }
            }
        }

        fun getInstanceIfExists(): PlayerManager? = instance
    }
}
