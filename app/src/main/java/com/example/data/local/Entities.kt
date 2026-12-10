package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AudioQualityUrl
import com.example.data.model.Song

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val imageUrl: String,
    val isLiked: Boolean,
    val playCount: Int,
    val lastPlayedTimestamp: Long,
    val audioUrl: String,
    val language: String = "",
    val year: String = "",
    val explicitContent: Boolean = false
) {
    fun toDomain(): Song = Song(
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
        explicitContent = explicitContent,
        downloadUrls = if (audioUrl.isNotBlank()) listOf(AudioQualityUrl("320kbps", audioUrl)) else emptyList()
    )

    companion object {
        fun fromDomain(song: Song): SongEntity = SongEntity(
            id = song.id,
            title = song.title,
            artist = song.artist,
            album = song.album,
            durationSeconds = song.durationSeconds,
            imageUrl = song.imageUrl,
            isLiked = song.isLiked,
            playCount = song.playCount,
            lastPlayedTimestamp = song.lastPlayedTimestamp,
            audioUrl = song.getBestPlayableUrl() ?: song.audioUrl,
            language = song.language,
            year = song.year,
            explicitContent = song.explicitContent
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val createdTimestamp: Long,
    val isPinned: Boolean,
    val isSpotifyImported: Boolean = false,
    val spotifyPlaylistId: String? = null,
    val spotifySnapshotId: String? = null,
    val lastSyncedAt: Long = 0L
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"]
)
data class PlaylistSongCrossRef(
    val playlistId: String,
    val songId: String,
    val orderIndex: Int
)

@Entity(tableName = "spotify_track_matches")
data class SpotifyTrackMatchEntity(
    @PrimaryKey val spotifyTrackId: String,
    val mplayerTrackId: String,
    val spotifyTitle: String,
    val spotifyArtist: String,
    val mplayerTitle: String,
    val mplayerArtist: String,
    val matchScore: Int,
    val matchStatus: String, // "MATCHED", "MANUAL", "LOW_CONFIDENCE", "NOT_FOUND"
    val lastVerified: Long = System.currentTimeMillis()
)
