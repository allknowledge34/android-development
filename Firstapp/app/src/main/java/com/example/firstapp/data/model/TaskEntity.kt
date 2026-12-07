package com.example.firstapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDateEpochDay: Long? = null,
    val dueTimeMinutes: Int? = null,
    val isReminderEnabled: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val dueLocalDate: LocalDate?
        get() = dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }

    val dueLocalTime: LocalTime?
        get() = dueTimeMinutes?.let { LocalTime.of(it / 60, it % 60) }

    fun dueTriggerMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        val date = dueLocalDate ?: return null
        val time = dueLocalTime ?: LocalTime.of(9, 0)
        return LocalDateTime.of(date, time)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun isOverdue(now: LocalDateTime = LocalDateTime.now()): Boolean {
        if (isCompleted) return false
        val date = dueLocalDate ?: return false
        val time = dueLocalTime
        return if (time != null) {
            LocalDateTime.of(date, time).isBefore(now)
        } else {
            date.isBefore(now.toLocalDate())
        }
    }

    fun completedLocalDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? {
        val millis = completedAtMillis ?: return null
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }
}
