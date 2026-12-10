package com.example.data.local

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.AudioQualityUrl
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LocalMediaScanner {
    private const val TAG = "LocalMediaScanner"

    fun hasStoragePermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun scanDeviceSongs(context: Context): List<Song> = withContext(Dispatchers.IO) {
        if (!hasStoragePermission(context)) {
            Log.w(TAG, "Storage permission not granted. Cannot scan local songs.")
            return@withContext emptyList()
        }

        val songsList = mutableListOf<Song>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.YEAR
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 5000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)

                val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Unknown Title"
                    val rawArtist = cursor.getString(artistCol) ?: "<unknown>"
                    val artist = if (rawArtist.equals("<unknown>", ignoreCase = true)) "Unknown Artist" else rawArtist
                    val album = cursor.getString(albumCol) ?: "Unknown Album"
                    val durationMs = cursor.getLong(durationCol)
                    val dataPath = cursor.getString(dataCol) ?: ""
                    val albumId = cursor.getLong(albumIdCol)
                    val year = if (yearCol != -1) cursor.getString(yearCol) ?: "" else ""

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    ).toString()

                    val artworkUri = try {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } catch (e: Exception) {
                        ""
                    }

                    val durationSeconds = (durationMs / 1000).toInt().coerceAtLeast(0)

                    val playableUri = if (contentUri.isNotBlank()) contentUri else "file://$dataPath"

                    val song = Song(
                        id = "local_$mediaId",
                        title = title.trim(),
                        artist = artist.trim(),
                        album = album.trim(),
                        durationSeconds = durationSeconds,
                        imageUrl = artworkUri,
                        audioUrl = playableUri,
                        isLiked = false,
                        playCount = 0,
                        lastPlayedTimestamp = 0L,
                        language = "Local",
                        year = year,
                        explicitContent = false,
                        downloadUrls = listOf(AudioQualityUrl("Local Lossless", playableUri))
                    )
                    songsList.add(song)
                }
            }
            Log.d(TAG, "Scanned ${songsList.size} local device songs successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning MediaStore for audio files: ${e.message}", e)
        }

        return@withContext songsList
    }
}
