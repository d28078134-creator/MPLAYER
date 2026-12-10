package com.example.data.spotify.remote.dto

import com.example.data.spotify.model.SpotifyPlaylist
import com.example.data.spotify.model.SpotifyTrack
import com.example.data.spotify.model.SpotifyUser
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SpotifyExternalUrlsDto(
    @Json(name = "spotify") val spotify: String? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyImageDto(
    @Json(name = "url") val url: String = "",
    @Json(name = "height") val height: Int? = null,
    @Json(name = "width") val width: Int? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyFollowersDto(
    @Json(name = "href") val href: String? = null,
    @Json(name = "total") val total: Int? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyUserProfileDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "images") val images: List<SpotifyImageDto>? = null,
    @Json(name = "uri") val uri: String? = null,
    @Json(name = "href") val href: String? = null,
    @Json(name = "product") val product: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "followers") val followers: SpotifyFollowersDto? = null,
    @Json(name = "external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
) {
    fun toDomain(): SpotifyUser {
        val avatar = images?.firstOrNull()?.url
        return SpotifyUser(
            id = id,
            displayName = displayName?.ifBlank { id } ?: id,
            email = email ?: "",
            imageUrl = avatar,
            uri = uri ?: "spotify:user:$id",
            product = product ?: "free"
        )
    }
}

@JsonClass(generateAdapter = true)
data class SpotifyUserRefDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "uri") val uri: String? = null,
    @Json(name = "href") val href: String? = null,
    @Json(name = "external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyPlaylistTracksRefDto(
    @Json(name = "href") val href: String? = null,
    @Json(name = "total") val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class SpotifyPlaylistDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "description") val description: String? = null,
    @Json(name = "images") val images: List<SpotifyImageDto>? = null,
    @Json(name = "owner") val owner: SpotifyUserRefDto? = null,
    @Json(name = "tracks") val tracks: SpotifyPlaylistTracksRefDto? = null,
    @Json(name = "snapshot_id") val snapshotId: String? = null,
    @Json(name = "uri") val uri: String? = null,
    @Json(name = "public") val isPublic: Boolean? = null,
    @Json(name = "collaborative") val collaborative: Boolean? = null,
    @Json(name = "href") val href: String? = null,
    @Json(name = "external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
) {
    fun toDomain(): SpotifyPlaylist {
        val cover = images?.firstOrNull()?.url
        return SpotifyPlaylist(
            id = id,
            name = name.ifBlank { "Untitled Playlist" },
            description = description ?: "",
            imageUrl = cover,
            trackCount = tracks?.total ?: 0,
            ownerName = owner?.displayName ?: owner?.id ?: "",
            snapshotId = snapshotId ?: "",
            uri = uri ?: "spotify:playlist:$id",
            isPublic = isPublic ?: false
        )
    }
}

@JsonClass(generateAdapter = true)
data class SpotifyArtistDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String = "",
    @Json(name = "uri") val uri: String? = null,
    @Json(name = "href") val href: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyAlbumDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String = "",
    @Json(name = "album_type") val albumType: String? = null,
    @Json(name = "images") val images: List<SpotifyImageDto>? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "total_tracks") val totalTracks: Int? = null,
    @Json(name = "uri") val uri: String? = null,
    @Json(name = "artists") val artists: List<SpotifyArtistDto>? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyTrackDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String = "",
    @Json(name = "duration_ms") val durationMs: Long = 0L,
    @Json(name = "explicit") val explicit: Boolean? = false,
    @Json(name = "preview_url") val previewUrl: String? = null,
    @Json(name = "uri") val uri: String? = null,
    @Json(name = "popularity") val popularity: Int? = null,
    @Json(name = "is_playable") val isPlayable: Boolean? = null,
    @Json(name = "is_local") val isLocal: Boolean? = null,
    @Json(name = "artists") val artists: List<SpotifyArtistDto>? = null,
    @Json(name = "album") val album: SpotifyAlbumDto? = null,
    @Json(name = "external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
) {
    fun toDomain(): SpotifyTrack {
        val artistNames = artists?.mapNotNull { it.name.ifBlank { null } }?.joinToString(", ") ?: "Unknown Artist"
        val artwork = album?.images?.firstOrNull()?.url
        return SpotifyTrack(
            spotifyTrackId = id ?: "",
            title = name.ifBlank { "Unknown Title" },
            artistName = artistNames.ifBlank { "Unknown Artist" },
            albumName = album?.name ?: "",
            albumArtwork = artwork,
            durationMs = durationMs,
            isExplicit = explicit ?: false,
            uri = uri ?: (id?.let { "spotify:track:$it" } ?: ""),
            previewUrl = previewUrl
        )
    }
}

@JsonClass(generateAdapter = true)
data class SpotifyPlaylistTrackDto(
    @Json(name = "added_at") val addedAt: String? = null,
    @Json(name = "added_by") val addedBy: SpotifyUserRefDto? = null,
    @Json(name = "is_local") val isLocal: Boolean? = null,
    @Json(name = "track") val track: SpotifyTrackDto? = null
)

@JsonClass(generateAdapter = true)
data class SpotifySavedTrackDto(
    @Json(name = "added_at") val addedAt: String? = null,
    @Json(name = "track") val track: SpotifyTrackDto? = null
)

@JsonClass(generateAdapter = true)
data class SpotifyPagingDto<T>(
    @Json(name = "items") val items: List<T> = emptyList(),
    @Json(name = "href") val href: String? = null,
    @Json(name = "limit") val limit: Int = 20,
    @Json(name = "next") val next: String? = null,
    @Json(name = "offset") val offset: Int = 0,
    @Json(name = "previous") val previous: String? = null,
    @Json(name = "total") val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class SpotifySearchResponseDto(
    @Json(name = "tracks") val tracks: SpotifyPagingDto<SpotifyTrackDto>? = null,
    @Json(name = "playlists") val playlists: SpotifyPagingDto<SpotifyPlaylistDto>? = null,
    @Json(name = "artists") val artists: SpotifyPagingDto<SpotifyArtistDto>? = null,
    @Json(name = "albums") val albums: SpotifyPagingDto<SpotifyAlbumDto>? = null
)
