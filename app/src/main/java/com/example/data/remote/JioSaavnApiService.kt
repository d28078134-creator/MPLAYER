package com.example.data.remote

import com.example.data.remote.dto.AlbumResponse
import com.example.data.remote.dto.GlobalSearchResponse
import com.example.data.remote.dto.PlaylistResponse
import com.example.data.remote.dto.SearchPlaylistsResponse
import com.example.data.remote.dto.SearchSongsResponse
import com.example.data.remote.dto.SongDetailResponse
import com.example.data.remote.dto.SongSuggestionsResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface JioSaavnApiService {

    @GET("/api/search/songs")
    suspend fun searchSongs(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): SearchSongsResponse

    @GET("/api/search")
    suspend fun globalSearch(
        @Query("query") query: String
    ): GlobalSearchResponse

    @GET("/api/search/playlists")
    suspend fun searchPlaylists(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30
    ): SearchPlaylistsResponse

    @GET("/api/songs/{id}")
    suspend fun getSongById(
        @Path("id") id: String
    ): SongDetailResponse

    @GET("/api/songs")
    suspend fun getSongsByIdsOrLink(
        @Query("ids") ids: String? = null,
        @Query("link") link: String? = null
    ): SongDetailResponse

    @GET("/api/songs/{id}/suggestions")
    suspend fun getSongSuggestions(
        @Path("id") id: String,
        @Query("limit") limit: Int = 30
    ): SongSuggestionsResponse

    @GET("/api/playlists")
    suspend fun getPlaylistById(
        @Query("id") id: String? = null,
        @Query("link") link: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 1000
    ): PlaylistResponse

    @GET("/api/albums")
    suspend fun getAlbumById(
        @Query("id") id: String? = null,
        @Query("link") link: String? = null
    ): AlbumResponse
}
