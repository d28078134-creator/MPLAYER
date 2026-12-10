package com.example.data.model

import com.example.data.remote.dto.ApiSongDto
import com.example.data.remote.dto.GlobalSongItemDto
import com.example.data.remote.dto.ImageDto

data class AudioQualityUrl(
    val quality: String = "",
    val url: String = ""
)

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSeconds: Int = 0,
    val imageUrl: String = "",
    val audioUrl: String = "",
    val isLiked: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedTimestamp: Long = 0L,
    val language: String = "",
    val year: String = "",
    val explicitContent: Boolean = false,
    val downloadUrls: List<AudioQualityUrl> = emptyList()
) {
    val formattedDuration: String
        get() {
            if (durationSeconds <= 0) return "--:--"
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            return "%d:%02d".format(minutes, seconds)
        }

    fun getBestPlayableUrl(): String? {
        // 1. Direct local file or content Uri check (Offline local media support)
        if (audioUrl.isNotBlank()) {
            val trimmed = audioUrl.trim()
            if (trimmed.startsWith("content://") || trimmed.startsWith("file://") || trimmed.startsWith("/") || trimmed.startsWith("android.resource://")) {
                return trimmed
            }
        }

        // 2. Check downloadUrls from highest to lowest quality
        if (downloadUrls.isNotEmpty()) {
            val valid = downloadUrls.filter { it.url.isNotBlank() }
            val preferred = valid.find { it.quality.contains("320", ignoreCase = true) }
                ?: valid.find { it.quality.contains("160", ignoreCase = true) }
                ?: valid.find { it.quality.contains("96", ignoreCase = true) }
                ?: valid.find { it.quality.contains("48", ignoreCase = true) }
                ?: valid.lastOrNull()

            if (preferred != null && preferred.url.isNotBlank()) {
                val prefTrimmed = preferred.url.trim()
                if (prefTrimmed.startsWith("content://") || prefTrimmed.startsWith("file://") || prefTrimmed.startsWith("/")) {
                    return prefTrimmed
                }
                return sanitizeHttps(prefTrimmed)
            }
        }

        // 3. Check direct audioUrl
        if (audioUrl.isNotBlank()) {
            val trimmed = audioUrl.trim()
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return sanitizeHttps(trimmed)
            }
            return trimmed
        }

        return null
    }

    private fun sanitizeHttps(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.startsWith("http://")) {
            trimmed.replaceFirst("http://", "https://")
        } else {
            trimmed
        }
    }
}

fun ApiSongDto.toSong(isLiked: Boolean = false, lastPlayedTimestamp: Long = 0L): Song {
    val artistName = artists?.primary?.joinToString(", ") { it.name ?: "" }
        ?.takeIf { it.isNotBlank() }
        ?: artists?.all?.joinToString(", ") { it.name ?: "" }?.takeIf { it.isNotBlank() }
        ?: "Unknown Artist"

    val bestImage = image?.find { it.quality.contains("500", ignoreCase = true) }?.url
        ?: image?.find { it.quality.contains("150", ignoreCase = true) }?.url
        ?: image?.lastOrNull()?.url
        ?: ""

    val dUrls = downloadUrl?.map { AudioQualityUrl(it.quality, it.url) } ?: emptyList()

    val durSec = duration?.toDoubleOrNull()?.toInt()
        ?: duration?.toIntOrNull()
        ?: 0

    val pCount = playCount?.toDoubleOrNull()?.toInt()
        ?: playCount?.toIntOrNull()
        ?: 0

    // Direct audio URL resolved if available
    val firstBestUrl = dUrls.find { it.quality.contains("320", ignoreCase = true) }?.url
        ?: dUrls.find { it.quality.contains("160", ignoreCase = true) }?.url
        ?: dUrls.lastOrNull()?.url
        ?: ""

    return Song(
        id = id,
        title = name.replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'"),
        artist = artistName.replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'"),
        album = (album?.name ?: "").replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'"),
        durationSeconds = durSec,
        imageUrl = bestImage,
        audioUrl = firstBestUrl,
        isLiked = isLiked,
        playCount = pCount,
        lastPlayedTimestamp = lastPlayedTimestamp,
        language = language ?: "",
        year = year ?: "",
        explicitContent = explicitContent ?: false,
        downloadUrls = dUrls
    )
}

fun GlobalSongItemDto.toSong(isLiked: Boolean = false): Song {
    val bestImage = image?.find { it.quality.contains("500", ignoreCase = true) }?.url
        ?: image?.lastOrNull()?.url
        ?: ""

    val artistName = primaryArtists?.takeIf { it.isNotBlank() }
        ?: singers?.takeIf { it.isNotBlank() }
        ?: description?.takeIf { it.isNotBlank() }
        ?: "Unknown Artist"

    return Song(
        id = id,
        title = title.replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'"),
        artist = artistName.replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'"),
        album = (album ?: "").replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'"),
        durationSeconds = 0,
        imageUrl = bestImage,
        audioUrl = "",
        isLiked = isLiked,
        language = language ?: "",
        year = "",
        explicitContent = false,
        downloadUrls = emptyList()
    )
}

data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val coverUrl: String? = null,
    val createdTimestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val songs: List<Song> = emptyList(),
    val isSpotifyImported: Boolean = false,
    val spotifyPlaylistId: String? = null,
    val spotifySnapshotId: String? = null,
    val lastSyncedAt: Long = 0L
) {
    val songCount: Int get() = songs.size
    val totalDurationMinutes: Int get() = songs.sumOf { it.durationSeconds } / 60
}

enum class RepeatMode {
    OFF, ALL, ONE
}
