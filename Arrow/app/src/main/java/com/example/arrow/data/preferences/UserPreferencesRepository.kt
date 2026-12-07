package com.example.arrow.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.arrow.game.engine.GraphicsQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "arrow_user_settings"
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserSettings(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
)

class UserPreferencesRepository(
    private val context: Context
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
    }

    val settingsFlow: Flow<UserSettings> = context.userSettingsDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { raw ->
            ThemePreference.entries.firstOrNull { it.name == raw }
        } ?: ThemePreference.SYSTEM

        val quality = prefs[Keys.GRAPHICS_QUALITY]?.let { raw ->
            GraphicsQuality.entries.firstOrNull { it.name == raw }
        } ?: GraphicsQuality.HIGH

        UserSettings(
            themePreference = theme,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            graphicsQuality = quality
        )
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.userSettingsDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.userSettingsDataStore.edit { it[Keys.GRAPHICS_QUALITY] = quality.name }
    }
}
