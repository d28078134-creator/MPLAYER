package com.example

import com.example.data.spotify.remote.SpotifyAuthInterceptor
import com.example.data.spotify.remote.SpotifyRetrofitClient
import com.example.data.spotify.remote.dto.SpotifyPagingDto
import com.example.data.spotify.remote.dto.SpotifyPlaylistDto
import com.example.data.spotify.remote.dto.SpotifyPlaylistTrackDto
import com.example.data.spotify.remote.dto.SpotifyUserProfileDto
import com.squareup.moshi.Types
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class SpotifyRetrofitUnitTest {

    @Test
    fun testAuthInterceptor_injectsBearerToken() {
        var interceptedRequest: Request? = null

        val fakeChain = object : Interceptor.Chain {
            private val req = Request.Builder().url("https://api.spotify.com/v1/me").build()

            override fun request(): Request = req

            override fun proceed(request: Request): Response {
                interceptedRequest = request
                return Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }

            override fun connection(): Connection? = null
            override fun call(): okhttp3.Call = throw UnsupportedOperationException()
            override fun connectTimeoutMillis(): Int = 5000
            override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            override fun readTimeoutMillis(): Int = 5000
            override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            override fun writeTimeoutMillis(): Int = 5000
            override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        }

        val interceptor = SpotifyAuthInterceptor(
            tokenProvider = { "mock_access_token_12345" }
        )

        val response = interceptor.intercept(fakeChain)
        response.close()

        assertNotNull(interceptedRequest)
        val authHeader = interceptedRequest?.header("Authorization")
        assertEquals("Bearer mock_access_token_12345", authHeader)
    }

    @Test
    fun testUserProfileDto_deserializationAndMapping() {
        val json = """
            {
              "id": "spotify_user_42",
              "display_name": "Antigravity Listener",
              "email": "listener@example.com",
              "product": "premium",
              "uri": "spotify:user:spotify_user_42",
              "images": [
                {
                  "url": "https://images.spotify.com/avatar.jpg",
                  "height": 300,
                  "width": 300
                }
              ],
              "followers": {
                "href": null,
                "total": 120
              }
            }
        """.trimIndent()

        val adapter = SpotifyRetrofitClient.defaultMoshi.adapter(SpotifyUserProfileDto::class.java)
        val dto = adapter.fromJson(json)

        assertNotNull(dto)
        assertEquals("spotify_user_42", dto!!.id)
        assertEquals("Antigravity Listener", dto.displayName)
        assertEquals("listener@example.com", dto.email)
        assertEquals("premium", dto.product)
        assertEquals("https://images.spotify.com/avatar.jpg", dto.images?.firstOrNull()?.url)

        val domain = dto.toDomain()
        assertEquals("spotify_user_42", domain.id)
        assertEquals("Antigravity Listener", domain.displayName)
        assertEquals("listener@example.com", domain.email)
        assertEquals("https://images.spotify.com/avatar.jpg", domain.imageUrl)
    }

    @Test
    fun testPaginatedPlaylistData_deserializationAndMapping() {
        val json = """
            {
              "href": "https://api.spotify.com/v1/me/playlists?offset=0&limit=2",
              "limit": 2,
              "next": "https://api.spotify.com/v1/me/playlists?offset=2&limit=2",
              "offset": 0,
              "previous": null,
              "total": 5,
              "items": [
                {
                  "id": "pl_001",
                  "name": "Chill Vibes",
                  "description": "Relaxing lo-fi beats",
                  "snapshot_id": "snap_12345",
                  "public": true,
                  "uri": "spotify:playlist:pl_001",
                  "images": [
                    { "url": "https://images.spotify.com/cover1.jpg" }
                  ],
                  "owner": {
                    "id": "user_abc",
                    "display_name": "Curator"
                  },
                  "tracks": {
                    "href": "https://api.spotify.com/v1/playlists/pl_001/tracks",
                    "total": 24
                  }
                }
              ]
            }
        """.trimIndent()

        val type = Types.newParameterizedType(SpotifyPagingDto::class.java, SpotifyPlaylistDto::class.java)
        val adapter = SpotifyRetrofitClient.defaultMoshi.adapter<SpotifyPagingDto<SpotifyPlaylistDto>>(type)
        val pagingDto = adapter.fromJson(json)

        assertNotNull(pagingDto)
        assertEquals(5, pagingDto!!.total)
        assertEquals(1, pagingDto.items.size)

        val playlistDto = pagingDto.items[0]
        assertEquals("pl_001", playlistDto.id)
        assertEquals("Chill Vibes", playlistDto.name)
        assertEquals("Relaxing lo-fi beats", playlistDto.description)
        assertEquals(true, playlistDto.isPublic)
        assertEquals(24, playlistDto.tracks?.total)

        val domain = playlistDto.toDomain()
        assertEquals("pl_001", domain.id)
        assertEquals("Chill Vibes", domain.name)
        assertEquals(24, domain.trackCount)
        assertEquals("Curator", domain.ownerName)
        assertEquals("https://images.spotify.com/cover1.jpg", domain.imageUrl)
    }

    @Test
    fun testPaginatedPlaylistTracks_deserializationAndMapping() {
        val json = """
            {
              "limit": 50,
              "total": 1,
              "items": [
                {
                  "added_at": "2024-01-01T12:00:00Z",
                  "is_local": false,
                  "track": {
                    "id": "tr_99",
                    "name": "Starboy",
                    "duration_ms": 230000,
                    "explicit": true,
                    "preview_url": "https://audio.spotify.com/preview.mp3",
                    "artists": [
                      { "id": "art_1", "name": "The Weeknd" },
                      { "id": "art_2", "name": "Daft Punk" }
                    ],
                    "album": {
                      "id": "alb_1",
                      "name": "Starboy Album",
                      "images": [
                        { "url": "https://images.spotify.com/starboy.jpg" }
                      ]
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val type = Types.newParameterizedType(SpotifyPagingDto::class.java, SpotifyPlaylistTrackDto::class.java)
        val adapter = SpotifyRetrofitClient.defaultMoshi.adapter<SpotifyPagingDto<SpotifyPlaylistTrackDto>>(type)
        val pagingTracks = adapter.fromJson(json)

        assertNotNull(pagingTracks)
        assertEquals(1, pagingTracks!!.items.size)

        val trackDto = pagingTracks.items[0].track
        assertNotNull(trackDto)
        assertEquals("tr_99", trackDto!!.id)
        assertEquals("Starboy", trackDto.name)
        assertEquals(230000L, trackDto.durationMs)

        val domainTrack = trackDto.toDomain()
        assertEquals("tr_99", domainTrack.spotifyTrackId)
        assertEquals("Starboy", domainTrack.title)
        assertEquals("The Weeknd, Daft Punk", domainTrack.artistName)
        assertEquals("Starboy Album", domainTrack.albumName)
        assertEquals("https://images.spotify.com/starboy.jpg", domainTrack.albumArtwork)
        assertEquals(230, domainTrack.durationSeconds)
        assertTrue(domainTrack.isExplicit)
    }
}
