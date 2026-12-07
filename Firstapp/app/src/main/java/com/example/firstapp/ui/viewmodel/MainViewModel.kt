package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.local.SettingsPreferences
import com.example.firstapp.data.model.AppSettings
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.di.AppContainer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiFeedbackEvent {
    data class TaskDeleted(val task: TaskEntity) : UiFeedbackEvent
    data class Message(val text: String) : UiFeedbackEvent
}

class MainViewModel(
    private val taskRepository: TaskRepository,
    settingsPreferences: SettingsPreferences
) : ViewModel() {

    val appSettings: StateFlow<AppSettings> = settingsPreferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    private val _taskPendingDeletion = MutableStateFlow<TaskEntity?>(null)
    val taskPendingDeletion: StateFlow<TaskEntity?> = _taskPendingDeletion.asStateFlow()

    private val _feedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents = _feedbackEvents.asSharedFlow()

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val updated = taskRepository.toggleTaskCompletion(task)
            val statusMsg = if (updated.isCompleted) {
                "\"${updated.title}\" marked completed"
            } else {
                "\"${updated.title}\" marked pending"
            }
            _feedbackEvents.tryEmit(UiFeedbackEvent.Message(statusMsg))
        }
    }

    fun requestDeleteTask(task: TaskEntity) {
        _taskPendingDeletion.value = task
    }

    fun dismissDeleteDialog() {
        _taskPendingDeletion.value = null
    }

    fun confirmDeleteTask() {
        val target = _taskPendingDeletion.value ?: return
        _taskPendingDeletion.value = null
        viewModelScope.launch {
            taskRepository.deleteTask(target)
            _feedbackEvents.tryEmit(UiFeedbackEvent.TaskDeleted(target))
        }
    }

    fun undoDeleteTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.restoreTask(task)
            _feedbackEvents.tryEmit(UiFeedbackEvent.Message("Restored \"${task.title}\""))
        }
    }

    fun emitMessage(message: String) {
        _feedbackEvents.tryEmit(UiFeedbackEvent.Message(message))
    }

    fun notifyExternalDelete(task: TaskEntity) {
        _feedbackEvents.tryEmit(UiFeedbackEvent.TaskDeleted(task))
    }
}

class TaskFlowViewModelFactory(
    private val container: AppContainer,
    private val appVersion: String = "1.0"
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> {
                MainViewModel(container.taskRepository, container.settingsPreferences) as T
            }
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(container.taskRepository) as T
            }
            modelClass.isAssignableFrom(AllTasksViewModel::class.java) -> {
                AllTasksViewModel(container.taskRepository) as T
            }
            modelClass.isAssignableFrom(CalendarViewModel::class.java) -> {
                CalendarViewModel(container.taskRepository, container.settingsPreferences) as T
            }
            modelClass.isAssignableFrom(StatisticsViewModel::class.java) -> {
                StatisticsViewModel(container.taskRepository, container.settingsPreferences) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    settingsPreferences = container.settingsPreferences,
                    taskRepository = container.taskRepository,
                    appVersion = appVersion
                ) as T
            }
            modelClass.isAssignableFrom(AddEditTaskViewModel::class.java) -> {
                AddEditTaskViewModel(container.taskRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
