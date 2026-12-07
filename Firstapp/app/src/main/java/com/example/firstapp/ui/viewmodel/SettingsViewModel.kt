package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.local.SettingsPreferences
import com.example.firstapp.data.model.AppSettings
import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.model.ThemeMode
import com.example.firstapp.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val appVersion: String = "1.0"
)

class SettingsViewModel(
    private val settingsPreferences: SettingsPreferences,
    private val taskRepository: TaskRepository,
    private val appVersion: String
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = settingsPreferences.settingsFlow
        .map { settings ->
            SettingsUiState(
                settings = settings,
                appVersion = appVersion
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(appVersion = appVersion)
        )

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsPreferences.setThemeMode(themeMode)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setNotificationsEnabled(enabled)
            taskRepository.rescheduleAllReminders()
        }
    }

    fun setStartOfWeek(startOfWeek: StartOfWeek) {
        viewModelScope.launch {
            settingsPreferences.setStartOfWeek(startOfWeek)
        }
    }
}
