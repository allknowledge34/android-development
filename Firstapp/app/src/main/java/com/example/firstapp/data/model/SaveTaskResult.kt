package com.example.firstapp.data.model

sealed interface SaveTaskResult {
    data class Success(val taskId: Long) : SaveTaskResult
    data class DuplicateBlocked(val existingTask: TaskEntity) : SaveTaskResult
    data class ValidationFailed(val message: String) : SaveTaskResult
}
