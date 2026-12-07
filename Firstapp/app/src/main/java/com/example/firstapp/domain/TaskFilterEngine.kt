package com.example.firstapp.domain

import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.model.TaskPriority
import java.time.LocalDate

enum class TaskFilterTab(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    PENDING("Pending"),
    COMPLETED("Completed")
}

enum class TaskSortOption(val label: String) {
    DATE_ASC("Due Date (Soonest)"),
    DATE_DESC("Due Date (Latest)"),
    PRIORITY_DESC("Priority (High to Low)"),
    PRIORITY_ASC("Priority (Low to High)")
}

data class TaskFilterCriteria(
    val tab: TaskFilterTab = TaskFilterTab.ALL,
    val searchQuery: String = "",
    val category: TaskCategory? = null,
    val priority: TaskPriority? = null,
    val sortOption: TaskSortOption = TaskSortOption.DATE_ASC
)

object TaskFilterEngine {

    fun filterAndSort(
        tasks: List<TaskEntity>,
        criteria: TaskFilterCriteria,
        today: LocalDate = LocalDate.now()
    ): List<TaskEntity> {
        val query = criteria.searchQuery.trim()
        val todayEpoch = today.toEpochDay()

        val filtered = tasks.filter { task ->
            val matchesTab = when (criteria.tab) {
                TaskFilterTab.ALL -> true
                TaskFilterTab.TODAY -> task.dueDateEpochDay == todayEpoch
                TaskFilterTab.UPCOMING -> {
                    val due = task.dueDateEpochDay
                    !task.isCompleted && due != null && due > todayEpoch
                }
                TaskFilterTab.PENDING -> !task.isCompleted
                TaskFilterTab.COMPLETED -> task.isCompleted
            }

            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                task.title.contains(query, ignoreCase = true) ||
                    task.description.contains(query, ignoreCase = true) ||
                    task.category.label.contains(query, ignoreCase = true)
            }

            val matchesCategory = criteria.category == null || task.category == criteria.category
            val matchesPriority = criteria.priority == null || task.priority == criteria.priority

            matchesTab && matchesQuery && matchesCategory && matchesPriority
        }

        return sortTasks(filtered, criteria.sortOption)
    }

    fun sortTasks(tasks: List<TaskEntity>, sortOption: TaskSortOption): List<TaskEntity> {
        return when (sortOption) {
            TaskSortOption.DATE_ASC -> tasks.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }
                    .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
                    .thenByDescending { it.priority.sortWeight }
                    .thenByDescending { it.createdAtMillis }
            )
            TaskSortOption.DATE_DESC -> tasks.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }
                    .thenByDescending { it.dueDateEpochDay ?: Long.MIN_VALUE }
                    .thenByDescending { it.dueTimeMinutes ?: Int.MIN_VALUE }
                    .thenByDescending { it.priority.sortWeight }
            )
            TaskSortOption.PRIORITY_DESC -> tasks.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }
                    .thenByDescending { it.priority.sortWeight }
                    .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
            )
            TaskSortOption.PRIORITY_ASC -> tasks.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }
                    .thenBy { it.priority.sortWeight }
                    .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
            )
        }
    }
}
