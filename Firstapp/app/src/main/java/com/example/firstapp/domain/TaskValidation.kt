package com.example.firstapp.domain

import java.time.LocalDate
import java.time.LocalTime

data class ValidationResult(
    val isValid: Boolean,
    val titleError: String? = null,
    val reminderError: String? = null
)

object TaskValidation {
    const val MAX_TITLE_LENGTH = 120
    const val MAX_DESCRIPTION_LENGTH = 1000

    fun normalizeTitle(title: String): String {
        return title.trim().replace(Regex("\\s+"), " ").lowercase()
    }

    fun validateTaskInput(
        title: String,
        dueDate: LocalDate?,
        dueTime: LocalTime?,
        isReminderEnabled: Boolean
    ): ValidationResult {
        val trimmedTitle = title.trim()
        val titleError = when {
            trimmedTitle.isEmpty() -> "Task title is required"
            trimmedTitle.length > MAX_TITLE_LENGTH -> "Title must be $MAX_TITLE_LENGTH characters or less"
            else -> null
        }

        val reminderError = when {
            isReminderEnabled && dueDate == null -> "Select a due date to enable a reminder"
            isReminderEnabled && dueTime == null -> "Select a due time to enable a reminder"
            else -> null
        }

        return ValidationResult(
            isValid = titleError == null && reminderError == null,
            titleError = titleError,
            reminderError = reminderError
        )
    }
}
