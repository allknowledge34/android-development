package com.example.firstapp.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.firstapp.data.model.AppSettings
import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "taskflow_settings")

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val START_OF_WEEK = stringPreferencesKey("start_of_week")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        val startOfWeek = prefs[Keys.START_OF_WEEK]
            ?.let { runCatching { StartOfWeek.valueOf(it) }.getOrNull() }
            ?: StartOfWeek.MONDAY

        AppSettings(
            themeMode = themeMode,
            notificationsEnabled = notificationsEnabled,
            startOfWeek = startOfWeek
        )
    }

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setStartOfWeek(startOfWeek: StartOfWeek) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.START_OF_WEEK] = startOfWeek.name
        }
    }
}
