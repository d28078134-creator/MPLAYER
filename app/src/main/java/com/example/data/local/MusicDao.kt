package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isLiked = 1 ORDER BY lastPlayedTimestamp DESC")
    fun getLikedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE lastPlayedTimestamp > 0 ORDER BY lastPlayedTimestamp DESC")
    fun getRecentlyPlayedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getSongById(id: String): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<SongEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity)

    @Query("UPDATE songs SET isLiked = :isLiked WHERE id = :id")
    suspend fun updateSongLiked(id: String, isLiked: Boolean)

    @Query("UPDATE songs SET lastPlayedTimestamp = :timestamp, playCount = playCount + 1 WHERE id = :id")
    suspend fun updateSongPlayed(id: String, timestamp: Long)

    @Transaction
    suspend fun recordPlayedSong(song: SongEntity) {
        val existing = getSongById(song.id)
        if (existing == null) {
            insertSong(song.copy(lastPlayedTimestamp = System.currentTimeMillis(), playCount = 1))
        } else {
            insertSong(
                existing.copy(
                    lastPlayedTimestamp = System.currentTimeMillis(),
                    playCount = existing.playCount + 1,
                    audioUrl = if (song.audioUrl.isNotBlank()) song.audioUrl else existing.audioUrl,
                    imageUrl = if (song.imageUrl.isNotBlank()) song.imageUrl else existing.imageUrl
                )
            )
        }
    }

    @Transaction
    suspend fun setSongLiked(song: SongEntity, isLiked: Boolean) {
        val existing = getSongById(song.id)
        if (existing == null) {
            insertSong(song.copy(isLiked = isLiked))
        } else {
            insertSong(existing.copy(isLiked = isLiked))
        }
    }

    @Transaction
    suspend fun upsertSongsPreservingUserData(songs: List<SongEntity>) {
        for (song in songs) {
            val existing = getSongById(song.id)
            if (existing == null) {
                insertSong(song)
            } else {
                insertSong(
                    song.copy(
                        isLiked = existing.isLiked || song.isLiked,
                        playCount = maxOf(existing.playCount, song.playCount),
                        lastPlayedTimestamp = maxOf(existing.lastPlayedTimestamp, song.lastPlayedTimestamp),
                        audioUrl = if (song.audioUrl.isNotBlank()) song.audioUrl else existing.audioUrl,
                        imageUrl = if (song.imageUrl.isNotBlank()) song.imageUrl else existing.imageUrl
                    )
                )
            }
        }
    }

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdTimestamp DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE isPinned = 1")
    fun getPinnedPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistById(id: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :id")
    suspend fun updatePlaylist(id: String, name: String, description: String)

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Query("DELETE FROM playlist_songs")
    suspend fun clearAllPlaylistSongs()

    // Cross-ref songs in playlist
    @Query("SELECT s.* FROM songs s INNER JOIN playlist_songs ps ON s.id = ps.songId WHERE ps.playlistId = :playlistId ORDER BY ps.orderIndex ASC")
    fun getSongsForPlaylist(playlistId: String): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSongs(refs: List<PlaylistSongCrossRef>)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun deleteSongsForPlaylist(playlistId: String)

    // Spotify playlist queries
    @Query("SELECT * FROM playlists WHERE spotifyPlaylistId = :spotifyPlaylistId LIMIT 1")
    suspend fun getPlaylistBySpotifyId(spotifyPlaylistId: String): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE isSpotifyImported = 1")
    fun getSpotifyImportedPlaylists(): Flow<List<PlaylistEntity>>

    // Spotify track matching cache
    @Query("SELECT * FROM spotify_track_matches WHERE spotifyTrackId = :spotifyTrackId LIMIT 1")
    suspend fun getTrackMatch(spotifyTrackId: String): SpotifyTrackMatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackMatch(match: SpotifyTrackMatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackMatches(matches: List<SpotifyTrackMatchEntity>)

    @Query("SELECT * FROM spotify_track_matches")
    suspend fun getAllTrackMatches(): List<SpotifyTrackMatchEntity>
}
