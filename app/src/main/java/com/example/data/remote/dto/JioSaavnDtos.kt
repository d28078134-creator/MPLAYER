package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ImageDto(
    @Json(name = "quality") val quality: String = "",
    @Json(name = "url") val url: String = ""
)

@JsonClass(generateAdapter = true)
data class DownloadUrlDto(
    @Json(name = "quality") val quality: String = "",
    @Json(name = "url") val url: String = ""
)

@JsonClass(generateAdapter = true)
data class ArtistDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "role") val role: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "url") val url: String? = null
)

@JsonClass(generateAdapter = true)
data class ArtistsContainerDto(
    @Json(name = "primary") val primary: List<ArtistDto>? = null,
    @Json(name = "featured") val featured: List<ArtistDto>? = null,
    @Json(name = "all") val all: List<ArtistDto>? = null
)

@JsonClass(generateAdapter = true)
data class AlbumRefDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "url") val url: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiSongDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "type") val type: String? = null,
    @Json(name = "year") val year: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "duration") val duration: String? = null,
    @Json(name = "label") val label: String? = null,
    @Json(name = "explicitContent") val explicitContent: Boolean? = false,
    @Json(name = "playCount") val playCount: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "hasLyrics") val hasLyrics: Boolean? = false,
    @Json(name = "lyricsId") val lyricsId: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "copyright") val copyright: String? = null,
    @Json(name = "album") val album: AlbumRefDto? = null,
    @Json(name = "artists") val artists: ArtistsContainerDto? = null,
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "downloadUrl") val downloadUrl: List<DownloadUrlDto>? = null
)

@JsonClass(generateAdapter = true)
data class SearchSongsDataDto(
    @Json(name = "total") val total: Int? = null,
    @Json(name = "start") val start: Int? = null,
    @Json(name = "results") val results: List<ApiSongDto>? = null
)

@JsonClass(generateAdapter = true)
data class SearchSongsResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: SearchSongsDataDto? = null
)

@JsonClass(generateAdapter = true)
data class SongDetailResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: List<ApiSongDto>? = null
)

@JsonClass(generateAdapter = true)
data class SongSuggestionsResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: List<ApiSongDto>? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistDataDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "description") val description: String? = null,
    @Json(name = "year") val year: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "explicitContent") val explicitContent: Boolean? = false,
    @Json(name = "songCount") val songCount: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "songs") val songs: List<ApiSongDto>? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: PlaylistDataDto? = null
)

@JsonClass(generateAdapter = true)
data class AlbumDataDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "description") val description: String? = null,
    @Json(name = "year") val year: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "explicitContent") val explicitContent: Boolean? = false,
    @Json(name = "songCount") val songCount: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "songs") val songs: List<ApiSongDto>? = null
)

@JsonClass(generateAdapter = true)
data class AlbumResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: AlbumDataDto? = null
)

@JsonClass(generateAdapter = true)
data class GlobalSongItemDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "album") val album: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "primaryArtists") val primaryArtists: String? = null,
    @Json(name = "singers") val singers: String? = null,
    @Json(name = "language") val language: String? = null
)

@JsonClass(generateAdapter = true)
data class GlobalPlaylistItemDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "description") val description: String? = null
)

@JsonClass(generateAdapter = true)
data class GlobalAlbumItemDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "image") val image: List<ImageDto>? = null,
    @Json(name = "artist") val artist: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "year") val year: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "songIds") val songIds: String? = null
)

@JsonClass(generateAdapter = true)
data class GlobalSearchResultListDto<T>(
    @Json(name = "results") val results: List<T>? = null,
    @Json(name = "position") val position: Int? = null
)

@JsonClass(generateAdapter = true)
data class GlobalSearchDataDto(
    @Json(name = "songs") val songs: GlobalSearchResultListDto<GlobalSongItemDto>? = null,
    @Json(name = "albums") val albums: GlobalSearchResultListDto<GlobalAlbumItemDto>? = null,
    @Json(name = "playlists") val playlists: GlobalSearchResultListDto<GlobalPlaylistItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class GlobalSearchResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: GlobalSearchDataDto? = null
)

@JsonClass(generateAdapter = true)
data class SearchPlaylistsDataDto(
    @Json(name = "total") val total: Int? = null,
    @Json(name = "start") val start: Int? = null,
    @Json(name = "results") val results: List<PlaylistDataDto>? = null
)

@JsonClass(generateAdapter = true)
data class SearchPlaylistsResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "data") val data: SearchPlaylistsDataDto? = null
)
