package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Song
import com.example.data.spotify.auth.SpotifyAuthState
import com.example.player.MusicPlayerViewModel
import com.example.ui.components.BottomNavBar
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SelectPlaylistBottomSheet
import com.example.ui.components.SongOptionsBottomSheet
import com.example.ui.screens.AddToPlaylistScreen
import com.example.ui.screens.AddSongScreen
import com.example.ui.screens.CreatePlaylistScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LikedSongsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsTabScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.RecentHistoryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WebViewScreen
import kotlinx.coroutines.launch

@Composable
fun MainApp(
    viewModel: MusicPlayerViewModel = viewModel()
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val homeState by viewModel.homeState.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()
    val likedSongs by viewModel.likedSongs.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val allPlaylists by viewModel.allPlaylists.collectAsState()
    val pinnedPlaylists by viewModel.pinnedPlaylists.collectAsState()
    val selectedPlaylist by viewModel.selectedPlaylist.collectAsState()
    val isNowPlayingExpanded by viewModel.isNowPlayingExpanded.collectAsState()
    val isQueueOpen by viewModel.isQueueOpen.collectAsState()
    val historyFilter by viewModel.historyFilter.collectAsState()
    val libraryFilter by viewModel.libraryFilter.collectAsState()
    val addToPlaylistTarget by viewModel.addToPlaylistTarget.collectAsState()
    val streamingQuality by viewModel.streamingQuality.collectAsState()
    val equalizerPreset by viewModel.selectedEqualizerPreset.collectAsState()
    val isNormalizeEnabled by viewModel.isAudioNormalizationEnabled.collectAsState()
    val isPureBlackEnabled by viewModel.isPureAmoledEnabled.collectAsState()
    val isCrossfadeEnabled by viewModel.isCrossfadeEnabled.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userEmail by viewModel.userEmail.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val showRecentlyPlayed by viewModel.homeShowRecentlyPlayed.collectAsState()
    val showTamilHits by viewModel.homeShowTamilHits.collectAsState()
    val showMelodies by viewModel.homeShowMelodies.collectAsState()
    val showMass by viewModel.homeShowMass.collectAsState()
    val showRomantic by viewModel.homeShowRomantic.collectAsState()
    val show90s by viewModel.homeShow90s.collectAsState()
    val showPlaylists by viewModel.homeShowPlaylists.collectAsState()
    val miniPlayerEnabled by viewModel.miniPlayerEnabled.collectAsState()
    val miniPlayerArtwork by viewModel.miniPlayerArtwork.collectAsState()

    // Spotify Integration States
    val spotifyUser by viewModel.spotifyUser.collectAsState()
    val spotifyAuthState by viewModel.spotifyAuthState.collectAsState()

    // Local Device States
    val localScanState by viewModel.localScanState.collectAsState()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf("home") }
    var songForOptions by remember { mutableStateOf<Song?>(null) }
    var songForAddToPlaylist by remember { mutableStateOf<Song?>(null) }

    // Handle back button
    BackHandler(enabled = isNowPlayingExpanded || isQueueOpen || currentScreen !in listOf("home", "search", "library", "playlists", "settings", "splash", "onboarding", "auth")) {
        when {
            isQueueOpen -> viewModel.closeQueue()
            isNowPlayingExpanded -> viewModel.closeNowPlaying()
            currentScreen == "profile" -> viewModel.navigateTo("settings")
            currentScreen == "customize" -> viewModel.navigateTo("settings")
            currentScreen == "webview" -> viewModel.navigateTo(activeTab)
            currentScreen in listOf("liked_songs", "playlist_detail", "recent_history", "create_playlist", "add_to_playlist", "add_song") -> {
                viewModel.navigateTo(activeTab)
            }
            else -> viewModel.navigateTo("home")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("main_app_container")
    ) {
        when (currentScreen) {
            "splash" -> {
                SplashScreen(
                    authManager = viewModel.authManager,
                    onNavigate = { route ->
                        viewModel.navigateTo(route)
                        if (route == "home") activeTab = "home"
                    }
                )
            }
            "auth", "login" -> {
                LoginScreen(
                    authManager = viewModel.authManager,
                    onLoginSuccess = {
                        viewModel.navigateTo("home")
                        activeTab = "home"
                    }
                )
            }
            "profile" -> {
                ProfileScreen(
                    currentUser = currentUser,
                    userProfile = userProfile,
                    viewModel = viewModel,
                    onBackClick = { viewModel.navigateTo("settings") },
                    onNavigateToCustomize = { viewModel.navigateTo("customize") },
                    onNavigateToSettings = { viewModel.navigateTo("settings") },
                    onSignOut = {
                        viewModel.signOut()
                    }
                )
            }
            "customize" -> {
                CustomizeScreen(
                    viewModel = viewModel,
                    onBackClick = { viewModel.navigateTo("settings") }
                )
            }
            "onboarding" -> {
                OnboardingScreen(
                    onStartClick = {
                        viewModel.navigateTo("home")
                        activeTab = "home"
                    },
                    onSkipClick = {
                        viewModel.navigateTo("home")
                        activeTab = "home"
                    }
                )
            }
            else -> {
                // Primary Application Shell with Bottom Bar and Persistent Mini Player
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Persistent Mini Player
                            if (miniPlayerEnabled && playerState.currentSong != null && !isNowPlayingExpanded && !isQueueOpen && currentScreen != "create_playlist" && currentScreen != "add_to_playlist") {
                                MiniPlayer(
                                    playerState = playerState,
                                    onExpandClick = { viewModel.openNowPlaying() },
                                    onPlayPauseClick = { viewModel.togglePlayPause() },
                                    onLikeClick = { viewModel.toggleLikeCurrentSong() },
                                    showArtwork = miniPlayerArtwork
                                )
                            }

                            // Bottom Nav Bar
                            if (currentScreen in listOf("home", "search", "library", "playlists", "settings")) {
                                BottomNavBar(
                                    selectedTab = activeTab,
                                    onTabSelected = { tab ->
                                        activeTab = tab
                                        viewModel.navigateTo(tab)
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            "home" -> {
                                HomeScreen(
                                    playerState = playerState,
                                    homeState = homeState,
                                    allSongs = allSongs,
                                    recentlyPlayed = recentlyPlayed,
                                    allPlaylists = allPlaylists,
                                    userProfile = userProfile,
                                    currentUser = currentUser,
                                    onProfileClick = { viewModel.navigateTo("profile") },
                                    onAddSongClick = { viewModel.navigateTo("add_song") },
                                    showRecentlyPlayed = showRecentlyPlayed,
                                    showTamilHits = showTamilHits,
                                    showMelodies = showMelodies,
                                    showMass = showMass,
                                    showRomantic = showRomantic,
                                    show90s = show90s,
                                    showPlaylists = showPlaylists,
                                    onSongClick = { song, queue -> viewModel.playSong(song, queue) },
                                    onPlaylistClick = { pl -> viewModel.openPlaylist(pl) },
                                    onViewAllHistory = { viewModel.navigateTo("recent_history") },
                                    onSongMoreClick = { song -> songForOptions = song },
                                    onRefresh = { viewModel.loadHomeData() }
                                )
                            }
                            "search" -> {
                                SearchScreen(
                                    searchQuery = searchQuery,
                                    searchState = searchState,
                                    playerState = playerState,
                                    onQueryChange = { q -> viewModel.onSearchQueryChanged(q) },
                                    onSongClick = { song, queue -> viewModel.playSong(song, queue) },
                                    onSongMoreClick = { song -> songForOptions = song },
                                    onLoadMore = { viewModel.loadNextSearchPage() },
                                    onRetry = { viewModel.retrySearch() }
                                )
                            }
                            "library" -> {
                                LibraryScreen(
                                    likedSongs = likedSongs,
                                    pinnedPlaylists = pinnedPlaylists,
                                    allPlaylists = allPlaylists,
                                    selectedFilter = libraryFilter,
                                    onFilterSelected = { viewModel.setLibraryFilter(it) },
                                    onLikedSongsClick = { viewModel.navigateTo("liked_songs") },
                                    onRecentlyPlayedClick = { viewModel.navigateTo("recent_history") },
                                    onPlaylistClick = { pl -> viewModel.openPlaylist(pl) },
                                    onCreatePlaylistClick = { viewModel.navigateTo("create_playlist") },
                                    onAddSongClick = { viewModel.navigateTo("add_song") },
                                    onScanDeviceSongs = { viewModel.scanLocalDeviceSongs() },
                                    localScanState = localScanState
                                )
                            }
                            "playlists" -> {
                                PlaylistsTabScreen(
                                    allPlaylists = allPlaylists,
                                    onPlaylistClick = { pl -> viewModel.openPlaylist(pl) },
                                    onCreatePlaylistClick = { viewModel.navigateTo("create_playlist") }
                                )
                            }
                            "settings" -> {
                                SettingsScreen(
                                    streamingQuality = streamingQuality,
                                    equalizerPreset = equalizerPreset,
                                    normalizeVolume = isNormalizeEnabled,
                                    pureBlackEnabled = isPureBlackEnabled,
                                    crossfadeEnabled = isCrossfadeEnabled,
                                    userName = userName,
                                    userEmail = userEmail,
                                    isLoggedIn = currentUser != null,
                                    sleepTimerMinutesLeft = playerState.sleepTimerMinutesLeft,
                                    sleepTimerFormattedRemaining = playerState.sleepTimerFormattedRemaining,
                                    spotifyUser = spotifyUser,
                                    isSpotifyConnected = spotifyAuthState is SpotifyAuthState.Connected || spotifyUser != null,
                                    onConnectSpotify = { viewModel.connectSpotify(context) },
                                    onDisconnectSpotify = { viewModel.disconnectSpotify() },
                                    onQualityChanged = { viewModel.setStreamingQuality(it) },
                                    onEqualizerChanged = { viewModel.setEqualizerPreset(it) },
                                    onNormalizeChanged = { viewModel.setAudioNormalization(it) },
                                    onPureBlackChanged = { viewModel.setPureAmoled(it) },
                                    onCrossfadeChanged = { viewModel.setCrossfade(it) },
                                    onProfileUpdated = { name, email -> viewModel.updateUserProfile(name, email) },
                                    onOpenAuth = { viewModel.navigateTo("auth") },
                                    onSignOut = { viewModel.signOut() },
                                    onSetSleepTimer = { mins -> viewModel.setSleepTimer(mins) },
                                    onSetCustomSleepTimer = { h, m, s -> viewModel.setCustomSleepTimer(h, m, s) },
                                    onNavigateToCustomize = { viewModel.navigateTo("customize") },
                                    onNavigateToProfile = { viewModel.navigateTo("profile") },
                                    onNavigateToAddSong = { viewModel.navigateTo("add_song") },
                                    onOpenWebPage = { url, title -> viewModel.openWebView(url, title) }
                                )
                            }
                            "liked_songs" -> {
                                LikedSongsScreen(
                                    playerState = playerState,
                                    likedSongs = likedSongs,
                                    allSongs = allSongs,
                                    onBackClick = { viewModel.navigateTo(activeTab) },
                                    onSongClick = { song, queue -> viewModel.playSong(song, queue) },
                                    onPlayAllClick = {
                                        likedSongs.firstOrNull()?.let { viewModel.playSong(it, likedSongs) }
                                    },
                                    onShuffleAllClick = {
                                        if (likedSongs.isNotEmpty()) {
                                            val shuffled = likedSongs.shuffled()
                                            viewModel.playSong(shuffled.first(), shuffled)
                                        }
                                    },
                                    onSongMoreClick = { song -> songForOptions = song }
                                )
                            }
                            "playlist_detail" -> {
                                selectedPlaylist?.let { pl ->
                                    PlaylistDetailScreen(
                                        playlist = pl,
                                        playerState = playerState,
                                        onBackClick = { viewModel.navigateTo(activeTab) },
                                        onSongClick = { song -> viewModel.playSong(song, pl.songs) },
                                        onPlayAllClick = {
                                            pl.songs.firstOrNull()?.let { viewModel.playSong(it, pl.songs) }
                                        },
                                        onShuffleClick = {
                                            if (pl.songs.isNotEmpty()) {
                                                val shuffled = pl.songs.shuffled()
                                                viewModel.playSong(shuffled.first(), shuffled)
                                            }
                                        },
                                        onAddSongsClick = { viewModel.openAddToPlaylist(pl) },
                                        onSongMoreClick = { song -> songForOptions = song },
                                        onRenamePlaylist = { newName, newDesc ->
                                            viewModel.renamePlaylist(pl.id, newName, newDesc)
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Playlist renamed to $newName")
                                            }
                                        },
                                        onDeletePlaylist = {
                                            viewModel.deletePlaylist(pl.id)
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Playlist deleted")
                                            }
                                        }
                                    )
                                }
                            }
                            "create_playlist" -> {
                                CreatePlaylistScreen(
                                    allSongs = allSongs,
                                    onCancelClick = { viewModel.navigateTo(activeTab) },
                                    onCreateClick = { name, desc, cover, songIds ->
                                        val songsToUse = allSongs.filter { songIds.contains(it.id) }
                                        viewModel.createPlaylist(name, desc, cover, songs = songsToUse)
                                        viewModel.navigateTo("playlists")
                                        activeTab = "playlists"
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Playlist created")
                                        }
                                    }
                                )
                            }
                            "add_song" -> {
                                AddSongScreen(
                                    onBackClick = { viewModel.navigateTo(activeTab) },
                                    onUploadSong = { title, artist, album, audioUri, imageUri, genre, onProgress, onComplete ->
                                        viewModel.uploadSong(
                                            context = context,
                                            title = title,
                                            artist = artist,
                                            album = album,
                                            audioUri = audioUri,
                                            imageUri = imageUri,
                                            genre = genre,
                                            onProgress = onProgress,
                                            onResult = { success, err ->
                                                onComplete(success, err)
                                                if (success) {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar("Song '$title' uploaded successfully!")
                                                    }
                                                }
                                            }
                                        )
                                    }
                                )
                            }
                            "add_to_playlist" -> {
                                addToPlaylistTarget?.let { pl ->
                                    AddToPlaylistScreen(
                                        playlist = pl,
                                        allSongs = allSongs,
                                        likedSongs = likedSongs,
                                        recentlyPlayed = recentlyPlayed,
                                        onBackClick = { viewModel.navigateTo("playlist_detail") },
                                        onDoneClick = { viewModel.navigateTo("playlist_detail") },
                                        onAddSongToPlaylist = { songId -> viewModel.addSongIdToPlaylist(pl.id, songId) },
                                        onRemoveSongFromPlaylist = { songId -> viewModel.removeSongFromPlaylist(pl.id, songId) }
                                    )
                                }
                            }
                            "recent_history" -> {
                                RecentHistoryScreen(
                                    playerState = playerState,
                                    allSongs = allSongs,
                                    recentlyPlayed = recentlyPlayed,
                                    selectedFilter = historyFilter,
                                    onFilterSelected = { viewModel.setHistoryFilter(it) },
                                    onBackClick = { viewModel.navigateTo(activeTab) },
                                    onSongClick = { song -> viewModel.playSong(song, recentlyPlayed) },
                                    onSongMoreClick = { song -> songForOptions = song }
                                )
                            }
                            "webview" -> {
                                val webUrl by viewModel.webViewUrl.collectAsState()
                                val webTitle by viewModel.webViewTitle.collectAsState()
                                WebViewScreen(
                                    url = webUrl,
                                    title = webTitle,
                                    onBack = { viewModel.navigateTo(activeTab) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full Screen Now Playing Sheet Modal
        AnimatedVisibility(
            visible = isNowPlayingExpanded,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            NowPlayingScreen(
                playerState = playerState,
                onCollapseClick = { viewModel.closeNowPlaying() },
                onPlayPauseClick = { viewModel.togglePlayPause() },
                onSkipNextClick = { viewModel.playNextTrack() },
                onSkipPreviousClick = { viewModel.playPreviousTrack() },
                onSeek = { pos -> viewModel.seekTo(pos) },
                onShuffleClick = { viewModel.toggleShuffle() },
                onRepeatClick = { viewModel.toggleRepeat() },
                onLikeClick = { viewModel.toggleLikeCurrentSong() },
                onAddToPlaylistClick = {
                    viewModel.closeNowPlaying()
                    playerState.currentSong?.let { song ->
                        songForAddToPlaylist = song
                    }
                },
                onQueueClick = {
                    viewModel.closeNowPlaying()
                    viewModel.openQueue()
                },
                onDismissError = { viewModel.dismissError() },
                onSetSleepTimer = { mins -> viewModel.setSleepTimer(mins) }
            )
        }

        // Full Screen Queue Sheet Modal
        AnimatedVisibility(
            visible = isQueueOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            QueueScreen(
                playerState = playerState,
                onCloseClick = { viewModel.closeQueue() },
                onClearQueueClick = { viewModel.clearQueue() },
                onSongClick = { song -> viewModel.playQueueItem(song) },
                onRemoveSongClick = { songId -> viewModel.removeQueueItem(songId) },
                onMoveItem = { from, to -> viewModel.moveQueueItem(from, to) },
                onExpandNowPlaying = {
                    viewModel.closeQueue()
                    viewModel.openNowPlaying()
                },
                onPlayPauseClick = { viewModel.togglePlayPause() },
                onLikeClick = { viewModel.toggleLikeCurrentSong() }
            )
        }

        // Song Options Bottom Sheet
        if (songForOptions != null) {
            SongOptionsBottomSheet(
                song = songForOptions,
                onDismiss = { songForOptions = null },
                onAddToPlaylist = { song ->
                    songForAddToPlaylist = song
                },
                onPlayNext = { song ->
                    viewModel.playNext(song)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Playing next: ${song.title}")
                    }
                },
                onAddToQueue = { song ->
                    viewModel.addToQueue(song)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Added to queue: ${song.title}")
                    }
                },
                onToggleLike = { song ->
                    viewModel.toggleLikeSong(song)
                }
            )
        }

        // Select Playlist Bottom Sheet for adding song to playlist
        if (songForAddToPlaylist != null) {
            SelectPlaylistBottomSheet(
                song = songForAddToPlaylist!!,
                playlists = allPlaylists,
                onDismiss = { songForAddToPlaylist = null },
                onPlaylistSelected = { pl, song ->
                    viewModel.addSongToPlaylist(pl.id, song) { added ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                if (added) "Added to ${pl.name}" else "${song.title} is already in ${pl.name}"
                            )
                        }
                    }
                },
                onCreateNewPlaylist = { name, desc ->
                    viewModel.createPlaylist(name, desc, songs = listOf(songForAddToPlaylist!!))
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Created and added to $name")
                    }
                }
            )
        }
    }
}
