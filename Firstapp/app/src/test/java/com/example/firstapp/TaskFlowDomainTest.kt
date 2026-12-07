package com.example.firstapp

import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.model.TaskPriority
import com.example.firstapp.domain.DateTimeUtils
import com.example.firstapp.domain.TaskFilterCriteria
import com.example.firstapp.domain.TaskFilterEngine
import com.example.firstapp.domain.TaskFilterTab
import com.example.firstapp.domain.TaskSortOption
import com.example.firstapp.domain.TaskStatisticsCalculator
import com.example.firstapp.domain.TaskValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset

class TaskFlowDomainTest {

    @Test
    fun validation_rejectsBlankTitle_andRequiresDateTimeForReminder() {
        val blankResult = TaskValidation.validateTaskInput(
            title = "   ",
            dueDate = LocalDate.of(2026, 12, 5),
            dueTime = LocalTime.of(9, 0),
            isReminderEnabled = true
        )
        assertFalse(blankResult.isValid)
        assertNotNull(blankResult.titleError)

        val missingTimeReminder = TaskValidation.validateTaskInput(
            title = "Submit tax report",
            dueDate = LocalDate.of(2026, 12, 5),
            dueTime = null,
            isReminderEnabled = true
        )
        assertFalse(missingTimeReminder.isValid)
        assertNotNull(missingTimeReminder.reminderError)

        val valid = TaskValidation.validateTaskInput(
            title = "Submit tax report",
            dueDate = LocalDate.of(2026, 12, 5),
            dueTime = LocalTime.of(9, 0),
            isReminderEnabled = true
        )
        assertTrue(valid.isValid)
        assertNull(valid.titleError)
        assertNull(valid.reminderError)
    }

    @Test
    fun normalizeTitle_collapsesWhitespaceAndCase() {
        assertEquals(
            "buy groceries",
            TaskValidation.normalizeTitle("  Buy   Groceries  ")
        )
    }

    @Test
    fun overdueDetection_respectsCompletionAndTime() {
        val now = LocalDateTime.of(2026, 12, 5, 14, 0)
        val todayEpoch = now.toLocalDate().toEpochDay()
        val yesterdayEpoch = now.toLocalDate().minusDays(1).toEpochDay()

        val pastTimeToday = TaskEntity(
            id = 1,
            title = "Morning call",
            dueDateEpochDay = todayEpoch,
            dueTimeMinutes = 9 * 60,
            isCompleted = false
        )
        assertTrue(pastTimeToday.isOverdue(now))

        val completedPastTask = pastTimeToday.copy(isCompleted = true)
        assertFalse(completedPastTask.isOverdue(now))

        val undatedTimeToday = TaskEntity(
            id = 2,
            title = "Anytime today",
            dueDateEpochDay = todayEpoch,
            dueTimeMinutes = null,
            isCompleted = false
        )
        assertFalse(undatedTimeToday.isOverdue(now))

        val yesterdayTask = TaskEntity(
            id = 3,
            title = "Missed yesterday",
            dueDateEpochDay = yesterdayEpoch,
            dueTimeMinutes = null,
            isCompleted = false
        )
        assertTrue(yesterdayTask.isOverdue(now))
    }

