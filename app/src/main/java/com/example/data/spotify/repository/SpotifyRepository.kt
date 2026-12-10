package com.example.data.spotify.repository

import android.util.Log
import com.example.data.spotify.model.SpotifyTrack
import com.example.data.spotify.remote.SpotifyApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for Spotify metadata, search, and catalog features.
 */
class SpotifyRepository(
    private val apiService: SpotifyApiService
) {
    companion object {
        private const val TAG = "SpotifyRepository"
    }

    /**
     * Searches Spotify catalog for tracks matching the given query string.
     */
    suspend fun searchTracks(query: String, limit: Int = 20): Result<List<SpotifyTrack>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.retrofitApi.search(query = query, type = "track", limit = limit)
            val tracks = response.tracks?.items?.map { it.toDomain() } ?: emptyList()
            Result.success(tracks)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to search tracks on Spotify: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Fetches track metadata by Spotify track ID.
     */
    suspend fun getTrack(trackId: String): Result<SpotifyTrack> = withContext(Dispatchers.IO) {
        try {
            val dto = apiService.retrofitApi.getTrack(trackId)
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get track $trackId from Spotify: ${e.message}", e)
            Result.failure(e)
        }
    }
}
