package com.example.firstapp.domain

import com.example.firstapp.data.model.StartOfWeek
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

object DateTimeUtils {
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val compactDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }

    fun formatDashboardDate(date: LocalDate = LocalDate.now()): String {
        return date.format(fullDateFormatter)
    }

    fun formatDueDate(date: LocalDate, today: LocalDate = LocalDate.now()): String {
        return when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> if (date.year == today.year) {
                date.format(compactDateFormatter)
            } else {
                date.format(shortDateFormatter)
            }
        }
    }

    fun formatFullDueDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.atDay(1).format(monthYearFormatter)

    fun startOfWeekFor(date: LocalDate, startOfWeek: StartOfWeek): LocalDate {
        return date.with(TemporalAdjusters.previousOrSame(startOfWeek.dayOfWeek))
    }

    fun orderedDaysOfWeek(startOfWeek: StartOfWeek): List<DayOfWeek> {
        val all = DayOfWeek.entries
        val startIndex = all.indexOf(startOfWeek.dayOfWeek)
        return List(7) { offset -> all[(startIndex + offset) % 7] }
    }

    fun shortDayLabel(dayOfWeek: DayOfWeek): String {
        return dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)
    }

    fun singleLetterDayLabel(dayOfWeek: DayOfWeek): String {
        return dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
    }

    fun buildMonthCalendarCells(yearMonth: YearMonth, startOfWeek: StartOfWeek): List<LocalDate?> {
        val firstDay = yearMonth.atDay(1)
        val orderedDays = orderedDaysOfWeek(startOfWeek)
        val leadingEmpty = orderedDays.indexOf(firstDay.dayOfWeek).coerceAtLeast(0)
        val totalDays = yearMonth.lengthOfMonth()
        val totalCells = ((leadingEmpty + totalDays + 6) / 7) * 7
        return List(totalCells) { index ->
            val dayNumber = index - leadingEmpty + 1
            if (dayNumber in 1..totalDays) yearMonth.atDay(dayNumber) else null
        }
    }

    fun isFutureDateTime(date: LocalDate, time: LocalTime, now: LocalDateTime = LocalDateTime.now()): Boolean {
        return LocalDateTime.of(date, time).isAfter(now)
    }
}
