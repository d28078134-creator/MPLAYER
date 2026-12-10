package com.example.data.repository

import android.util.Log
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.SongEntity
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.data.model.toSong
import com.example.data.remote.ApiClient
import com.example.data.remote.JioSaavnApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class SearchResultPage(
    val songs: List<Song>,
    val total: Int,
    val page: Int,
    val hasMore: Boolean
)

data class HomeSectionsData(
    val heroPlaylist: Playlist? = null,
    val tamilHits: List<Song> = emptyList(),
    val tamilMelody: List<Song> = emptyList(),
    val tamilMass: List<Song> = emptyList(),
    val tamilLove: List<Song> = emptyList(),
    val tamil90s: List<Song> = emptyList(),
    val recommendations: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MusicRepository(
    private val musicDao: MusicDao,
    private val apiService: JioSaavnApiService = ApiClient.apiService
) {
    private val TAG = "MusicRepository"

    val allSongs: Flow<List<Song>> = musicDao.getAllSongs().map { list -> list.map { it.toDomain() } }
    val likedSongs: Flow<List<Song>> = musicDao.getLikedSongs().map { list -> list.map { it.toDomain() } }
    val recentlyPlayed: Flow<List<Song>> = musicDao.getRecentlyPlayedSongs().map { list -> list.map { it.toDomain() } }

    val allPlaylists: Flow<List<Playlist>> = musicDao.getAllPlaylists().map { entities ->
        entities.map { entity ->
            Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                coverUrl = entity.coverUrl,
                createdTimestamp = entity.createdTimestamp,
                isPinned = entity.isPinned,
                isSpotifyImported = entity.isSpotifyImported,
                spotifyPlaylistId = entity.spotifyPlaylistId,
                spotifySnapshotId = entity.spotifySnapshotId,
                lastSyncedAt = entity.lastSyncedAt
            )
        }
    }

    val pinnedPlaylists: Flow<List<Playlist>> = musicDao.getPinnedPlaylists().map { entities ->
        entities.map { entity ->
            Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                coverUrl = entity.coverUrl,
                createdTimestamp = entity.createdTimestamp,
                isPinned = entity.isPinned,
                isSpotifyImported = entity.isSpotifyImported,
                spotifyPlaylistId = entity.spotifyPlaylistId,
                spotifySnapshotId = entity.spotifySnapshotId,
                lastSyncedAt = entity.lastSyncedAt
            )
        }
    }

    // In-memory caches for fast, snappy performance
    private val songDetailsCache = ConcurrentHashMap<String, Song>()
    private val categoryCache = ConcurrentHashMap<String, List<Song>>()
    private val searchCache = ConcurrentHashMap<String, List<Song>>()
    private val searchPageCache = ConcurrentHashMap<String, SearchResultPage>()
    private val suggestionsCache = ConcurrentHashMap<String, List<Song>>()

    fun getPlaylistWithSongs(playlistId: String): Flow<Playlist?> {
        Log.d(TAG, "[Diagnostic][Repository] getPlaylistWithSongs requested for playlistId='$playlistId'")
        if (playlistId == "liked-songs") {
            return musicDao.getLikedSongs().map { entities ->
                val songs = entities.map { it.toDomain() }
                Log.d(
                    TAG,
                    "[Diagnostic][Repository] Liked Songs query from Room DB: retrieved exact ${songs.size} songs directly (no LIMIT or take() applied)"
                )
                Playlist(
                    id = "liked-songs",
                    name = "Liked Songs",
                    description = "Your favorite tracks",
                    coverUrl = songs.firstOrNull()?.imageUrl,
                    createdTimestamp = 0L,
                    isPinned = true,
                    songs = songs
                )
            }
        }
        val playlistFlow = musicDao.getAllPlaylists().map { list ->
            val found = list.find { it.id == playlistId }
            Log.d(
                TAG,
                "[Diagnostic][Repository] getAllPlaylists emitted ${list.size} total playlists. Match for '$playlistId': ${found?.name ?: "NOT FOUND"}"
            )
            found
        }
        val songsFlow = musicDao.getSongsForPlaylist(playlistId).map { list ->
            val songs = list.map { it.toDomain() }
            Log.d(
                TAG,
                "[Diagnostic][Repository] getSongsForPlaylist query completed for playlistId='$playlistId': retrieved exact ${songs.size} songs from Room DB (no LIMIT or take() applied). Song IDs: ${songs.map { it.id }}"
            )
            songs
        }

        return combine(playlistFlow, songsFlow) { entity, songs ->
            Log.d(
                TAG,
                "[Diagnostic][Repository] combine emitted for playlistId='$playlistId' ('${entity?.name}'): entityExists=${entity != null}, exact DB songs count = ${songs.size} (full data stream, unrestricted)"
            )
            entity?.let {
                Playlist(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    coverUrl = it.coverUrl,
                    createdTimestamp = it.createdTimestamp,
                    isPinned = it.isPinned,
                    songs = songs,
                    isSpotifyImported = it.isSpotifyImported,
                    spotifyPlaylistId = it.spotifyPlaylistId,
                    spotifySnapshotId = it.spotifySnapshotId,
                    lastSyncedAt = it.lastSyncedAt
                )
            }
        }
    }

    suspend fun toggleSongLiked(song: Song, isLiked: Boolean) = withContext(Dispatchers.IO) {
        musicDao.setSongLiked(SongEntity.fromDomain(song), isLiked)
    }

    suspend fun recordSongPlayed(song: Song) = withContext(Dispatchers.IO) {
        musicDao.recordPlayedSong(SongEntity.fromDomain(song))
    }

    suspend fun insertOrUpdateSong(song: Song) = withContext(Dispatchers.IO) {
        musicDao.insertSong(SongEntity.fromDomain(song))
    }

    suspend fun scanAndSaveLocalSongs(context: android.content.Context): List<Song> = withContext(Dispatchers.IO) {
        val localSongs = com.example.data.local.LocalMediaScanner.scanDeviceSongs(context)
        if (localSongs.isNotEmpty()) {
            musicDao.upsertSongsPreservingUserData(localSongs.map { SongEntity.fromDomain(it) })
        }
        localSongs
    }

    suspend fun searchLocalSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isBlank()) return@withContext emptyList()
        val allEntities = musicDao.getAllSongs().firstOrNull() ?: emptyList()
        allEntities.map { it.toDomain() }.filter { song ->
            song.title.lowercase().contains(q) ||
            song.artist.lowercase().contains(q) ||
            song.album.lowercase().contains(q)
        }
    }

    suspend fun createPlaylist(name: String, description: String, coverUrl: String?, songs: List<Song> = emptyList(), songIds: List<String> = emptyList()): String = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val allSongsToInsert = songs.ifEmpty {
            songIds.mapNotNull { musicDao.getSongById(it)?.toDomain() }
        }
        val cover = coverUrl ?: allSongsToInsert.firstOrNull()?.imageUrl
        val entity = PlaylistEntity(
            id = id,
            name = name,
            description = description,
            coverUrl = cover,
            createdTimestamp = System.currentTimeMillis(),
            isPinned = false
        )
        musicDao.insertPlaylist(entity)
        if (allSongsToInsert.isNotEmpty()) {
            musicDao.insertSongs(allSongsToInsert.map { SongEntity.fromDomain(it) })
            val refs = allSongsToInsert.mapIndexed { index, song ->
                PlaylistSongCrossRef(playlistId = id, songId = song.id, orderIndex = index)
            }
            musicDao.insertPlaylistSongs(refs)
            Log.d(TAG, "[Diagnostic][Repository] createPlaylist '$name' (id=$id): saved ${allSongsToInsert.size} songs and cross-references into Room DB")
        } else if (songIds.isNotEmpty()) {
            val refs = songIds.mapIndexed { index, songId ->
                PlaylistSongCrossRef(playlistId = id, songId = songId, orderIndex = index)
            }
            musicDao.insertPlaylistSongs(refs)
            Log.d(TAG, "[Diagnostic][Repository] createPlaylist '$name' (id=$id): saved ${songIds.size} song IDs cross-references into Room DB")
        }
        id
    }

    suspend fun addSongToPlaylist(playlistId: String, song: Song, orderIndex: Int = 999) = withContext(Dispatchers.IO) {
        // Crucial fix: always ensure SongEntity is persisted in songs table so INNER JOIN works
        musicDao.insertSong(SongEntity.fromDomain(song))
        musicDao.insertPlaylistSongs(
            listOf(PlaylistSongCrossRef(playlistId = playlistId, songId = song.id, orderIndex = orderIndex))
        )
        Log.d(TAG, "[Diagnostic][Repository] addSongToPlaylist: persisted song '${song.title}' (id=${song.id}) to playlistId='$playlistId' at orderIndex=$orderIndex")
    }

    suspend fun addSongIdToPlaylist(playlistId: String, songId: String, orderIndex: Int = 999) = withContext(Dispatchers.IO) {
        val existing = musicDao.getSongById(songId)
        if (existing == null) {
            // Try resolving song details before adding
            getSongDetails(songId).getOrNull()?.let {
                musicDao.insertSong(SongEntity.fromDomain(it))
            }
        }
        musicDao.insertPlaylistSongs(
            listOf(PlaylistSongCrossRef(playlistId = playlistId, songId = songId, orderIndex = orderIndex))
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) = withContext(Dispatchers.IO) {
        musicDao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun renamePlaylist(playlistId: String, newName: String, newDescription: String = "") = withContext(Dispatchers.IO) {
        musicDao.updatePlaylist(playlistId, newName, newDescription)
    }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        musicDao.deletePlaylist(playlistId)
        musicDao.deleteSongsForPlaylist(playlistId)
    }

    /**
     * Search songs with pagination via JioSaavn API: /api/search/songs?query={query}&page={page}&limit={limit}
     */
    suspend fun searchSongsPage(query: String, page: Int = 1, limit: Int = 20): Result<SearchResultPage> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.success(SearchResultPage(emptyList(), total = 0, page = page, hasMore = false))
        }
        val safePage = if (page < 1) 1 else page
        val cacheKey = "${trimmed.lowercase()}-$safePage-$limit"
        searchPageCache[cacheKey]?.let { return@withContext Result.success(it) }

        try {
            Log.d(TAG, "Fetching search page $safePage for \"$trimmed\" with limit $limit")
            val response = apiService.searchSongs(query = trimmed, page = safePage, limit = limit)
            if (response.success && response.data?.results != null) {
                val songs = response.data.results.map { it.toSong() }.distinctBy { it.id }
                songs.forEach { songDetailsCache[it.id] = it }
                val total = response.data.total ?: 0
                val hasMore = if (total > 0) {
                    (safePage * limit) < total && songs.isNotEmpty()
                } else {
                    songs.size >= limit
                }
                val pageResult = SearchResultPage(
                    songs = songs,
                    total = if (total > 0) total else songs.size,
                    page = safePage,
                    hasMore = hasMore
                )
                searchPageCache[cacheKey] = pageResult
                searchCache[cacheKey] = songs
                Log.d(TAG, "Search page $safePage success: ${songs.size} songs, total=$total, hasMore=$hasMore")
                Result.success(pageResult)
            } else {
                // Fallback to global search if search/songs returns empty on page 1
                if (safePage == 1) {
                    val globalResp = apiService.globalSearch(query = trimmed)
                    val globalSongs = globalResp.data?.songs?.results?.map { it.toSong() }?.distinctBy { it.id } ?: emptyList()
                    if (globalSongs.isNotEmpty()) {
                        globalSongs.forEach { songDetailsCache[it.id] = it }
                        val pageResult = SearchResultPage(
                            songs = globalSongs,
                            total = globalSongs.size,
                            page = 1,
                            hasMore = false
                        )
                        searchPageCache[cacheKey] = pageResult
                        searchCache[cacheKey] = globalSongs
                        Result.success(pageResult)
                    } else {
                        Result.success(SearchResultPage(emptyList(), total = 0, page = 1, hasMore = false))
                    }
                } else {
                    Result.success(SearchResultPage(emptyList(), total = 0, page = safePage, hasMore = false))
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "searchSongsPage query \"$trimmed\" page $safePage failed (${e.message})")
            if (safePage == 1) {
                // Provide local seed matches if available to guarantee zero user interruption
                val matches = getInitialSeedSongs().filter {
                    it.title.contains(trimmed, ignoreCase = true) || it.artist.contains(trimmed, ignoreCase = true)
                }.distinctBy { it.id }
                if (matches.isNotEmpty()) {
                    val pageResult = SearchResultPage(
                        songs = matches,
                        total = matches.size,
                        page = 1,
                        hasMore = false
                    )
                    Result.success(pageResult)
                } else {
                    Result.failure(e)
                }
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Backward-compatible search helper returning just the list of songs
     */
    suspend fun searchSongs(query: String, page: Int = 1, limit: Int = 20): Result<List<Song>> =
        searchSongsPage(query, page, limit).map { it.songs }

    /**
     * Global search: /api/search?query={query}
     */
    suspend fun globalSearch(query: String): Result<List<Song>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.globalSearch(query)
            if (response.success && response.data?.songs?.results != null) {
                val songs = response.data.songs.results.map { it.toSong() }
                Result.success(songs)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Log.e(TAG, "globalSearch error: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Retrieve song details by ID: /api/songs/{id}
     */
    suspend fun getSongDetails(songId: String): Result<Song> = withContext(Dispatchers.IO) {
        songDetailsCache[songId]?.let {
            if (it.getBestPlayableUrl() != null) return@withContext Result.success(it)
        }

        try {
            val response = apiService.getSongById(songId)
            val dto = response.data?.firstOrNull()
            if (response.success && dto != null) {
                val song = dto.toSong()
                songDetailsCache[song.id] = song
                // Update local db if already present
                val local = musicDao.getSongById(song.id)
                if (local != null) {
                    musicDao.insertSong(SongEntity.fromDomain(song.copy(isLiked = local.isLiked, lastPlayedTimestamp = local.lastPlayedTimestamp)))
                }
                Result.success(song)
            } else {
                Result.failure(Exception("Song details not found for ID: $songId"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getSongDetails error: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Retrieve song suggestions: /api/songs/{id}/suggestions?limit={limit}
     */
    suspend fun getSongSuggestions(songId: String, limit: Int = 15): Result<List<Song>> = withContext(Dispatchers.IO) {
        suggestionsCache[songId]?.let { return@withContext Result.success(it) }

        try {
            val response = apiService.getSongSuggestions(id = songId, limit = limit)
            if (response.success && response.data != null) {
                val songs = response.data.map { it.toSong() }
                songs.forEach { songDetailsCache[it.id] = it }
                suggestionsCache[songId] = songs
                Result.success(songs)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Log.e(TAG, "getSongSuggestions error: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Retrieve playlist details: /api/playlists?id={id}
     */
    suspend fun getRemotePlaylist(playlistId: String): Result<Playlist> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getPlaylistById(id = playlistId, limit = 1000)
            val data = response.data
            if (response.success && data != null) {
                val songs = data.songs?.map { it.toSong() } ?: emptyList()
                songs.forEach { songDetailsCache[it.id] = it }
                val cover = data.image?.find { it.quality.contains("500", ignoreCase = true) }?.url
                    ?: data.image?.lastOrNull()?.url

                val playlist = Playlist(
                    id = data.id,
                    name = data.name,
                    description = data.description ?: "",
                    coverUrl = cover,
                    songs = songs
                )
                Result.success(playlist)
            } else {
                Result.failure(Exception("Playlist not found"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getRemotePlaylist error: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Retrieve songs for a Tamil category (cached)
     */
    suspend fun getCategorySongs(query: String, limit: Int = 50): List<Song> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val cacheKey = trimmed.lowercase()
        categoryCache[cacheKey]?.let { return@withContext it }
        try {
            val result = searchSongs(query = trimmed, limit = limit).getOrNull()
            if (!result.isNullOrEmpty()) {
                categoryCache[cacheKey] = result
                return@withContext result
            }
        } catch (e: Exception) {
            Log.w(TAG, "getCategorySongs warning for $query: ${e.message}")
        }
        emptyList()
    }

    /**
     * Critical function to ensure any Song model passed from UI has a playable audio URL.
     * If missing, it fetches from /api/songs/{id} or search before passing to ExoPlayer.
     */
    suspend fun resolvePlayableSong(song: Song): Song = withContext(Dispatchers.IO) {
        if (song.getBestPlayableUrl() != null) {
            return@withContext song
        }

        // Check details cache first
        songDetailsCache[song.id]?.let { cached ->
            if (cached.getBestPlayableUrl() != null) {
                return@withContext cached.copy(id = song.id, isLiked = song.isLiked)
            }
        }

        // Try getting by ID
        val byId = getSongDetails(song.id).getOrNull()
        if (byId != null && byId.getBestPlayableUrl() != null) {
            val resolved = byId.copy(
                id = song.id,
                isLiked = song.isLiked,
                lastPlayedTimestamp = song.lastPlayedTimestamp
            )
            songDetailsCache[song.id] = resolved
            return@withContext resolved
        }

        // Try searching by name + artist
        val searchResults = searchSongs(query = "${song.title} ${song.artist}", limit = 5).getOrNull()
        val found = searchResults?.firstOrNull { it.getBestPlayableUrl() != null }
        if (found != null) {
            val resolved = found.copy(
                id = song.id,
                title = song.title,
                artist = song.artist,
                imageUrl = if (song.imageUrl.isNotBlank()) song.imageUrl else found.imageUrl,
                isLiked = song.isLiked,
                lastPlayedTimestamp = song.lastPlayedTimestamp
            )
            songDetailsCache[song.id] = resolved
            return@withContext resolved
        }

        song
    }

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        val existing = musicDao.getAllSongs().firstOrNull()
        if (existing.isNullOrEmpty()) {
            val sampleSongs = getInitialSeedSongs()
            musicDao.insertSongs(sampleSongs.map { SongEntity.fromDomain(it) })

            val playlists = listOf(
                Playlist(
                    id = "tamil_daily_mix",
                    name = "Tamil Daily Mix",
                    description = "Anirudh Ravichander, A.R. Rahman, Yuvan Shankar Raja and more.",
                    coverUrl = sampleSongs.firstOrNull()?.imageUrl,
                    isPinned = true,
                    songs = sampleSongs
                ),
                Playlist(
                    id = "tamil_hits",
                    name = "Tamil Hits",
                    description = "Top Chart Anthems",
                    coverUrl = sampleSongs.getOrNull(1)?.imageUrl ?: sampleSongs.firstOrNull()?.imageUrl,
                    isPinned = false,
                    songs = sampleSongs
                ),
                Playlist(
                    id = "tamil_melodies",
                    name = "Tamil Melodies",
                    description = "Soulful melodies and acoustics",
                    coverUrl = sampleSongs.getOrNull(2)?.imageUrl ?: sampleSongs.firstOrNull()?.imageUrl,
                    isPinned = false,
                    songs = sampleSongs
                )
            )
            for (pl in playlists) {
                musicDao.insertPlaylist(
                    PlaylistEntity(
                        id = pl.id,
                        name = pl.name,
                        description = pl.description,
                        coverUrl = pl.coverUrl,
                        createdTimestamp = pl.createdTimestamp,
                        isPinned = pl.isPinned
                    )
                )
                val refs = pl.songs.mapIndexed { index, song ->
                    PlaylistSongCrossRef(playlistId = pl.id, songId = song.id, orderIndex = index)
                }
                if (refs.isNotEmpty()) {
                    musicDao.insertPlaylistSongs(refs)
                }
            }
        }
    }

    companion object {
        fun getInitialSeedSongs(): List<Song> {
            val now = System.currentTimeMillis()
            return listOf(
                Song(
                    id = "arabic_kuthu",
                    title = "Arabic Kuthu",
                    artist = "Anirudh Ravichander, Jonita Gandhi",
                    album = "Beast",
                    durationSeconds = 222,
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuDhqe9soRt8IOBf7dPEOLqKMSz7zueteICbyCFPRvQ2VJf5Ac2BEzMrq3aNKHBYK4359on7_GfCkxyETdBhfod-3Kw0tubm886M5wLRAKFLkTfS0fawanOGHubaf5Go13_DE_R9qP-4OOba_bhiEL9wjcVNd_kPMbsLW5nzz_yydtxlnVHioeEGnqiXONj1Czk5Dl8SrVCvTf0gcAJx62GU_SlMSBO4lXHPA2Wdp6U_lto5KHeSKkKv",
                    isLiked = true,
                    playCount = 42,
                    lastPlayedTimestamp = now
                ),
                Song(
                    id = "vaathi_coming",
                    title = "Vaathi Coming",
                    artist = "Anirudh Ravichander, Gana Balachandar",
                    album = "Master",
                    durationSeconds = 225,
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuBCE9kQgotshy2b35z3V9FkiBB2pSUAOjKUuRLYOfK1hbfprw8dGmc8IzBAnI8-85Xx8j7ZRNWR-jYxzT__4EZSwsKKeS_dc1msEo3-Xv2d4GrRU-6N1GJJ3iHYFJqcZLo40FIerX5x5Zc2nI5zO9EG17giGj_Va-QlWtjyUJKzOy66ZdzN40-Dskf9_Yd6ho6S49NxmrZPkEQEADr5AZXcYivU9TalsB4iKGvX9ND-EYxH-QhzRUiy",
                    isLiked = true,
                    playCount = 38,
                    lastPlayedTimestamp = now - 1000 * 60 * 15
                ),
                Song(
                    id = "rowdy_baby",
                    title = "Rowdy Baby",
                    artist = "Dhanush, Dhee, Yuvan Shankar Raja",
                    album = "Maari 2",
                    durationSeconds = 284,
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuBq0OcqlPjKEHAgtT1hMGO5wy4cvzppOKmpOMh17vBDpoGTY7vNOA-82-XMW3ivks__b8jvTi39Fqbd95lToFxigBajhtv_gQaIfMfJ_nw683l6VCXLeCoSjPio7q8Njwj9MwlE7ELj_D9y-2cXisizvUFJ5yh9-XOdDrf2pkcNJWXGln0nN8Jn0z-kDZrvMGs04A0U7qwaJKV9p0RI90FJo6-kpHRY3ZgUQxnYtjm2ziSlunYfJMw0",
                    isLiked = true,
                    playCount = 29,
                    lastPlayedTimestamp = now - 1000 * 60 * 45
                ),
                Song(
                    id = "megham_karukatha",
                    title = "Megham Karukatha",
                    artist = "Dhanush, Anirudh Ravichander",
                    album = "Thiruchitrambalam",
                    durationSeconds = 240,
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuALt_ZA01cJMKb7_TVYWuXpdKXrn_mTUy10lSz8NWnorbcHwTzwkZPM47QmXkdt3mS-lIpGI6NA4AzlXMjMSDE-HWbu6mOFb3E9rerLQpbnqg2OJrh11IC_fSIAl0XkXOK7Rh4R542qPh8CFL5HAUnYsKomxwDD115YBmTcYvrnC_GtyR3ZrG3GE-zHyvFiU3TRtSQgy0EQtfrn3632F7kiq3_8j001L16WGtMebpsVJPzoZAAY1Kn9",
                    isLiked = true,
                    playCount = 24,
                    lastPlayedTimestamp = now - 1000 * 60 * 90
                ),
                Song(
                    id = "beast_mode",
                    title = "Beast Mode",
                    artist = "Anirudh Ravichander",
                    album = "Beast",
                    durationSeconds = 220,
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuC5xkWrIS5nA0Nauo1nuRYR1ITHqvG_ow6stzvuTb-n98ZsNkeSGdufq_xsB39C_yzDnEXER8c-odoig3R_ujilz-k8hWgiFJcZFda2CY3mem1a8aXS_KY7LYogNDQN2hdirUDCUscBXLI1SEpJPsuOlaUhjJGBdqPzTajpcZ_3taF1NQPzzQKnJpmJThz7_4q0_Bkp6xrRN1bwXK8IFKfzONCJmKzJNqYHtNtkjUiapVnrVXOA2Azw",
                    isLiked = true,
                    playCount = 18,
                    lastPlayedTimestamp = now - 1000 * 60 * 180
                ),
                Song(
                    id = "why_this_kolaveri",
                    title = "Why This Kolaveri Di",
                    artist = "Dhanush, Anirudh Ravichander",
                    album = "3",
                    durationSeconds = 245,
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuD8WuQPjs7GMkciI25A01NwTYWtlLRz262LXWv_878ddDyBUn_OkQf8JORr1-J5f6P9VacWRLcZoL9qsdt1Atak18WsvkuU5BvFNYxGFByqXcGGvNR0sCcpO_1aFeP9Wd7PTjzQetE6EP1FeOEuz_KHLkrflk-snyMKxVmEZ_bke91inXMescrAxoZCxxpYMPAnoQBvLy0lRcuQS_OLk7vi9xz2wZfiScaK7v0fLMagRwQAwMWns47Y",
                    isLiked = true,
                    playCount = 55,
                    lastPlayedTimestamp = now - 1000 * 60 * 300
                )
            )
        }

        fun getInitialSeedPlaylists(): List<Playlist> {
            val songs = getInitialSeedSongs()
            return listOf(
                Playlist(
                    id = "tamil_daily_mix",
                    name = "Tamil Daily Mix",
                    description = "Anirudh Ravichander, A.R. Rahman, Yuvan Shankar Raja and more.",
                    coverUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuCAASNXPXUTzPLirS2MqBpqBb1WNBMD7DZeyT3Un1w-0Kq4OqFmkUAzcSGbfwGYCi_1QBIXdSwjWxT_5XMx6dOhgtB11C-BRwigb8Snj9lG5LKnaPBc-PfONdNzFMl4c-g2IZJPY7sDyxjMwx1yLXzXuyS67pcCrqU5rpbKmrTQe1IGPtf7fczuNrmk_giwU5jtOk7PIGCRZo4DI4Hn7JED5mt2R2RC5Ma49XLwLACB9vP3GPUSibYH",
                    isPinned = true,
                    songs = songs
                ),
                Playlist(
                    id = "tamil_hits",
                    name = "Tamil Hits",
                    description = "Top 50 Anthems",
                    coverUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuDYiHLCBLpRkd5cO3714aQsmm_oFIMXXG2vaTP7NUxF5r6w9isoc5QJRcf7GQozZ3QLreYk4aW1PnMX1AFQbB_NXwHuyuI7yj4iwTSp0UgMpwViovZ-yEk3ngaBe_sbWkw8X8RuqTBflJRVEsiaQMAeCbZvCwIzSsOlsH5sm49zrpUtPJLss4bxqwVO3uRFH7GhQDhTk9cYvzQTedL9qCSqK2Qtawl-qsCu0hnyx_W_z9oWwzS_hfJ2",
                    isPinned = false,
                    songs = songs
                ),
                Playlist(
                    id = "tamil_melodies",
                    name = "Tamil Melodies",
                    description = "Soulful tracks",
                    coverUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuBJZ0uh0-CupjmymsV0UwFQUhOmyUxh2hor-IlTO-NZIKJL4UvKj5YvWXAs7El4EeXhNjvaf_clG8e4AaukBXYbjBLJixAsxT0kNKoAt4uD470kok1_phbbvSbhkzBKVuKLqVQshPa3LC_bOGrXGBZGUs-_OkwzbAuLpORRZbogUtR9bEvarid7tG5bNARfXMRNv4V9n6eLxrqtGsWWsW-c5KlB8IY6JY5qaCqb2aob2T9gXXHTOjdp",
                    isPinned = false,
                    songs = songs
                ),
                Playlist(
                    id = "tamil_love_songs",
                    name = "Tamil Love Songs",
                    description = "Heartwarming duets",
                    coverUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuDcrAV9EuH15Lxlsl-AFNqM9g6It6W8gPi5jWoGwUb-7rZsJim3J4dFKyMgjXwS7PJA1R1UJOVuP4ZtU4c38u1qVIwZpTyhzIkT-0IB2Y8dowIbYAstuqHS2oHNiUoBDBwHWIwTKVk774Dz7oO2YzTWPVTl5JPyuOj292y2MvM_gNo08CCMpe3uSr88l_BnXV5tYwGyMxmN_1zmhhVN7IAAiF3gIOJX5M9kBCAwJX1Dx-glIXqYWbtk",
                    isPinned = false,
                    songs = songs
                )
            )
        }
    }
}
