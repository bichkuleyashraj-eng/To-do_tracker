package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ToDoTrakarRepository(
    private val database: ToDoTrakarDatabase,
    private val habitDao: HabitDao,
    private val screenTimeDao: ScreenTimeDao,
    private val healthProfileDao: HealthProfileDao,
    private val flashBankDao: FlashBankDao
) {
    val habits: Flow<List<HabitEntity>> = habitDao.observeHabits()

    val appLimits: Flow<List<AppLimitEntity>> = screenTimeDao.observeAppLimits()

    val healthProfile: Flow<HealthProfileEntity> = healthProfileDao.observeProfile()
        .map { it ?: HealthProfileEntity() }

    val flashBankEntries: Flow<List<FlashBankEntryEntity>> = flashBankDao.observeAllEntries()

    fun observeHabitLogsForYear(year: Int): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsForYear(year)

    fun observeScreenTimeLogsForYear(year: Int): Flow<List<DailyScreenTimeEntity>> =
        screenTimeDao.observeDailyLogsForYear(year)

    suspend fun ensureInitialized(): List<HabitEntity> {
        if (habitDao.getHabitCount() == 0) {
            habitDao.insertHabits(defaultHabits())
        }
        if (healthProfileDao.hasProfile() == 0) {
            healthProfileDao.upsertProfile(HealthProfileEntity())
        }
        return habitDao.getAllHabitsOnce()
    }

    suspend fun getAllHabitsOnce(): List<HabitEntity> =
        habitDao.getAllHabitsOnce()

    suspend fun getAllAppLimitsOnce(): List<AppLimitEntity> =
        screenTimeDao.getAllAppLimitsOnce()

    suspend fun getScheduledFlashBankEventsOnce(): List<FlashBankEntryEntity> =
        flashBankDao.getScheduledEventsOnce()

    suspend fun saveFlashBankEntry(entry: FlashBankEntryEntity): FlashBankEntryEntity {
        val now = System.currentTimeMillis()
        return if (entry.id == 0) {
            val stamped = entry.copy(createdAt = now, updatedAt = now)
            val newId = flashBankDao.insertEntry(stamped).toInt()
            stamped.copy(id = newId)
        } else {
            val stamped = entry.copy(updatedAt = now)
            flashBankDao.updateEntry(stamped)
            stamped
        }
    }

    suspend fun deleteFlashBankEntry(entryId: Int) {
        flashBankDao.deleteEntryById(entryId)
    }

    suspend fun exportBackupSnapshot(): OfflineBackupSnapshot {
        val habits = habitDao.getAllHabitsOnce()
        val habitLogs = habitDao.getAllLogsOnce()
        val appLimits = screenTimeDao.getAllAppLimitsOnce()
        val dailyScreenTimeLogs = screenTimeDao.getAllDailyLogsOnce()
        val profile = healthProfileDao.getProfileOnce() ?: HealthProfileEntity()
        val flashEntries = flashBankDao.getAllEntriesOnce()
        return OfflineBackupSnapshot(
            habits = habits,
            habitLogs = habitLogs,
            appLimits = appLimits,
            dailyScreenTimeLogs = dailyScreenTimeLogs,
            healthProfile = profile,
            flashBankEntries = flashEntries
        )
    }

    suspend fun restoreBackupSnapshot(
        snapshot: OfflineBackupSnapshot
    ): Pair<List<HabitEntity>, List<FlashBankEntryEntity>> {
        database.withTransaction {
            habitDao.clearAllHabitLogs()
            habitDao.clearAllHabits()
            screenTimeDao.clearAllAppLimits()
            screenTimeDao.clearAllDailyLogs()
            flashBankDao.clearAllEntries()

            habitDao.insertHabits(snapshot.habits)
            if (snapshot.habitLogs.isNotEmpty()) {
                habitDao.insertHabitLogs(snapshot.habitLogs)
            }
            if (snapshot.appLimits.isNotEmpty()) {
                screenTimeDao.insertAppLimits(snapshot.appLimits)
            }
            if (snapshot.dailyScreenTimeLogs.isNotEmpty()) {
                screenTimeDao.insertDailyLogs(snapshot.dailyScreenTimeLogs)
            }
            if (snapshot.flashBankEntries.isNotEmpty()) {
                flashBankDao.insertEntries(snapshot.flashBankEntries)
            }
            healthProfileDao.upsertProfile(snapshot.healthProfile.copy(id = 1))
        }
        return habitDao.getAllHabitsOnce() to flashBankDao.getScheduledEventsOnce()
    }

    suspend fun toggleHabitCompletion(
        habitId: Int,
        year: Int,
        month: Int,
        day: Int,
        completed: Boolean
    ) {
        habitDao.upsertHabitLog(
            HabitLogEntity(
                habitId = habitId,
                year = year,
                month = month,
                day = day,
                completed = completed
            )
        )
    }

    suspend fun saveHabit(habit: HabitEntity): HabitEntity {
        return if (habit.id == 0) {
            val newId = habitDao.insertHabit(habit).toInt()
            habit.copy(id = newId)
        } else {
            habitDao.updateHabit(habit)
            habit
        }
    }

    suspend fun deleteHabit(habitId: Int) {
        habitDao.deleteLogsForHabit(habitId)
        habitDao.deleteHabitById(habitId)
    }

    suspend fun saveAppLimit(limit: AppLimitEntity) {
        screenTimeDao.upsertAppLimit(limit)
    }

    suspend fun deleteAppLimit(packageName: String) {
        screenTimeDao.deleteAppLimit(packageName)
    }

    suspend fun recordDailyScreenTime(
        year: Int,
        month: Int,
        day: Int,
        totalUsageMinutes: Int,
        overLimitAppCount: Int
    ) {
        screenTimeDao.upsertDailyLog(
            DailyScreenTimeEntity(
                year = year,
                month = month,
                day = day,
                totalUsageMinutes = totalUsageMinutes,
                overLimitAppCount = overLimitAppCount,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveHealthProfile(profile: HealthProfileEntity) {
        healthProfileDao.upsertProfile(profile.copy(id = 1))
    }

    companion object {
        fun defaultHabits(): List<HabitEntity> = listOf(
            HabitEntity(
                sortOrder = 0,
                name = "Wake up at 04:00 AM",
                category = "Routine",
                goalDaysPerMonth = 0,
                milestoneNote = "Consistent early wake-up rhythm",
                reminderEnabled = true,
                reminderHour = 4,
                reminderMinute = 0,
                focusDurationMinutes = 0,
                autoStartFocusTimer = false
            ),
            HabitEntity(
                sortOrder = 1,
                name = "Exercise 1.0 hr (5:00 AM)",
                category = "Fitness",
                goalDaysPerMonth = 0,
                milestoneNote = "Strength + cardio endurance build",
                reminderEnabled = true,
                reminderHour = 5,
                reminderMinute = 0,
                focusDurationMinutes = 60,
                autoStartFocusTimer = true
            ),
            HabitEntity(
                sortOrder = 2,
                name = "One sub 1.5 hr",
                category = "Study",
                goalDaysPerMonth = 0,
                milestoneNote = "Deep focus study session #1 (6:30 AM – 8:00 AM)",
                reminderEnabled = true,
                reminderHour = 6,
                reminderMinute = 30,
                focusDurationMinutes = 90,
                autoStartFocusTimer = true
            ),
            HabitEntity(
                sortOrder = 3,
                name = "Two sub 1.5 hr",
                category = "Study",
                goalDaysPerMonth = 0,
                milestoneNote = "Deep focus study session #2",
                reminderEnabled = true,
                reminderHour = 9,
                reminderMinute = 0,
                focusDurationMinutes = 90,
                autoStartFocusTimer = true
            ),
            HabitEntity(
                sortOrder = 4,
                name = "College work + background 7.0 hr",
                category = "Study",
                goalDaysPerMonth = 0,
                milestoneNote = "Coursework & project consistency",
                reminderEnabled = true,
                reminderHour = 11,
                reminderMinute = 0,
                focusDurationMinutes = 0,
                autoStartFocusTimer = false
            ),
            HabitEntity(
                sortOrder = 5,
                name = "Three sub 1.5 hr (03:30 PM)",
                category = "Study",
                goalDaysPerMonth = 0,
                milestoneNote = "Afternoon study block",
                reminderEnabled = true,
                reminderHour = 15,
                reminderMinute = 30,
                focusDurationMinutes = 90,
                autoStartFocusTimer = true
            ),
            HabitEntity(
                sortOrder = 6,
                name = "Coding 2.0 hr",
                category = "Focus",
                goalDaysPerMonth = 0,
                milestoneNote = "Daily engineering practice",
                reminderEnabled = true,
                reminderHour = 17,
                reminderMinute = 30,
                focusDurationMinutes = 120,
                autoStartFocusTimer = true
            ),
            HabitEntity(
                sortOrder = 7,
                name = "Social Media Detox",
                category = "Mind",
                goalDaysPerMonth = 0,
                milestoneNote = "Stay inside daily app limits",
                reminderEnabled = true,
                reminderHour = 19,
                reminderMinute = 30,
                focusDurationMinutes = 0,
                autoStartFocusTimer = false
            ),
            HabitEntity(
                sortOrder = 8,
                name = "Note day 15.0 min",
                category = "Mind",
                goalDaysPerMonth = 0,
                milestoneNote = "Daily reflection & Flash Bank review",
                reminderEnabled = true,
                reminderHour = 20,
                reminderMinute = 30,
                focusDurationMinutes = 15,
                autoStartFocusTimer = true
            ),
            HabitEntity(
                sortOrder = 9,
                name = "Cold Shower or Sleep 9:00 PM",
                category = "Milestone",
                goalDaysPerMonth = 10,
                milestoneNote = "Day 10 Health Milestone: Editable recovery & sleep goal",
                isMilestoneSpotlight = true,
                reminderEnabled = true,
                reminderHour = 21,
                reminderMinute = 0,
                focusDurationMinutes = 0,
                autoStartFocusTimer = false
            )
        )
    }
}
