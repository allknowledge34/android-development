package com.example.firstapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.firstapp.TaskFlowApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ReminderScheduler.ACTION_TASK_REMINDER) return
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? TaskFlowApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.container.settingsPreferences.getCurrentSettings()
                if (!settings.notificationsEnabled) return@launch

                val task = app.container.taskRepository.getTaskById(taskId)
                if (task != null && !task.isCompleted && task.isReminderEnabled) {
                    NotificationHelper.showTaskReminder(context.applicationContext, task)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
