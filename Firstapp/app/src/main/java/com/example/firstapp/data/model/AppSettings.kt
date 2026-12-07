package com.example.firstapp.data.model

import java.time.DayOfWeek

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class StartOfWeek(val label: String, val dayOfWeek: DayOfWeek) {
    MONDAY("Monday", DayOfWeek.MONDAY),
    SUNDAY("Sunday", DayOfWeek.SUNDAY)
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val startOfWeek: StartOfWeek = StartOfWeek.MONDAY
)
