package com.example.data.spotify.remote

import android.util.Log
import com.example.data.spotify.auth.SpotifyAuthManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp Interceptor for the Spotify Web API.
 * Injects the Bearer access token into outgoing requests and handles automatic
 * token refresh on 401 Unauthorized as well as rate limit backoff on 429 Too Many Requests.
 */
class SpotifyAuthInterceptor(
    private val tokenProvider: () -> String?,
    private val onTokenExpired: (() -> String?)? = null
) : Interceptor {

    companion object {
        private const val TAG = "SpotifyAuthInterceptor"
        private const val HEADER_AUTHORIZATION = "Authorization"
        private const val HEADER_ACCEPT = "Accept"
        private const val HEADER_RETRY_AFTER = "Retry-After"
    }

    /**
     * Convenience constructor taking a SpotifyAuthManager
     */
    constructor(authManager: SpotifyAuthManager) : this(
        tokenProvider = { authManager.getValidAccessTokenSync() },
        onTokenExpired = { authManager.refreshAccessTokenSync() }
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Inject Authorization header if not present
        val requestBuilder = originalRequest.newBuilder()
            .header(HEADER_ACCEPT, "application/json")

        var token = tokenProvider()
        if (!token.isNullOrBlank() && originalRequest.header(HEADER_AUTHORIZATION) == null) {
            requestBuilder.header(HEADER_AUTHORIZATION, "Bearer $token")
        }

        var response = chain.proceed(requestBuilder.build())

        // Handle 401 Unauthorized (expired or invalid token)
        if (response.code == 401 && onTokenExpired != null) {
            Log.w(TAG, "Received 401 Unauthorized from Spotify API. Attempting token refresh...")
            response.close()

            val newToken = onTokenExpired.invoke()
            if (!newToken.isNullOrBlank()) {
                Log.d(TAG, "Token refreshed successfully, retrying request...")
                val retryRequest = originalRequest.newBuilder()
                    .header(HEADER_AUTHORIZATION, "Bearer $newToken")
                    .header(HEADER_ACCEPT, "application/json")
                    .build()
                response = chain.proceed(retryRequest)
            } else {
                Log.e(TAG, "Failed to refresh token after 401 response.")
                // Re-proceed with original request so caller gets the original error code
                return chain.proceed(requestBuilder.build())
            }
        }

        // Handle 429 Too Many Requests (rate limiting backoff)
        if (response.code == 429) {
            val retryAfterSeconds = response.header(HEADER_RETRY_AFTER)?.toLongOrNull() ?: 2L
            Log.w(TAG, "Spotify API rate limit (429). Retrying after $retryAfterSeconds seconds...")
            response.close()

            try {
                Thread.sleep(retryAfterSeconds * 1000L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }

            response = chain.proceed(requestBuilder.build())
        }

        return response
    }
}
