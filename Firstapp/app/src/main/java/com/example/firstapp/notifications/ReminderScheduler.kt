package com.example.firstapp.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.firstapp.data.model.TaskEntity

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleReminder(task: TaskEntity, globalNotificationsEnabled: Boolean) {
        cancelReminder(task.id)

        if (!globalNotificationsEnabled || task.isCompleted || !task.isReminderEnabled || task.id <= 0L) {
            return
        }

        val triggerAtMillis = task.dueTriggerMillis() ?: return
        if (triggerAtMillis <= System.currentTimeMillis()) {
            return
        }

        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(task.id)

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(taskId: Long) {
        if (taskId <= 0L) return
        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(taskId)
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun rescheduleAll(tasks: List<TaskEntity>, globalNotificationsEnabled: Boolean) {
        if (!globalNotificationsEnabled) {
            tasks.forEach { cancelReminder(it.id) }
            return
        }
        tasks.forEach { task ->
            if (!task.isCompleted && task.isReminderEnabled) {
                scheduleReminder(task, true)
            } else {
                cancelReminder(task.id)
            }
        }
    }

    private fun buildPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val requestCode = (taskId xor (taskId ushr 32)).toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.example.firstapp.ACTION_TASK_REMINDER"
        const val EXTRA_TASK_ID = "task_id"
    }
}
