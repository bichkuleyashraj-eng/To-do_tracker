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

class FlashBankEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getIntExtra(FlashBankEventScheduler.EXTRA_EVENT_ID, -1)
        val title = intent.getStringExtra(FlashBankEventScheduler.EXTRA_EVENT_TITLE).orEmpty()
        val content = intent.getStringExtra(FlashBankEventScheduler.EXTRA_EVENT_CONTENT).orEmpty()
        val dateLabel = intent.getStringExtra(FlashBankEventScheduler.EXTRA_EVENT_DATE_LABEL).orEmpty()

        if (eventId <= 0 || title.isBlank()) return

        FlashBankEventScheduler.ensureNotificationChannel(context)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (!canNotify) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notificationId = 200_000 + eventId
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = when {
            content.isNotBlank() -> content
            dateLabel.isNotBlank() -> "Scheduled Flash Bank event for $dateLabel"
            else -> "Your scheduled Flash Bank event is now."
        }

        val notification = NotificationCompat.Builder(context, FlashBankEventScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Flash Bank Event: $title")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Skip cleanly if notification permission was revoked
        }
    }
}
