package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.usage.AppUsageReader

data class BreachedAppAlert(
    val packageName: String,
    val appLabel: String,
    val usageMinutes: Int,
    val dailyLimitMinutes: Int
)

object AppLimitAlertNotifier {

    const val CHANNEL_ID = "app_limit_alerts_channel"
    private const val PREFS_NAME = "app_limit_alerts_prefs"
    private const val NOTIFICATION_ID_OFFSET = 50_000

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Limit Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Offline alerts when a tracked app reaches its daily screen-time limit in To-do Trakar"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun notifyBreachedApps(
        context: Context,
        dateKey: String,
        breachedApps: List<BreachedAppAlert>
    ): Int {
        if (breachedApps.isEmpty()) return 0
        ensureNotificationChannel(context)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (!canNotify) return 0

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        // Prune previous days' deduplication keys to keep local prefs tidy
        val todayPrefix = "$dateKey|"
        prefs.all.keys.forEach { key ->
            if (!key.startsWith(todayPrefix)) {
                editor.remove(key)
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        var sentCount = 0
        breachedApps.forEach { app ->
            val prefKey = "$dateKey|${app.packageName}"
            val lastNotifiedLimit = prefs.getInt(prefKey, -1)
            if (lastNotifiedLimit == app.dailyLimitMinutes) {
                return@forEach
            }

            val notificationId = NOTIFICATION_ID_OFFSET + (app.packageName.hashCode() and 0x7FFF)
            val contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val usedStr = AppUsageReader.formatDuration(app.usageMinutes)
            val limitStr = AppUsageReader.formatDuration(app.dailyLimitMinutes)
            val body = if (app.usageMinutes > app.dailyLimitMinutes) {
                "Used $usedStr today — over your $limitStr daily limit."
            } else {
                "Reached your $limitStr daily limit ($usedStr used today)."
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Daily Limit Reached: ${app.appLabel}")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                editor.putInt(prefKey, app.dailyLimitMinutes)
                sentCount += 1
            } catch (_: SecurityException) {
                // Gracefully ignore if notification permission was revoked
            }
        }

        editor.apply()
        return sentCount
    }
}
