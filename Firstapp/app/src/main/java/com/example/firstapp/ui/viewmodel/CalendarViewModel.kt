package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.local.SettingsPreferences
import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.domain.DateTimeUtils
import com.example.firstapp.domain.TaskFilterEngine
import com.example.firstapp.domain.TaskSortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val isLoading: Boolean = true,
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val startOfWeek: StartOfWeek = StartOfWeek.MONDAY,
    val calendarCells: List<LocalDate?> = emptyList(),
    val tasksByDate: Map<LocalDate, List<TaskEntity>> = emptyMap(),
    val selectedDateTasks: List<TaskEntity> = emptyList()
)

class CalendarViewModel(
    taskRepository: TaskRepository,
    settingsPreferences: SettingsPreferences
) : ViewModel() {

    private val currentMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<CalendarUiState> = combine(
        taskRepository.observeAllTasks(),
        settingsPreferences.settingsFlow,
        currentMonthFlow,
        selectedDateFlow
    ) { allTasks, settings, month, selectedDate ->
        val grouped = allTasks
            .filter { it.dueLocalDate != null }
            .groupBy { it.dueLocalDate!! }

        val selectedTasks = TaskFilterEngine.sortTasks(
            grouped[selectedDate].orEmpty(),
            TaskSortOption.DATE_ASC
        )

        CalendarUiState(
            isLoading = false,
            currentMonth = month,
            selectedDate = selectedDate,
            startOfWeek = settings.startOfWeek,
            calendarCells = DateTimeUtils.buildMonthCalendarCells(month, settings.startOfWeek),
            tasksByDate = grouped,
            selectedDateTasks = selectedTasks
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    fun previousMonth() {
        val next = currentMonthFlow.value.minusMonths(1)
        currentMonthFlow.value = next
    }

    fun nextMonth() {
        val next = currentMonthFlow.value.plusMonths(1)
        currentMonthFlow.value = next
    }

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
        currentMonthFlow.value = YearMonth.from(date)
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        selectedDateFlow.value = today
        currentMonthFlow.value = YearMonth.from(today)
    }
}
