package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.FlashBankEntryEntity
import java.util.Calendar
import java.util.Locale

object FlashBankEventScheduler {

    const val CHANNEL_ID = "flash_bank_events_channel"
    const val EXTRA_EVENT_ID = "extra_flash_event_id"
    const val EXTRA_EVENT_TITLE = "extra_flash_event_title"
    const val EXTRA_EVENT_CONTENT = "extra_flash_event_content"
    const val EXTRA_EVENT_DATE_LABEL = "extra_flash_event_date_label"

    private const val EVENT_REQUEST_CODE_OFFSET = 200_000

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Flash Bank Events",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Exact-time offline notifications for scheduled future events in Flash Bank"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun syncAll(context: Context, events: List<FlashBankEntryEntity>) {
        ensureNotificationChannel(context)
        events.forEach { syncEvent(context, it) }
    }

    fun syncEvent(context: Context, entry: FlashBankEntryEntity) {
        if (entry.id <= 0) return
        ensureNotificationChannel(context)
        if (!entry.isEvent || !entry.reminderEnabled) {
            cancelEvent(context, entry.id)
            return
        }

        val trigger = Calendar.getInstance().apply {
            set(Calendar.YEAR, entry.year)
            set(Calendar.MONTH, entry.month.coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, entry.day.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, entry.reminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, entry.reminderMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (trigger.timeInMillis <= System.currentTimeMillis()) {
            cancelEvent(context, entry.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        val dateLabel = String.format(
            Locale.US,
            "%02d-%02d-%04d",
            entry.day,
            entry.month + 1,
            entry.year
        )
        val pendingIntent = buildPendingIntent(
            context = context,
            eventId = entry.id,
            title = entry.title,
            content = entry.content,
            dateLabel = dateLabel
        )
        alarmManager.cancel(pendingIntent)

        if (HabitReminderScheduler.canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    trigger.timeInMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back gracefully if exact alarm permission is revoked
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            pendingIntent
        )
    }

    fun cancelEvent(context: Context, entryId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        val pendingIntent = buildPendingIntent(context, entryId, "", "", "")
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(
        context: Context,
        eventId: Int,
        title: String,
        content: String,
        dateLabel: String
    ): PendingIntent {
        val intent = Intent(context, FlashBankEventReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, eventId)
            putExtra(EXTRA_EVENT_TITLE, title)
            putExtra(EXTRA_EVENT_CONTENT, content)
            putExtra(EXTRA_EVENT_DATE_LABEL, dateLabel)
        }
        return PendingIntent.getBroadcast(
            context,
            EVENT_REQUEST_CODE_OFFSET + eventId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
