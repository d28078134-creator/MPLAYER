package com.example.data.spotify.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.data.spotify.model.SpotifyAuthTokens
import com.example.data.spotify.model.SpotifyUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class SpotifyAuthState {
    object Disconnected : SpotifyAuthState()
    object Connecting : SpotifyAuthState()
    data class Connected(val user: SpotifyUser) : SpotifyAuthState()
    data class Error(val message: String) : SpotifyAuthState()
}

class SpotifyAuthManager(private val context: Context) {

    companion object {
        private const val TAG = "SpotifyAuthManager"
        private const val PREFS_NAME = "mplayer_spotify_auth_secure"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_CODE_VERIFIER = "code_verifier"
        private const val KEY_STATE = "oauth_state"
        private const val KEY_USER_ID = "spotify_user_id"
        private const val KEY_USER_NAME = "spotify_user_name"
        private const val KEY_USER_EMAIL = "spotify_user_email"
        private const val KEY_USER_AVATAR = "spotify_user_avatar"
        private const val KEY_CUSTOM_CLIENT_ID = "custom_spotify_client_id"

        const val REDIRECT_URI = "mplayer://spotify-callback"
        const val SCOPES = "playlist-read-private playlist-read-collaborative user-read-private user-read-email user-library-read"
        const val AUTH_URL = "https://accounts.spotify.com/authorize"
        const val TOKEN_URL = "https://accounts.spotify.com/api/token"
        const val API_BASE_URL = "https://api.spotify.com/v1"

        // Default Spotify Client ID (developer-configurable in settings)
        const val DEFAULT_CLIENT_ID = "3f82e70e9f1a4e1d8284693bdf483b87"

        @Volatile
        private var INSTANCE: SpotifyAuthManager? = null

        fun getInstance(context: Context): SpotifyAuthManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SpotifyAuthManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _authState = MutableStateFlow<SpotifyAuthState>(SpotifyAuthState.Disconnected)
    val authState: StateFlow<SpotifyAuthState> = _authState.asStateFlow()

    private val _spotifyUser = MutableStateFlow<SpotifyUser?>(null)
    val spotifyUser: StateFlow<SpotifyUser?> = _spotifyUser.asStateFlow()

    init {
        restoreSession()
    }

    fun getClientId(): String {
        val custom = prefs.getString(KEY_CUSTOM_CLIENT_ID, null)?.trim()
        if (!custom.isNullOrBlank()) return custom
        val buildConfigClientId = try {
            com.example.BuildConfig.SPOTIFY_CLIENT_ID.trim()
        } catch (_: Exception) { "" }
        return if (buildConfigClientId.isNotBlank()) buildConfigClientId else DEFAULT_CLIENT_ID
    }

    fun setCustomClientId(clientId: String) {
        prefs.edit().putString(KEY_CUSTOM_CLIENT_ID, clientId.trim()).apply()
    }

    private fun restoreSession() {
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val userId = prefs.getString(KEY_USER_ID, null)
        val userName = prefs.getString(KEY_USER_NAME, null)

        if (!accessToken.isNullOrBlank() && !userId.isNullOrBlank()) {
            val user = SpotifyUser(
                id = userId,
                displayName = userName ?: "Spotify User",
                email = prefs.getString(KEY_USER_EMAIL, "") ?: "",
                imageUrl = prefs.getString(KEY_USER_AVATAR, null),
                uri = "spotify:user:$userId"
            )
            _spotifyUser.value = user
            _authState.value = SpotifyAuthState.Connected(user)
        } else {
            _authState.value = SpotifyAuthState.Disconnected
        }
    }

    /**
     * Generates PKCE code verifier (cryptographically random 64-char string)
     */
    private fun generateCodeVerifier(): String {
        val secureRandom = SecureRandom()
        val code = ByteArray(32)
        secureRandom.nextBytes(code)
        return Base64.encodeToString(code, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    /**
     * Generates S256 code challenge from the code verifier
     */
    private fun generateCodeChallenge(verifier: String): String {
        val bytes = verifier.toByteArray(StandardCharsets.US_ASCII)
        val messageDigest = MessageDigest.getInstance("SHA-256")
        messageDigest.update(bytes, 0, bytes.size)
        val digest = messageDigest.digest()
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    /**
     * Initiates Spotify OAuth 2.0 PKCE flow by opening the Spotify authorization page.
     */
    fun initiateLogin(activityContext: Context) {
        _authState.value = SpotifyAuthState.Connecting

        val codeVerifier = generateCodeVerifier()
        val codeChallenge = generateCodeChallenge(codeVerifier)
        val state = UUID.randomUUID().toString()

        prefs.edit()
            .putString(KEY_CODE_VERIFIER, codeVerifier)
            .putString(KEY_STATE, state)
            .apply()

        val authUri = Uri.parse(AUTH_URL).buildUpon()
            .appendQueryParameter("client_id", getClientId())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", SCOPES)
            .build()

        try {
            val intent = Intent(Intent.ACTION_VIEW, authUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            activityContext.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch Spotify Auth browser: ${e.message}", e)
            _authState.value = SpotifyAuthState.Error("Could not open web browser for Spotify login")
        }
    }

    /**
     * Handles the deep link redirect from Spotify (mplayer://spotify-callback?code=...&state=...)
     */
    suspend fun handleAuthCallback(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        if (uri.scheme != "mplayer" || uri.host != "spotify-callback") {
            return@withContext false
        }

        val error = uri.getQueryParameter("error")
        if (error != null) {
            Log.w(TAG, "Spotify authorization error: $error")
            _authState.value = SpotifyAuthState.Error("Spotify login cancelled or denied: $error")
            return@withContext false
        }

        val code = uri.getQueryParameter("code")
        val returnedState = uri.getQueryParameter("state")
        val savedState = prefs.getString(KEY_STATE, null)

        if (code == null) {
            _authState.value = SpotifyAuthState.Error("No authorization code received from Spotify")
            return@withContext false
        }

        if (returnedState == null || returnedState != savedState) {
            Log.e(TAG, "OAuth state mismatch: returned=$returnedState, saved=$savedState")
            _authState.value = SpotifyAuthState.Error("Security verification failed (state mismatch)")
            return@withContext false
        }

        val codeVerifier = prefs.getString(KEY_CODE_VERIFIER, null)
        if (codeVerifier == null) {
            _authState.value = SpotifyAuthState.Error("Missing PKCE code verifier")
            return@withContext false
        }

        exchangeCodeForTokens(code, codeVerifier)
    }

    /**
     * Allows processing a callback URL or code entered manually by the user
     * in cases where the browser doesn't automatically hand off custom deep links.
     */
    suspend fun handleManualCallbackInput(rawInput: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return@withContext false

        val code: String
        val state: String?

        if (trimmed.startsWith("mplayer://") || trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            val uri = Uri.parse(trimmed)
            val err = uri.getQueryParameter("error")
            if (err != null) {
                _authState.value = SpotifyAuthState.Error("Spotify login cancelled or denied: $err")
                return@withContext false
            }
            code = uri.getQueryParameter("code") ?: trimmed
            state = uri.getQueryParameter("state")
        } else {
            code = trimmed
            state = null
        }

        val savedState = prefs.getString(KEY_STATE, null)
        if (state != null && savedState != null && state != savedState) {
            Log.w(TAG, "OAuth state mismatch on manual callback: returned=$state, saved=$savedState")
        }

        var codeVerifier = prefs.getString(KEY_CODE_VERIFIER, null)
        if (codeVerifier == null) {
            // Generate fallback verifier if user initiated directly
            codeVerifier = generateCodeVerifier()
            prefs.edit().putString(KEY_CODE_VERIFIER, codeVerifier).apply()
        }

        _authState.value = SpotifyAuthState.Connecting
        exchangeCodeForTokens(code, codeVerifier)
    }

    /**
     * Exchanges auth code + PKCE code verifier for access token and refresh token
     */
    private suspend fun exchangeCodeForTokens(code: String, codeVerifier: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val formBody = FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("client_id", getClientId())
                .add("code_verifier", codeVerifier)
                .build()

            val request = Request.Builder()
                .url(TOKEN_URL)
                .post(formBody)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Token exchange failed: HTTP ${response.code} $body")
                val errorMsg = try {
                    JSONObject(body).optString("error_description", "Token exchange failed")
                } catch (e: Exception) {
                    "Authentication error (${response.code})"
                }
                _authState.value = SpotifyAuthState.Error(errorMsg)
                return@withContext false
            }

            val json = JSONObject(body)
            val accessToken = json.getString("access_token")
            val refreshToken = json.optString("refresh_token", null)
            val expiresIn = json.getLong("expires_in")
            val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)

            prefs.edit()
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .apply {
                    if (!refreshToken.isNullOrBlank()) {
                        putString(KEY_REFRESH_TOKEN, refreshToken)
                    }
                }
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .remove(KEY_CODE_VERIFIER)
                .remove(KEY_STATE)
                .apply()

            // Fetch user profile from Spotify API
            fetchUserProfile(accessToken)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Exception during token exchange: ${e.message}", e)
            _authState.value = SpotifyAuthState.Error("Failed to connect: ${e.localizedMessage}")
            false
        }
    }

    /**
     * Refreshes the access token using the stored refresh token (synchronous)
     */
    fun refreshAccessTokenSync(): String? {
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return null

        try {
            val formBody = FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("refresh_token", refreshToken)
                .add("client_id", getClientId())
                .build()

            val request = Request.Builder()
                .url(TOKEN_URL)
                .post(formBody)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Failed to refresh token: HTTP ${response.code} $body")
                return null
            }

            val json = JSONObject(body)
            val newAccessToken = json.getString("access_token")
            val newRefreshToken = json.optString("refresh_token", null)
            val expiresIn = json.getLong("expires_in")
            val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)

            val editor = prefs.edit()
                .putString(KEY_ACCESS_TOKEN, newAccessToken)
                .putLong(KEY_EXPIRES_AT, expiresAt)

            if (!newRefreshToken.isNullOrBlank()) {
                editor.putString(KEY_REFRESH_TOKEN, newRefreshToken)
            }
            editor.apply()

            return newAccessToken
        } catch (e: Exception) {
            Log.e(TAG, "Exception refreshing token: ${e.message}", e)
            return null
        }
    }

