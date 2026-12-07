package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.focus.HabitFocusSessionManager
import com.example.focus.HabitFocusTimerService

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getIntExtra(HabitReminderScheduler.EXTRA_HABIT_ID, -1)
        val habitName = intent.getStringExtra(HabitReminderScheduler.EXTRA_HABIT_NAME).orEmpty()
        val hour = intent.getIntExtra(HabitReminderScheduler.EXTRA_REMINDER_HOUR, 8)
        val minute = intent.getIntExtra(HabitReminderScheduler.EXTRA_REMINDER_MINUTE, 0)
        val focusDurationMinutes = intent.getIntExtra(
            HabitReminderScheduler.EXTRA_FOCUS_DURATION_MINUTES,
            0
        )
        val autoStartFocusTimer = intent.getBooleanExtra(
            HabitReminderScheduler.EXTRA_AUTO_START_FOCUS,
            false
        )

        if (habitId <= 0 || habitName.isBlank()) return

        HabitReminderScheduler.ensureNotificationChannel(context)
        HabitFocusTimerService.ensureNotificationChannels(context)

        val shouldAutoStartFocus = focusDurationMinutes > 0 && autoStartFocusTimer
        val windowLabel = if (focusDurationMinutes > 0) {
            HabitFocusSessionManager.formatFocusWindow(hour, minute, focusDurationMinutes)
        } else {
            ""
        }

        var focusServiceStarted = false
        if (shouldAutoStartFocus) {
            focusServiceStarted = HabitFocusSessionManager.startSession(
                context = context,
                habitId = habitId,
                habitName = habitName,
                durationMinutes = focusDurationMinutes,
                windowLabel = windowLabel
            )
        }

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        // If focus service auto-started cleanly, the service itself posts the Start alert & live countdown.
        // Otherwise post the reminder (with a one-tap "Start Focus Timer" action when focus duration is configured).
        if (canNotify && !focusServiceStarted) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                habitId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = if (focusDurationMinutes > 0) {
                "Focus Window: $habitName"
            } else {
                "To-do Trakar Habit Reminder"
            }
            val body = if (focusDurationMinutes > 0) {
                "$windowLabel (${focusDurationMinutes}m) — Tap to begin your focus session."
            } else {
                "Time for today's habit: $habitName"
            }

            val builder = NotificationCompat.Builder(context, HabitReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)

            if (focusDurationMinutes > 0) {
                val startFocusIntent = Intent(context, HabitFocusTimerService::class.java).apply {
                    action = HabitFocusTimerService.ACTION_START
                    putExtra(HabitFocusTimerService.EXTRA_HABIT_ID, habitId)
                    putExtra(HabitFocusTimerService.EXTRA_HABIT_NAME, habitName)
                    putExtra(HabitFocusTimerService.EXTRA_DURATION_MINUTES, focusDurationMinutes)
                    putExtra(HabitFocusTimerService.EXTRA_WINDOW_LABEL, windowLabel)
                }
                val startFocusPendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    PendingIntent.getForegroundService(
                        context,
                        30_000 + habitId,
                        startFocusIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    PendingIntent.getService(
                        context,
                        30_000 + habitId,
                        startFocusIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
                builder.addAction(0, "Start Focus Timer", startFocusPendingIntent)
            }

            try {
                NotificationManagerCompat.from(context).notify(habitId, builder.build())
            } catch (_: SecurityException) {
                // Gracefully skip if notification permission was revoked
            }
        }

        // Automatically schedule the next day's reminder at the same clock time
        HabitReminderScheduler.scheduleDailyReminder(
            context = context,
            habitId = habitId,
            habitName = habitName,
            hour = hour,
            minute = minute,
            focusDurationMinutes = focusDurationMinutes,
            autoStartFocusTimer = autoStartFocusTimer,
            forceTomorrow = true
        )
    }
}
