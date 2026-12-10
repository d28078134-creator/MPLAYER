package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mplayer_settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val KEY_STREAMING_QUALITY = stringPreferencesKey("streaming_quality")
        val KEY_EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val KEY_AUDIO_NORMALIZATION = booleanPreferencesKey("audio_normalization")
        val KEY_PURE_AMOLED = booleanPreferencesKey("pure_amoled")
        val KEY_CROSSFADE = booleanPreferencesKey("crossfade")
        val KEY_SLEEP_TIMER = intPreferencesKey("sleep_timer")
        val KEY_AUTOPLAY = booleanPreferencesKey("autoplay_recommended")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")

        // Customize MPLAYER keys
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // "dark", "light", "amoled"
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color") // "green", "ocean", "purple", "red", "orange", "amber"
        val KEY_HOME_RECENTLY_PLAYED = booleanPreferencesKey("home_recently_played")
        val KEY_HOME_TAMIL_HITS = booleanPreferencesKey("home_tamil_hits")
        val KEY_HOME_MELODIES = booleanPreferencesKey("home_melodies")
        val KEY_HOME_MASS = booleanPreferencesKey("home_mass")
        val KEY_HOME_ROMANTIC = booleanPreferencesKey("home_romantic")
        val KEY_HOME_90S = booleanPreferencesKey("home_90s")
        val KEY_HOME_PLAYLISTS = booleanPreferencesKey("home_playlists")
        val KEY_MINI_PLAYER_ENABLED = booleanPreferencesKey("mini_player_enabled")
        val KEY_MINI_PLAYER_ARTWORK = booleanPreferencesKey("mini_player_artwork")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_LARGER_TEXT = booleanPreferencesKey("larger_text")
        val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    }

    val streamingQuality: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_STREAMING_QUALITY] ?: "High (320 kbps AAC)"
    }

    val equalizerPreset: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_EQUALIZER_PRESET] ?: "Bass Boost + Clear Vocals"
    }

    val audioNormalization: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUDIO_NORMALIZATION] ?: true
    }

    val pureAmoled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_PURE_AMOLED] ?: true
    }

    val crossfade: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_CROSSFADE] ?: false
    }

    val autoplay: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUTOPLAY] ?: true
    }

    val userName: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_USER_NAME] ?: "Tamil Music Enthusiast"
    }

    val userEmail: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_USER_EMAIL] ?: "user@mplayer.audio"
    }

    val themeMode: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_THEME_MODE] ?: "dark"
    }

    val accentColor: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_ACCENT_COLOR] ?: "green"
    }

    val homeShowRecentlyPlayed: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_RECENTLY_PLAYED] ?: true
    }

    val homeShowTamilHits: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_TAMIL_HITS] ?: true
    }

    val homeShowMelodies: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_MELODIES] ?: true
    }

    val homeShowMass: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_MASS] ?: true
    }

    val homeShowRomantic: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_ROMANTIC] ?: true
    }

    val homeShow90s: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_90S] ?: true
    }

    val homeShowPlaylists: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HOME_PLAYLISTS] ?: true
    }

    val miniPlayerEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_MINI_PLAYER_ENABLED] ?: true
    }

    val miniPlayerArtwork: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_MINI_PLAYER_ARTWORK] ?: true
    }

    val appLanguage: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_APP_LANGUAGE] ?: "system"
    }

    val largerText: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_LARGER_TEXT] ?: false
    }

    val reducedMotion: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_REDUCED_MOTION] ?: false
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode
        }
    }

    suspend fun setAccentColor(color: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ACCENT_COLOR] = color
        }
    }

    suspend fun setHomeSectionVisibility(sectionKey: String, visible: Boolean) {
        context.dataStore.edit { preferences ->
            when (sectionKey) {
                "recently_played" -> preferences[KEY_HOME_RECENTLY_PLAYED] = visible
                "tamil_hits" -> preferences[KEY_HOME_TAMIL_HITS] = visible
                "melodies" -> preferences[KEY_HOME_MELODIES] = visible
                "mass" -> preferences[KEY_HOME_MASS] = visible
                "romantic" -> preferences[KEY_HOME_ROMANTIC] = visible
                "tamil_90s" -> preferences[KEY_HOME_90S] = visible
                "playlists" -> preferences[KEY_HOME_PLAYLISTS] = visible
            }
        }
    }

    suspend fun setMiniPlayerEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_MINI_PLAYER_ENABLED] = enabled
        }
    }

    suspend fun setMiniPlayerArtwork(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_MINI_PLAYER_ARTWORK] = enabled
        }
    }

    suspend fun setAppLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_APP_LANGUAGE] = language
        }
    }

    suspend fun setLargerText(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LARGER_TEXT] = enabled
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_REDUCED_MOTION] = enabled
        }
    }

    suspend fun resetCustomization() {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = "dark"
            preferences[KEY_ACCENT_COLOR] = "green"
            preferences[KEY_HOME_RECENTLY_PLAYED] = true
            preferences[KEY_HOME_TAMIL_HITS] = true
            preferences[KEY_HOME_MELODIES] = true
            preferences[KEY_HOME_MASS] = true
            preferences[KEY_HOME_ROMANTIC] = true
            preferences[KEY_HOME_90S] = true
            preferences[KEY_HOME_PLAYLISTS] = true
            preferences[KEY_MINI_PLAYER_ENABLED] = true
            preferences[KEY_MINI_PLAYER_ARTWORK] = true
            preferences[KEY_APP_LANGUAGE] = "system"
            preferences[KEY_LARGER_TEXT] = false
            preferences[KEY_REDUCED_MOTION] = false
        }
    }

    suspend fun setStreamingQuality(quality: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_STREAMING_QUALITY] = quality
        }
    }

    suspend fun setEqualizerPreset(preset: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQUALIZER_PRESET] = preset
        }
    }

    suspend fun setAudioNormalization(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUDIO_NORMALIZATION] = enabled
        }
    }

    suspend fun setPureAmoled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PURE_AMOLED] = enabled
        }
    }

    suspend fun setCrossfade(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_CROSSFADE] = enabled
        }
    }

    suspend fun setAutoplay(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUTOPLAY] = enabled
        }
    }

    suspend fun setUserProfile(name: String, email: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_USER_NAME] = name
            preferences[KEY_USER_EMAIL] = email
        }
    }
}
