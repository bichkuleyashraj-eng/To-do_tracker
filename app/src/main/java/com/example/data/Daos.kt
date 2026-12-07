package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Int)

    @Query("DELETE FROM habits")
    suspend fun clearAllHabits()

    @Query("SELECT * FROM habit_logs WHERE year = :year")
    fun observeLogsForYear(year: Int): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Int)

    @Query("DELETE FROM habit_logs")
    suspend fun clearAllHabitLogs()
}

@Dao
interface ScreenTimeDao {
    @Query("SELECT * FROM app_limits ORDER BY dailyLimitMinutes ASC, appLabel ASC")
    fun observeAppLimits(): Flow<List<AppLimitEntity>>

    @Query("SELECT * FROM app_limits ORDER BY dailyLimitMinutes ASC, appLabel ASC")
    suspend fun getAllAppLimitsOnce(): List<AppLimitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppLimit(limit: AppLimitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppLimits(limits: List<AppLimitEntity>)

    @Query("DELETE FROM app_limits WHERE packageName = :packageName")
    suspend fun deleteAppLimit(packageName: String)

    @Query("DELETE FROM app_limits")
    suspend fun clearAllAppLimits()

    @Query("SELECT * FROM daily_screen_time_logs WHERE year = :year")
    fun observeDailyLogsForYear(year: Int): Flow<List<DailyScreenTimeEntity>>

    @Query("SELECT * FROM daily_screen_time_logs")
    suspend fun getAllDailyLogsOnce(): List<DailyScreenTimeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyScreenTimeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLogs(logs: List<DailyScreenTimeEntity>)

    @Query("DELETE FROM daily_screen_time_logs")
    suspend fun clearAllDailyLogs()
}

@Dao
interface HealthProfileDao {
    @Query("SELECT * FROM health_profile WHERE id = 1")
    fun observeProfile(): Flow<HealthProfileEntity?>

    @Query("SELECT * FROM health_profile WHERE id = 1")
    suspend fun getProfileOnce(): HealthProfileEntity?

    @Query("SELECT COUNT(*) FROM health_profile WHERE id = 1")
    suspend fun hasProfile(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: HealthProfileEntity)
}

@Dao
interface FlashBankDao {
    @Query(
        "SELECT * FROM flash_bank_entries " +
            "ORDER BY year DESC, month DESC, day DESC, updatedAt DESC, id DESC"
    )
    fun observeAllEntries(): Flow<List<FlashBankEntryEntity>>

    @Query(
        "SELECT * FROM flash_bank_entries " +
            "ORDER BY year ASC, month ASC, day ASC, reminderHour ASC, reminderMinute ASC, id ASC"
    )
    suspend fun getAllEntriesOnce(): List<FlashBankEntryEntity>

    @Query(
        "SELECT * FROM flash_bank_entries " +
            "WHERE entryType = 'EVENT' AND reminderEnabled = 1 " +
            "ORDER BY year ASC, month ASC, day ASC, reminderHour ASC, reminderMinute ASC"
    )
    suspend fun getScheduledEventsOnce(): List<FlashBankEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FlashBankEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<FlashBankEntryEntity>)

    @Update
    suspend fun updateEntry(entry: FlashBankEntryEntity)

    @Query("DELETE FROM flash_bank_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Int)

    @Query("DELETE FROM flash_bank_entries")
    suspend fun clearAllEntries()
}
