package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppLimitEntity
import com.example.data.DailyScreenTimeEntity
import com.example.data.FlashBankEntryEntity
import com.example.data.HabitEntity
import com.example.data.HabitLogEntity
import com.example.data.HealthProfileEntity
import com.example.data.OfflineBackupManager
import com.example.data.ToDoTrakarRepository
import com.example.focus.ActiveFocusSession
import com.example.focus.HabitFocusSessionManager
import com.example.notifications.AppLimitAlertNotifier
import com.example.notifications.BreachedAppAlert
import com.example.notifications.FlashBankEventScheduler
import com.example.notifications.HabitReminderScheduler
import com.example.usage.AppUsageReader
import com.example.usage.DeviceUsageSnapshot
import com.example.usage.InstalledAppInfo
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab { HABITS, SCREEN_TIME, FLASH_BANK, DASHBOARD }

enum class HabitViewMode { TODAY, MATRIX }

enum class FlashBankViewMode { SELECTED_DAY, UPCOMING_EVENTS, ALL_NOTES }

data class CalendarDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    fun toDateKey(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)

    fun toDisplayNumeric(): String = String.format(Locale.US, "%02d-%02d-%04d", day, month + 1, year)

    fun toEpochDayOrdinal(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    companion object {
        fun today(): CalendarDate {
            val cal = Calendar.getInstance()
            return CalendarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH),
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

data class HabitMonthlySummary(
    val habit: HabitEntity,
    val completedDays: Int,
    val effectiveGoalDays: Int,
    val progressFraction: Float,
    val completedDaySet: Set<Int>
)

data class DayHabitSummary(
    val day: Int,
    val dayOfWeekShort: String,
    val doneCount: Int,
    val notDoneCount: Int,
    val completionPercent: Int,
    val isToday: Boolean
)

data class TrackedAppUsageItem(
    val packageName: String,
    val appLabel: String,
    val usageMinutes: Int,
    val dailyLimitMinutes: Int?,
    val isOverLimit: Boolean,
    val exceededMinutes: Int
)

data class MonthDashboardSummary(
    val monthIndex: Int,
    val monthName: String,
    val shortName: String,
    val totalHabits: Int,
    val completedChecks: Int,
    val progressPercent: Float,
    val avgDailyScreenTimeMinutes: Int
)

data class ToDoTrakarUiState(
    val isLoading: Boolean = true,
    val activeTab: AppTab = AppTab.HABITS,
    val habitViewMode: HabitViewMode = HabitViewMode.TODAY,
    val today: CalendarDate = CalendarDate.today(),
    val year: Int = CalendarDate.today().year,
    val month: Int = CalendarDate.today().month,
    val selectedDay: Int = CalendarDate.today().day,
    val isSelectedDateToday: Boolean = true,
    val daysInMonth: Int = 30,
    val habits: List<HabitEntity> = emptyList(),
    val habitSummaries: List<HabitMonthlySummary> = emptyList(),
    val daySummaries: List<DayHabitSummary> = emptyList(),
    val selectedDayCompletedHabitIds: Set<Int> = emptySet(),
    val selectedDayCompletionPercent: Int = 0,
    val monthOverallHabitPercent: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val weeklyCompletionPercent: Int = 0,
    val perfectDaysInMonth: Int = 0,
    val consistencyTierLabel: String = "Building",
    val isBackupBusy: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val healthProfile: HealthProfileEntity = HealthProfileEntity(),
    val hasUsageAccessPermission: Boolean = false,
    val isRefreshingUsage: Boolean = false,
    val trackedApps: List<TrackedAppUsageItem> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val todayTotalScreenTimeMinutes: Int = 0,
    val overLimitAppsCount: Int = 0,
    val activeLimitsCount: Int = 0,
    val dailyScreenTimeForMonth: List<Int> = emptyList(),
    val monthAvgScreenTimeMinutes: Int = 0,
    val yearlyMonthSummaries: List<MonthDashboardSummary> = emptyList(),
    val day10MilestoneCompletedCount: Int = 0,
    // Flash Bank State
    val flashBankDate: CalendarDate = CalendarDate.today(),
    val flashBankViewMode: FlashBankViewMode = FlashBankViewMode.SELECTED_DAY,
    val flashBankSearchQuery: String = "",
    val flashBankNotesForSelectedDate: List<FlashBankEntryEntity> = emptyList(),
    val flashBankEventsForSelectedDate: List<FlashBankEntryEntity> = emptyList(),
    val upcomingFlashBankEvents: List<FlashBankEntryEntity> = emptyList(),
    val allFlashBankEntries: List<FlashBankEntryEntity> = emptyList(),
    val flashBankNoteDateKeys: Set<String> = emptySet(),
    val flashBankEventDateKeys: Set<String> = emptySet(),
    // Live Habit Focus Timer State
    val activeFocusSession: ActiveFocusSession? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ToDoTrakarViewModel(
    private val repository: ToDoTrakarRepository,
    private val appContext: Context
) : ViewModel() {

    private val todayFlow = MutableStateFlow(CalendarDate.today())
    private val selectedYearFlow = MutableStateFlow(todayFlow.value.year)
    private val selectedMonthFlow = MutableStateFlow(todayFlow.value.month)
    private val selectedDayFlow = MutableStateFlow(todayFlow.value.day)
    private val activeTabFlow = MutableStateFlow(AppTab.HABITS)
    private val habitViewModeFlow = MutableStateFlow(HabitViewMode.TODAY)

    private val flashBankDateFlow = MutableStateFlow(todayFlow.value)
    private val flashBankViewModeFlow = MutableStateFlow(FlashBankViewMode.SELECTED_DAY)
    private val flashBankSearchQueryFlow = MutableStateFlow("")

    private val deviceUsageFlow = MutableStateFlow(
        DeviceUsageSnapshot(
            hasPermission = false,
            apps = emptyList(),
            installedApps = emptyList(),
            totalMinutes = 0
        )
    )
    private val isRefreshingUsageFlow = MutableStateFlow(false)
    private val isBackupBusyFlow = MutableStateFlow(false)
    private val canScheduleExactAlarmsFlow = MutableStateFlow(
        HabitReminderScheduler.canScheduleExactAlarms(appContext)
    )

    private val _userMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val userMessages: SharedFlow<String> = _userMessages.asSharedFlow()

    private val yearLogsFlow = selectedYearFlow.flatMapLatest { year ->
        repository.observeHabitLogsForYear(year)
    }

    private val yearScreenTimeFlow = selectedYearFlow.flatMapLatest { year ->
        repository.observeScreenTimeLogsForYear(year)
    }

    private val selectionFlow = combine(
        todayFlow,
        selectedYearFlow,
        selectedMonthFlow,
        selectedDayFlow,
        activeTabFlow
    ) { today, year, month, day, tab ->
        SelectionPart(today, year, month, day, tab)
    }

    private val statusFlagsFlow = combine(
        habitViewModeFlow,
        isRefreshingUsageFlow,
        isBackupBusyFlow,
        canScheduleExactAlarmsFlow,
        HabitFocusSessionManager.activeSession
    ) { mode, refreshing, backupBusy, exactAlarms, focusSession ->
        StatusFlagsPart(mode, refreshing, backupBusy, exactAlarms, focusSession)
    }

    private val viewAndUsageFlow = combine(
        statusFlagsFlow,
        deviceUsageFlow,
        repository.appLimits,
        repository.healthProfile
    ) { flags, usage, limits, profile ->
        UsageAndConfigPart(
            habitViewMode = flags.habitViewMode,
            usage = usage,
            isRefreshingUsage = flags.isRefreshingUsage,
            isBackupBusy = flags.isBackupBusy,
            canScheduleExactAlarms = flags.canScheduleExactAlarms,
            activeFocusSession = flags.activeFocusSession,
            limits = limits,
            profile = profile
        )
    }

    private val flashBankPartFlow = combine(
        flashBankDateFlow,
        flashBankViewModeFlow,
        flashBankSearchQueryFlow,
        repository.flashBankEntries
    ) { date, mode, query, entries ->
        FlashBankPart(date, mode, query, entries)
    }

    private val coreDataFlow = combine(
        repository.habits,
        yearLogsFlow,
        yearScreenTimeFlow
    ) { habits, yearLogs, yearScreenTime ->
        CoreDataPart(habits, yearLogs, yearScreenTime)
    }

    val uiState: StateFlow<ToDoTrakarUiState> = combine(
        selectionFlow,
        viewAndUsageFlow,
        coreDataFlow,
        flashBankPartFlow
    ) { sel, cfg, core, flash ->
        buildUiState(sel, cfg, core.habits, core.yearLogs, core.yearScreenTime, flash)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ToDoTrakarUiState()
    )

    init {
        viewModelScope.launch {
            val initialHabits = repository.ensureInitialized()
            HabitReminderScheduler.syncAll(appContext, initialHabits)
            val scheduledEvents = repository.getScheduledFlashBankEventsOnce()
            FlashBankEventScheduler.syncAll(appContext, scheduledEvents)
        }
        refreshDeviceState()
    }

    fun refreshDeviceState() {
        val freshToday = CalendarDate.today()
        val prevToday = todayFlow.value
        todayFlow.value = freshToday
        if (selectedYearFlow.value == prevToday.year &&
            selectedMonthFlow.value == prevToday.month &&
            selectedDayFlow.value == prevToday.day &&
            freshToday != prevToday
        ) {
            selectedYearFlow.value = freshToday.year
            selectedMonthFlow.value = freshToday.month
            selectedDayFlow.value = freshToday.day
        }
        if (flashBankDateFlow.value == prevToday && freshToday != prevToday) {
            flashBankDateFlow.value = freshToday
        }

        val prevExact = canScheduleExactAlarmsFlow.value
        val nowExact = HabitReminderScheduler.canScheduleExactAlarms(appContext)
        canScheduleExactAlarmsFlow.value = nowExact
        if (!prevExact && nowExact) {
            resyncAllScheduledAlarms()
        }

        refreshUsageStats()
    }

    private fun resyncAllScheduledAlarms() {
        viewModelScope.launch(Dispatchers.IO) {
            val habits = repository.getAllHabitsOnce()
            HabitReminderScheduler.syncAll(appContext, habits)
            val events = repository.getScheduledFlashBankEventsOnce()
            FlashBankEventScheduler.syncAll(appContext, events)
        }
    }

    fun refreshUsageStats() {
        viewModelScope.launch {
            isRefreshingUsageFlow.value = true
            val snapshot = withContext(Dispatchers.IO) {
                AppUsageReader.readTodayUsage(appContext)
            }
            deviceUsageFlow.value = snapshot
            isRefreshingUsageFlow.value = false

            if (snapshot.hasPermission) {
                val savedLimits = withContext(Dispatchers.IO) {
                    repository.getAllAppLimitsOnce()
                }
                val limitsByPkg = savedLimits.associateBy { it.packageName }

                val breachedAlerts = mutableListOf<BreachedAppAlert>()
                var overCount = 0

                snapshot.apps.forEach { app ->
                    val limEntity = limitsByPkg[app.packageName]
                    val limMins = limEntity?.dailyLimitMinutes
                    if (limMins != null && limMins > 0 && app.usageMinutes >= limMins) {
                        if (app.usageMinutes > limMins) {
                            overCount += 1
                        }
                        breachedAlerts.add(
                            BreachedAppAlert(
                                packageName = app.packageName,
                                appLabel = app.appLabel.ifBlank { limEntity.appLabel },
                                usageMinutes = app.usageMinutes,
                                dailyLimitMinutes = limMins
                            )
                        )
                    }
                }

                val today = CalendarDate.today()
                if (breachedAlerts.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        AppLimitAlertNotifier.notifyBreachedApps(
                            context = appContext,
                            dateKey = today.toDateKey(),
                            breachedApps = breachedAlerts
                        )
                    }
                }

                repository.recordDailyScreenTime(
                    year = today.year,
                    month = today.month,
                    day = today.day,
                    totalUsageMinutes = snapshot.totalMinutes,
                    overLimitAppCount = overCount
                )
            }
        }
    }

    // ---- Flash Bank Actions ----

    fun stepFlashBankDay(delta: Int) {
        val current = flashBankDateFlow.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, current.year)
            set(Calendar.MONTH, current.month)
            set(Calendar.DAY_OF_MONTH, current.day)
            add(Calendar.DAY_OF_MONTH, delta)
        }
        flashBankDateFlow.value = CalendarDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH),
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun selectFlashBankDate(year: Int, month: Int, day: Int) {
        val clampedMonth = month.coerceIn(0, 11)
        val maxDay = getDaysInMonth(year, clampedMonth)
        flashBankDateFlow.value = CalendarDate(
            year = year,
            month = clampedMonth,
            day = day.coerceIn(1, maxDay)
        )
        flashBankViewModeFlow.value = FlashBankViewMode.SELECTED_DAY
    }

    fun jumpFlashBankToToday() {
        val now = CalendarDate.today()
        todayFlow.value = now
        flashBankDateFlow.value = now
    }

    fun setFlashBankViewMode(mode: FlashBankViewMode) {
        flashBankViewModeFlow.value = mode
    }

    fun setFlashBankSearchQuery(query: String) {
        flashBankSearchQueryFlow.value = query
    }

    fun saveFlashBankEntry(entry: FlashBankEntryEntity) {
        viewModelScope.launch {
            val saved = repository.saveFlashBankEntry(entry)
            if (saved.isEvent) {
                FlashBankEventScheduler.syncEvent(appContext, saved)
                val dateStr = String.format(
                    Locale.US,
                    "%02d-%02d-%04d",
                    saved.day,
                    saved.month + 1,
                    saved.year
                )
                val timeStr = HabitReminderScheduler.formatReminderTime(
                    saved.reminderHour,
                    saved.reminderMinute
                )
                if (saved.reminderEnabled) {
                    _userMessages.tryEmit("Event saved for $dateStr • Alert at $timeStr")
                } else {
                    _userMessages.tryEmit("Event saved for $dateStr")
                }
            } else {
                val dateStr = String.format(
                    Locale.US,
                    "%02d-%02d-%04d",
                    saved.day,
                    saved.month + 1,
                    saved.year
                )
                _userMessages.tryEmit("Note saved to Flash Bank ($dateStr)")
            }
            // Keep selected date aligned with saved entry so user immediately sees it
            flashBankDateFlow.value = CalendarDate(saved.year, saved.month, saved.day)
        }
    }

    fun toggleFlashBankEventReminder(entry: FlashBankEntryEntity) {
        if (!entry.isEvent) return
        val updated = entry.copy(reminderEnabled = !entry.reminderEnabled)
        viewModelScope.launch {
            val saved = repository.saveFlashBankEntry(updated)
            FlashBankEventScheduler.syncEvent(appContext, saved)
            val timeStr = HabitReminderScheduler.formatReminderTime(
                saved.reminderHour,
                saved.reminderMinute
            )
            _userMessages.tryEmit(
                if (saved.reminderEnabled) "Event alert ON ($timeStr)"
                else "Event alert OFF for ${saved.title}"
            )
        }
    }

    fun deleteFlashBankEntry(entryId: Int) {
        viewModelScope.launch {
            FlashBankEventScheduler.cancelEvent(appContext, entryId)
            repository.deleteFlashBankEntry(entryId)
            _userMessages.tryEmit("Removed from Flash Bank")
        }
    }

    // ---- Offline JSON Backup & Restore (v3 incl. Flash Bank) ----

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            isBackupBusyFlow.value = true
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    repository.exportBackupSnapshot()
                }
                val jsonPayload = withContext(Dispatchers.Default) {
                    OfflineBackupManager.serializeToJson(snapshot)
                }
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonPayload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Could not open destination file.")
                }
                _userMessages.tryEmit(
                    "Backup exported (${snapshot.habits.size} habits, ${snapshot.flashBankEntries.size} Flash Bank items)"
                )
            } catch (e: Exception) {
                _userMessages.tryEmit("Backup export failed: ${e.message ?: "Unknown error"}")
            } finally {
                isBackupBusyFlow.value = false
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            isBackupBusyFlow.value = true
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("Could not read selected file.")
                }
                val snapshot = withContext(Dispatchers.Default) {
                    OfflineBackupManager.parseFromJson(rawJson)
                }
                val (restoredHabits, restoredEvents) = withContext(Dispatchers.IO) {
                    repository.restoreBackupSnapshot(snapshot)
                }
                HabitReminderScheduler.syncAll(appContext, restoredHabits)
                FlashBankEventScheduler.syncAll(appContext, restoredEvents)
                _userMessages.tryEmit(
                    "Restored ${restoredHabits.size} habits, ${snapshot.habitLogs.size} logs & ${snapshot.flashBankEntries.size} Flash Bank items"
                )
                refreshUsageStats()
            } catch (e: Exception) {
                _userMessages.tryEmit("Restore failed: ${e.message ?: "Invalid backup file"}")
            } finally {
                isBackupBusyFlow.value = false
            }
        }
    }

    // ---- Navigation & Habit Controls ----

    fun selectTab(tab: AppTab) {
        activeTabFlow.value = tab
        if (tab == AppTab.SCREEN_TIME || tab == AppTab.DASHBOARD) {
            refreshUsageStats()
        }
    }

    fun setHabitViewMode(mode: HabitViewMode) {
        habitViewModeFlow.value = mode
    }

    fun selectMonth(monthIndex: Int) {
        val clampedMonth = monthIndex.coerceIn(0, 11)
        selectedMonthFlow.value = clampedMonth
        val maxDays = getDaysInMonth(selectedYearFlow.value, clampedMonth)
        if (selectedDayFlow.value > maxDays) {
            selectedDayFlow.value = maxDays
        }
    }

    fun stepMonth(delta: Int) {
        var newMonth = selectedMonthFlow.value + delta
        var newYear = selectedYearFlow.value
        if (newMonth < 0) {
            newMonth = 11
            newYear -= 1
        } else if (newMonth > 11) {
            newMonth = 0
            newYear += 1
        }
        selectedYearFlow.value = newYear
        selectedMonthFlow.value = newMonth
        val maxDays = getDaysInMonth(newYear, newMonth)
        if (selectedDayFlow.value > maxDays) {
            selectedDayFlow.value = maxDays
        }
    }

    fun selectDay(day: Int) {
        val maxDays = getDaysInMonth(selectedYearFlow.value, selectedMonthFlow.value)
        selectedDayFlow.value = day.coerceIn(1, maxDays)
    }

    fun stepDay(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYearFlow.value)
            set(Calendar.MONTH, selectedMonthFlow.value)
            set(Calendar.DAY_OF_MONTH, selectedDayFlow.value)
            add(Calendar.DAY_OF_MONTH, delta)
        }
        selectedYearFlow.value = cal.get(Calendar.YEAR)
        selectedMonthFlow.value = cal.get(Calendar.MONTH)
        selectedDayFlow.value = cal.get(Calendar.DAY_OF_MONTH)
    }

    fun jumpToToday() {
        val now = CalendarDate.today()
        todayFlow.value = now
        selectedYearFlow.value = now.year
        selectedMonthFlow.value = now.month
        selectedDayFlow.value = now.day
    }

    fun jumpToMonthInHabits(monthIndex: Int) {
        selectMonth(monthIndex)
        activeTabFlow.value = AppTab.HABITS
    }

    /**
     * Strict Today-only calendar guard:
     * Only the real device calendar date (today) can be modified; past and future dates are read-only.
     */
    fun toggleHabit(habitId: Int, day: Int, completed: Boolean) {
        val today = CalendarDate.today()
        todayFlow.value = today
        val year = selectedYearFlow.value
        val month = selectedMonthFlow.value

        if (year != today.year || month != today.month || day != today.day) {
            val todayLabel = "${MONTH_SHORT_NAMES[today.month]} ${today.day}"
            _userMessages.tryEmit("Calendar locked: only today ($todayLabel) can be filled.")
            return
        }

        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, year, month, day, completed)
        }
    }

    fun notifyLockedDateTapped() {
        val today = todayFlow.value
        val todayLabel = "${MONTH_SHORT_NAMES[today.month]} ${today.day}"
        _userMessages.tryEmit("Calendar locked: only today ($todayLabel) can be filled.")
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val saved = repository.saveHabit(habit)
            HabitReminderScheduler.syncReminder(appContext, saved)
            val timeStr = HabitReminderScheduler.formatReminderTime(saved.reminderHour, saved.reminderMinute)
            if (saved.focusDurationMinutes > 0 && saved.autoStartFocusTimer) {
                val window = HabitFocusSessionManager.formatFocusWindow(
                    saved.reminderHour,
                    saved.reminderMinute,
                    saved.focusDurationMinutes
                )
                _userMessages.tryEmit("Auto-focus set for ${saved.name} ($window)")
            } else if (saved.reminderEnabled) {
                _userMessages.tryEmit("Exact reminder set for ${saved.name} at $timeStr")
            }
        }
    }

    fun startHabitFocusSession(habit: HabitEntity) {
        val duration = if (habit.focusDurationMinutes > 0) habit.focusDurationMinutes else 30
        val windowLabel = HabitFocusSessionManager.formatFocusWindowFromNow(duration)
        val started = HabitFocusSessionManager.startSession(
            context = appContext,
            habitId = habit.id,
            habitName = habit.name,
            durationMinutes = duration,
            windowLabel = windowLabel
        )
        if (started) {
            _userMessages.tryEmit("Focus started: ${habit.name} ($windowLabel)")
        } else {
            _userMessages.tryEmit("Could not start focus timer. Allow notifications in Settings.")
        }
    }

    fun toggleFocusPause() {
        HabitFocusSessionManager.togglePause(appContext)
    }

    fun stopFocusSession() {
        HabitFocusSessionManager.stopSession(appContext)
        _userMessages.tryEmit("Focus timer stopped")
    }

    fun completeFocusSessionNow() {
        HabitFocusSessionManager.completeNow(appContext)
        _userMessages.tryEmit("Focus finished — habit marked Done for today!")
    }

    fun toggleHabitReminder(habit: HabitEntity) {
        val updated = habit.copy(reminderEnabled = !habit.reminderEnabled)
        viewModelScope.launch {
            val saved = repository.saveHabit(updated)
            HabitReminderScheduler.syncReminder(appContext, saved)
            val timeStr = HabitReminderScheduler.formatReminderTime(saved.reminderHour, saved.reminderMinute)
            _userMessages.tryEmit(
                if (saved.reminderEnabled) "Exact reminder ON for $timeStr"
                else "Reminder OFF for ${saved.name}"
            )
        }
    }

    fun deleteHabit(habitId: Int) {
        viewModelScope.launch {
            HabitReminderScheduler.cancelReminder(appContext, habitId)
            repository.deleteHabit(habitId)
        }
    }

    fun saveAppLimit(packageName: String, appLabel: String, limitMinutes: Int) {
        viewModelScope.launch {
            repository.saveAppLimit(
                AppLimitEntity(
                    packageName = packageName,
                    appLabel = appLabel,
                    dailyLimitMinutes = limitMinutes.coerceIn(5, 720)
                )
            )
            _userMessages.tryEmit("Daily limit set: $appLabel (${AppUsageReader.formatDuration(limitMinutes)})")
            refreshUsageStats()
        }
    }

    fun deleteAppLimit(packageName: String) {
        viewModelScope.launch {
            repository.deleteAppLimit(packageName)
            _userMessages.tryEmit("App limit removed")
            refreshUsageStats()
        }
    }

    fun updateHealthProfile(profile: HealthProfileEntity) {
        viewModelScope.launch {
            repository.saveHealthProfile(profile)
        }
    }

    private fun buildUiState(
        sel: SelectionPart,
        cfg: UsageAndConfigPart,
        habits: List<HabitEntity>,
        yearLogs: List<HabitLogEntity>,
        yearScreenTime: List<DailyScreenTimeEntity>,
        flash: FlashBankPart
    ): ToDoTrakarUiState {
        val today = sel.today
        val daysInMonth = getDaysInMonth(sel.year, sel.month)
        val safeDay = sel.selectedDay.coerceIn(1, daysInMonth)
        val isSelectedToday = (sel.year == today.year && sel.month == today.month && safeDay == today.day)

        val validHabitIds = habits.map { it.id }.toSet()
        val completedLogs = yearLogs.filter { it.completed && it.habitId in validHabitIds }
        val monthLogs = completedLogs.filter { it.month == sel.month }

        val logsByHabit = monthLogs.groupBy { it.habitId }

        val habitSummaries = habits.map { habit ->
            val completedSet = logsByHabit[habit.id].orEmpty().map { it.day }.toSet()
            val effectiveGoal = if (habit.goalDaysPerMonth > 0) habit.goalDaysPerMonth else daysInMonth
            val fraction = if (effectiveGoal > 0) {
                (completedSet.size.toFloat() / effectiveGoal.toFloat()).coerceIn(0f, 1f)
            } else 0f
            HabitMonthlySummary(
                habit = habit,
                completedDays = completedSet.size,
                effectiveGoalDays = effectiveGoal,
                progressFraction = fraction,
                completedDaySet = completedSet
            )
        }

        val logsByDay = monthLogs.groupBy { it.day }

        val totalHabits = habits.size
        val daySummaries = (1..daysInMonth).map { day ->
            val done = logsByDay[day].orEmpty().map { it.habitId }.toSet().size
            val notDone = (totalHabits - done).coerceAtLeast(0)
            val pct = if (totalHabits > 0) ((done * 100f) / totalHabits).toInt() else 0
            DayHabitSummary(
                day = day,
                dayOfWeekShort = getDayOfWeekShort(sel.year, sel.month, day),
                doneCount = done,
                notDoneCount = notDone,
                completionPercent = pct,
                isToday = (sel.year == today.year && sel.month == today.month && day == today.day)
            )
        }

        val selectedDayCompletedIds = logsByDay[safeDay].orEmpty().map { it.habitId }.toSet()
        val selectedDayPct = if (totalHabits > 0) {
            ((selectedDayCompletedIds.size * 100f) / totalHabits).toInt()
        } else 0

        val totalPossibleMonthChecks = totalHabits * daysInMonth
        val totalDoneMonthChecks = habitSummaries.sumOf { it.completedDays }
        val monthOverallPct = if (totalPossibleMonthChecks > 0) {
            ((totalDoneMonthChecks * 100f) / totalPossibleMonthChecks).toInt()
        } else 0

        // Cross-month strict consistency analytics across the selected year
        val doneCountByMonthDay: Map<Pair<Int, Int>, Int> = completedLogs
            .groupBy { it.month to it.day }
            .mapValues { (_, list) -> list.map { it.habitId }.toSet().size }

        val anchorCalendar = Calendar.getInstance().apply {
            if (sel.year == today.year) {
                set(Calendar.YEAR, today.year)
                set(Calendar.MONTH, today.month)
                set(Calendar.DAY_OF_MONTH, today.day)
            } else {
                set(Calendar.YEAR, sel.year)
                set(Calendar.MONTH, sel.month)
                set(Calendar.DAY_OF_MONTH, safeDay)
            }
        }

        var currentStreak = 0
        val streakCursor = anchorCalendar.clone() as Calendar
        val anchorCount = doneCountByMonthDay[
            streakCursor.get(Calendar.MONTH) to streakCursor.get(Calendar.DAY_OF_MONTH)
        ] ?: 0
        if (anchorCount == 0) {
            streakCursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (streakCursor.get(Calendar.YEAR) == sel.year) {
            val m = streakCursor.get(Calendar.MONTH)
            val d = streakCursor.get(Calendar.DAY_OF_MONTH)
            if ((doneCountByMonthDay[m to d] ?: 0) > 0) {
                currentStreak += 1
                streakCursor.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        var bestStreak = 0
        var runningStreak = 0
        for (mIdx in 0..11) {
            val mDays = getDaysInMonth(sel.year, mIdx)
            for (dIdx in 1..mDays) {
                if ((doneCountByMonthDay[mIdx to dIdx] ?: 0) > 0) {
                    runningStreak += 1
                    if (runningStreak > bestStreak) bestStreak = runningStreak
                } else {
                    runningStreak = 0
                }
            }
        }

        var weeklyChecks = 0
        var weeklyDaySlots = 0
        val weekCursor = anchorCalendar.clone() as Calendar
        for (i in 0 until 7) {
            if (weekCursor.get(Calendar.YEAR) == sel.year) {
                val m = weekCursor.get(Calendar.MONTH)
                val d = weekCursor.get(Calendar.DAY_OF_MONTH)
                weeklyChecks += (doneCountByMonthDay[m to d] ?: 0)
                weeklyDaySlots += 1
            }
            weekCursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        val weeklyPossible = totalHabits * weeklyDaySlots
        val weeklyCompletionPct = if (weeklyPossible > 0) {
            ((weeklyChecks * 100f) / weeklyPossible).toInt().coerceIn(0, 100)
        } else 0

        val perfectDaysInMonth = if (totalHabits > 0) {
            daySummaries.count { it.doneCount >= totalHabits }
        } else 0

        val consistencyTierLabel = when {
            weeklyCompletionPct >= 85 || currentStreak >= 14 -> "Unstoppable"
            weeklyCompletionPct >= 65 || currentStreak >= 7 -> "Focused"
            weeklyCompletionPct >= 35 || currentStreak >= 3 -> "Steady"
            else -> "Building"
        }

        val spotlightSummary = habitSummaries.firstOrNull { it.habit.isMilestoneSpotlight }
            ?: habitSummaries.getOrNull(9)
        val day10MilestoneCompletedCount = spotlightSummary?.completedDays
            ?: daySummaries.count { it.completionPercent >= 50 }

        // Merge device screen time with Room app limits
        val limitsByPkg = cfg.limits.associateBy { it.packageName }
        val usageByPkg = cfg.usage.apps.associateBy { it.packageName }
        val allTrackedPkgs = (usageByPkg.keys + limitsByPkg.keys).toSet()

        val trackedApps = allTrackedPkgs.map { pkg ->
            val usedMins = usageByPkg[pkg]?.usageMinutes ?: 0
            val limitEntity = limitsByPkg[pkg]
            val limitMins = limitEntity?.dailyLimitMinutes
            val label = usageByPkg[pkg]?.appLabel
                ?: limitEntity?.appLabel
                ?: pkg.substringAfterLast('.')
            val isOver = limitMins != null && limitMins > 0 && usedMins > limitMins
            val exceeded = if (isOver && limitMins != null) usedMins - limitMins else 0
            TrackedAppUsageItem(
                packageName = pkg,
                appLabel = label,
                usageMinutes = usedMins,
                dailyLimitMinutes = limitMins,
                isOverLimit = isOver,
                exceededMinutes = exceeded
            )
        }.sortedWith(
            compareByDescending<TrackedAppUsageItem> { it.isOverLimit }
                .thenByDescending { it.usageMinutes }
                .thenBy { it.appLabel.lowercase() }
        )

        val overLimitCount = trackedApps.count { it.isOverLimit }

        val screenTimeByDay = yearScreenTime
            .filter { it.month == sel.month }
            .associate { it.day to it.totalUsageMinutes }
            .toMutableMap()

        if (sel.year == today.year && sel.month == today.month && cfg.usage.hasPermission) {
            screenTimeByDay[today.day] = cfg.usage.totalMinutes
        }

        val dailyScreenTimeForMonth = (1..daysInMonth).map { day -> screenTimeByDay[day] ?: 0 }
        val loggedDays = dailyScreenTimeForMonth.filter { it > 0 }
        val monthAvgScreenTime = if (loggedDays.isNotEmpty()) loggedDays.sum() / loggedDays.size else 0

        val completedLogsByMonth = completedLogs.groupBy { it.month }
        val screenTimeByMonth = yearScreenTime.groupBy { it.month }

        val yearlySummaries = (0..11).map { mIdx ->
            val mDays = getDaysInMonth(sel.year, mIdx)
            val mCompleted = completedLogsByMonth[mIdx].orEmpty().size
            val mPossible = totalHabits * mDays
            val mPct = if (mPossible > 0) (mCompleted * 100f) / mPossible else 0f
            val mTimeEntries = screenTimeByMonth[mIdx].orEmpty().filter { it.totalUsageMinutes > 0 }
            val mAvgTime = if (mTimeEntries.isNotEmpty()) {
                mTimeEntries.sumOf { it.totalUsageMinutes } / mTimeEntries.size
            } else if (sel.year == today.year && mIdx == today.month && cfg.usage.totalMinutes > 0) {
                cfg.usage.totalMinutes
            } else 0

            MonthDashboardSummary(
                monthIndex = mIdx,
                monthName = MONTH_NAMES[mIdx],
                shortName = MONTH_SHORT_NAMES[mIdx],
                totalHabits = totalHabits,
                completedChecks = mCompleted,
                progressPercent = mPct,
                avgDailyScreenTimeMinutes = mAvgTime
            )
        }

        // Flash Bank filtered views & date dot indicators
        val fbDate = flash.selectedDate
        val selectedDateEntries = flash.entries.filter {
            it.year == fbDate.year && it.month == fbDate.month && it.day == fbDate.day
        }
        val fbNotesForDay = selectedDateEntries
            .filter { !it.isEvent }
            .sortedByDescending { it.createdAt }
        val fbEventsForDay = selectedDateEntries
            .filter { it.isEvent }
            .sortedWith(compareBy<FlashBankEntryEntity> { it.reminderHour }.thenBy { it.reminderMinute })

        val todayOrdinal = today.toEpochDayOrdinal()
        val upcomingEvents = flash.entries
            .filter { entry ->
                entry.isEvent &&
                    CalendarDate(entry.year, entry.month, entry.day).toEpochDayOrdinal() >= todayOrdinal
            }
            .sortedWith(
                compareBy<FlashBankEntryEntity> { it.year }
                    .thenBy { it.month }
                    .thenBy { it.day }
                    .thenBy { it.reminderHour }
                    .thenBy { it.reminderMinute }
            )

        val noteDateKeys = flash.entries
            .filter { !it.isEvent }
            .map { CalendarDate(it.year, it.month, it.day).toDateKey() }
            .toSet()
        val eventDateKeys = flash.entries
            .filter { it.isEvent }
            .map { CalendarDate(it.year, it.month, it.day).toDateKey() }
            .toSet()

        val q = flash.searchQuery.trim().lowercase()
        val filteredAllEntries = if (q.isEmpty()) {
            flash.entries
        } else {
            flash.entries.filter { e ->
                val dateNumeric = CalendarDate(e.year, e.month, e.day).toDisplayNumeric()
                e.title.lowercase().contains(q) ||
                    e.content.lowercase().contains(q) ||
                    e.tag.lowercase().contains(q) ||
                    dateNumeric.contains(q)
            }
        }

        return ToDoTrakarUiState(
            isLoading = false,
            activeTab = sel.activeTab,
            habitViewMode = cfg.habitViewMode,
            today = today,
            year = sel.year,
            month = sel.month,
            selectedDay = safeDay,
            isSelectedDateToday = isSelectedToday,
            daysInMonth = daysInMonth,
            habits = habits,
            habitSummaries = habitSummaries,
            daySummaries = daySummaries,
            selectedDayCompletedHabitIds = selectedDayCompletedIds,
            selectedDayCompletionPercent = selectedDayPct,
            monthOverallHabitPercent = monthOverallPct,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            weeklyCompletionPercent = weeklyCompletionPct,
            perfectDaysInMonth = perfectDaysInMonth,
            consistencyTierLabel = consistencyTierLabel,
            isBackupBusy = cfg.isBackupBusy,
            canScheduleExactAlarms = cfg.canScheduleExactAlarms,
            healthProfile = cfg.profile,
            hasUsageAccessPermission = cfg.usage.hasPermission,
            isRefreshingUsage = cfg.isRefreshingUsage,
            trackedApps = trackedApps,
            installedApps = cfg.usage.installedApps,
            todayTotalScreenTimeMinutes = cfg.usage.totalMinutes,
            overLimitAppsCount = overLimitCount,
            activeLimitsCount = cfg.limits.size,
            dailyScreenTimeForMonth = dailyScreenTimeForMonth,
            monthAvgScreenTimeMinutes = monthAvgScreenTime,
            yearlyMonthSummaries = yearlySummaries,
            day10MilestoneCompletedCount = day10MilestoneCompletedCount,
            flashBankDate = fbDate,
            flashBankViewMode = flash.viewMode,
            flashBankSearchQuery = flash.searchQuery,
            flashBankNotesForSelectedDate = fbNotesForDay,
            flashBankEventsForSelectedDate = fbEventsForDay,
            upcomingFlashBankEvents = upcomingEvents,
            allFlashBankEntries = filteredAllEntries,
            flashBankNoteDateKeys = noteDateKeys,
            flashBankEventDateKeys = eventDateKeys,
            activeFocusSession = cfg.activeFocusSession
        )
    }

    private data class SelectionPart(
        val today: CalendarDate,
        val year: Int,
        val month: Int,
        val selectedDay: Int,
        val activeTab: AppTab
    )

    private data class StatusFlagsPart(
        val habitViewMode: HabitViewMode,
        val isRefreshingUsage: Boolean,
        val isBackupBusy: Boolean,
        val canScheduleExactAlarms: Boolean,
        val activeFocusSession: ActiveFocusSession?
    )

    private data class UsageAndConfigPart(
        val habitViewMode: HabitViewMode,
        val usage: DeviceUsageSnapshot,
        val isRefreshingUsage: Boolean,
        val isBackupBusy: Boolean,
        val canScheduleExactAlarms: Boolean,
        val activeFocusSession: ActiveFocusSession?,
        val limits: List<AppLimitEntity>,
        val profile: HealthProfileEntity
    )

    private data class CoreDataPart(
        val habits: List<HabitEntity>,
        val yearLogs: List<HabitLogEntity>,
        val yearScreenTime: List<DailyScreenTimeEntity>
    )

    private data class FlashBankPart(
        val selectedDate: CalendarDate,
        val viewMode: FlashBankViewMode,
        val searchQuery: String,
        val entries: List<FlashBankEntryEntity>
    )

    companion object {
        val MONTH_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val MONTH_SHORT_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        private val DAYS_OF_WEEK = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")

        fun getDaysInMonth(year: Int, month: Int): Int {
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        fun getDayOfWeekShort(year: Int, month: Int, day: Int): String {
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, day)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            return DAYS_OF_WEEK[(dow - 1).coerceIn(0, 6)]
        }

        fun factory(repository: ToDoTrakarRepository, appContext: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ToDoTrakarViewModel(repository, appContext.applicationContext) as T
                }
            }
    }
}
