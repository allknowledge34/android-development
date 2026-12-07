package com.example.firstapp.data.local

import androidx.room.TypeConverter
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskPriority

class TaskConverters {
    @TypeConverter
    fun fromCategory(value: TaskCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): TaskCategory {
        return runCatching { TaskCategory.valueOf(value) }.getOrDefault(TaskCategory.OTHER)
    }

    @TypeConverter
    fun fromPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toPriority(value: String): TaskPriority {
        return runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)
    }
}
