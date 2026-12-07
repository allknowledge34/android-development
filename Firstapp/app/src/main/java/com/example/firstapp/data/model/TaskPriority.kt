package com.example.firstapp.data.model

enum class TaskPriority(
    val label: String,
    val sortWeight: Int
) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3)
}