    @Test
    fun filterAndSort_filtersTabsSearchCategoryPriorityAndSorts() {
        val today = LocalDate.of(2026, 12, 5)
        val tasks = listOf(
            TaskEntity(
                id = 1,
                title = "Design Review",
                category = TaskCategory.WORK,
                priority = TaskPriority.HIGH,
                dueDateEpochDay = today.toEpochDay()
            ),
            TaskEntity(
                id = 2,
                title = "Buy Milk",
                category = TaskCategory.SHOPPING,
                priority = TaskPriority.LOW,
                dueDateEpochDay = today.plusDays(1).toEpochDay()
            ),
            TaskEntity(
                id = 3,
                title = "Morning Run",
                category = TaskCategory.HEALTH,
                priority = TaskPriority.MEDIUM,
                dueDateEpochDay = today.toEpochDay(),
                isCompleted = true
            )
        )

        val todayFiltered = TaskFilterEngine.filterAndSort(
            tasks = tasks,
            criteria = TaskFilterCriteria(tab = TaskFilterTab.TODAY),
            today = today
        )
        assertEquals(listOf(1L, 3L), todayFiltered.map { it.id })

        val searchFiltered = TaskFilterEngine.filterAndSort(
            tasks = tasks,
            criteria = TaskFilterCriteria(searchQuery = "milk"),
            today = today
        )
        assertEquals(listOf(2L), searchFiltered.map { it.id })

        val prioritySorted = TaskFilterEngine.filterAndSort(
            tasks = tasks,
            criteria = TaskFilterCriteria(
                tab = TaskFilterTab.PENDING,
                sortOption = TaskSortOption.PRIORITY_DESC
            ),
            today = today
        )
        assertEquals(listOf(1L, 2L), prioritySorted.map { it.id })
    }

    @Test
    fun statisticsCalculator_computesDashboardAndChartsFromActualTasks() {
        val now = LocalDateTime.of(2026, 12, 5, 10, 0)
        val today = now.toLocalDate()
        val completedMillis = today.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        val tasks = listOf(
            TaskEntity(
                id = 1,
                title = "Task 1",
                category = TaskCategory.WORK,
                priority = TaskPriority.HIGH,
                dueDateEpochDay = today.toEpochDay(),
                isCompleted = true,
                completedAtMillis = completedMillis
            ),
            TaskEntity(
                id = 2,
                title = "Task 2",
                category = TaskCategory.WORK,
                priority = TaskPriority.HIGH,
                dueDateEpochDay = today.toEpochDay(),
                isCompleted = false
            ),
            TaskEntity(
                id = 3,
                title = "Task 3",
                category = TaskCategory.PERSONAL,
                priority = TaskPriority.LOW,
                dueDateEpochDay = today.plusDays(2).toEpochDay(),
                isCompleted = false
            )
        )

        val dashboard = TaskStatisticsCalculator.calculateDashboardSummary(tasks, now)
        assertEquals(2, dashboard.todayTotal)
        assertEquals(1, dashboard.todayCompleted)
        assertEquals(1, dashboard.todayPending)
        assertEquals(50, dashboard.dailyProgressPercent)
        assertEquals(1, dashboard.priorityTasks.size)

        val stats = TaskStatisticsCalculator.calculateStatistics(
            tasks = tasks,
            startOfWeek = StartOfWeek.MONDAY,
            now = now,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(3, stats.totalTasks)
        assertEquals(1, stats.completedTasks)
        assertEquals(2, stats.pendingTasks)
        assertEquals(33, stats.completionPercentage)
        assertEquals(7, stats.weeklyProductivity.size)
        assertTrue(stats.monthlyProductivity.isNotEmpty())
        assertEquals(2, stats.categoryBreakdown.size)
    }

    @Test
    fun calendarGrid_respectsStartOfWeekPreference() {
        val dec2026 = YearMonth.of(2026, 12) // Dec 1, 2026 is Tuesday
        val mondayCells = DateTimeUtils.buildMonthCalendarCells(dec2026, StartOfWeek.MONDAY)
        // Monday-start: Mon is empty (index 0), Tue is Dec 1 (index 1)
        assertNull(mondayCells[0])
        assertEquals(LocalDate.of(2026, 12, 1), mondayCells[1])

        val sundayCells = DateTimeUtils.buildMonthCalendarCells(dec2026, StartOfWeek.SUNDAY)
        // Sunday-start: Sun (0), Mon (1) are empty, Tue is Dec 1 (index 2)
        assertNull(sundayCells[0])
        assertNull(sundayCells[1])
        assertEquals(LocalDate.of(2026, 12, 1), sundayCells[2])

        assertEquals(DayOfWeek.SUNDAY, DateTimeUtils.orderedDaysOfWeek(StartOfWeek.SUNDAY).first())
        assertEquals(DayOfWeek.MONDAY, DateTimeUtils.orderedDaysOfWeek(StartOfWeek.MONDAY).first())
    }
}
