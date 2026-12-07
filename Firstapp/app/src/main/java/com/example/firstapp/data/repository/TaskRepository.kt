package com.example.firstapp.data.repository

import com.example.firstapp.data.model.SaveTaskResult
import com.example.firstapp.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeAllTasks(): Flow<List<TaskEntity>>
    suspend fun getTaskById(id: Long): TaskEntity?
    suspend fun saveTask(task: TaskEntity): SaveTaskResult
    suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity
    suspend fun deleteTask(task: TaskEntity)
    suspend fun restoreTask(task: TaskEntity): Long
    suspend fun rescheduleAllReminders()
}
