package com.example.focus

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.HabitLogEntity
import com.example.data.ToDoTrakarDatabase
import com.example.usage.AppUsageReader
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HabitFocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null

    private var currentSession: ActiveFocusSession? = null
    private var lastUnlockAlertMillis: Long = 0L
    private val lastDistractionAlertByPkg = mutableMapOf<String, Long>()
    private var unlockReceiverRegistered = false

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_USER_PRESENT) return
            val session = currentSession ?: return
            if (session.isPaused) return

            val now = System.currentTimeMillis()
            if (now - lastUnlockAlertMillis < UNLOCK_ALERT_COOLDOWN_MS) return
            lastUnlockAlertMillis = now

            postAlertNotification(
                notificationId = UNLOCK_ALERT_NOTIFICATION_ID,
                title = "Focus Active: ${session.habitName}",
                body = "${session.windowLabel} • ${HabitFocusSessionManager.formatCountdown(session.remainingSeconds)} left. Stay focused!"
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels(applicationContext)
        registerUnlockReceiver()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannels(applicationContext)

        when (intent?.action) {
            ACTION_START -> {
                val habitId = intent.getIntExtra(EXTRA_HABIT_ID, -1)
                val habitName = intent.getStringExtra(EXTRA_HABIT_NAME).orEmpty().ifBlank { "Focus Session" }
                val durationMins = intent.getIntExtra(EXTRA_DURATION_MINUTES, 60).coerceIn(1, 360)
                val windowLabel = intent.getStringExtra(EXTRA_WINDOW_LABEL)
                    .orEmpty()
                    .ifBlank { HabitFocusSessionManager.formatFocusWindowFromNow(durationMins) }

                if (habitId <= 0) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startNewSession(habitId, habitName, durationMins, windowLabel)
            }

            ACTION_TOGGLE_PAUSE -> {
                togglePauseCurrentSession()
            }

            ACTION_STOP -> {
                cancelSessionAndStop()
            }

            ACTION_COMPLETE_NOW -> {
                val session = currentSession
                if (session != null) {
                    completeSessionAndStop(session)
                } else {
                    cancelSessionAndStop()
                }
            }

            else -> {
                if (currentSession == null) {
                    stopSelf()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun startNewSession(
        habitId: Int,
        habitName: String,
        durationMinutes: Int,
        windowLabel: String
    ) {
        timerJob?.cancel()
        lastDistractionAlertByPkg.clear()
        lastUnlockAlertMillis = System.currentTimeMillis() // Avoid instant unlock alert right on start

        val totalSeconds = durationMinutes * 60
        val session = ActiveFocusSession(
            habitId = habitId,
            habitName = habitName,
            totalDurationMinutes = durationMinutes,
            remainingSeconds = totalSeconds,
            windowLabel = windowLabel,
            isPaused = false,
            endTimeMillis = System.currentTimeMillis() + totalSeconds * 1000L
        )
        currentSession = session
        HabitFocusSessionManager.updateSessionState(applicationContext, session)

        promoteToForeground(session)

        // Post a high-priority heads-up start notice so the user knows the scheduled focus window began
        postAlertNotification(
            notificationId = START_ALERT_NOTIFICATION_ID,
            title = "Focus Started: $habitName",
            body = "Window $windowLabel (${durationMinutes}m). Stay on track — auto-marks Done when finished."
        )

        startCountdownLoop()
    }

    private fun togglePauseCurrentSession() {
        val existing = currentSession ?: return
        val toggled = if (existing.isPaused) {
            existing.copy(
                isPaused = false,
                endTimeMillis = System.currentTimeMillis() + existing.remainingSeconds * 1000L
            )
        } else {
            existing.copy(isPaused = true)
        }
        currentSession = toggled
        HabitFocusSessionManager.updateSessionState(applicationContext, toggled)
        updateOngoingNotification(toggled)
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var distractionTickCounter = 0
            while (isActive) {
                delay(1_000L)
                val session = currentSession ?: break
                if (session.isPaused) continue

                val nextRemaining = (session.remainingSeconds - 1).coerceAtLeast(0)
                val updated = session.copy(remainingSeconds = nextRemaining)
                currentSession = updated
                HabitFocusSessionManager.updateSessionState(applicationContext, updated)

                if (nextRemaining <= 0) {
                    completeSessionAndStop(updated)
                    break
                }

                updateOngoingNotification(updated)

                distractionTickCounter += 1
                if (distractionTickCounter >= DISTRACTION_CHECK_INTERVAL_SECONDS) {
                    distractionTickCounter = 0
                    checkDistractingForegroundApp(updated)
                }
            }
        }
    }

    private fun checkDistractingForegroundApp(session: ActiveFocusSession) {
        val foreground = AppUsageReader.getCurrentForegroundPackage(applicationContext) ?: return
        val (pkg, appLabel) = foreground
        val now = System.currentTimeMillis()
        val lastAlert = lastDistractionAlertByPkg[pkg] ?: 0L
        if (now - lastAlert < DISTRACTION_ALERT_COOLDOWN_MS) return

        lastDistractionAlertByPkg[pkg] = now
        val remainingStr = HabitFocusSessionManager.formatCountdown(session.remainingSeconds)
        postAlertNotification(
            notificationId = DISTRACTION_ALERT_NOTIFICATION_ID,
            title = "Focus Reminder (${session.windowLabel})",
            body = "You opened $appLabel during ${session.habitName}. $remainingStr remaining — stay focused!"
        )
    }

    private fun completeSessionAndStop(session: ActiveFocusSession) {
        timerJob?.cancel()
        currentSession = null
        HabitFocusSessionManager.updateSessionState(applicationContext, null)

        serviceScope.launch(Dispatchers.IO) {
            try {
                val cal = Calendar.getInstance()
                val db = ToDoTrakarDatabase.getInstance(applicationContext)
                db.habitDao().upsertHabitLog(
                    HabitLogEntity(
                        habitId = session.habitId,
                        year = cal.get(Calendar.YEAR),
                        month = cal.get(Calendar.MONTH),
                        day = cal.get(Calendar.DAY_OF_MONTH),
                        completed = true
                    )
                )
            } catch (_: Exception) {
                // Keep service shutdown resilient even if DB write hits an unexpected issue
            }

            postAlertNotification(
                notificationId = COMPLETE_ALERT_NOTIFICATION_ID + (session.habitId % 1000),
                title = "Focus Complete: ${session.habitName}",
                body = "${session.windowLabel} finished — marked Done for today!"
            )

            stopForegroundCleanly()
        }
    }

    private fun cancelSessionAndStop() {
        timerJob?.cancel()
        currentSession = null
        HabitFocusSessionManager.updateSessionState(applicationContext, null)
        stopForegroundCleanly()
    }

    private fun stopForegroundCleanly() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // Safe fallback
        }
        stopSelf()
    }

    private fun promoteToForeground(session: ActiveFocusSession) {
        val notification = buildOngoingNotification(session)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, ONGOING_NOTIFICATION_ID, notification, fgsType)
    }

    private fun updateOngoingNotification(session: ActiveFocusSession) {
        if (!canPostNotifications()) return
        try {
            NotificationManagerCompat.from(applicationContext)
                .notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(session))
        } catch (_: SecurityException) {
            // Ignored if notification permission was revoked mid-session
        }
    }

    private fun buildOngoingNotification(session: ActiveFocusSession): Notification {
        val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            ONGOING_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val togglePauseIntent = Intent(applicationContext, HabitFocusTimerService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePausePending = PendingIntent.getService(
            applicationContext,
            REQ_CODE_PAUSE,
            togglePauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(applicationContext, HabitFocusTimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            applicationContext,
            REQ_CODE_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val countdownStr = HabitFocusSessionManager.formatCountdown(session.remainingSeconds)
        val statusPrefix = if (session.isPaused) "Paused" else "Focus Active"
        val pauseActionTitle = if (session.isPaused) "Resume" else "Pause"

        return NotificationCompat.Builder(applicationContext, CHANNEL_FOCUS_ONGOING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$statusPrefix • ${session.habitName}")
            .setContentText("$countdownStr left • ${session.windowLabel}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(
                session.totalSeconds,
                (session.totalSeconds - session.remainingSeconds).coerceAtLeast(0),
                false
            )
            .setContentIntent(contentIntent)
            .addAction(0, pauseActionTitle, togglePausePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun postAlertNotification(notificationId: Int, title: String, body: String) {
        if (!canPostNotifications()) return
        val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_FOCUS_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Gracefully skip if notification permission is missing
        }
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun registerUnlockReceiver() {
        if (unlockReceiverRegistered) return
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        ContextCompat.registerReceiver(
            this,
            userPresentReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        unlockReceiverRegistered = true
    }

    override fun onDestroy() {
        timerJob?.cancel()
        if (unlockReceiverRegistered) {
            try {
                unregisterReceiver(userPresentReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            unlockReceiverRegistered = false
        }
        currentSession = null
        HabitFocusSessionManager.updateSessionState(applicationContext, null)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_FOCUS_ONGOING = "habit_focus_timer_ongoing"
        const val CHANNEL_FOCUS_ALERTS = "habit_focus_window_alerts"

        const val ACTION_START = "com.example.focus.ACTION_START"
        const val ACTION_TOGGLE_PAUSE = "com.example.focus.ACTION_TOGGLE_PAUSE"
        const val ACTION_STOP = "com.example.focus.ACTION_STOP"
        const val ACTION_COMPLETE_NOW = "com.example.focus.ACTION_COMPLETE_NOW"

        const val EXTRA_HABIT_ID = "extra_focus_habit_id"
        const val EXTRA_HABIT_NAME = "extra_focus_habit_name"
        const val EXTRA_DURATION_MINUTES = "extra_focus_duration_minutes"
        const val EXTRA_WINDOW_LABEL = "extra_focus_window_label"

        private const val ONGOING_NOTIFICATION_ID = 41001
        private const val START_ALERT_NOTIFICATION_ID = 41002
        private const val UNLOCK_ALERT_NOTIFICATION_ID = 41003
        private const val DISTRACTION_ALERT_NOTIFICATION_ID = 41004
        private const val COMPLETE_ALERT_NOTIFICATION_ID = 42000

        private const val REQ_CODE_PAUSE = 41101
        private const val REQ_CODE_STOP = 41102

        private const val DISTRACTION_CHECK_INTERVAL_SECONDS = 8
        private const val DISTRACTION_ALERT_COOLDOWN_MS = 2 * 60_000L
        private const val UNLOCK_ALERT_COOLDOWN_MS = 60_000L

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                        ?: return

                val ongoingChannel = NotificationChannel(
                    CHANNEL_FOCUS_ONGOING,
                    "Active Focus Timer",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing live countdown notification during an active habit focus session"
                    setShowBadge(false)
                }

                val alertsChannel = NotificationChannel(
                    CHANNEL_FOCUS_ALERTS,
                    "Focus Window Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Phone unlock, distracting app, and session completion alerts during habit focus windows"
                }

                manager.createNotificationChannel(ongoingChannel)
                manager.createNotificationChannel(alertsChannel)
            }
        }
    }
}
