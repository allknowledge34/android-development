package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.model.TaskPriority
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.domain.TaskFilterCriteria
import com.example.firstapp.domain.TaskFilterEngine
import com.example.firstapp.domain.TaskFilterTab
import com.example.firstapp.domain.TaskSortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AllTasksUiState(
    val isLoading: Boolean = true,
    val criteria: TaskFilterCriteria = TaskFilterCriteria(),
    val tasks: List<TaskEntity> = emptyList(),
    val totalStoredTasks: Int = 0
)

class AllTasksViewModel(
    taskRepository: TaskRepository
) : ViewModel() {

    private val criteriaFlow = MutableStateFlow(TaskFilterCriteria())

    val uiState: StateFlow<AllTasksUiState> = combine(
        taskRepository.observeAllTasks(),
        criteriaFlow
    ) { allTasks, criteria ->
        AllTasksUiState(
            isLoading = false,
            criteria = criteria,
            tasks = TaskFilterEngine.filterAndSort(allTasks, criteria),
            totalStoredTasks = allTasks.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AllTasksUiState()
    )

    fun selectTab(tab: TaskFilterTab) {
        criteriaFlow.value = criteriaFlow.value.copy(tab = tab)
    }

    fun updateSearchQuery(query: String) {
        criteriaFlow.value = criteriaFlow.value.copy(searchQuery = query)
    }

    fun toggleCategory(category: TaskCategory) {
        val current = criteriaFlow.value.category
        criteriaFlow.value = criteriaFlow.value.copy(
            category = if (current == category) null else category
        )
    }

    fun togglePriority(priority: TaskPriority) {
        val current = criteriaFlow.value.priority
        criteriaFlow.value = criteriaFlow.value.copy(
            priority = if (current == priority) null else priority
        )
    }

    fun selectSortOption(sortOption: TaskSortOption) {
        criteriaFlow.value = criteriaFlow.value.copy(sortOption = sortOption)
    }

    fun clearFilters() {
        criteriaFlow.value = TaskFilterCriteria(tab = criteriaFlow.value.tab)
    }
}
