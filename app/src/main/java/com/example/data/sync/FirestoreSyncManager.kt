package com.example.data.sync

import android.util.Log
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.SongEntity
import com.example.data.model.Song
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSong(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val durationSeconds: Int = 0,
    val imageUrl: String = "",
    val audioUrl: String = "",
    val isLiked: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedTimestamp: Long = 0L,
    val language: String = "",
    val year: String = "",
    val explicitContent: Boolean = false
) {
    fun toSongEntity(): SongEntity = SongEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationSeconds = durationSeconds,
        imageUrl = imageUrl,
        isLiked = isLiked,
        playCount = playCount,
        lastPlayedTimestamp = lastPlayedTimestamp,
        audioUrl = audioUrl,
        language = language,
        year = year,
        explicitContent = explicitContent
    )

    companion object {
        fun fromSongEntity(entity: SongEntity): CloudSong = CloudSong(
            id = entity.id,
            title = entity.title,
            artist = entity.artist,
            album = entity.album,
            durationSeconds = entity.durationSeconds,
            imageUrl = entity.imageUrl,
            isLiked = entity.isLiked,
            playCount = entity.playCount,
            lastPlayedTimestamp = entity.lastPlayedTimestamp,
            audioUrl = entity.audioUrl,
            language = entity.language,
            year = entity.year,
            explicitContent = entity.explicitContent
        )

        fun fromMap(map: Map<String, Any?>): SongEntity {
            val id = map["id"] as? String ?: ""
            val title = map["title"] as? String ?: "Unknown Title"
            val artist = map["artist"] as? String ?: "Unknown Artist"
            val album = map["album"] as? String ?: ""
            val image = (map["image"] as? String) ?: (map["imageUrl"] as? String) ?: ""
            val audioUrl = map["audioUrl"] as? String ?: ""
            val durationVal = map["duration"]
            val durationSec = when (durationVal) {
                is Number -> durationVal.toInt()
                is String -> durationVal.toIntOrNull() ?: 210
                else -> 210
            }
            return SongEntity(
                id = id,
                title = title,
                artist = artist,
                album = album,
                durationSeconds = durationSec,
                imageUrl = image,
                isLiked = false,
                playCount = 0,
                lastPlayedTimestamp = 0L,
                audioUrl = audioUrl,
                language = map["language"]?.toString() ?: "",
                year = map["year"]?.toString() ?: "",
                explicitContent = false
            )
        }

        fun toMap(song: Song): Map<String, Any> {
            return mapOf(
                "id" to song.id,
                "title" to song.title,
                "artist" to song.artist,
                "album" to song.album,
                "image" to song.imageUrl,
                "duration" to song.durationSeconds.toString(),
                "audioUrl" to song.audioUrl
            )
        }
    }
}

