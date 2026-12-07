package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.FlashBankEntryEntity
import com.example.data.HabitEntity
import com.example.data.OfflineBackupManager
import com.example.ui.components.EditHabitDialog
import com.example.ui.components.EditHealthMetricsDialog
import com.example.ui.components.FlashBankCalendarPickerDialog
import com.example.ui.components.FlashBankEntryDialog
import com.example.ui.components.PickInstalledAppDialog
import com.example.ui.components.SetAppLimitDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FlashBankScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.ScreenTimeScreen

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = AppTab.HABITS,
        labelRes = R.string.nav_habits,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_habits"
    ),
    NavDestination(
        tab = AppTab.SCREEN_TIME,
        labelRes = R.string.nav_screen_time,
        selectedIcon = Icons.Filled.HourglassTop,
        unselectedIcon = Icons.Outlined.HourglassTop,
        testTag = "nav_screen_time"
    ),
    NavDestination(
        tab = AppTab.FLASH_BANK,
        labelRes = R.string.nav_flash_bank,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_flash_bank"
    ),
    NavDestination(
        tab = AppTab.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    )
)

private data class LimitDialogTarget(
    val packageName: String,
    val appLabel: String,
    val currentLimitMinutes: Int?
)

@Composable
fun ToDoTrakarApp(
    viewModel: ToDoTrakarViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Dialog states
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    var showAppPickerDialog by remember { mutableStateOf(false) }
    var limitDialogTarget by remember { mutableStateOf<LimitDialogTarget?>(null) }

    var showFlashEntryDialog by remember { mutableStateOf(false) }
    var editingFlashEntry by remember { mutableStateOf<FlashBankEntryEntity?>(null) }
    var flashEntryInitialIsEvent by remember { mutableStateOf(false) }
    var showFlashDatePicker by remember { mutableStateOf(false) }

    var showMetricsDialog by remember { mutableStateOf(false) }

    // Runtime POST_NOTIFICATIONS permission launcher for Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission outcome handled cleanly by receivers and limit alert notifier
    }

    // Zero-permission Storage Access Framework launchers for Offline JSON Backup & Restore
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackupFromUri(uri)
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                val fallback = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    // Refresh real calendar date, exact alarm permission & Android UsageStats on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Display calendar-lock notices, Flash Bank confirmations, and reminder/backup feedback
    LaunchedEffect(Unit) {
        viewModel.userMessages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // Return to primary Habits tab on system Back when on secondary tabs
    BackHandler(enabled = uiState.activeTab != AppTab.HABITS) {
        viewModel.selectTab(AppTab.HABITS)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "main_tab_crossfade",
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) { tab ->
                        when (tab) {
                            AppTab.HABITS -> HabitsScreen(
                                uiState = uiState,
                                onStepMonth = viewModel::stepMonth,
                                onSelectMonth = viewModel::selectMonth,
                                onStepDay = viewModel::stepDay,
                                onSelectDay = viewModel::selectDay,
                                onJumpToday = viewModel::jumpToToday,
                                onSetViewMode = viewModel::setHabitViewMode,
                                onToggleHabit = viewModel::toggleHabit,
                                onLockedDateTapped = viewModel::notifyLockedDateTapped,
                                onToggleReminder = { habit ->
                                    if (!habit.reminderEnabled) {
                                        requestNotificationPermissionIfNeeded()
                                    }
                                    viewModel.toggleHabitReminder(habit)
                                },
                                onEditHabit = { habit ->
                                    editingHabit = habit
                                    showHabitDialog = true
                                },
                                onAddHabit = {
                                    editingHabit = null
                                    showHabitDialog = true
                                },
                                onEditHealthMetrics = { showMetricsDialog = true },
                                onOpenExactAlarmSettings = ::openExactAlarmSettings,
                                onStartFocus = { habit ->
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.startHabitFocusSession(habit)
                                },
                                onToggleFocusPause = viewModel::toggleFocusPause,
                                onStopFocus = viewModel::stopFocusSession,
                                onCompleteFocusNow = viewModel::completeFocusSessionNow
                            )

                            AppTab.SCREEN_TIME -> ScreenTimeScreen(
                                uiState = uiState,
                                onOpenUsageAccessSettings = {
                                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                },
                                onRefreshUsage = viewModel::refreshUsageStats,
                                onAddAppLimit = { showAppPickerDialog = true },
                                onEditAppLimit = { app ->
                                    limitDialogTarget = LimitDialogTarget(
                                        packageName = app.packageName,
                                        appLabel = app.appLabel,
                                        currentLimitMinutes = app.dailyLimitMinutes
                                    )
                                },
                                onEditBudget = { showMetricsDialog = true }
                            )

                            AppTab.FLASH_BANK -> FlashBankScreen(
                                uiState = uiState,
                                onStepDay = viewModel::stepFlashBankDay,
                                onSelectDate = viewModel::selectFlashBankDate,
                                onOpenDatePicker = { showFlashDatePicker = true },
                                onJumpToday = viewModel::jumpFlashBankToToday,
                                onSetViewMode = viewModel::setFlashBankViewMode,
                                onSearchQueryChange = viewModel::setFlashBankSearchQuery,
                                onAddNote = {
                                    editingFlashEntry = null
                                    flashEntryInitialIsEvent = false
                                    showFlashEntryDialog = true
                                },
                                onAddEvent = {
                                    editingFlashEntry = null
                                    flashEntryInitialIsEvent = true
                                    showFlashEntryDialog = true
                                },
                                onEditEntry = { entry ->
                                    editingFlashEntry = entry
                                    flashEntryInitialIsEvent = entry.isEvent
                                    showFlashEntryDialog = true
                                },
                                onToggleEventReminder = { entry ->
                                    if (!entry.reminderEnabled) {
                                        requestNotificationPermissionIfNeeded()
                                    }
                                    viewModel.toggleFlashBankEventReminder(entry)
                                },
                                onOpenExactAlarmSettings = ::openExactAlarmSettings
                            )

                            AppTab.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onManageAppLimits = { viewModel.selectTab(AppTab.SCREEN_TIME) },
                                onEditHealthMetrics = { showMetricsDialog = true },
                                onSelectMonthCard = viewModel::jumpToMonthInHabits,
                                onExportBackup = {
                                    val fileName = OfflineBackupManager.suggestedFileName(
                                        year = uiState.today.year,
                                        monthZeroBased = uiState.today.month,
                                        day = uiState.today.day
                                    )
                                    exportBackupLauncher.launch(fileName)
                                },
                                onRestoreBackup = {
                                    restoreBackupLauncher.launch(
                                        arrayOf("application/json", "text/plain")
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHabitDialog) {
        EditHabitDialog(
            habit = editingHabit,
            nextSortOrder = (uiState.habits.maxOfOrNull { it.sortOrder } ?: -1) + 1,
            onDismiss = { showHabitDialog = false },
            onSave = { updatedHabit ->
                if (updatedHabit.reminderEnabled ||
                    (updatedHabit.focusDurationMinutes > 0 && updatedHabit.autoStartFocusTimer)
                ) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.saveHabit(updatedHabit)
                showHabitDialog = false
            },
            onDelete = if (editingHabit != null) { id ->
                viewModel.deleteHabit(id)
                showHabitDialog = false
            } else null
        )
    }

    if (showFlashEntryDialog) {
        FlashBankEntryDialog(
            existingEntry = editingFlashEntry,
            initialDate = uiState.flashBankDate,
            initialIsEvent = flashEntryInitialIsEvent,
            onDismiss = { showFlashEntryDialog = false },
            onSave = { entry ->
                if (entry.isEvent && entry.reminderEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.saveFlashBankEntry(entry)
                showFlashEntryDialog = false
            },
            onDelete = if (editingFlashEntry != null) { id ->
                viewModel.deleteFlashBankEntry(id)
                showFlashEntryDialog = false
            } else null
        )
    }

    if (showFlashDatePicker) {
        FlashBankCalendarPickerDialog(
            initialDate = uiState.flashBankDate,
            onDismiss = { showFlashDatePicker = false },
            onDateSelected = { year, month, day ->
                viewModel.selectFlashBankDate(year, month, day)
                showFlashDatePicker = false
            }
        )
    }

    if (showAppPickerDialog) {
        PickInstalledAppDialog(
            installedApps = uiState.installedApps,
            onDismiss = { showAppPickerDialog = false },
            onSelectApp = { selected ->
                showAppPickerDialog = false
                val existingLimit = uiState.trackedApps
                    .firstOrNull { it.packageName == selected.packageName }
                    ?.dailyLimitMinutes
                limitDialogTarget = LimitDialogTarget(
                    packageName = selected.packageName,
                    appLabel = selected.appLabel,
                    currentLimitMinutes = existingLimit
                )
            }
        )
    }

    limitDialogTarget?.let { target ->
        SetAppLimitDialog(
            packageName = target.packageName,
            appLabel = target.appLabel,
            currentLimitMinutes = target.currentLimitMinutes,
            onDismiss = { limitDialogTarget = null },
            onSave = { mins ->
                requestNotificationPermissionIfNeeded()
                viewModel.saveAppLimit(target.packageName, target.appLabel, mins)
                limitDialogTarget = null
            },
            onRemove = if (target.currentLimitMinutes != null) {
                {
                    viewModel.deleteAppLimit(target.packageName)
                    limitDialogTarget = null
                }
            } else null
        )
    }

    if (showMetricsDialog) {
        EditHealthMetricsDialog(
            profile = uiState.healthProfile,
            onDismiss = { showMetricsDialog = false },
            onSave = { updatedProfile ->
                viewModel.updateHealthProfile(updatedProfile)
                showMetricsDialog = false
            }
        )
    }
}
