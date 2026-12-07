package com.example.firstapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firstapp.data.model.SaveTaskResult
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.model.TaskPriority
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.domain.TaskValidation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class AddEditUiState(
    val isLoading: Boolean = false,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val taskId: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    val title: String = "",
    val description: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = LocalDate.now(),
    val dueTime: LocalTime? = null,
    val isReminderEnabled: Boolean = false,
    val isCompleted: Boolean = false,
    val titleError: String? = null,
    val reminderError: String? = null,
    val formError: String? = null
)

sealed interface AddEditEvent {
    data class Saved(val isNew: Boolean, val title: String) : AddEditEvent
    data class Deleted(val task: TaskEntity) : AddEditEvent
}

class AddEditTaskViewModel(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AddEditEvent>(extraBufferCapacity = 2)
    val events = _events.asSharedFlow()

    private var initializedKey: String? = null
    private var loadedOriginalTask: TaskEntity? = null

    fun initialize(taskId: Long, initialDateEpochDay: Long) {
        val key = "$taskId:$initialDateEpochDay"
        if (initializedKey == key) return
        initializedKey = key

        if (taskId > 0L) {
            _uiState.value = AddEditUiState(isLoading = true, isEditing = true, taskId = taskId)
            viewModelScope.launch {
                val existing = taskRepository.getTaskById(taskId)
                if (existing != null) {
                    loadedOriginalTask = existing
                    _uiState.value = AddEditUiState(
                        isLoading = false,
                        isEditing = true,
                        taskId = existing.id,
                        createdAtMillis = existing.createdAtMillis,
                        completedAtMillis = existing.completedAtMillis,
                        title = existing.title,
                        description = existing.description,
                        category = existing.category,
                        priority = existing.priority,
                        dueDate = existing.dueLocalDate,
                        dueTime = existing.dueLocalTime,
                        isReminderEnabled = existing.isReminderEnabled,
                        isCompleted = existing.isCompleted
                    )
                } else {
                    _uiState.value = AddEditUiState(
                        isLoading = false,
                        isEditing = false,
                        formError = "Task could not be found."
                    )
                }
            }
        } else {
            val prefilledDate = if (initialDateEpochDay > 0L) {
                LocalDate.ofEpochDay(initialDateEpochDay)
            } else {
                LocalDate.now()
            }
            _uiState.value = AddEditUiState(
                isLoading = false,
                isEditing = false,
                dueDate = prefilledDate
            )
        }
    }

    fun updateTitle(value: String) {
        val clipped = value.take(TaskValidation.MAX_TITLE_LENGTH)
        _uiState.value = _uiState.value.copy(
            title = clipped,
            titleError = null,
            formError = null
        )
    }

    fun updateDescription(value: String) {
        val clipped = value.take(TaskValidation.MAX_DESCRIPTION_LENGTH)
        _uiState.value = _uiState.value.copy(
            description = clipped,
            formError = null
        )
    }

    fun selectCategory(category: TaskCategory) {
        _uiState.value = _uiState.value.copy(category = category)
    }

    fun selectPriority(priority: TaskPriority) {
        _uiState.value = _uiState.value.copy(priority = priority)
    }

    fun updateDueDate(date: LocalDate?) {
        val current = _uiState.value
        _uiState.value = current.copy(
            dueDate = date,
            dueTime = if (date == null) null else current.dueTime,
            isReminderEnabled = if (date == null) false else current.isReminderEnabled,
            reminderError = null,
            formError = null
        )
    }

    fun updateDueTime(time: LocalTime?) {
        val current = _uiState.value
        val ensuredDate = if (time != null && current.dueDate == null) LocalDate.now() else current.dueDate
        _uiState.value = current.copy(
            dueDate = ensuredDate,
            dueTime = time,
            isReminderEnabled = if (time == null) false else current.isReminderEnabled,
            reminderError = null,
            formError = null
        )
    }

    fun toggleReminder(enabled: Boolean) {
        val current = _uiState.value
        if (enabled) {
            val ensuredDate = current.dueDate ?: LocalDate.now()
            val ensuredTime = current.dueTime ?: LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
            _uiState.value = current.copy(
                dueDate = ensuredDate,
                dueTime = ensuredTime,
                isReminderEnabled = true,
                reminderError = null,
                formError = null
            )
        } else {
            _uiState.value = current.copy(
                isReminderEnabled = false,
                reminderError = null
            )
        }
    }

    fun toggleCompleted(completed: Boolean) {
        _uiState.value = _uiState.value.copy(isCompleted = completed)
    }

    fun saveTask() {
        val current = _uiState.value
        if (current.isSaving) return

        val validation = TaskValidation.validateTaskInput(
            title = current.title,
            dueDate = current.dueDate,
            dueTime = current.dueTime,
            isReminderEnabled = current.isReminderEnabled
        )

        if (!validation.isValid) {
            _uiState.value = current.copy(
                titleError = validation.titleError,
                reminderError = validation.reminderError
            )
            return
        }

        _uiState.value = current.copy(isSaving = true, titleError = null, reminderError = null, formError = null)

        val timeMinutes = current.dueTime?.let { it.hour * 60 + it.minute }
        val task = TaskEntity(
            id = current.taskId,
            title = current.title.trim(),
            description = current.description.trim(),
            category = current.category,
            priority = current.priority,
            dueDateEpochDay = current.dueDate?.toEpochDay(),
            dueTimeMinutes = timeMinutes,
            isReminderEnabled = current.isReminderEnabled,
            isCompleted = current.isCompleted,
            completedAtMillis = if (current.isCompleted) {
                current.completedAtMillis ?: System.currentTimeMillis()
            } else {
                null
            },
            createdAtMillis = current.createdAtMillis
        )

        viewModelScope.launch {
            when (val result = taskRepository.saveTask(task)) {
                is SaveTaskResult.Success -> {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    _events.tryEmit(AddEditEvent.Saved(isNew = !current.isEditing, title = task.title))
                }
                is SaveTaskResult.DuplicateBlocked -> {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        formError = "An active task with the same title and schedule already exists."
                    )
                }
                is SaveTaskResult.ValidationFailed -> {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        formError = result.message
                    )
                }
            }
        }
    }

    fun deleteCurrentTask() {
        val target = loadedOriginalTask ?: return
        viewModelScope.launch {
            taskRepository.deleteTask(target)
            _events.tryEmit(AddEditEvent.Deleted(target))
        }
    }
}
