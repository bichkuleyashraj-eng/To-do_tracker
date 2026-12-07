package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitEntity
import com.example.focus.ActiveFocusSession
import com.example.focus.HabitFocusSessionManager
import com.example.notifications.HabitReminderScheduler
import com.example.ui.HabitMonthlySummary
import com.example.ui.HabitViewMode
import com.example.ui.ToDoTrakarUiState
import com.example.ui.ToDoTrakarViewModel
import com.example.ui.components.ExactAlarmPermissionBannerCard
import com.example.ui.components.SmoothAreaProgressChart
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HabitsScreen(
    uiState: ToDoTrakarUiState,
    onStepMonth: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onStepDay: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onSetViewMode: (HabitViewMode) -> Unit,
    onToggleHabit: (habitId: Int, day: Int, completed: Boolean) -> Unit,
    onLockedDateTapped: () -> Unit,
    onToggleReminder: (HabitEntity) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onAddHabit: () -> Unit,
    onEditHealthMetrics: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onStartFocus: (HabitEntity) -> Unit,
    onToggleFocusPause: () -> Unit,
    onStopFocus: () -> Unit,
    onCompleteFocusNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val monthName = ToDoTrakarViewModel.MONTH_NAMES[uiState.month]
    val todayShort = "${ToDoTrakarViewModel.MONTH_SHORT_NAMES[uiState.today.month]} ${uiState.today.day}"
    var monthMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Month Switcher & Offline Status
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.offline_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onAddHabit,
                        modifier = Modifier.testTag("add_habit_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.add_habit))
                    }
                }

                // Month Bar + Jump to Today button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onStepMonth(-1) },
                                modifier = Modifier.testTag("prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_month)
                                )
                            }

                            Box {
                                TextButton(
                                    onClick = { monthMenuExpanded = true },
                                    modifier = Modifier.testTag("month_dropdown_button")
                                ) {
                                    Text(
                                        text = "$monthName ${uiState.year}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                DropdownMenu(
                                    expanded = monthMenuExpanded,
                                    onDismissRequest = { monthMenuExpanded = false }
                                ) {
                                    ToDoTrakarViewModel.MONTH_NAMES.forEachIndexed { idx, name ->
                                        DropdownMenuItem(
                                            text = { Text(name) },
                                            onClick = {
                                                monthMenuExpanded = false
                                                onSelectMonth(idx)
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onStepMonth(1) },
                                modifier = Modifier.testTag("next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_month)
                                )
                            }
                        }
                    }

                    if (!uiState.isSelectedDateToday) {
                        FilledTonalButton(
                            onClick = onJumpToday,
                            modifier = Modifier.testTag("jump_today_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Today ($todayShort)")
                        }
                    }
                }

                // Segmented View Toggle (Today vs Month Grid)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = uiState.habitViewMode == HabitViewMode.TODAY,
                        onClick = { onSetViewMode(HabitViewMode.TODAY) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("mode_today_button")
                    ) {
                        Text(stringResource(R.string.view_today))
                    }
                    SegmentedButton(
                        selected = uiState.habitViewMode == HabitViewMode.MATRIX,
                        onClick = { onSetViewMode(HabitViewMode.MATRIX) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("mode_matrix_button")
                    ) {
                        Text(stringResource(R.string.view_matrix))
                    }
                }
            }
        }

        // Exact-Time Reminder Helper Banner (Android 12+ when exact alarms not yet granted)
        if (!uiState.canScheduleExactAlarms) {
            item {
                ExactAlarmPermissionBannerCard(onEnableExactAlarms = onOpenExactAlarmSettings)
            }
        }

        // Live Active Focus Session Card (auto-started or manually started)
        uiState.activeFocusSession?.let { activeSession ->
            item(key = "active_focus_session_card") {
                ActiveFocusSessionCard(
                    session = activeSession,
                    onTogglePause = onToggleFocusPause,
                    onCompleteNow = onCompleteFocusNow,
                    onStop = onStopFocus
                )
            }
        }

        // Editable Day 10 Milestone Spotlight Card
        item {
            Day10MilestoneCard(
                uiState = uiState,
                onEditMetrics = onEditHealthMetrics,
                onEditSpotlightHabit = {
                    val spotlight = uiState.habits.firstOrNull { it.isMilestoneSpotlight }
                        ?: uiState.habits.getOrNull(9)
                    if (spotlight != null) onEditHabit(spotlight) else onEditHealthMetrics()
                }
            )
        }

        if (uiState.habitViewMode == HabitViewMode.TODAY) {
            // Day Stepper + Strict Today-Only Calendar Status Card
            item {
                val dow = ToDoTrakarViewModel.getDayOfWeekShort(uiState.year, uiState.month, uiState.selectedDay)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (uiState.isSelectedDateToday) 1.4.dp else 1.dp,
                        color = if (uiState.isSelectedDateToday) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onStepDay(-1) },
                                    modifier = Modifier.testTag("prev_day_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.cd_prev_day)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "$dow, $monthName ${uiState.selectedDay}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (!uiState.isSelectedDateToday) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = if (uiState.isSelectedDateToday) {
                                                "Today • ${uiState.selectedDayCompletedHabitIds.size}/${uiState.habits.size} done"
                                            } else {
                                                "View only • Only $todayShort is editable"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (uiState.isSelectedDateToday) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onStepDay(1) },
                                    modifier = Modifier.testTag("next_day_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_next_day)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (uiState.isSelectedDateToday) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = "${uiState.selectedDayCompletionPercent}%",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (uiState.isSelectedDateToday) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (uiState.selectedDayCompletionPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Streak: ${uiState.currentStreakDays}d • Best: ${uiState.bestStreakDays}d",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "7-Day ${uiState.weeklyCompletionPercent}% • ${uiState.consistencyTierLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Checklist Items (Strict Today-Only Check + Per-Habit Notification Bell & Focus Timer!)
            itemsIndexed(
                items = uiState.habitSummaries,
                key = { _, item -> item.habit.id }
            ) { index, summary ->
                val isChecked = summary.habit.id in uiState.selectedDayCompletedHabitIds
                val isFocusRunning = uiState.activeFocusSession?.habitId == summary.habit.id
                HabitChecklistCard(
                    indexNumber = index + 1,
                    summary = summary,
                    isChecked = isChecked,
                    isEditableToday = uiState.isSelectedDateToday,
                    isFocusRunning = isFocusRunning,
                    onToggle = {
                        if (uiState.isSelectedDateToday) {
                            onToggleHabit(summary.habit.id, uiState.selectedDay, !isChecked)
                        } else {
                            onLockedDateTapped()
                        }
                    },
                    onStartFocus = { onStartFocus(summary.habit) },
                    onToggleReminder = { onToggleReminder(summary.habit) },
                    onEdit = { onEditHabit(summary.habit) }
                )
            }
        } else {
            // Full Monthly Spreadsheet Matrix (Strict Today-Only Editable Column!)
            item {
                MonthlyHabitMatrixCard(
                    uiState = uiState,
                    onToggleHabit = onToggleHabit,
                    onLockedDateTapped = onLockedDateTapped,
                    onSelectDay = onSelectDay,
                    onEditHabit = onEditHabit
                )
            }
        }

        // Daily Progress Area Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.daily_progress_chart_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "$monthName ${uiState.year} • Month Avg ${uiState.monthOverallHabitPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "Day ${uiState.healthProfile.day10CheckpointDay} Goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    SmoothAreaProgressChart(
                        values = uiState.daySummaries.map { it.completionPercent.toFloat() },
                        xLabels = uiState.daySummaries.map { it.day.toString() },
                        highlightIndex = if (uiState.year == uiState.today.year && uiState.month == uiState.today.month) {
                            uiState.today.day - 1
                        } else uiState.selectedDay - 1
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun Day10MilestoneCard(
    uiState: ToDoTrakarUiState,
    onEditMetrics: () -> Unit,
    onEditSpotlightHabit: () -> Unit
) {
    val profile = uiState.healthProfile
    val targetDay = profile.day10CheckpointDay.coerceAtLeast(1)
    val achieved = uiState.day10MilestoneCompletedCount
    val progress = (achieved.toFloat() / targetDay.toFloat()).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = profile.day10MilestoneTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Day $targetDay Editable Milestone • $achieved/$targetDay days",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    TextButton(
                        onClick = onEditMetrics,
                        modifier = Modifier.testTag("edit_day10_milestone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.cd_edit_metrics),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }
                }

                if (profile.day10MilestoneNotes.isNotBlank()) {
                    Text(
                        text = profile.day10MilestoneNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Tap any habit's bell or pencil to set notifications & goals",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onEditSpotlightHabit)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveFocusSessionCard(
    session: ActiveFocusSession,
    onTogglePause: () -> Unit,
    onCompleteNow: () -> Unit,
    onStop: () -> Unit
) {
    val countdownText = HabitFocusSessionManager.formatCountdown(session.remainingSeconds)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_focus_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (session.isPaused) "Focus Paused" else stringResource(R.string.focus_active_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = session.habitName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("active_focus_countdown")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${session.windowLabel} (${session.totalDurationMinutes}m)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(session.progressFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                LinearProgressIndicator(
                    progress = { session.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Text(
                    text = "Offline focus mode • Reminds on phone unlock & other apps • Auto-marks Done at 00:00",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_pause_resume_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (session.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (session.isPaused) R.string.focus_resume else R.string.focus_pause
                            ),
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onCompleteNow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_done_now_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.focus_done_now), maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("focus_stop_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(R.string.focus_stop),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitChecklistCard(
    indexNumber: Int,
    summary: HabitMonthlySummary,
    isChecked: Boolean,
    isEditableToday: Boolean,
    isFocusRunning: Boolean,
    onToggle: () -> Unit,
    onStartFocus: () -> Unit,
    onToggleReminder: () -> Unit,
    onEdit: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isChecked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(stiffness = 300f),
        label = "habit_card_bg"
    )
    val isHabit10 = indexNumber == 10 || summary.habit.isMilestoneSpotlight
    val reminderTime = HabitReminderScheduler.formatReminderTime(
        summary.habit.reminderHour,
        summary.habit.reminderMinute
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = if (isHabit10) 1.4.dp else 1.dp,
            color = when {
                isChecked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                isHabit10 -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_$indexNumber")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 48dp touch target checkbox (shows lock icon when viewing past/future dates)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(onClick = onToggle)
                    .alpha(if (isEditableToday) 1f else 0.55f)
                    .testTag("habit_checkbox_$indexNumber"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isChecked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = 2.dp,
                            color = if (isChecked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.cd_habit_checkbox),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (!isEditableToday) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked date",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "#$indexNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHabit10) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isHabit10) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isHabit10) "Day ${summary.effectiveGoalDays} Editable" else summary.habit.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isHabit10) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (summary.habit.reminderEnabled) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = if (summary.habit.reminderEnabled) reminderTime else "Muted",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (summary.habit.reminderEnabled) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = summary.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (summary.habit.focusDurationMinutes > 0) {
                    val focusWindow = HabitFocusSessionManager.formatFocusWindow(
                        summary.habit.reminderHour,
                        summary.habit.reminderMinute,
                        summary.habit.focusDurationMinutes
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isFocusRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = if (isFocusRunning) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (summary.habit.autoStartFocusTimer) {
                                    "$focusWindow • Auto"
                                } else {
                                    "${summary.habit.focusDurationMinutes}m Focus"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (isFocusRunning) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (summary.habit.milestoneNote.isNotBlank()) {
                    Text(
                        text = summary.habit.milestoneNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { summary.progressFraction },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (isHabit10) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = "${summary.completedDays}/${summary.effectiveGoalDays}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summary.habit.focusDurationMinutes > 0) {
                IconButton(
                    onClick = onStartFocus,
                    modifier = Modifier.testTag("habit_focus_start_$indexNumber")
                ) {
                    Icon(
                        imageVector = if (isFocusRunning) Icons.Default.Timer else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_start_focus),
                        tint = if (isFocusRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleReminder,
                modifier = Modifier.testTag("toggle_reminder_button_$indexNumber")
            ) {
                Icon(
                    imageVector = if (summary.habit.reminderEnabled) {
                        Icons.Default.NotificationsActive
                    } else {
                        Icons.Default.NotificationsOff
                    },
                    contentDescription = stringResource(R.string.cd_toggle_reminder),
                    tint = if (summary.habit.reminderEnabled) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_habit_button_$indexNumber")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.cd_edit_habit),
                    tint = if (isHabit10) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MonthlyHabitMatrixCard(
    uiState: ToDoTrakarUiState,
    onToggleHabit: (habitId: Int, day: Int, completed: Boolean) -> Unit,
    onLockedDateTapped: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onEditHabit: (HabitEntity) -> Unit
) {
    val hScroll = rememberScrollState()
    val habitColWidth = 148.dp
    val dayCellWidth = 38.dp
    val statColWidth = 44.dp
    val rowHeight = 42.dp
    val checkpointDay = uiState.healthProfile.day10CheckpointDay
    val todayShort = "${ToDoTrakarViewModel.MONTH_SHORT_NAMES[uiState.today.month]} ${uiState.today.day}"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Strict calendar: only Today ($todayShort) column can be checked",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                // Sticky Left Column: Habit Names + Summary Labels
                Column(modifier = Modifier.width(habitColWidth)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 8.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "My Habits (Tap to Edit)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    uiState.habitSummaries.forEachIndexed { idx, summary ->
                        val isHabit10 = idx == 9 || summary.habit.isMilestoneSpotlight
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight)
                                .clickable { onEditHabit(summary.habit) }
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${summary.habit.name}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isHabit10) FontWeight.Bold else FontWeight.Medium,
                                color = if (isHabit10) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    }

                    listOf("Progress %", "Done", "Not Done").forEach { label ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Horizontally Scrollable Days + Goal/Actual/% Columns
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                ) {
                    Row(
                        modifier = Modifier
                            .height(52.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topEnd = 8.dp))
                    ) {
                        uiState.daySummaries.forEach { daySum ->
                            val isMilestoneDay = daySum.day == checkpointDay
                            Column(
                                modifier = Modifier
                                    .width(dayCellWidth)
                                    .height(52.dp)
                                    .background(
                                        when {
                                            daySum.isToday -> MaterialTheme.colorScheme.primary
                                            isMilestoneDay -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                    .clickable { onSelectDay(daySum.day) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = daySum.dayOfWeekShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        daySum.isToday -> MaterialTheme.colorScheme.onPrimary
                                        isMilestoneDay -> MaterialTheme.colorScheme.onTertiaryContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = "${daySum.day}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (daySum.isToday || isMilestoneDay) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        daySum.isToday -> MaterialTheme.colorScheme.onPrimary
                                        isMilestoneDay -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        listOf("Goal", "Act", "%").forEach { colTitle ->
                            Box(
                                modifier = Modifier
                                    .width(statColWidth)
                                    .height(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = colTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Habit Matrix Rows
                    uiState.habitSummaries.forEach { summary ->
                        Row(
                            modifier = Modifier.height(rowHeight),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            uiState.daySummaries.forEach { daySum ->
                                val checked = daySum.day in summary.completedDaySet
                                val isMilestoneDay = daySum.day == checkpointDay
                                val canEdit = daySum.isToday

                                Box(
                                    modifier = Modifier
                                        .width(dayCellWidth)
                                        .height(rowHeight)
                                        .background(
                                            when {
                                                daySum.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                isMilestoneDay -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .clickable {
                                            if (canEdit) {
                                                onToggleHabit(summary.habit.id, daySum.day, !checked)
                                            } else {
                                                onLockedDateTapped()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .alpha(if (canEdit || checked) 1f else 0.35f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                if (checked) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .border(
                                                width = if (canEdit) 1.8.dp else 1.2.dp,
                                                color = when {
                                                    checked -> MaterialTheme.colorScheme.primary
                                                    canEdit -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.outline
                                                },
                                                shape = RoundedCornerShape(5.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (checked) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "${summary.effectiveGoalDays}",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(statColWidth)
                            )
                            Text(
                                text = "${summary.completedDays}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(statColWidth)
                            )
                            Text(
                                text = "${(summary.progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(statColWidth)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    }

                    // Summary Row: Progress %
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        uiState.daySummaries.forEach { d ->
                            Text(
                                text = "${d.completionPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(dayCellWidth)
                            )
                        }
                        Spacer(modifier = Modifier.width(statColWidth * 3))
                    }

                    // Summary Row: Done
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        uiState.daySummaries.forEach { d ->
                            Text(
                                text = "${d.doneCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(dayCellWidth)
                            )
                        }
                        Spacer(modifier = Modifier.width(statColWidth * 3))
                    }

                    // Summary Row: Not Done
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        uiState.daySummaries.forEach { d ->
                            Text(
                                text = "${d.notDoneCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(dayCellWidth)
                            )
                        }
                        Spacer(modifier = Modifier.width(statColWidth * 3))
                    }
                }
            }
        }
    }
}
