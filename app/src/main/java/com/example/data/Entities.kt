package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sortOrder: Int,
    val name: String,
    val category: String = "Wellness",
    /** 0 means full month days; positive value (e.g., 10, 21) is an editable custom monthly goal */
    val goalDaysPerMonth: Int = 0,
    /** Editable long-term health metric or Day 10 milestone note */
    val milestoneNote: String = "",
    val isMilestoneSpotlight: Boolean = false,
    /** Per-habit offline local reminder notification settings */
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    /** Optional scheduled study/focus session duration in minutes (0 = no focus timer) */
    val focusDurationMinutes: Int = 0,
    /** When true and focusDurationMinutes > 0, auto-starts the focus timer at reminderHour:reminderMinute */
    val autoStartFocusTimer: Boolean = false
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "year", "month", "day"]
)
data class HabitLogEntity(
    val habitId: Int,
    val year: Int,
    val month: Int,
    val day: Int,
    val completed: Boolean
)

@Entity(tableName = "app_limits")
data class AppLimitEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val dailyLimitMinutes: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_screen_time_logs",
    primaryKeys = ["year", "month", "day"]
)
data class DailyScreenTimeEntity(
    val year: Int,
    val month: Int,
    val day: Int,
    val totalUsageMinutes: Int,
    val overLimitAppCount: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "health_profile")
data class HealthProfileEntity(
    @PrimaryKey val id: Int = 1,
    val dailyScreenTimeGoalMinutes: Int = 180,
    val currentWeightKg: Float = 70.0f,
    val targetWeightKg: Float = 66.0f,
    val dailyWaterTargetLiters: Float = 3.0f,
    val day10CheckpointDay: Int = 10,
    val day10MilestoneTitle: String = "Day 10 Discipline & Focus Checkpoint",
    val day10MilestoneNotes: String = "Cold shower, sleep by 9:00 PM, stay within daily app limits & complete workouts."
)

/**
 * Offline Flash Bank entry supporting both:
 * - "NOTE": Multiple daily notes per day (achievements, important days, milestones, reflections)
 * - "EVENT": Scheduled future events with custom reminder time (default 1:00 PM = 13:00)
 */
@Entity(
    tableName = "flash_bank_entries",
    indices = [Index(value = ["year", "month", "day"])]
)
data class FlashBankEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val entryType: String = TYPE_NOTE,
    val year: Int,
    val month: Int,
    val day: Int,
    val title: String,
    val content: String = "",
    val tag: String = "Achievement",
    val reminderEnabled: Boolean = false,
    /** Default future event reminder time: 1:00 PM (13:00), customizable per event */
    val reminderHour: Int = 13,
    val reminderMinute: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isEvent: Boolean
        get() = entryType == TYPE_EVENT

    companion object {
        const val TYPE_NOTE = "NOTE"
        const val TYPE_EVENT = "EVENT"
    }
}
