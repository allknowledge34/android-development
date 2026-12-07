package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.domain.DashboardSummary
import com.example.firstapp.domain.DateTimeUtils
import com.example.firstapp.domain.TaskStatisticsCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDateTime

data class DashboardUiState(
    val isLoading: Boolean = true,
    val greeting: String = "",
    val formattedDate: String = "",
    val totalStoredTasks: Int = 0,
    val summary: DashboardSummary = DashboardSummary(
        todayTotal = 0,
        todayCompleted = 0,
        todayPending = 0,
        dailyProgressPercent = 0,
        overdueTasks = emptyList(),
        priorityTasks = emptyList(),
        upcomingTasks = emptyList()
    )
)

class DashboardViewModel(
    taskRepository: TaskRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = taskRepository.observeAllTasks()
        .map { tasks ->
            val now = LocalDateTime.now()
            DashboardUiState(
                isLoading = false,
                greeting = DateTimeUtils.greetingForHour(now.hour),
                formattedDate = DateTimeUtils.formatDashboardDate(now.toLocalDate()),
                totalStoredTasks = tasks.size,
                summary = TaskStatisticsCalculator.calculateDashboardSummary(tasks, now)
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState(
                isLoading = true,
                greeting = DateTimeUtils.greetingForHour(LocalDateTime.now().hour),
                formattedDate = DateTimeUtils.formatDashboardDate()
            )
        )
}