    /**
     * Refreshes the access token using the stored refresh token
     */
    suspend fun refreshAccessToken(): String? = withContext(Dispatchers.IO) {
        refreshAccessTokenSync()
    }

    fun getAccessTokenSync(): String? {
        return prefs.getString(KEY_ACCESS_TOKEN, null)
    }

    fun isTokenExpired(): Boolean {
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        return System.currentTimeMillis() >= (expiresAt - 60_000)
    }

    fun getValidAccessTokenSync(): String? {
        val token = getAccessTokenSync() ?: return null
        return if (isTokenExpired()) {
            refreshAccessTokenSync() ?: token
        } else {
            token
        }
    }

    /**
     * Returns a valid Spotify access token, automatically refreshing if expired.
     */
    suspend fun getValidAccessToken(): String? = withContext(Dispatchers.IO) {
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return@withContext null
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)

        // If expires in less than 60 seconds, refresh
        if (System.currentTimeMillis() >= (expiresAt - 60_000)) {
            Log.d(TAG, "Spotify access token expired or close to expiry, refreshing...")
            refreshAccessToken()
        } else {
            accessToken
        }
    }

    /**
     * Fetches current Spotify user profile from /v1/me
     */
    suspend fun fetchUserProfile(tokenOverride: String? = null): SpotifyUser? = withContext(Dispatchers.IO) {
        val token = tokenOverride ?: getValidAccessToken() ?: return@withContext null

        try {
            val request = Request.Builder()
                .url("$API_BASE_URL/me")
                .header("Authorization", "Bearer $token")
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Failed to fetch Spotify user profile: HTTP ${response.code}")
                return@withContext null
            }

            val json = JSONObject(body)
            val id = json.getString("id")
            val displayName = json.optString("display_name", id)
            val email = json.optString("email", "")
            val uri = json.optString("uri", "spotify:user:$id")
            val product = json.optString("product", "free")

            val images = json.optJSONArray("images")
            val imageUrl = if (images != null && images.length() > 0) {
                images.getJSONObject(0).optString("url", null)
            } else null

            val user = SpotifyUser(
                id = id,
                displayName = displayName.ifBlank { id },
                email = email,
                imageUrl = imageUrl,
                uri = uri,
                product = product
            )

            prefs.edit()
                .putString(KEY_USER_ID, id)
                .putString(KEY_USER_NAME, displayName)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_AVATAR, imageUrl)
                .apply()

            _spotifyUser.value = user
            _authState.value = SpotifyAuthState.Connected(user)
            user
        } catch (e: Exception) {
            Log.e(TAG, "Exception fetching Spotify profile: ${e.message}", e)
            null
        }
    }

    /**
     * Disconnects Spotify connection without touching MPLAYER imported playlists.
     */
    fun disconnect() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_AVATAR)
            .remove(KEY_CODE_VERIFIER)
            .remove(KEY_STATE)
            .apply()

        _spotifyUser.value = null
        _authState.value = SpotifyAuthState.Disconnected
        Log.i(TAG, "Spotify disconnected successfully")
    }

    fun isConnected(): Boolean {
        return _authState.value is SpotifyAuthState.Connected && !prefs.getString(KEY_ACCESS_TOKEN, null).isNullOrBlank()
    }
}
