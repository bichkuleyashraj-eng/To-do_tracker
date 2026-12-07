package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.HabitEntity
import java.util.Calendar
import java.util.Locale

object HabitReminderScheduler {

    const val CHANNEL_ID = "habit_reminders_channel"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_NAME = "extra_habit_name"
    const val EXTRA_REMINDER_HOUR = "extra_reminder_hour"
    const val EXTRA_REMINDER_MINUTE = "extra_reminder_minute"
    const val EXTRA_FOCUS_DURATION_MINUTES = "extra_focus_duration_minutes"
    const val EXTRA_AUTO_START_FOCUS = "extra_auto_start_focus"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Habit Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Exact-time daily offline reminders for your habits in To-do Trakar"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun syncAll(context: Context, habits: List<HabitEntity>) {
        ensureNotificationChannel(context)
        habits.forEach { syncReminder(context, it) }
    }

    fun syncReminder(context: Context, habit: HabitEntity) {
        if (habit.id <= 0) return
        ensureNotificationChannel(context)
        val shouldSchedule = habit.reminderEnabled ||
            (habit.focusDurationMinutes > 0 && habit.autoStartFocusTimer)
        if (shouldSchedule) {
            scheduleDailyReminder(
                context = context,
                habitId = habit.id,
                habitName = habit.name,
                hour = habit.reminderHour,
                minute = habit.reminderMinute,
                focusDurationMinutes = habit.focusDurationMinutes,
                autoStartFocusTimer = habit.autoStartFocusTimer,
                forceTomorrow = false
            )
        } else {
            cancelReminder(context, habit.id)
        }
    }

    /**
     * Schedules a single exact-time daily reminder (no 2-min delay, no follow-up spam).
     * When autoStartFocusTimer is enabled with a positive focusDurationMinutes,
     * the alarm automatically starts the live Focus Timer session at the scheduled clock time.
     */
    fun scheduleDailyReminder(
        context: Context,
        habitId: Int,
        habitName: String,
        hour: Int,
        minute: Int,
        focusDurationMinutes: Int = 0,
        autoStartFocusTimer: Boolean = false,
        forceTomorrow: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return

        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceTomorrow || !after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val pendingIntent = buildPendingIntent(
            context = context,
            habitId = habitId,
            habitName = habitName,
            hour = hour,
            minute = minute,
            focusDurationMinutes = focusDurationMinutes,
            autoStartFocusTimer = autoStartFocusTimer
        )
        // Cancel any previous pending trigger for this habit ID so clock changes never drift
        alarmManager.cancel(pendingIntent)

        val useExact = canScheduleExactAlarms(context)
        if (useExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    trigger.timeInMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back cleanly below if exact alarm permission was revoked concurrently
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            pendingIntent
        )
    }

    fun cancelReminder(context: Context, habitId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        val pendingIntent = buildPendingIntent(context, habitId, "", 0, 0, 0, false)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(
        context: Context,
        habitId: Int,
        habitName: String,
        hour: Int,
        minute: Int,
        focusDurationMinutes: Int,
        autoStartFocusTimer: Boolean
    ): PendingIntent {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_HABIT_NAME, habitName)
            putExtra(EXTRA_REMINDER_HOUR, hour)
            putExtra(EXTRA_REMINDER_MINUTE, minute)
            putExtra(EXTRA_FOCUS_DURATION_MINUTES, focusDurationMinutes)
            putExtra(EXTRA_AUTO_START_FOCUS, autoStartFocusTimer)
        }
        return PendingIntent.getBroadcast(
            context,
            habitId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun formatReminderTime(hour: Int, minute: Int): String {
        val h24 = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, m, amPm)
    }
}
