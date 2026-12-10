package com.example.data.spotify.model

data class SpotifyUser(
    val id: String,
    val displayName: String,
    val email: String = "",
    val imageUrl: String? = null,
    val uri: String = "",
    val product: String = "free"
)

data class SpotifyPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val imageUrl: String? = null,
    val trackCount: Int = 0,
    val ownerName: String = "",
    val snapshotId: String = "",
    val uri: String = "",
    val isPublic: Boolean = false
)

data class SpotifyTrack(
    val spotifyTrackId: String,
    val title: String,
    val artistName: String,
    val albumName: String = "",
    val albumArtwork: String? = null,
    val durationMs: Long = 0L,
    val isExplicit: Boolean = false,
    val uri: String = "",
    val previewUrl: String? = null
) {
    val durationSeconds: Int get() = (durationMs / 1000).toInt()
    val formattedDuration: String
        get() {
            val sec = durationSeconds
            if (sec <= 0) return "--:--"
            val m = sec / 60
            val s = sec % 60
            return "%d:%02d".format(m, s)
        }
}

data class SpotifyAuthTokens(
    val accessToken: String,
    val refreshToken: String?,
    val expiresIn: Long, // seconds
    val scope: String = "",
    val tokenType: String = "Bearer",
    val issuedAt: Long = System.currentTimeMillis()
) {
    fun isExpired(): Boolean {
        val expiryThreshold = issuedAt + ((expiresIn - 60) * 1000)
        return System.currentTimeMillis() >= expiryThreshold
    }
}
