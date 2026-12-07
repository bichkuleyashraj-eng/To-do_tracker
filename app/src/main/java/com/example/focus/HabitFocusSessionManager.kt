package com.example.focus

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.notifications.HabitReminderScheduler
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveFocusSession(
    val habitId: Int,
    val habitName: String,
    val totalDurationMinutes: Int,
    val remainingSeconds: Int,
    val windowLabel: String,
    val isPaused: Boolean,
    val endTimeMillis: Long
) {
    val totalSeconds: Int
        get() = (totalDurationMinutes * 60).coerceAtLeast(1)

    val progressFraction: Float
        get() {
            val elapsed = (totalSeconds - remainingSeconds).coerceAtLeast(0)
            return (elapsed.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

object HabitFocusSessionManager {

    private const val PREFS_NAME = "habit_focus_session_prefs"
    private const val KEY_HABIT_ID = "habit_id"
    private const val KEY_HABIT_NAME = "habit_name"
    private const val KEY_TOTAL_MINS = "total_mins"
    private const val KEY_REMAINING_SECS = "remaining_secs"
    private const val KEY_WINDOW_LABEL = "window_label"
    private const val KEY_IS_PAUSED = "is_paused"
    private const val KEY_END_TIME_MILLIS = "end_time_millis"

    private val _activeSession = MutableStateFlow<ActiveFocusSession?>(null)
    val activeSession: StateFlow<ActiveFocusSession?> = _activeSession.asStateFlow()

    fun updateSessionState(context: Context, session: ActiveFocusSession?) {
        _activeSession.value = session
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (session == null) {
            prefs.edit().clear().apply()
        } else {
            prefs.edit()
                .putInt(KEY_HABIT_ID, session.habitId)
                .putString(KEY_HABIT_NAME, session.habitName)
                .putInt(KEY_TOTAL_MINS, session.totalDurationMinutes)
                .putInt(KEY_REMAINING_SECS, session.remainingSeconds)
                .putString(KEY_WINDOW_LABEL, session.windowLabel)
                .putBoolean(KEY_IS_PAUSED, session.isPaused)
                .putLong(KEY_END_TIME_MILLIS, session.endTimeMillis)
                .apply()
        }
    }

    fun startSession(
        context: Context,
        habitId: Int,
        habitName: String,
        durationMinutes: Int,
        windowLabel: String
    ): Boolean {
        val safeMinutes = durationMinutes.coerceIn(1, 360)
        val intent = Intent(context.applicationContext, HabitFocusTimerService::class.java).apply {
            action = HabitFocusTimerService.ACTION_START
            putExtra(HabitFocusTimerService.EXTRA_HABIT_ID, habitId)
            putExtra(HabitFocusTimerService.EXTRA_HABIT_NAME, habitName)
            putExtra(HabitFocusTimerService.EXTRA_DURATION_MINUTES, safeMinutes)
            putExtra(HabitFocusTimerService.EXTRA_WINDOW_LABEL, windowLabel)
        }
        return try {
            ContextCompat.startForegroundService(context.applicationContext, intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun togglePause(context: Context) {
        val intent = Intent(context.applicationContext, HabitFocusTimerService::class.java).apply {
            action = HabitFocusTimerService.ACTION_TOGGLE_PAUSE
        }
        try {
            context.applicationContext.startService(intent)
        } catch (_: Exception) {
            // Service is no longer active; clear stale session state
            updateSessionState(context, null)
        }
    }

    fun stopSession(context: Context) {
        val intent = Intent(context.applicationContext, HabitFocusTimerService::class.java).apply {
            action = HabitFocusTimerService.ACTION_STOP
        }
        try {
            context.applicationContext.startService(intent)
        } catch (_: Exception) {
            updateSessionState(context, null)
        }
    }

    fun completeNow(context: Context) {
        val intent = Intent(context.applicationContext, HabitFocusTimerService::class.java).apply {
            action = HabitFocusTimerService.ACTION_COMPLETE_NOW
        }
        try {
            context.applicationContext.startService(intent)
        } catch (_: Exception) {
            updateSessionState(context, null)
        }
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFocusWindow(startHour: Int, startMinute: Int, durationMinutes: Int): String {
        val safeDuration = durationMinutes.coerceIn(1, 360)
        val startStr = HabitReminderScheduler.formatReminderTime(startHour, startMinute)
        val totalEndMins = ((startHour.coerceIn(0, 23) * 60 + startMinute.coerceIn(0, 59)) + safeDuration) % (24 * 60)
        val endHour = totalEndMins / 60
        val endMinute = totalEndMins % 60
        val endStr = HabitReminderScheduler.formatReminderTime(endHour, endMinute)
        return "$startStr – $endStr"
    }

    fun formatFocusWindowFromNow(durationMinutes: Int): String {
        val cal = Calendar.getInstance()
        return formatFocusWindow(
            startHour = cal.get(Calendar.HOUR_OF_DAY),
            startMinute = cal.get(Calendar.MINUTE),
            durationMinutes = durationMinutes
        )
    }
}
