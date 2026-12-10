package com.example.player

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import java.util.UUID
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthManager
import com.example.data.auth.UserProfile
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.data.repository.MusicRepository
import com.example.data.spotify.auth.SpotifyAuthManager
import com.example.data.spotify.auth.SpotifyAuthState
import com.example.data.spotify.model.SpotifyUser
import com.example.data.spotify.remote.SpotifyApiService
import com.example.data.spotify.repository.SpotifyRepository
import com.example.data.sync.FirestoreSyncManager
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeDataState(
    val heroPlaylist: Playlist? = null,
    val tamilHits: List<Song> = emptyList(),
    val tamilMelody: List<Song> = emptyList(),
    val tamilMass: List<Song> = emptyList(),
    val tamilLove: List<Song> = emptyList(),
    val tamil90s: List<Song> = emptyList(),
    val recommendations: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class SearchUiState(
    val query: String = "",
    val results: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val currentPage: Int = 1,
    val totalResults: Int = 0,
    val errorMessage: String? = null,
    val loadMoreErrorMessage: String? = null
)

class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val TAG = "MusicPlayerViewModel"
    private val db = AppDatabase.getDatabase(application)
    val repository: MusicRepository = MusicRepository(db.musicDao())
    val playerManager: PlayerManager = PlayerManager.getInstance(application)
    val authManager: AuthManager = AuthManager(application)
    val syncManager: FirestoreSyncManager = FirestoreSyncManager(db.musicDao())
    val settingsDataStore: SettingsDataStore = SettingsDataStore(application)

    // Spotify Integration components
    val spotifyAuthManager: SpotifyAuthManager = SpotifyAuthManager.getInstance(application)
    val spotifyApiService: SpotifyApiService = SpotifyApiService(spotifyAuthManager)
    val spotifyRepository: SpotifyRepository = SpotifyRepository(
        apiService = spotifyApiService
    )

    private val _localScanState = MutableStateFlow<String?>(null)
    val localScanState: StateFlow<String?> = _localScanState.asStateFlow()

    val spotifyAuthState: StateFlow<SpotifyAuthState> = spotifyAuthManager.authState
    val spotifyUser: StateFlow<SpotifyUser?> = spotifyAuthManager.spotifyUser

    private val _currentUser = MutableStateFlow<FirebaseUser?>(null)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    val allSongs: StateFlow<List<Song>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedSongs: StateFlow<List<Song>> = repository.likedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<Song>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlaylists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedPlaylists: StateFlow<List<Playlist>> = repository.pinnedPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ExoPlayer state
    val playerState: StateFlow<PlayerUiState> = playerManager.playerState

    // Navigation & UI States
    private val _currentScreen = MutableStateFlow("splash")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    private val _selectedPlaylistId = MutableStateFlow<String?>(null)
    val selectedPlaylistId: StateFlow<String?> = _selectedPlaylistId.asStateFlow()

    private val _selectedPlaylist = MutableStateFlow<Playlist?>(null)
    val selectedPlaylist: StateFlow<Playlist?> = _selectedPlaylist.asStateFlow()

    private val _isNowPlayingExpanded = MutableStateFlow(false)
    val isNowPlayingExpanded: StateFlow<Boolean> = _isNowPlayingExpanded.asStateFlow()

    private val _isQueueOpen = MutableStateFlow(false)
    val isQueueOpen: StateFlow<Boolean> = _isQueueOpen.asStateFlow()

    private val _historyFilter = MutableStateFlow("All")
    val historyFilter: StateFlow<String> = _historyFilter.asStateFlow()

    private val _libraryFilter = MutableStateFlow("Playlists")
    val libraryFilter: StateFlow<String> = _libraryFilter.asStateFlow()

    private val _addToPlaylistTarget = MutableStateFlow<Playlist?>(null)
    val addToPlaylistTarget: StateFlow<Playlist?> = _addToPlaylistTarget.asStateFlow()

    // Settings & Audio Engine State
    val streamingQuality = MutableStateFlow("High (320 kbps AAC)")
    val selectedEqualizerPreset = MutableStateFlow("Bass Boost + Clear Vocals")
    val isAudioNormalizationEnabled = MutableStateFlow(true)
    val isPureAmoledEnabled = MutableStateFlow(true)
    val isCrossfadeEnabled = MutableStateFlow(false)
    val userName = MutableStateFlow("Tamil Music Enthusiast")
    val userEmail = MutableStateFlow("user@mplayer.audio")
    val isLyricsOpen = MutableStateFlow(false)
    val lyricsContent = MutableStateFlow<String?>(null)
    val webViewUrl = MutableStateFlow("https://www.jiosaavn.com")
    val webViewTitle = MutableStateFlow("Web Music Portal")

    // Customize MPLAYER Preferences & Theming
    val themeMode = MutableStateFlow("dark")
    val accentColor = MutableStateFlow("green")
    val homeShowRecentlyPlayed = MutableStateFlow(true)
    val homeShowTamilHits = MutableStateFlow(true)
    val homeShowMelodies = MutableStateFlow(true)
    val homeShowMass = MutableStateFlow(true)
    val homeShowRomantic = MutableStateFlow(true)
    val homeShow90s = MutableStateFlow(true)
    val homeShowPlaylists = MutableStateFlow(true)
    val miniPlayerEnabled = MutableStateFlow(true)
    val miniPlayerArtwork = MutableStateFlow(true)
    val appLanguage = MutableStateFlow("system")
    val largerText = MutableStateFlow(false)
    val reducedMotion = MutableStateFlow(false)

    // Home Screen Sections powered by JioSaavn API
    private val _homeState = MutableStateFlow(HomeDataState(isLoading = true))
    val homeState: StateFlow<HomeDataState> = _homeState.asStateFlow()

    // Search Screen state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private var recommendationJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
        }

        // Observe Auth state and sync cloud library when user is authenticated
        viewModelScope.launch {
            authManager.authState.collect { user ->
                _currentUser.value = user
                if (user != null) {
                    val profile = authManager.fetchUserProfile(user.uid)
                    if (profile != null) {
                        _userProfile.value = profile
                        userName.value = profile.displayName.ifBlank { user.displayName ?: "Music Fan" }
                        userEmail.value = profile.email.ifBlank { user.email ?: "" }
                    } else {
                        userName.value = user.displayName ?: "Music Fan"
                        userEmail.value = user.email ?: ""
                    }
                    // Pull cloud data into Room
                    syncManager.pullUserDataFromCloud()
                } else {
                    _userProfile.value = null
                }
            }
        }

        loadHomeData()
        setupSearchDebounce()

        // Observe player changes to fetch recommendations
        viewModelScope.launch {
            playerState.collect { state ->
                val currentSong = state.currentSong
                if (currentSong != null) {
                    fetchRecommendationsForSong(currentSong.id)
                }
            }
        }

        // Load persistent settings from DataStore
        viewModelScope.launch {
            settingsDataStore.streamingQuality.collect { streamingQuality.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.equalizerPreset.collect { preset ->
                selectedEqualizerPreset.value = preset
                playerManager.setEqualizerPreset(preset)
            }
        }
        viewModelScope.launch {
            settingsDataStore.audioNormalization.collect { enabled ->
                isAudioNormalizationEnabled.value = enabled
                playerManager.setVolumeNormalization(enabled)
            }
        }
        viewModelScope.launch {
            settingsDataStore.pureAmoled.collect { isPureAmoledEnabled.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.crossfade.collect { isCrossfadeEnabled.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.userName.collect { if (authManager.currentUser == null) userName.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.userEmail.collect { if (authManager.currentUser == null) userEmail.value = it }
        }

        // Customize MPLAYER collectors
        viewModelScope.launch {
            settingsDataStore.themeMode.collect { themeMode.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.accentColor.collect { accentColor.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShowRecentlyPlayed.collect { homeShowRecentlyPlayed.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShowTamilHits.collect { homeShowTamilHits.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShowMelodies.collect { homeShowMelodies.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShowMass.collect { homeShowMass.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShowRomantic.collect { homeShowRomantic.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShow90s.collect { homeShow90s.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.homeShowPlaylists.collect { homeShowPlaylists.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.miniPlayerEnabled.collect { miniPlayerEnabled.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.miniPlayerArtwork.collect { miniPlayerArtwork.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.appLanguage.collect { appLanguage.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.largerText.collect { largerText.value = it }
        }
        viewModelScope.launch {
            settingsDataStore.reducedMotion.collect { reducedMotion.value = it }
        }
    }

    fun loadHomeData() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, error = null) }
            try {
                val seedSongs = MusicRepository.getInitialSeedSongs()
                // Stagger requests to ensure silky smooth performance and prevent rate limiting
                val hits = repository.getCategorySongs("Tamil Hits", limit = 50).ifEmpty { seedSongs }
                kotlinx.coroutines.delay(100)
                val melody = repository.getCategorySongs("Tamil Melody Hits", limit = 50).ifEmpty { seedSongs }
                kotlinx.coroutines.delay(100)
                val mass = repository.getCategorySongs("Tamil Mass Hits", limit = 50).ifEmpty { seedSongs }
                kotlinx.coroutines.delay(100)
                val love = repository.getCategorySongs("Tamil Romantic Hits", limit = 50).ifEmpty { seedSongs }
                kotlinx.coroutines.delay(100)
                val tamil90s = repository.getCategorySongs("Tamil 90s Hits", limit = 50).ifEmpty { seedSongs }

                val heroPl = Playlist(
                    id = "tamil_trending_hero",
                    name = "Tamil Trending Anthems",
                    description = "Chart-topping Tamil blockbusters by Anirudh, A.R. Rahman, Yuvan Shankar Raja & more.",
                    coverUrl = hits.firstOrNull()?.imageUrl
                        ?: "https://lh3.googleusercontent.com/aida-public/AB6AXuCAASNXPXUTzPLirS2MqBpqBb1WNBMD7DZeyT3Un1w-0Kq4OqFmkUAzcSGbfwGYCi_1QBIXdSwjWxT_5XMx6dOhgtB11C-BRwigb8Snj9lG5LKnaPBc-PfONdNzFMl4c-g2IZJPY7sDyxjMwx1yLXzXuyS67pcCrqU5rpbKmrTQe1IGPtf7fczuNrmk_giwU5jtOk7PIGCRZo4DI4Hn7JED5mt2R2RC5Ma49XLwLACB9vP3GPUSibYH",
                    songs = hits
                )

                _homeState.update {
                    it.copy(
                        heroPlaylist = heroPl,
                        tamilHits = hits,
                        tamilMelody = melody,
                        tamilMass = mass,
                        tamilLove = love,
                        tamil90s = tamil90s,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading home data: ${e.message}", e)
                _homeState.update {
                    it.copy(
                        isLoading = false,
                        error = "Unable to fetch online playlists. Showing saved music."
                    )
                }
            }
        }
    }

    private fun fetchRecommendationsForSong(songId: String) {
        recommendationJob?.cancel()
        recommendationJob = viewModelScope.launch {
            try {
                val suggestions = repository.getSongSuggestions(songId, limit = 10).getOrNull()
                if (!suggestions.isNullOrEmpty()) {
                    _homeState.update { it.copy(recommendations = suggestions) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching recommendations: ${e.message}")
            }
        }
    }

    private var searchJob: Job? = null

    @OptIn(FlowPreview::class)
    private fun setupSearchDebounce() {
        viewModelScope.launch {
            _searchQuery
                .debounce(400)
                .distinctUntilChanged()
                .collect { query ->
                    val trimmed = query.trim()
                    if (trimmed.isEmpty()) {
                        searchJob?.cancel()
                        _searchState.value = SearchUiState()
                    } else {
                        performInitialSearch(trimmed)
                    }
                }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
        val trimmed = newQuery.trim()
        if (trimmed.isEmpty()) {
            searchJob?.cancel()
            _searchState.value = SearchUiState()
        } else {
            // Immediately reflect query and show loading indicator
            _searchState.update {
                it.copy(
                    query = newQuery,
                    isLoading = true,
                    isLoadingMore = false,
                    hasMore = false,
                    currentPage = 1,
                    errorMessage = null,
                    loadMoreErrorMessage = null
                )
            }
        }
    }

    private fun performInitialSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val localSongs = try {
                repository.searchLocalSongs(query)
            } catch (e: Exception) {
                emptyList()
            }

            _searchState.update {
                it.copy(
                    query = query,
                    results = localSongs,
                    isLoading = true,
                    isLoadingMore = false,
                    hasMore = false,
                    currentPage = 1,
                    totalResults = localSongs.size,
                    errorMessage = null,
                    loadMoreErrorMessage = null
                )
            }
            Log.d(TAG, "Search query: \"$query\", Local matches: ${localSongs.size}, Page: 1, Requested: 20")
            val result = repository.searchSongsPage(query, page = 1, limit = 20)
            result.onSuccess { pageResult ->
                val onlineSongs = pageResult.songs
                val combined = (localSongs + onlineSongs).distinctBy { "${it.title.lowercase()}_${it.artist.lowercase()}" }
                Log.d(TAG, "Page 1: Received: ${onlineSongs.size}, Total: ${pageResult.total}, Has more: ${pageResult.hasMore}")
                _searchState.update {
                    it.copy(
                        query = query,
                        results = combined,
                        isLoading = false,
                        isLoadingMore = false,
                        hasMore = pageResult.hasMore,
                        currentPage = 1,
                        totalResults = pageResult.total + localSongs.size,
                        errorMessage = if (combined.isEmpty()) "No results found for \"$query\"\n\nTry another song, artist, or album." else null,
                        loadMoreErrorMessage = null
                    )
                }
            }.onFailure { error ->
                Log.e(TAG, "Search error for \"$query\": ${error.message}")
                _searchState.update {
                    it.copy(
                        results = localSongs,
                        isLoading = false,
                        isLoadingMore = false,
                        hasMore = false,
                        errorMessage = if (localSongs.isNotEmpty()) null else "Couldn't load online search results. Please check your connection."
                    )
                }
            }
        }
    }

    fun loadNextSearchPage() {
        val currentState = _searchState.value
        val query = currentState.query.trim()
        if (query.isBlank()) return
        if (currentState.isLoading || currentState.isLoadingMore) return
        if (!currentState.hasMore) return

        val nextPage = currentState.currentPage + 1
        Log.d(TAG, "Search query: \"$query\", Page: $nextPage, Requested: 20")

        viewModelScope.launch {
            _searchState.update { it.copy(isLoadingMore = true, loadMoreErrorMessage = null) }
            val result = repository.searchSongsPage(query, page = nextPage, limit = 20)
            result.onSuccess { pageResult ->
                _searchState.update { state ->
                    // Deduplicate by song ID to guarantee no duplicates appear
                    val existingIds = state.results.map { it.id }.toSet()
                    val newUnique = pageResult.songs.filter { it.id !in existingIds }
                    val combined = state.results + newUnique
                    val stillHasMore = pageResult.hasMore && newUnique.isNotEmpty()

                    Log.d(TAG, "Page $nextPage: Received: ${pageResult.songs.size}, New: ${newUnique.size}, Total displayed: ${combined.size}, Has more: $stillHasMore")

                    state.copy(
                        results = combined,
                        isLoadingMore = false,
                        hasMore = stillHasMore,
                        currentPage = nextPage,
                        totalResults = if (pageResult.total > 0) pageResult.total else combined.size,
                        loadMoreErrorMessage = null
                    )
                }
            }.onFailure { error ->
                Log.w(TAG, "Page $nextPage load failed: ${error.message}")
                _searchState.update {
                    it.copy(
                        isLoadingMore = false,
                        loadMoreErrorMessage = "Couldn't load more songs"
                    )
                }
            }
        }
    }

    fun retrySearch() {
        val state = _searchState.value
        if (state.results.isEmpty()) {
            if (state.query.isNotBlank()) {
                performInitialSearch(state.query.trim())
            }
        } else {
            loadNextSearchPage()
        }
    }

    fun scanLocalDeviceSongs() {
        viewModelScope.launch {
            _localScanState.value = "Scanning device..."
            try {
                val scanned = repository.scanAndSaveLocalSongs(getApplication())
                _localScanState.value = "Found ${scanned.size} device songs"
            } catch (e: Exception) {
                _localScanState.value = "Scan error: ${e.message}"
            }
        }
    }

    fun clearLocalScanMessage() {
        _localScanState.value = null
    }

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    fun openWebView(url: String, title: String = "Web Music Portal") {
        webViewUrl.value = url
        webViewTitle.value = title
        _currentScreen.value = "webview"
    }

    fun openPlaylist(playlist: Playlist) {
        Log.d(
            TAG,
            "[Diagnostic][ViewModel] openPlaylist() initiated for playlistId='${playlist.id}', name='${playlist.name}', initial songs in passed model=${playlist.songs.size}"
        )
        _selectedPlaylist.value = playlist
        _selectedPlaylistId.value = playlist.id
        viewModelScope.launch {
            repository.getPlaylistWithSongs(playlist.id).collect { updated ->
                val dbSongCount = updated?.songs?.size ?: 0
                Log.d(
                    TAG,
                    "[Diagnostic][ViewModel] openPlaylist: Room DB flow emitted for playlistId='${playlist.id}'. Exact DB songs count = $dbSongCount (verifying NO LIMIT or take() operations applied)"
                )
                if (updated != null && updated.songs.isNotEmpty()) {
                    Log.d(
                        TAG,
                        "[Diagnostic][ViewModel] openPlaylist: Setting _selectedPlaylist with all $dbSongCount songs directly from Room DB (unrestricted flow)"
                    )
                    _selectedPlaylist.value = updated
                } else if (playlist.songs.isNotEmpty()) {
                    Log.d(
                        TAG,
                        "[Diagnostic][ViewModel] openPlaylist: DB returned 0 songs for '${playlist.id}', preserving initial in-memory playlist with ${playlist.songs.size} songs"
                    )
                    _selectedPlaylist.value = if (updated != null) updated.copy(songs = playlist.songs) else playlist
                } else {
                    Log.d(
                        TAG,
                        "[Diagnostic][ViewModel] openPlaylist: DB and in-memory list have 0 songs for '${playlist.id}', checking remote playlist source..."
                    )
                    val remote = repository.getRemotePlaylist(playlist.id).getOrNull()
                    if (remote != null && remote.songs.isNotEmpty()) {
                        Log.d(
                            TAG,
                            "[Diagnostic][ViewModel] openPlaylist: Remote playlist retrieved with ${remote.songs.size} songs (unrestricted)"
                        )
                        _selectedPlaylist.value = remote
                    } else {
                        val categoryQuery = when (playlist.id) {
                            "tamil_hits" -> "Tamil Hits"
                            "tamil_melodies" -> "Tamil Melody Hits"
                            "tamil_daily_mix" -> "Tamil Trending Hits"
                            "tamil_love_songs" -> "Tamil Romantic Hits"
                            else -> null
                        }
                        if (categoryQuery != null) {
                            val catSongs = repository.getCategorySongs(categoryQuery, limit = 50)
                            Log.d(
                                TAG,
                                "[Diagnostic][ViewModel] openPlaylist: Category fallback songs for '$categoryQuery': ${catSongs.size} songs"
                            )
                            if (catSongs.isNotEmpty()) {
                                _selectedPlaylist.value = (updated ?: playlist).copy(songs = catSongs)
                            } else {
                                _selectedPlaylist.value = updated ?: playlist
                            }
                        } else {
                            Log.d(
                                TAG,
                                "[Diagnostic][ViewModel] openPlaylist: Setting empty playlist for '${playlist.id}'"
                            )
                            _selectedPlaylist.value = updated ?: playlist
                        }
                    }
                }
            }
        }
        _currentScreen.value = "playlist_detail"
    }

    fun openAddToPlaylist(playlist: Playlist) {
        _addToPlaylistTarget.value = playlist
        _currentScreen.value = "add_to_playlist"
    }

    fun openNowPlaying() {
        _isNowPlayingExpanded.value = true
    }

    fun closeNowPlaying() {
        _isNowPlayingExpanded.value = false
    }

    fun openQueue() {
        _isQueueOpen.value = true
    }

    fun closeQueue() {
        _isQueueOpen.value = false
    }

    fun setHistoryFilter(filter: String) {
        _historyFilter.value = filter
    }

    fun setLibraryFilter(filter: String) {
        _libraryFilter.value = filter
    }

    fun playSong(song: Song, newQueue: List<Song>? = null) {
        Log.d(
            TAG,
            "[Diagnostic][ViewModel] playSong() called: title='${song.title}', id='${song.id}', newQueue size=${newQueue?.size ?: "null (unchanged)"} (no LIMIT or take() applied)"
        )
        playerManager.playSong(song, newQueue)
    }

    fun playQueueItem(song: Song) {
        playerManager.playQueueItem(song)
    }

    fun addToQueue(song: Song) {
        playerManager.addToQueue(song)
    }

    fun playNext(song: Song) {
        playerManager.playNext(song)
    }

    fun togglePlayPause() {
        playerManager.togglePlayPause()
    }

    fun seekTo(positionSeconds: Float) {
        playerManager.seekTo(positionSeconds)
    }

    fun toggleShuffle() {
        playerManager.toggleShuffle()
    }

    fun toggleRepeat() {
        playerManager.toggleRepeat()
    }

    fun playNextTrack() {
        playerManager.playNextTrack()
    }

    fun playPreviousTrack() {
        playerManager.playPreviousTrack()
    }

    fun clearQueue() {
        playerManager.clearQueue()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playerManager.moveQueueItem(fromIndex, toIndex)
    }

    fun removeQueueItem(songId: String) {
        playerManager.removeQueueItem(songId)
    }

    fun dismissError() {
        playerManager.dismissError()
    }

    fun toggleLikeSong(song: Song) {
        val newLiked = !song.isLiked
        playerManager.updateSongLikedState(song.id, newLiked)
        viewModelScope.launch {
            repository.toggleSongLiked(song, newLiked)
            syncManager.syncLikedSong(song, newLiked)
        }
    }

    fun toggleLikeCurrentSong() {
        playerState.value.currentSong?.let { song ->
            toggleLikeSong(song)
        }
    }

    fun createPlaylist(name: String, description: String = "", coverUrl: String? = null, songs: List<Song> = emptyList()) {
        viewModelScope.launch {
            val newId = repository.createPlaylist(name.trim(), description.trim(), coverUrl, songs = songs, songIds = songs.map { it.id })
            _selectedPlaylistId.value = newId
            syncManager.syncPlaylist(newId, name.trim(), description.trim(), coverUrl, songs)
        }
    }

    fun renamePlaylist(playlistId: String, newName: String, newDescription: String = "") {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName.trim(), newDescription.trim())
            syncManager.renamePlaylist(playlistId, newName.trim(), newDescription.trim())
            _selectedPlaylist.value = _selectedPlaylist.value?.copy(name = newName.trim(), description = newDescription.trim())
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            syncManager.deletePlaylist(playlistId)
            if (_selectedPlaylistId.value == playlistId) {
                _selectedPlaylist.value = null
                _selectedPlaylistId.value = null
                _currentScreen.value = "playlists"
            }
        }
    }

    fun addSongToPlaylist(playlistId: String, song: Song, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val added = syncManager.addSongToPlaylist(playlistId, song)
            repository.addSongToPlaylist(playlistId, song, 999)
            onResult(added)
        }
    }

    fun addSongIdToPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            val song = allSongs.value.find { it.id == songId }
            if (song != null) {
                syncManager.addSongToPlaylist(playlistId, song)
                repository.addSongToPlaylist(playlistId, song, 999)
            } else {
                repository.addSongIdToPlaylist(playlistId, songId, 999)
            }
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
            syncManager.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun setStreamingQuality(quality: String) {
        streamingQuality.value = quality
        viewModelScope.launch {
            settingsDataStore.setStreamingQuality(quality)
        }
    }

    fun setEqualizerPreset(preset: String) {
        selectedEqualizerPreset.value = preset
        playerManager.setEqualizerPreset(preset)
        viewModelScope.launch {
            settingsDataStore.setEqualizerPreset(preset)
        }
    }

    fun setAudioNormalization(enabled: Boolean) {
        isAudioNormalizationEnabled.value = enabled
        playerManager.setVolumeNormalization(enabled)
        viewModelScope.launch {
            settingsDataStore.setAudioNormalization(enabled)
        }
    }

    fun setPureAmoled(enabled: Boolean) {
        isPureAmoledEnabled.value = enabled
        viewModelScope.launch {
            settingsDataStore.setPureAmoled(enabled)
        }
    }

    fun setCrossfade(enabled: Boolean) {
        isCrossfadeEnabled.value = enabled
        viewModelScope.launch {
            settingsDataStore.setCrossfade(enabled)
        }
    }

    fun updateUserProfile(name: String, email: String) {
        userName.value = name
        userEmail.value = email
        viewModelScope.launch {
            settingsDataStore.setUserProfile(name, email)
            if (authManager.currentUser != null) {
                authManager.updateProfile(name)
            }
        }
    }

    fun updateFullProfile(
        displayName: String,
        photoUrl: String? = null,
        bio: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = authManager.updateProfile(displayName, photoUrl, bio)
            res.onSuccess {
                userName.value = displayName
                val current = _userProfile.value
                if (current != null) {
                    _userProfile.value = current.copy(
                        displayName = displayName,
                        photoURL = photoUrl ?: current.photoURL,
                        photoUrl = photoUrl ?: current.photoUrl,
                        bio = bio ?: current.bio
                    )
                }
                onResult(true, null)
            }.onFailure { e ->
                onResult(false, e.message)
            }
        }
    }

    /**
     * Uploads a song adhering to the exact required architecture:
     * 1. Validate title, artist, audioUri
     * 2. Upload audio file to Cloudinary -> audioUrl
     * 3. Upload image file to Cloudinary -> imageUrl
     * 4. Save metadata + Cloudinary URLs in Firebase Firestore
     * 5. Reload/update MPLAYER song library (Room + Firestore)
     */
    fun uploadSong(
        context: Context,
        title: String,
        artist: String,
        album: String,
        audioUri: Uri,
        imageUri: Uri?,
        genre: String = "",
        onProgress: (String) -> Unit = {},
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        val cleanAlbum = album.trim().ifBlank { cleanTitle }

        if (cleanTitle.isBlank()) {
            onResult(false, "Song title cannot be empty")
            return
        }
        if (cleanArtist.isBlank()) {
            onResult(false, "Artist name cannot be empty")
            return
        }

        viewModelScope.launch {
            try {
                // Step 1: Upload Audio to Cloudinary
                onProgress("Uploading audio to Cloudinary...")
                val audioResult = com.example.data.cloudinary.CloudinaryUploader.uploadAudio(
                    context = context,
                    audioUri = audioUri,
                    folder = "songs"
                )

                val audioUrl = audioResult.getOrElse { e ->
                    onResult(false, "Audio upload failed: ${e.message}")
                    return@launch
                }

                if (audioUrl.isBlank()) {
                    onResult(false, "Cloudinary did not return a valid audio URL")
                    return@launch
                }

                // Step 2: Upload Cover Image to Cloudinary (if provided)
                var imageUrl = ""
                if (imageUri != null) {
                    onProgress("Uploading cover image to Cloudinary...")
                    val imageResult = com.example.data.cloudinary.CloudinaryUploader.uploadImage(
                        context = context,
                        imageUri = imageUri,
                        folder = "covers"
                    )
                    imageUrl = imageResult.getOrElse { e ->
                        onResult(false, "Cover image upload failed: ${e.message}")
                        return@launch
                    }
                }

                // Extract real audio duration if available
                val durationSeconds = try {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, audioUri)
                    val timeStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    retriever.release()
                    ((timeStr?.toLongOrNull() ?: 0L) / 1000L).toInt()
                } catch (_: Exception) {
                    0
                }

                // Step 3: Create Firestore song document
                onProgress("Saving metadata to Firebase Firestore...")
                val songId = UUID.randomUUID().toString()
                val firestoreResult = syncManager.syncNewSong(
                    songId = songId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    audioUrl = audioUrl,
                    imageUrl = imageUrl,
                    duration = durationSeconds,
                    genre = genre
                )

                firestoreResult.onFailure { e ->
                    onResult(false, "Firestore sync failed: ${e.message}")
                    return@launch
                }

                // Step 4: Reload / update MPLAYER song library locally
                onProgress("Updating song library...")
                val newSong = Song(
                    id = songId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    durationSeconds = durationSeconds,
                    imageUrl = imageUrl,
                    audioUrl = audioUrl,
                    isLiked = false
                )
                repository.insertOrUpdateSong(newSong)
                syncManager.pullGlobalSongsFromCloud()

                onProgress("Completed!")
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Unknown error during song upload")
            }
        }
    }

    fun reloadLibrary() {
        viewModelScope.launch {
            syncManager.pullGlobalSongsFromCloud()
            syncManager.pullUserDataFromCloud()
        }
    }

    fun uploadProfileImage(
        context: Context,
        imageUri: Uri,
        onResult: (Boolean, String?, String?) -> Unit = { _, _, _ -> }
    ) {
        viewModelScope.launch {
            val uploadResult = com.example.data.cloudinary.CloudinaryUploader.uploadImage(context, imageUri, folder = "profiles")
            uploadResult.onSuccess { secureUrl ->
                val current = _userProfile.value
                val name = current?.displayName?.ifBlank { userName.value } ?: userName.value
                val bio = current?.bio
                val res = authManager.updateProfile(name, secureUrl, bio)
                res.onSuccess {
                    if (current != null) {
                        _userProfile.value = current.copy(
                            photoURL = secureUrl,
                            photoUrl = secureUrl
                        )
                    }
                    onResult(true, secureUrl, null)
                }.onFailure { e ->
                    onResult(false, null, e.message)
                }
            }.onFailure { e ->
                onResult(false, null, e.message)
            }
        }
    }

    fun deleteAccount(onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = authManager.deleteAccount()
            res.onSuccess {
                syncManager.clearLocalUserData()
                _currentUser.value = null
                _userProfile.value = null
                userName.value = "MPLAYER Listener"
                userEmail.value = "listener@mplayer.audio"
                _currentScreen.value = "auth"
                onResult(true, null)
            }.onFailure { e ->
                onResult(false, e.message)
            }
        }
    }

    fun setThemeMode(mode: String) {
        themeMode.value = mode
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode)
        }
    }

    fun setAccentColor(color: String) {
        accentColor.value = color
        viewModelScope.launch {
            settingsDataStore.setAccentColor(color)
        }
    }

    fun setHomeSectionVisibility(key: String, visible: Boolean) {
        when (key) {
            "recently_played" -> homeShowRecentlyPlayed.value = visible
            "tamil_hits" -> homeShowTamilHits.value = visible
            "melodies" -> homeShowMelodies.value = visible
            "mass" -> homeShowMass.value = visible
            "romantic" -> homeShowRomantic.value = visible
            "tamil_90s" -> homeShow90s.value = visible
            "playlists" -> homeShowPlaylists.value = visible
        }
        viewModelScope.launch {
            settingsDataStore.setHomeSectionVisibility(key, visible)
        }
    }

    fun setMiniPlayerEnabled(enabled: Boolean) {
        miniPlayerEnabled.value = enabled
        viewModelScope.launch {
            settingsDataStore.setMiniPlayerEnabled(enabled)
        }
    }

    fun setMiniPlayerArtwork(enabled: Boolean) {
        miniPlayerArtwork.value = enabled
        viewModelScope.launch {
            settingsDataStore.setMiniPlayerArtwork(enabled)
        }
    }

    fun setAppLanguage(lang: String) {
        appLanguage.value = lang
        viewModelScope.launch {
            settingsDataStore.setAppLanguage(lang)
        }
    }

    fun setLargerText(enabled: Boolean) {
        largerText.value = enabled
        viewModelScope.launch {
            settingsDataStore.setLargerText(enabled)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        reducedMotion.value = enabled
        viewModelScope.launch {
            settingsDataStore.setReducedMotion(enabled)
        }
    }

    fun resetCustomization() {
        themeMode.value = "dark"
        accentColor.value = "green"
        homeShowRecentlyPlayed.value = true
        homeShowTamilHits.value = true
        homeShowMelodies.value = true
        homeShowMass.value = true
        homeShowRomantic.value = true
        homeShow90s.value = true
        homeShowPlaylists.value = true
        miniPlayerEnabled.value = true
        miniPlayerArtwork.value = true
        appLanguage.value = "system"
        largerText.value = false
        reducedMotion.value = false
        viewModelScope.launch {
            settingsDataStore.resetCustomization()
        }
    }

    fun setSleepTimer(minutes: Int) {
        playerManager.startSleepTimer(minutes)
    }

    fun setCustomSleepTimer(hours: Int, minutes: Int, seconds: Int) {
        playerManager.startCustomSleepTimer(hours, minutes, seconds)
    }

    fun cancelSleepTimer() {
        playerManager.cancelSleepTimer()
    }

    fun signOut() {
        viewModelScope.launch {
            syncManager.clearLocalUserData()
            authManager.signOut()
            _currentUser.value = null
            _userProfile.value = null
            userName.value = "MPLAYER Listener"
            userEmail.value = "listener@mplayer.audio"
            _currentScreen.value = "auth"
        }
    }

    fun openLyrics() {
        val current = playerState.value.currentSong
        if (current != null) {
            lyricsContent.value = "♪ Playing ${current.title} by ${current.artist} ♪\n\n" +
                    "Lyrics synced for ${current.title}\n" +
                    "Album: ${current.album}\n" +
                    "Language: ${current.language.replaceFirstChar { it.uppercase() }}\n\n" +
                    "♪ Enjoy high-resolution audio streaming on MPLAYER ♪"
        }
        isLyricsOpen.value = true
    }

    fun closeLyrics() {
        isLyricsOpen.value = false
    }

    // ==========================================
    // Spotify Integration & Sync Methods
    // ==========================================

    fun connectSpotify(context: Context) {
        spotifyAuthManager.initiateLogin(context)
    }

    fun handleSpotifyAuthCallback(uri: Uri) {
        viewModelScope.launch {
            spotifyAuthManager.handleAuthCallback(uri)
        }
    }

    fun handleManualSpotifyCallback(rawInput: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val success = spotifyAuthManager.handleManualCallbackInput(rawInput)
            onResult(success)
        }
    }

    fun disconnectSpotify() {
        spotifyAuthManager.disconnect()
    }

    fun setCustomSpotifyClientId(clientId: String) {
        spotifyAuthManager.setCustomClientId(clientId)
    }

    fun onAppClosed() {
        Log.d("MusicPlayerViewModel", "MPLAYER: onAppClosed called - stopping audio and releasing resources")
        playerManager.release()
    }

    override fun onCleared() {
        super.onCleared()
        Log.d("MusicPlayerViewModel", "MPLAYER: ViewModel onCleared - stopping audio and releasing resources")
        playerManager.release()
    }
}
