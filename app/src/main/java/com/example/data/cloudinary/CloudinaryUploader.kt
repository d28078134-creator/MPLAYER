package com.example.data.cloudinary

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.InputStream
import java.util.concurrent.TimeUnit

/**
 * Cloudinary image uploader using unsigned upload presets.
 * Uploads media directly to Cloudinary and returns the secure URL.
 */
object CloudinaryUploader {

    private const val TAG = "CloudinaryUploader"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun getCloudName(): String {
        return try {
            BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
        } catch (_: Exception) {
            ""
        }.ifBlank { "wqzh7qqg" }
    }

    fun getUploadPreset(): String {
        return try {
            BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()
        } catch (_: Exception) {
            ""
        }.ifBlank { "mplayer_upload" }
    }

    /**
     * Upload an image from an Android content Uri to Cloudinary.
     *
     * @param context Application or Activity context to resolve ContentResolver
     * @param imageUri Uri of the selected image
     * @param folder Optional folder in Cloudinary (e.g. "profiles", "playlists")
     * @return Result containing the secure HTTPS URL on success, or an Exception on failure
     */
    suspend fun uploadImage(
        context: Context,
        imageUri: Uri,
        folder: String = "profiles"
    ): Result<String> = uploadMedia(context, imageUri, resourceType = "image", folder = folder)

    /**
     * Upload an audio file from an Android content Uri to Cloudinary.
     * In Cloudinary, audio and video are processed under the 'video' resource_type endpoint.
     *
     * @param context Application or Activity context to resolve ContentResolver
     * @param audioUri Uri of the selected audio file
     * @param folder Optional folder in Cloudinary (e.g. "songs", "audio")
     * @return Result containing the secure HTTPS URL on success, or an Exception on failure
     */
    suspend fun uploadAudio(
        context: Context,
        audioUri: Uri,
        folder: String = "songs"
    ): Result<String> = uploadMedia(context, audioUri, resourceType = "video", folder = folder)

    /**
     * Core unsigned multipart uploader for media files.
     */
    suspend fun uploadMedia(
        context: Context,
        mediaUri: Uri,
        resourceType: String = "image",
        folder: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cloudName = getCloudName()
            val preset = getUploadPreset()

            if (cloudName.isBlank() || preset.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Cloudinary configuration missing. Please verify CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET.")
                )
            }

            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(mediaUri) ?: if (resourceType == "video") "audio/mpeg" else "image/jpeg"
            val inputStream: InputStream = contentResolver.openInputStream(mediaUri)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read media from selected URI"))

            val mediaBytes = inputStream.use { it.readBytes() }
            if (mediaBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected media file is empty"))
            }

            val uploadUrl = "https://api.cloudinary.com/v1_1/$cloudName/$resourceType/upload"

            val mediaType = mimeType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
            val fileBody = mediaBytes.toRequestBody(mediaType)

            val extension = when {
                mimeType.contains("mp3", ignoreCase = true) -> ".mp3"
                mimeType.contains("wav", ignoreCase = true) -> ".wav"
                mimeType.contains("m4a", ignoreCase = true) -> ".m4a"
                mimeType.contains("aac", ignoreCase = true) -> ".aac"
                mimeType.contains("flac", ignoreCase = true) -> ".flac"
                mimeType.contains("ogg", ignoreCase = true) -> ".ogg"
                mimeType.contains("png", ignoreCase = true) -> ".png"
                mimeType.contains("webp", ignoreCase = true) -> ".webp"
                else -> if (resourceType == "video") ".mp3" else ".jpg"
            }
            val fileName = "upload_${System.currentTimeMillis()}$extension"

            val multipartBuilder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", preset)
                .addFormDataPart("file", fileName, fileBody)

            if (folder.isNotBlank()) {
                multipartBuilder.addFormDataPart("folder", folder)
            }

            val request = Request.Builder()
                .url(uploadUrl)
                .post(multipartBuilder.build())
                .build()

            Log.i(TAG, "Starting Cloudinary ($resourceType) upload to $uploadUrl (preset: $preset, folder: $folder)...")

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    Log.e(TAG, "Cloudinary upload failed (HTTP ${response.code}): $responseBody")
                    val errorMsg = try {
                        val json = JSONObject(responseBody)
                        json.optJSONObject("error")?.optString("message") ?: "HTTP ${response.code}"
                    } catch (_: Exception) {
                        "HTTP ${response.code}: $responseBody"
                    }
                    return@withContext Result.failure(Exception("Cloudinary upload failed: $errorMsg"))
                }

                val json = JSONObject(responseBody)
                val secureUrl = json.optString("secure_url", "").ifBlank {
                    json.optString("url", "")
                }

                if (secureUrl.isNotBlank()) {
                    Log.i(TAG, "Cloudinary upload successful! URL: $secureUrl")
                    Result.success(secureUrl)
                } else {
                    Log.e(TAG, "No secure_url found in Cloudinary response: $responseBody")
                    Result.failure(Exception("Upload succeeded but no secure URL was returned by Cloudinary"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cloudinary upload error: ${e.message}", e)
            Result.failure(e)
        }
    }
}
