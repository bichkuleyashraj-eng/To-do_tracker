package com.example.data

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class OfflineBackupSnapshot(
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val appLimits: List<AppLimitEntity>,
    val dailyScreenTimeLogs: List<DailyScreenTimeEntity>,
    val healthProfile: HealthProfileEntity,
    val flashBankEntries: List<FlashBankEntryEntity> = emptyList()
)

object OfflineBackupManager {

    private const val SCHEMA_VERSION = 4

    fun suggestedFileName(year: Int, monthZeroBased: Int, day: Int): String {
        return String.format(
            Locale.US,
            "todo-trakar-backup-%04d-%02d-%02d.json",
            year,
            monthZeroBased + 1,
            day
        )
    }

    fun serializeToJson(snapshot: OfflineBackupSnapshot): String {
        val root = JSONObject().apply {
            put("appName", "To-do Trakar")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
        }

        val habitsArray = JSONArray()
        snapshot.habits.forEach { h ->
            habitsArray.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("sortOrder", h.sortOrder)
                    put("name", h.name)
                    put("category", h.category)
                    put("goalDaysPerMonth", h.goalDaysPerMonth)
                    put("milestoneNote", h.milestoneNote)
                    put("isMilestoneSpotlight", h.isMilestoneSpotlight)
                    put("reminderEnabled", h.reminderEnabled)
                    put("reminderHour", h.reminderHour)
                    put("reminderMinute", h.reminderMinute)
                    put("focusDurationMinutes", h.focusDurationMinutes)
                    put("autoStartFocusTimer", h.autoStartFocusTimer)
                }
            )
        }
        root.put("habits", habitsArray)

        val logsArray = JSONArray()
        snapshot.habitLogs.forEach { log ->
            logsArray.put(
                JSONObject().apply {
                    put("habitId", log.habitId)
                    put("year", log.year)
                    put("month", log.month)
                    put("day", log.day)
                    put("completed", log.completed)
                }
            )
        }
        root.put("habitLogs", logsArray)

        val limitsArray = JSONArray()
        snapshot.appLimits.forEach { lim ->
            limitsArray.put(
                JSONObject().apply {
                    put("packageName", lim.packageName)
                    put("appLabel", lim.appLabel)
                    put("dailyLimitMinutes", lim.dailyLimitMinutes)
                    put("updatedAt", lim.updatedAt)
                }
            )
        }
        root.put("appLimits", limitsArray)

        val screenLogsArray = JSONArray()
        snapshot.dailyScreenTimeLogs.forEach { st ->
            screenLogsArray.put(
                JSONObject().apply {
                    put("year", st.year)
                    put("month", st.month)
                    put("day", st.day)
                    put("totalUsageMinutes", st.totalUsageMinutes)
                    put("overLimitAppCount", st.overLimitAppCount)
                    put("updatedAt", st.updatedAt)
                }
            )
        }
        root.put("dailyScreenTimeLogs", screenLogsArray)

        val flashArray = JSONArray()
        snapshot.flashBankEntries.forEach { entry ->
            flashArray.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("entryType", entry.entryType)
                    put("year", entry.year)
                    put("month", entry.month)
                    put("day", entry.day)
                    put("title", entry.title)
                    put("content", entry.content)
                    put("tag", entry.tag)
                    put("reminderEnabled", entry.reminderEnabled)
                    put("reminderHour", entry.reminderHour)
                    put("reminderMinute", entry.reminderMinute)
                    put("createdAt", entry.createdAt)
                    put("updatedAt", entry.updatedAt)
                }
            )
        }
        root.put("flashBankEntries", flashArray)

        val p = snapshot.healthProfile
        root.put(
            "healthProfile",
            JSONObject().apply {
                put("dailyScreenTimeGoalMinutes", p.dailyScreenTimeGoalMinutes)
                put("currentWeightKg", p.currentWeightKg.toDouble())
                put("targetWeightKg", p.targetWeightKg.toDouble())
                put("dailyWaterTargetLiters", p.dailyWaterTargetLiters.toDouble())
                put("day10CheckpointDay", p.day10CheckpointDay)
                put("day10MilestoneTitle", p.day10MilestoneTitle)
                put("day10MilestoneNotes", p.day10MilestoneNotes)
            }
        )

        return root.toString(2)
    }

    fun parseFromJson(rawJson: String): OfflineBackupSnapshot {
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            throw IllegalArgumentException("Selected file is not valid JSON.")
        }

        val habitsArray = root.optJSONArray("habits")
            ?: throw IllegalArgumentException("Backup file is missing habit records.")

        val habits = mutableListOf<HabitEntity>()
        for (i in 0 until habitsArray.length()) {
            val obj = habitsArray.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val id = obj.optInt("id", i + 1).coerceAtLeast(1)
            habits.add(
                HabitEntity(
                    id = id,
                    sortOrder = obj.optInt("sortOrder", i),
                    name = name,
                    category = obj.optString("category", "Wellness").ifBlank { "Wellness" },
                    goalDaysPerMonth = obj.optInt("goalDaysPerMonth", 0).coerceIn(0, 31),
                    milestoneNote = obj.optString("milestoneNote", ""),
                    isMilestoneSpotlight = obj.optBoolean("isMilestoneSpotlight", false),
                    reminderEnabled = obj.optBoolean("reminderEnabled", true),
                    reminderHour = obj.optInt("reminderHour", 8).coerceIn(0, 23),
                    reminderMinute = obj.optInt("reminderMinute", 0).coerceIn(0, 59),
                    focusDurationMinutes = obj.optInt("focusDurationMinutes", 0).coerceIn(0, 480),
                    autoStartFocusTimer = obj.optBoolean("autoStartFocusTimer", false)
                )
            )
        }

        if (habits.isEmpty()) {
            throw IllegalArgumentException("Backup file contains no valid habits to restore.")
        }

        val validHabitIds = habits.map { it.id }.toSet()
        val habitLogs = mutableListOf<HabitLogEntity>()
        val logsArray = root.optJSONArray("habitLogs")
        if (logsArray != null) {
            for (i in 0 until logsArray.length()) {
                val obj = logsArray.optJSONObject(i) ?: continue
                val habitId = obj.optInt("habitId", -1)
                val year = obj.optInt("year", -1)
                val month = obj.optInt("month", -1)
                val day = obj.optInt("day", -1)
                if (habitId in validHabitIds && year in 2000..2100 && month in 0..11 && day in 1..31) {
                    habitLogs.add(
                        HabitLogEntity(
                            habitId = habitId,
                            year = year,
                            month = month,
                            day = day,
                            completed = obj.optBoolean("completed", false)
                        )
                    )
                }
            }
        }

        val appLimits = mutableListOf<AppLimitEntity>()
        val limitsArray = root.optJSONArray("appLimits")
        if (limitsArray != null) {
            for (i in 0 until limitsArray.length()) {
                val obj = limitsArray.optJSONObject(i) ?: continue
                val pkg = obj.optString("packageName", "").trim()
                if (pkg.isEmpty()) continue
                val label = obj.optString("appLabel", pkg.substringAfterLast('.')).ifBlank { pkg }
                val limitMins = obj.optInt("dailyLimitMinutes", 30).coerceIn(5, 720)
                appLimits.add(
                    AppLimitEntity(
                        packageName = pkg,
                        appLabel = label,
                        dailyLimitMinutes = limitMins,
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val dailyScreenTimeLogs = mutableListOf<DailyScreenTimeEntity>()
        val screenLogsArray = root.optJSONArray("dailyScreenTimeLogs")
        if (screenLogsArray != null) {
            for (i in 0 until screenLogsArray.length()) {
                val obj = screenLogsArray.optJSONObject(i) ?: continue
                val year = obj.optInt("year", -1)
                val month = obj.optInt("month", -1)
                val day = obj.optInt("day", -1)
                if (year in 2000..2100 && month in 0..11 && day in 1..31) {
                    dailyScreenTimeLogs.add(
                        DailyScreenTimeEntity(
                            year = year,
                            month = month,
                            day = day,
                            totalUsageMinutes = obj.optInt("totalUsageMinutes", 0).coerceAtLeast(0),
                            overLimitAppCount = obj.optInt("overLimitAppCount", 0).coerceAtLeast(0),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val flashBankEntries = mutableListOf<FlashBankEntryEntity>()
        val flashArray = root.optJSONArray("flashBankEntries")
        if (flashArray != null) {
            val now = System.currentTimeMillis()
            for (i in 0 until flashArray.length()) {
                val obj = flashArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                val year = obj.optInt("year", -1)
                val month = obj.optInt("month", -1)
                val day = obj.optInt("day", -1)
                if (title.isEmpty() || year !in 2000..2100 || month !in 0..11 || day !in 1..31) {
                    continue
                }
                val rawType = obj.optString("entryType", FlashBankEntryEntity.TYPE_NOTE)
                val safeType = if (rawType == FlashBankEntryEntity.TYPE_EVENT) {
                    FlashBankEntryEntity.TYPE_EVENT
                } else {
                    FlashBankEntryEntity.TYPE_NOTE
                }
                flashBankEntries.add(
                    FlashBankEntryEntity(
                        id = obj.optInt("id", i + 1).coerceAtLeast(1),
                        entryType = safeType,
                        year = year,
                        month = month,
                        day = day,
                        title = title,
                        content = obj.optString("content", ""),
                        tag = obj.optString(
                            "tag",
                            if (safeType == FlashBankEntryEntity.TYPE_EVENT) "Event" else "Achievement"
                        ).ifBlank { "Daily Note" },
                        reminderEnabled = obj.optBoolean(
                            "reminderEnabled",
                            safeType == FlashBankEntryEntity.TYPE_EVENT
                        ),
                        reminderHour = obj.optInt("reminderHour", 13).coerceIn(0, 23),
                        reminderMinute = obj.optInt("reminderMinute", 0).coerceIn(0, 59),
                        createdAt = obj.optLong("createdAt", now),
                        updatedAt = obj.optLong("updatedAt", now)
                    )
                )
            }
        }

        val defaultProfile = HealthProfileEntity()
        val pObj = root.optJSONObject("healthProfile")
        val healthProfile = if (pObj != null) {
            HealthProfileEntity(
                id = 1,
                dailyScreenTimeGoalMinutes = pObj.optInt(
                    "dailyScreenTimeGoalMinutes",
                    defaultProfile.dailyScreenTimeGoalMinutes
                ).coerceIn(15, 720),
                currentWeightKg = pObj.optDouble(
                    "currentWeightKg",
                    defaultProfile.currentWeightKg.toDouble()
                ).toFloat().coerceIn(20f, 300f),
                targetWeightKg = pObj.optDouble(
                    "targetWeightKg",
                    defaultProfile.targetWeightKg.toDouble()
                ).toFloat().coerceIn(20f, 300f),
                dailyWaterTargetLiters = pObj.optDouble(
                    "dailyWaterTargetLiters",
                    defaultProfile.dailyWaterTargetLiters.toDouble()
                ).toFloat().coerceIn(0.5f, 15f),
                day10CheckpointDay = pObj.optInt(
                    "day10CheckpointDay",
                    defaultProfile.day10CheckpointDay
                ).coerceIn(1, 31),
                day10MilestoneTitle = pObj.optString(
                    "day10MilestoneTitle",
                    defaultProfile.day10MilestoneTitle
                ).ifBlank { defaultProfile.day10MilestoneTitle },
                day10MilestoneNotes = pObj.optString(
                    "day10MilestoneNotes",
                    defaultProfile.day10MilestoneNotes
                )
            )
        } else {
            defaultProfile
        }

        return OfflineBackupSnapshot(
            habits = habits,
            habitLogs = habitLogs,
            appLimits = appLimits,
            dailyScreenTimeLogs = dailyScreenTimeLogs,
            healthProfile = healthProfile,
            flashBankEntries = flashBankEntries
        )
    }
}
