package com.example.firstapp

import android.app.Application
import com.example.firstapp.di.AppContainer
import com.example.firstapp.notifications.NotificationHelper

class TaskFlowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createNotificationChannel(this)
    }
}
