package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.local.SettingsPreferences
import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.domain.TaskStatistics
import com.example.firstapp.domain.TaskStatisticsCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatisticsUiState(
    val isLoading: Boolean = true,
    val startOfWeek: StartOfWeek = StartOfWeek.MONDAY,
    val statistics: TaskStatistics = TaskStatistics(
        totalTasks = 0,
        completedTasks = 0,
        pendingTasks = 0,
        overdueTasks = 0,
        completionPercentage = 0,
        weeklyProductivity = emptyList(),
        monthlyProductivity = emptyList(),
        weeklyCompletedTotal = 0,
        weeklyScheduledTotal = 0,
        monthlyCompletedTotal = 0,
        monthlyScheduledTotal = 0,
        categoryBreakdown = emptyList()
    )
)

class StatisticsViewModel(
    taskRepository: TaskRepository,
    settingsPreferences: SettingsPreferences
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = combine(
        taskRepository.observeAllTasks(),
        settingsPreferences.settingsFlow
    ) { tasks, settings ->
        StatisticsUiState(
            isLoading = false,
            startOfWeek = settings.startOfWeek,
            statistics = TaskStatisticsCalculator.calculateStatistics(
                tasks = tasks,
                startOfWeek = settings.startOfWeek
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState()
    )
}