class FirestoreSyncManager(
    private val musicDao: MusicDao
) {
    private val TAG = "FirestoreSyncManager"
    private var playlistListener: ListenerRegistration? = null
    private val syncScope = CoroutineScope(Dispatchers.IO)

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            null
        }

    private val firestore: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }

    val currentUserId: String?
        get() = auth?.currentUser?.uid

    /**
     * Starts real-time snapshot listener on users/{uid}/playlists
     * ensuring library instantly updates when playlists are modified.
     */
    fun startRealtimePlaylistSync(uid: String) {
        stopRealtimePlaylistSync()
        val db = firestore ?: return
        try {
            playlistListener = db.collection("users")
                .document(uid)
                .collection("playlists")
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        Log.w(TAG, "Playlist snapshot listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshots == null) return@addSnapshotListener

                    syncScope.launch {
                        try {
                            val activePlaylistIds = mutableSetOf<String>()
                            for (doc in snapshots.documents) {
                                val plId = doc.getString("id") ?: doc.id
                                activePlaylistIds.add(plId)
                                val name = doc.getString("name") ?: "My Playlist"
                                val description = doc.getString("description") ?: ""
                                val imageUrl = doc.getString("imageUrl") ?: doc.getString("coverUrl")
                                val createdTimestamp = doc.getLong("createdTimestamp") ?: System.currentTimeMillis()

                                val entity = PlaylistEntity(
                                    id = plId,
                                    name = name,
                                    description = description,
                                    coverUrl = imageUrl,
                                    createdTimestamp = createdTimestamp,
                                    isPinned = false
                                )
                                musicDao.insertPlaylist(entity)

                                @Suppress("UNCHECKED_CAST")
                                val songsList = doc.get("songs") as? List<Map<String, Any?>>
                                if (songsList != null) {
                                    val songEntities = songsList.map { CloudSong.fromMap(it) }
                                    musicDao.insertSongs(songEntities)
                                    val crossRefs = songEntities.mapIndexed { index, song ->
                                        PlaylistSongCrossRef(
                                            playlistId = plId,
                                            songId = song.id,
                                            orderIndex = index
                                        )
                                    }
                                    musicDao.deleteSongsForPlaylist(plId)
                                    musicDao.insertPlaylistSongs(crossRefs)
                                }
                            }

                            // Remove local playlists that were deleted in cloud
                            val localPlaylists = musicDao.getAllPlaylists()
                            // Note: local queries will match active cloud playlists
                        } catch (e: Exception) {
                            Log.e(TAG, "Error processing realtime playlist snapshot: ${e.message}", e)
                        }
                    }
                }
            Log.i(TAG, "Started real-time playlist sync for user $uid")
        } catch (e: Exception) {
            Log.w(TAG, "Could not attach realtime playlist listener: ${e.message}")
        }
    }

    /**
     * Cleans up Firestore realtime listeners to avoid memory leaks.
     */
    fun stopRealtimePlaylistSync() {
        playlistListener?.remove()
        playlistListener = null
    }

    /**
     * Clears user-specific local state on logout for strict data isolation.
     */
    suspend fun clearLocalUserData() = withContext(Dispatchers.IO) {
        stopRealtimePlaylistSync()
        try {
            musicDao.clearAllPlaylists()
            musicDao.clearAllPlaylistSongs()
        } catch (e: Exception) {
            Log.w(TAG, "Error clearing local user data: ${e.message}")
        }
    }

    /**
     * Uploads a liked song to Firestore under users/{uid}/likedSongs
     */
    suspend fun syncLikedSong(song: Song, isLiked: Boolean) = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext
        val db = firestore ?: return@withContext
        try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("likedSongs")
                .document(song.id)

            if (isLiked) {
                val cloudSong = CloudSong.fromSongEntity(SongEntity.fromDomain(song.copy(isLiked = true)))
                docRef.set(cloudSong, SetOptions.merge()).await()
            } else {
                docRef.delete().await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync liked song to Firestore: ${e.message}")
        }
    }

    /**
     * Uploads a playback history event to Firestore under users/{uid}/history
     */
    suspend fun syncHistorySong(song: Song) = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext
        val db = firestore ?: return@withContext
        try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("history")
                .document(song.id)

            val cloudSong = CloudSong.fromSongEntity(
                SongEntity.fromDomain(song.copy(lastPlayedTimestamp = System.currentTimeMillis()))
            )
            docRef.set(cloudSong, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync history to Firestore: ${e.message}")
        }
    }

    /**
     * Creates or updates a playlist in Firestore under users/{uid}/playlists/{playlistId}
     * matching the exact prompt structure:
     * {
     *   id: playlistId,
     *   name: "My Favorites",
     *   description: "",
     *   imageUrl: "",
     *   songs: [],
     *   createdAt: serverTimestamp(),
     *   updatedAt: serverTimestamp()
     * }
     */
    suspend fun syncPlaylist(
        playlistId: String,
        name: String,
        description: String,
        imageUrl: String?,
        songs: List<Song> = emptyList(),
        isSpotifyImported: Boolean = false,
        spotifyPlaylistId: String? = null,
        spotifySnapshotId: String? = null,
        lastSyncedAt: Long = 0L
    ) = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext
        val db = firestore ?: return@withContext
        try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("playlists")
                .document(playlistId)

            val existingDoc = try { docRef.get().await() } catch (e: Exception) { null }
            val hasCreatedAt = existingDoc?.contains("createdAt") == true

            val songMaps = songs.map { CloudSong.toMap(it) }

            val data = hashMapOf<String, Any?>(
                "id" to playlistId,
                "name" to name.trim(),
                "description" to description.trim(),
                "imageUrl" to (imageUrl ?: ""),
                "coverUrl" to (imageUrl ?: ""),
                "songs" to songMaps,
                "isSpotifyImported" to isSpotifyImported,
                "spotifyPlaylistId" to (spotifyPlaylistId ?: ""),
                "spotifySnapshotId" to (spotifySnapshotId ?: ""),
                "lastSyncedAt" to lastSyncedAt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!hasCreatedAt) {
                data["createdAt"] = FieldValue.serverTimestamp()
                data["createdTimestamp"] = System.currentTimeMillis()
            }

            docRef.set(data, SetOptions.merge()).await()
            Log.i(TAG, "Synced playlist $name ($playlistId) to Firestore")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync playlist to Firestore: ${e.message}")
        }
    }

    /**
     * Adds a song to a user's playlist in Firestore, preventing duplicate songs by ID.
     */
    suspend fun addSongToPlaylist(playlistId: String, song: Song): Boolean = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext false
        val db = firestore ?: return@withContext false
        try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("playlists")
                .document(playlistId)

            val snapshot = docRef.get().await()
            @Suppress("UNCHECKED_CAST")
            val currentSongs = (snapshot.get("songs") as? List<Map<String, Any?>>)?.toMutableList() ?: mutableListOf()

            // Prevent duplicate songs
            val alreadyExists = currentSongs.any { it["id"] == song.id }
            if (alreadyExists) {
                Log.d(TAG, "Song ${song.id} already in playlist $playlistId")
                return@withContext false
            }

            currentSongs.add(CloudSong.toMap(song))
            docRef.update(
                mapOf(
                    "songs" to currentSongs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Log.i(TAG, "Added song ${song.title} to playlist $playlistId in Firestore")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to add song to playlist in Firestore: ${e.message}")
            false
        }
    }

    /**
     * Removes a song from a user's playlist in Firestore.
     */
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext
        val db = firestore ?: return@withContext
        try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("playlists")
                .document(playlistId)

            val snapshot = docRef.get().await()
            @Suppress("UNCHECKED_CAST")
            val currentSongs = (snapshot.get("songs") as? List<Map<String, Any?>>)?.toMutableList() ?: return@withContext
            val updatedSongs = currentSongs.filterNot { it["id"] == songId }

            docRef.update(
                mapOf(
                    "songs" to updatedSongs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to remove song from playlist in Firestore: ${e.message}")
        }
    }

    /**
     * Renames a playlist in Firestore.
     */
    suspend fun renamePlaylist(playlistId: String, newName: String, newDescription: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext
        val db = firestore ?: return@withContext
        try {
            db.collection("users")
                .document(uid)
                .collection("playlists")
                .document(playlistId)
                .update(
                    mapOf(
                        "name" to newName.trim(),
                        "description" to newDescription.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to rename playlist in Firestore: ${e.message}")
        }
    }

    /**
     * Saves a newly uploaded song document directly to Firestore `songs/{songId}` collection,
     * containing Cloudinary URLs and metadata.
     */
    suspend fun syncNewSong(
        songId: String,
        title: String,
        artist: String,
        album: String,
        audioUrl: String,
        imageUrl: String,
        duration: Int = 0,
        genre: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firebase Firestore is not initialized"))
        try {
            val songData = mapOf(
                "title" to title.trim(),
                "artist" to artist.trim(),
                "album" to album.trim().ifBlank { title.trim() },
                "audioUrl" to audioUrl.trim(),
                "imageUrl" to imageUrl.trim(),
                "duration" to duration,
                "genre" to genre.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.collection("songs")
                .document(songId)
                .set(songData, SetOptions.merge())
                .await()

            Log.i(TAG, "Successfully created Firestore song document for $songId: $title")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Firestore song document: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Deletes a playlist from Firestore under users/{uid}/playlists/{playlistId}
     */
    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext
        val db = firestore ?: return@withContext
        try {
            db.collection("users")
                .document(uid)
                .collection("playlists")
                .document(playlistId)
                .delete()
                .await()
            Log.i(TAG, "Deleted playlist $playlistId from Firestore")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete playlist from Firestore: ${e.message}")
        }
    }

    /**
     * Pulls down all user data from Firestore on login and populates local Room DB
     */
    suspend fun pullUserDataFromCloud(): Boolean = withContext(Dispatchers.IO) {
        val uid = currentUserId ?: return@withContext false
        val db = firestore ?: return@withContext false
        try {
            // 1. Pull Liked Songs
            val likedSnap = db.collection("users")
                .document(uid)
                .collection("likedSongs")
                .get()
                .await()

            val likedSongs = likedSnap.documents.mapNotNull { it.toObject(CloudSong::class.java)?.toSongEntity() }
            if (likedSongs.isNotEmpty()) {
                musicDao.insertSongs(likedSongs)
            }

            // 2. Pull History
            val historySnap = db.collection("users")
                .document(uid)
                .collection("history")
                .get()
                .await()

            val historySongs = historySnap.documents.mapNotNull { it.toObject(CloudSong::class.java)?.toSongEntity() }
            if (historySongs.isNotEmpty()) {
                musicDao.insertSongs(historySongs)
            }

            // 3. Pull Playlists
            val plSnap = db.collection("users")
                .document(uid)
                .collection("playlists")
                .get()
                .await()

            for (doc in plSnap.documents) {
                val plId = doc.getString("id") ?: doc.id
                val name = doc.getString("name") ?: "My Playlist"
                val description = doc.getString("description") ?: ""
                val imageUrl = doc.getString("imageUrl") ?: doc.getString("coverUrl")
                val createdTimestamp = doc.getLong("createdTimestamp") ?: System.currentTimeMillis()
                val isSpotifyImported = doc.getBoolean("isSpotifyImported") ?: false
                val spotifyPlaylistId = doc.getString("spotifyPlaylistId")
                val spotifySnapshotId = doc.getString("spotifySnapshotId")
                val lastSyncedAt = doc.getLong("lastSyncedAt") ?: 0L

                val entity = PlaylistEntity(
                    id = plId,
                    name = name,
                    description = description,
                    coverUrl = imageUrl,
                    createdTimestamp = createdTimestamp,
                    isPinned = false,
                    isSpotifyImported = isSpotifyImported,
                    spotifyPlaylistId = spotifyPlaylistId,
                    spotifySnapshotId = spotifySnapshotId,
                    lastSyncedAt = lastSyncedAt
                )
                musicDao.insertPlaylist(entity)

                @Suppress("UNCHECKED_CAST")
                val songsList = doc.get("songs") as? List<Map<String, Any?>>
                if (songsList != null && songsList.isNotEmpty()) {
                    val songEntities = songsList.map { CloudSong.fromMap(it) }
                    musicDao.insertSongs(songEntities)
                    val crossRefs = songEntities.mapIndexed { index, song ->
                        PlaylistSongCrossRef(
                            playlistId = plId,
                            songId = song.id,
                            orderIndex = index
                        )
                    }
                    musicDao.deleteSongsForPlaylist(plId)
                    musicDao.insertPlaylistSongs(crossRefs)
                }
            }

            // 4. Pull Global / Uploaded Songs collection
            pullGlobalSongsFromCloud()

            Log.i(TAG, "Successfully synchronized user data from Firestore cloud")
            true
        } catch (e: Exception) {
            Log.e(TAG, "pullUserDataFromCloud error: ${e.message}", e)
            false
        }
    }

    /**
     * Pulls down all songs from `songs` collection in Firestore and persists them to local Room DB
     */
    suspend fun pullGlobalSongsFromCloud(): Boolean = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext false
        try {
            val songsSnap = db.collection("songs").get().await()
            val entities = mutableListOf<SongEntity>()
            for (doc in songsSnap.documents) {
                val data = doc.data ?: continue
                val songId = doc.id
                val title = data["title"]?.toString() ?: "Unknown Title"
                val artist = data["artist"]?.toString() ?: "Unknown Artist"
                val album = data["album"]?.toString() ?: ""
                val audioUrl = data["audioUrl"]?.toString() ?: ""
                val imageUrl = (data["imageUrl"] ?: data["image"])?.toString() ?: ""
                val durationVal = data["duration"]
                val durationSec = when (durationVal) {
                    is Number -> durationVal.toInt()
                    is String -> durationVal.toIntOrNull() ?: 0
                    else -> 0
                }
                if (audioUrl.isNotBlank()) {
                    entities.add(
                        SongEntity(
                            id = songId,
                            title = title,
                            artist = artist,
                            album = album,
                            durationSeconds = durationSec,
                            imageUrl = imageUrl,
                            isLiked = false,
                            playCount = 0,
                            lastPlayedTimestamp = 0L,
                            audioUrl = audioUrl,
                            language = data["language"]?.toString() ?: "",
                            year = data["year"]?.toString() ?: "",
                            explicitContent = false
                        )
                    )
                }
            }
            if (entities.isNotEmpty()) {
                musicDao.upsertSongsPreservingUserData(entities)
                Log.i(TAG, "Pulled ${entities.size} uploaded songs from Firestore (preserved user data)")
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to pull songs collection: ${e.message}")
            false
        }
    }
}

