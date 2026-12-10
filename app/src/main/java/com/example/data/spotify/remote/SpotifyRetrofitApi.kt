package com.example.data.spotify.remote

import com.example.data.spotify.remote.dto.SpotifyPagingDto
import com.example.data.spotify.remote.dto.SpotifyPlaylistDto
import com.example.data.spotify.remote.dto.SpotifyPlaylistTrackDto
import com.example.data.spotify.remote.dto.SpotifySavedTrackDto
import com.example.data.spotify.remote.dto.SpotifySearchResponseDto
import com.example.data.spotify.remote.dto.SpotifyTrackDto
import com.example.data.spotify.remote.dto.SpotifyUserProfileDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface defining endpoints for the Spotify Web API.
 */
interface SpotifyRetrofitApi {

    /**
     * Get detailed profile information about the current user.
     * https://developer.spotify.com/documentation/web-api/reference/get-current-users-profile
     */
    @GET("me")
    suspend fun getCurrentUserProfile(): SpotifyUserProfileDto

    /**
     * Get public profile information about a Spotify user.
     * https://developer.spotify.com/documentation/web-api/reference/get-users-profile
     */
    @GET("users/{user_id}")
    suspend fun getUserProfile(
        @Path("user_id") userId: String
    ): SpotifyUserProfileDto

    /**
     * Get a list of the playlists owned or followed by the current Spotify user.
     * https://developer.spotify.com/documentation/web-api/reference/get-a-list-of-current-users-playlists
     */
    @GET("me/playlists")
    suspend fun getCurrentUserPlaylists(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): SpotifyPagingDto<SpotifyPlaylistDto>

    /**
     * Get a list of the playlists owned or followed by a specific Spotify user.
     * https://developer.spotify.com/documentation/web-api/reference/get-list-users-playlists
     */
    @GET("users/{user_id}/playlists")
    suspend fun getUserPlaylists(
        @Path("user_id") userId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): SpotifyPagingDto<SpotifyPlaylistDto>

    /**
     * Get a playlist owned by a Spotify user.
     * https://developer.spotify.com/documentation/web-api/reference/get-playlist
     */
    @GET("playlists/{playlist_id}")
    suspend fun getPlaylistDetails(
        @Path("playlist_id") playlistId: String,
        @Query("fields") fields: String? = null,
        @Query("market") market: String? = null
    ): SpotifyPlaylistDto

    /**
     * Get full details of the items of a playlist owned by a Spotify user.
     * https://developer.spotify.com/documentation/web-api/reference/get-playlists-tracks
     */
    @GET("playlists/{playlist_id}/tracks")
    suspend fun getPlaylistTracks(
        @Path("playlist_id") playlistId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("fields") fields: String? = null,
        @Query("market") market: String? = null
    ): SpotifyPagingDto<SpotifyPlaylistTrackDto>

    /**
     * Get a list of the songs saved in the current Spotify user's 'Your Music' library.
     * https://developer.spotify.com/documentation/web-api/reference/get-users-saved-tracks
     */
    @GET("me/tracks")
    suspend fun getUserSavedTracks(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("market") market: String? = null
    ): SpotifyPagingDto<SpotifySavedTrackDto>

    /**
     * Get Spotify catalog information for a single track identified by its unique Spotify ID.
     * https://developer.spotify.com/documentation/web-api/reference/get-track
     */
    @GET("tracks/{id}")
    suspend fun getTrack(
        @Path("id") trackId: String,
        @Query("market") market: String? = null
    ): SpotifyTrackDto

    /**
     * Get Spotify catalog information about albums, artists, playlists, or tracks that match a keyword string.
     * https://developer.spotify.com/documentation/web-api/reference/search
     */
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("type") type: String = "track",
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("market") market: String? = null
    ): SpotifySearchResponseDto
}
