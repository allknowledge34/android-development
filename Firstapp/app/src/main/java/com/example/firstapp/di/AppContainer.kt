package com.example.firstapp.di

import android.content.Context
import com.example.firstapp.data.local.SettingsPreferences
import com.example.firstapp.data.local.TaskDatabase
import com.example.firstapp.data.repository.TaskRepository
import com.example.firstapp.data.repository.TaskRepositoryImpl
import com.example.firstapp.notifications.ReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: TaskDatabase by lazy {
        TaskDatabase.getInstance(appContext)
    }

    val settingsPreferences: SettingsPreferences by lazy {
        SettingsPreferences(appContext)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepositoryImpl(
            taskDao = database.taskDao(),
            settingsPreferences = settingsPreferences,
            reminderScheduler = reminderScheduler
        )
    }
}
