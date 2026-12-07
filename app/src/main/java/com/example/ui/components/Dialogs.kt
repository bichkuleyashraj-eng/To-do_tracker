package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.HabitEntity
import com.example.data.HealthProfileEntity
import com.example.focus.HabitFocusSessionManager
import com.example.notifications.HabitReminderScheduler
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.usage.InstalledAppInfo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditHabitDialog(
    habit: HabitEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
    onDelete: ((Int) -> Unit)? = null
) {
    var name by remember(habit) { mutableStateOf(habit?.name.orEmpty()) }
    var category by remember(habit) { mutableStateOf(habit?.category ?: "Fitness") }
    var goalDaysText by remember(habit) {
        mutableStateOf(
            if (habit == null || habit.goalDaysPerMonth <= 0) "" else habit.goalDaysPerMonth.toString()
        )
    }
    var milestoneNote by remember(habit) { mutableStateOf(habit?.milestoneNote.orEmpty()) }
    var isMilestoneSpotlight by remember(habit) { mutableStateOf(habit?.isMilestoneSpotlight ?: false) }
    var reminderEnabled by remember(habit) { mutableStateOf(habit?.reminderEnabled ?: true) }
    var reminderHour by remember(habit) { mutableIntStateOf(habit?.reminderHour ?: 7) }
    var reminderMinute by remember(habit) { mutableIntStateOf(habit?.reminderMinute ?: 0) }
    var focusDurationText by remember(habit) {
        mutableStateOf(
            if (habit == null || habit.focusDurationMinutes <= 0) "" else habit.focusDurationMinutes.toString()
        )
    }
    var autoStartFocusTimer by remember(habit) {
        mutableStateOf(habit?.autoStartFocusTimer ?: false)
    }

    val parsedFocusMinutes = focusDurationText.toIntOrNull()?.coerceIn(0, 360) ?: 0
    val categories = listOf("Fitness", "Routine", "Study", "Focus", "Mind", "Milestone")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (habit == null) "Add New Habit" else "Edit Habit & Notification",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    placeholder = { Text("e.g., Cold Shower or 9:00 PM Sleep") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_name_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                // Per-Habit Daily Notification Scheduler
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Reminder Notification",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (reminderEnabled) {
                                        "Alert at ${HabitReminderScheduler.formatReminderTime(reminderHour, reminderMinute)}"
                                    } else {
                                        "Notifications paused for this habit"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it },
                                modifier = Modifier.testTag("habit_reminder_switch")
                            )
                        }

                        if (reminderEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Hour", style = MaterialTheme.typography.labelMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { reminderHour = (reminderHour + 23) % 24 }) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease hour")
                                        }
                                        Text(
                                            text = "%02d".format(reminderHour),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        IconButton(onClick = { reminderHour = (reminderHour + 1) % 24 }) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase hour")
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Min", style = MaterialTheme.typography.labelMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { reminderMinute = (reminderMinute + 55) % 60 }) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease minute")
                                        }
                                        Text(
                                            text = "%02d".format(reminderMinute),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        IconButton(onClick = { reminderMinute = (reminderMinute + 5) % 60 }) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase minute")
                                        }
                                    }
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "4:00 AM" to (4 to 0),
                                    "5:00 AM" to (5 to 0),
                                    "6:30 AM" to (6 to 30),
                                    "3:30 PM" to (15 to 30),
                                    "9:00 PM" to (21 to 0)
                                ).forEach { (label, hm) ->
                                    FilterChip(
                                        selected = reminderHour == hm.first && reminderMinute == hm.second,
                                        onClick = {
                                            reminderHour = hm.first
                                            reminderMinute = hm.second
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Study / Focus Timer Window (Offline Auto-Start + Unlock/App Reminders)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Focus Timer Session (Study / Deep Work)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (parsedFocusMinutes > 0) {
                                "Window: ${
                                    HabitFocusSessionManager.formatFocusWindow(
                                        reminderHour,
                                        reminderMinute,
                                        parsedFocusMinutes
                                    )
                                } (${parsedFocusMinutes}m)"
                            } else {
                                "Optional: attach a timed focus block that auto-marks Done on finish"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (parsedFocusMinutes > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Off" to 0,
                                "15m" to 15,
                                "30m" to 30,
                                "1h" to 60,
                                "1.5h" to 90,
                                "2h" to 120
                            ).forEach { (label, mins) ->
                                FilterChip(
                                    selected = parsedFocusMinutes == mins,
                                    onClick = {
                                        focusDurationText = if (mins == 0) "" else mins.toString()
                                        if (mins == 0) {
                                            autoStartFocusTimer = false
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("focus_preset_${mins}m")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = focusDurationText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }.take(3)
                                focusDurationText = filtered
                                if ((filtered.toIntOrNull() ?: 0) <= 0) {
                                    autoStartFocusTimer = false
                                }
                            },
                            label = { Text("Custom Focus Minutes (1–360)") },
                            placeholder = { Text("e.g., 90 for 1.5 hr or 120 for 2 hr") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("habit_focus_minutes_input")
                        )

                        if (parsedFocusMinutes > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Start at Scheduled Time",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Starts live timer at ${
                                            HabitReminderScheduler.formatReminderTime(
                                                reminderHour,
                                                reminderMinute
                                            )
                                        }, reminds on unlock/other apps, and checks Done at 00:00",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = autoStartFocusTimer,
                                    onCheckedChange = { enabled ->
                                        autoStartFocusTimer = enabled
                                        if (enabled) reminderEnabled = true
                                    },
                                    modifier = Modifier.testTag("habit_autostart_focus_switch")
                                )
                            }
                        }
                    }
                }

                Text("Monthly Target Days (Editable)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = goalDaysText == "10",
                        onClick = { goalDaysText = "10" },
                        label = { Text("Day 10 Goal") },
                        modifier = Modifier.testTag("habit_goal_10_chip")
                    )
                    FilterChip(
                        selected = goalDaysText == "21",
                        onClick = { goalDaysText = "21" },
                        label = { Text("21 Days") }
                    )
                    FilterChip(
                        selected = goalDaysText.isBlank(),
                        onClick = { goalDaysText = "" },
                        label = { Text("Full Month") }
                    )
                }

                OutlinedTextField(
                    value = goalDaysText,
                    onValueChange = { input -> goalDaysText = input.filter { it.isDigit() }.take(2) },
                    label = { Text("Custom Goal Days (blank = full month)") },
                    placeholder = { Text("e.g., 10") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_goal_days_input")
                )

                OutlinedTextField(
                    value = milestoneNote,
                    onValueChange = { milestoneNote = it },
                    label = { Text("Long-Term Milestone Note") },
                    placeholder = { Text("e.g., Day 10 milestone: consistent recovery & sleep") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_milestone_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Day 10 Milestone Spotlight",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Highlight this habit on Dashboard milestones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isMilestoneSpotlight,
                        onCheckedChange = { isMilestoneSpotlight = it },
                        modifier = Modifier.testTag("habit_spotlight_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val goalDays = goalDaysText.toIntOrNull()?.coerceIn(1, 31) ?: 0
                        val focusMins = focusDurationText.toIntOrNull()?.coerceIn(0, 360) ?: 0
                        val effectiveAutoStart = focusMins > 0 && autoStartFocusTimer
                        onSave(
                            HabitEntity(
                                id = habit?.id ?: 0,
                                sortOrder = habit?.sortOrder ?: nextSortOrder,
                                name = trimmed,
                                category = category,
                                goalDaysPerMonth = goalDays,
                                milestoneNote = milestoneNote.trim(),
                                isMilestoneSpotlight = isMilestoneSpotlight,
                                reminderEnabled = reminderEnabled || effectiveAutoStart,
                                reminderHour = reminderHour,
                                reminderMinute = reminderMinute,
                                focusDurationMinutes = focusMins,
                                autoStartFocusTimer = effectiveAutoStart
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_habit_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (habit != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(habit.id) },
                        modifier = Modifier.testTag("delete_habit_button")
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetAppLimitDialog(
    packageName: String,
    appLabel: String,
    currentLimitMinutes: Int?,
    onDismiss: () -> Unit,
    onSave: (limitMinutes: Int) -> Unit,
    onRemove: (() -> Unit)? = null
) {
    var minutesText by remember(packageName, currentLimitMinutes) {
        mutableStateOf((currentLimitMinutes ?: 30).toString())
    }
    val parsed = minutesText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Daily Limit for $appLabel",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "If $appLabel exceeds this daily screen time, To-do Trakar will highlight it as Over Limit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 45, 60, 90, 120).forEach { preset ->
                        FilterChip(
                            selected = parsed == preset,
                            onClick = { minutesText = preset.toString() },
                            label = {
                                Text(if (preset >= 60) "${preset / 60}h ${if (preset % 60 > 0) "${preset % 60}m" else ""}".trim() else "${preset}m")
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input -> minutesText = input.filter { it.isDigit() }.take(3) },
                    label = { Text("Daily Limit (minutes)") },
                    placeholder = { Text("e.g., 30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_limit_minutes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsed >= 5) onSave(parsed) },
                enabled = parsed >= 5,
                modifier = Modifier.testTag("save_app_limit_button")
            ) {
                Text("Save Limit")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentLimitMinutes != null && onRemove != null) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_app_limit_button")
                    ) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun PickInstalledAppDialog(
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSelectApp: (InstalledAppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter {
            it.appLabel.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Limit for Another App",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search installed apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching apps found on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectApp(app) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = app.appLabel,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditHealthMetricsDialog(
    profile: HealthProfileEntity,
    onDismiss: () -> Unit,
    onSave: (HealthProfileEntity) -> Unit
) {
    var screenBudgetText by remember(profile) {
        mutableStateOf(profile.dailyScreenTimeGoalMinutes.toString())
    }
    var currentWeightText by remember(profile) { mutableStateOf(profile.currentWeightKg.toString()) }
    var targetWeightText by remember(profile) { mutableStateOf(profile.targetWeightKg.toString()) }
    var waterTargetText by remember(profile) { mutableStateOf(profile.dailyWaterTargetLiters.toString()) }
    var checkpointDayText by remember(profile) { mutableStateOf(profile.day10CheckpointDay.toString()) }
    var milestoneTitle by remember(profile) { mutableStateOf(profile.day10MilestoneTitle) }
    var milestoneNotes by remember(profile) { mutableStateOf(profile.day10MilestoneNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Focus Budget & Day 10 Milestone",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Daily Screen Time Budget", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60 to "1h", 120 to "2h", 180 to "3h", 240 to "4h").forEach { (mins, label) ->
                        FilterChip(
                            selected = screenBudgetText == mins.toString(),
                            onClick = { screenBudgetText = mins.toString() },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = screenBudgetText,
                    onValueChange = { screenBudgetText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Daily Screen Time Goal (minutes)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("screen_time_goal_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = currentWeightText,
                        onValueChange = { currentWeightText = it },
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetWeightText,
                        onValueChange = { targetWeightText = it },
                        label = { Text("Goal (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = waterTargetText,
                        onValueChange = { waterTargetText = it },
                        label = { Text("Water (L/day)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = checkpointDayText,
                        onValueChange = { checkpointDayText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Milestone Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("milestone_day_input")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                OutlinedTextField(
                    value = milestoneTitle,
                    onValueChange = { milestoneTitle = it },
                    label = { Text("Day 10 Milestone Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("milestone_title_input")
                )

                OutlinedTextField(
                    value = milestoneNotes,
                    onValueChange = { milestoneNotes = it },
                    label = { Text("Long-Term Milestone Notes") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("milestone_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            dailyScreenTimeGoalMinutes = screenBudgetText.toIntOrNull()?.coerceIn(15, 960)
                                ?: profile.dailyScreenTimeGoalMinutes,
                            currentWeightKg = currentWeightText.toFloatOrNull()?.coerceIn(25f, 300f)
                                ?: profile.currentWeightKg,
                            targetWeightKg = targetWeightText.toFloatOrNull()?.coerceIn(25f, 300f)
                                ?: profile.targetWeightKg,
                            dailyWaterTargetLiters = waterTargetText.toFloatOrNull()?.coerceIn(0.5f, 12f)
                                ?: profile.dailyWaterTargetLiters,
                            day10CheckpointDay = checkpointDayText.toIntOrNull()?.coerceIn(1, 31)
                                ?: 10,
                            day10MilestoneTitle = milestoneTitle.trim().ifEmpty { profile.day10MilestoneTitle },
                            day10MilestoneNotes = milestoneNotes.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_metrics_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
