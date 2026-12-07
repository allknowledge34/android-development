package com.example.firstapp.data.repository

import com.example.firstapp.data.local.SettingsPreferences
import com.example.firstapp.data.local.TaskDao
import com.example.firstapp.data.model.SaveTaskResult
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.domain.TaskValidation
import com.example.firstapp.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TaskRepositoryImpl(
    private val taskDao: TaskDao,
    private val settingsPreferences: SettingsPreferences,
    private val reminderScheduler: ReminderScheduler
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    override suspend fun getTaskById(id: Long): TaskEntity? = withContext(Dispatchers.IO) {
        taskDao.getTaskById(id)
    }

    override suspend fun saveTask(task: TaskEntity): SaveTaskResult = withContext(Dispatchers.IO) {
        val cleanTitle = task.title.trim()
        val cleanDescription = task.description.trim()
        val validation = TaskValidation.validateTaskInput(
            title = cleanTitle,
            dueDate = task.dueLocalDate,
            dueTime = task.dueLocalTime,
            isReminderEnabled = task.isReminderEnabled
        )
        if (!validation.isValid) {
            return@withContext SaveTaskResult.ValidationFailed(
                validation.titleError ?: validation.reminderError ?: "Invalid task details"
            )
        }

        val normalizedIncoming = TaskValidation.normalizeTitle(cleanTitle)
        val existingTasks = taskDao.getAllTasksOnce()
        val duplicate = existingTasks.firstOrNull { existing ->
            existing.id != task.id &&
                !existing.isCompleted &&
                TaskValidation.normalizeTitle(existing.title) == normalizedIncoming &&
                existing.dueDateEpochDay == task.dueDateEpochDay &&
                existing.dueTimeMinutes == task.dueTimeMinutes
        }
        if (duplicate != null) {
            return@withContext SaveTaskResult.DuplicateBlocked(duplicate)
        }

        val now = System.currentTimeMillis()
        val completedAt = when {
            task.isCompleted && task.completedAtMillis != null -> task.completedAtMillis
            task.isCompleted -> now
            else -> null
        }

        val normalizedTask = task.copy(
            title = cleanTitle,
            description = cleanDescription,
            completedAtMillis = completedAt,
            createdAtMillis = if (task.id == 0L) now else task.createdAtMillis,
            updatedAtMillis = now
        )

        val savedId = if (normalizedTask.id == 0L) {
            taskDao.insertTask(normalizedTask)
        } else {
            taskDao.updateTask(normalizedTask)
            normalizedTask.id
        }

        val savedTask = normalizedTask.copy(id = savedId)
        val settings = settingsPreferences.getCurrentSettings()
        reminderScheduler.scheduleReminder(savedTask, settings.notificationsEnabled)

        SaveTaskResult.Success(savedId)
    }

    override suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val newCompleted = !task.isCompleted
        val updated = task.copy(
            isCompleted = newCompleted,
            completedAtMillis = if (newCompleted) now else null,
            updatedAtMillis = now
        )
        taskDao.updateTask(updated)
        val settings = settingsPreferences.getCurrentSettings()
        if (newCompleted) {
            reminderScheduler.cancelReminder(updated.id)
        } else {
            reminderScheduler.scheduleReminder(updated, settings.notificationsEnabled)
        }
        updated
    }

    override suspend fun deleteTask(task: TaskEntity) = withContext(Dispatchers.IO) {
        reminderScheduler.cancelReminder(task.id)
        taskDao.deleteTask(task)
    }

    override suspend fun restoreTask(task: TaskEntity): Long = withContext(Dispatchers.IO) {
        val restoredId = taskDao.insertTask(task)
        val restored = task.copy(id = restoredId)
        val settings = settingsPreferences.getCurrentSettings()
        reminderScheduler.scheduleReminder(restored, settings.notificationsEnabled)
        restoredId
    }

    override suspend fun rescheduleAllReminders() = withContext(Dispatchers.IO) {
        val settings = settingsPreferences.getCurrentSettings()
        val allTasks = taskDao.getAllTasksOnce()
        reminderScheduler.rescheduleAll(allTasks, settings.notificationsEnabled)
    }
}
