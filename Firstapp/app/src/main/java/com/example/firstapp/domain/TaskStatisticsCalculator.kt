package com.example.firstapp.domain

import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.model.TaskPriority
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

data class PeriodProductivityBar(
    val label: String,
    val totalCount: Int,
    val completedCount: Int
) {
    val completionRate: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

data class CategoryBreakdown(
    val category: TaskCategory,
    val totalCount: Int,
    val completedCount: Int
) {
    val completionRate: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

data class DashboardSummary(
    val todayTotal: Int,
    val todayCompleted: Int,
    val todayPending: Int,
    val dailyProgressPercent: Int,
    val overdueTasks: List<TaskEntity>,
    val priorityTasks: List<TaskEntity>,
    val upcomingTasks: List<TaskEntity>
)

data class TaskStatistics(
    val totalTasks: Int,
    val completedTasks: Int,
    val pendingTasks: Int,
    val overdueTasks: Int,
    val completionPercentage: Int,
    val weeklyProductivity: List<PeriodProductivityBar>,
    val monthlyProductivity: List<PeriodProductivityBar>,
    val weeklyCompletedTotal: Int,
    val weeklyScheduledTotal: Int,
    val monthlyCompletedTotal: Int,
    val monthlyScheduledTotal: Int,
    val categoryBreakdown: List<CategoryBreakdown>
)

object TaskStatisticsCalculator {

    fun calculateDashboardSummary(
        tasks: List<TaskEntity>,
        now: LocalDateTime = LocalDateTime.now()
    ): DashboardSummary {
        val today = now.toLocalDate()
        val todayEpoch = today.toEpochDay()
        val todayTasks = tasks.filter { it.dueDateEpochDay == todayEpoch }
        val todayTotal = todayTasks.size
        val todayCompleted = todayTasks.count { it.isCompleted }
        val todayPending = todayTotal - todayCompleted
        val dailyProgressPercent = if (todayTotal == 0) {
            0
        } else {
            ((todayCompleted.toFloat() / todayTotal.toFloat()) * 100f).roundToInt()
        }

        val overdue = TaskFilterEngine.sortTasks(
            tasks.filter { it.isOverdue(now) },
            TaskSortOption.DATE_ASC
        )

        val priority = TaskFilterEngine.sortTasks(
            tasks.filter { !it.isCompleted && it.priority == TaskPriority.HIGH },
            TaskSortOption.DATE_ASC
        )

        val upcoming = TaskFilterEngine.sortTasks(
            tasks.filter { task ->
                val due = task.dueDateEpochDay
                !task.isCompleted && due != null && due >= todayEpoch && !task.isOverdue(now)
            },
            TaskSortOption.DATE_ASC
        )

        return DashboardSummary(
            todayTotal = todayTotal,
            todayCompleted = todayCompleted,
            todayPending = todayPending,
            dailyProgressPercent = dailyProgressPercent,
            overdueTasks = overdue,
            priorityTasks = priority,
            upcomingTasks = upcoming
        )
    }

    fun calculateStatistics(
        tasks: List<TaskEntity>,
        startOfWeek: StartOfWeek = StartOfWeek.MONDAY,
        now: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TaskStatistics {
        val today = now.toLocalDate()
        val total = tasks.size
        val completed = tasks.count { it.isCompleted }
        val pending = total - completed
        val overdue = tasks.count { it.isOverdue(now) }
        val completionPct = if (total == 0) 0 else ((completed.toFloat() / total.toFloat()) * 100f).roundToInt()

        val weekStart = DateTimeUtils.startOfWeekFor(today, startOfWeek)
        val weeklyBars = (0L..6L).map { offset ->
            val date = weekStart.plusDays(offset)
            val scheduledOnDate = tasks.filter { task ->
                effectiveDateForTask(task, zoneId) == date
            }
            val completedOnDate = tasks.count { task ->
                task.isCompleted && effectiveCompletionDate(task, zoneId) == date
            }
            val denominator = maxOf(scheduledOnDate.size, completedOnDate)
            PeriodProductivityBar(
                label = DateTimeUtils.shortDayLabel(date.dayOfWeek),
                totalCount = denominator,
                completedCount = completedOnDate
            )
        }

        val currentMonth = YearMonth.from(today)
        val monthStart = currentMonth.atDay(1)
        val monthEnd = currentMonth.atEndOfMonth()
        val monthlyBars = buildMonthWeeks(monthStart, monthEnd).mapIndexed { index, (start, end) ->
            val scheduledInWeek = tasks.filter { task ->
                val d = effectiveDateForTask(task, zoneId)
                d != null && !d.isBefore(start) && !d.isAfter(end)
            }
            val completedInWeek = tasks.count { task ->
                if (!task.isCompleted) return@count false
                val d = effectiveCompletionDate(task, zoneId)
                d != null && !d.isBefore(start) && !d.isAfter(end)
            }
            val denominator = maxOf(scheduledInWeek.size, completedInWeek)
            PeriodProductivityBar(
                label = "W${index + 1}",
                totalCount = denominator,
                completedCount = completedInWeek
            )
        }

        val categoryBreakdown = TaskCategory.entries.mapNotNull { category ->
            val matching = tasks.filter { it.category == category }
            if (matching.isEmpty()) {
                null
            } else {
                CategoryBreakdown(
                    category = category,
                    totalCount = matching.size,
                    completedCount = matching.count { it.isCompleted }
                )
            }
        }.sortedByDescending { it.totalCount }

        return TaskStatistics(
            totalTasks = total,
            completedTasks = completed,
            pendingTasks = pending,
            overdueTasks = overdue,
            completionPercentage = completionPct,
            weeklyProductivity = weeklyBars,
            monthlyProductivity = monthlyBars,
            weeklyCompletedTotal = weeklyBars.sumOf { it.completedCount },
            weeklyScheduledTotal = weeklyBars.sumOf { it.totalCount },
            monthlyCompletedTotal = monthlyBars.sumOf { it.completedCount },
            monthlyScheduledTotal = monthlyBars.sumOf { it.totalCount },
            categoryBreakdown = categoryBreakdown
        )
    }

    private fun effectiveDateForTask(task: TaskEntity, zoneId: ZoneId): LocalDate? {
        return task.dueLocalDate ?: Instant.ofEpochMilli(task.createdAtMillis)
            .atZone(zoneId)
            .toLocalDate()
    }

    private fun effectiveCompletionDate(task: TaskEntity, zoneId: ZoneId): LocalDate? {
        return task.completedLocalDate(zoneId) ?: task.dueLocalDate
    }

    private fun buildMonthWeeks(monthStart: LocalDate, monthEnd: LocalDate): List<Pair<LocalDate, LocalDate>> {
        val buckets = mutableListOf<Pair<LocalDate, LocalDate>>()
        var cursor = monthStart
        while (!cursor.isAfter(monthEnd)) {
            val bucketEnd = minOf(cursor.plusDays(6), monthEnd)
            buckets.add(cursor to bucketEnd)
            cursor = bucketEnd.plusDays(1)
        }
        return buckets
    }
}
