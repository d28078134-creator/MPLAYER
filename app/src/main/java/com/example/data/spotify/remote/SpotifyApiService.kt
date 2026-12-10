package com.example.data.spotify.remote

import android.util.Log
import com.example.data.spotify.auth.SpotifyAuthManager
import com.example.data.spotify.model.SpotifyPlaylist
import com.example.data.spotify.model.SpotifyTrack
import com.example.data.spotify.remote.dto.SpotifyUserProfileDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SpotifyApiService(
    private val authManager: SpotifyAuthManager,
    val retrofitApi: SpotifyRetrofitApi = SpotifyRetrofitClient.create(authManager)
) {
    companion object {
        private const val TAG = "SpotifyApiService"
    }

    /**
     * Fetches current authenticated user profile using Retrofit client
     */
    suspend fun getUserProfile(): Result<SpotifyUserProfileDto> = withContext(Dispatchers.IO) {
        try {
            val profile = retrofitApi.getCurrentUserProfile()
            Result.success(profile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get user profile: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Fetches user's Spotify playlists with full pagination using Retrofit client
     */
    suspend fun getAllUserPlaylists(): Result<List<SpotifyPlaylist>> = withContext(Dispatchers.IO) {
        val allPlaylists = mutableListOf<SpotifyPlaylist>()
        var offset = 0
        val limit = 50
        var total = 1

        try {
            while (offset < total) {
                val page = retrofitApi.getCurrentUserPlaylists(limit = limit, offset = offset)
                total = page.total
                val playlists = page.items.map { it.toDomain() }
                allPlaylists.addAll(playlists)
                if (page.items.isEmpty() || page.next == null) break
                offset += page.items.size
            }
            Result.success(allPlaylists)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get user playlists via Retrofit: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Fetches single playlist metadata using Retrofit client
     */
    suspend fun getPlaylistDetails(playlistId: String): Result<SpotifyPlaylist> = withContext(Dispatchers.IO) {
        try {
            val dto = retrofitApi.getPlaylistDetails(playlistId)
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch playlist details for $playlistId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Fetches all tracks of a Spotify playlist with full pagination support using Retrofit client
     */
    suspend fun getPlaylistTracks(
        playlistId: String,
        onProgress: ((loaded: Int, total: Int) -> Unit)? = null
    ): Result<List<SpotifyTrack>> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<SpotifyTrack>()
        var offset = 0
        val limit = 50
        var total = 1

        try {
            while (offset < total) {
                val page = retrofitApi.getPlaylistTracks(playlistId = playlistId, limit = limit, offset = offset)
                total = page.total
                for (item in page.items) {
                    val trackDto = item.track ?: continue
                    if (trackDto.id.isNullOrBlank()) continue
                    tracks.add(trackDto.toDomain())
                }
                onProgress?.invoke(tracks.size, total)
                if (page.items.isEmpty() || page.next == null) break
                offset += page.items.size
            }
            Result.success(tracks)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get tracks for playlist $playlistId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Retrieves all saved/liked tracks for current user with full pagination
     * (GET /v1/me/tracks) using Retrofit client
     */
    suspend fun getUserLikedTracks(
        onProgress: ((loaded: Int, total: Int) -> Unit)? = null
    ): Result<List<SpotifyTrack>> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<SpotifyTrack>()
        var offset = 0
        val limit = 50
        var total = 1

        try {
            while (offset < total) {
                val page = retrofitApi.getUserSavedTracks(limit = limit, offset = offset)
                total = page.total
                for (item in page.items) {
                    val trackDto = item.track ?: continue
                    if (trackDto.id.isNullOrBlank()) continue
                    tracks.add(trackDto.toDomain())
                }
                onProgress?.invoke(tracks.size, total)
                if (page.items.isEmpty() || page.next == null) break
                offset += page.items.size
            }
            Result.success(tracks)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get liked tracks: ${e.message}", e)
            Result.failure(e)
        }
    }
}
