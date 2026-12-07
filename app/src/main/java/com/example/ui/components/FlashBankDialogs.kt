package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlashBankEntryEntity
import com.example.notifications.HabitReminderScheduler
import com.example.ui.CalendarDate
import com.example.ui.ToDoTrakarViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.TimeZone

private val NOTE_TAGS = listOf("Achievement", "Important Day", "Milestone", "Daily Note")
private val EVENT_TAGS = listOf("Event", "Important Day", "Milestone", "Deadline")

private val EVENT_TIME_PRESETS = listOf(
    "07:00 AM" to (7 to 0),
    "09:00 AM" to (9 to 0),
    "01:00 PM" to (13 to 0),
    "06:00 PM" to (18 to 0),
    "09:00 PM" to (21 to 0)
)

@Composable
fun ExactAlarmPermissionBannerCard(
    onEnableExactAlarms: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccessAlarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.exact_alarm_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = stringResource(R.string.exact_alarm_banner_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onEnableExactAlarms,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enable_exact_alarms_button")
            ) {
                Text(stringResource(R.string.enable_exact_alarms))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashBankCalendarPickerDialog(
    initialDate: CalendarDate,
    onDismiss: () -> Unit,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(initialDate.year, initialDate.month, initialDate.day, 0, 0, 0)
        }.timeInMillis
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = millis
                        }
                        onDateSelected(
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        )
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("confirm_calendar_date_button")
            ) {
                Text("Select Date")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlashBankEntryDialog(
    existingEntry: FlashBankEntryEntity?,
    initialDate: CalendarDate,
    initialIsEvent: Boolean,
    onDismiss: () -> Unit,
    onSave: (FlashBankEntryEntity) -> Unit,
    onDelete: ((Int) -> Unit)? = null
) {
    val isEditing = existingEntry != null
    var isEvent by remember(existingEntry, initialIsEvent) {
        mutableStateOf(existingEntry?.isEvent ?: initialIsEvent)
    }
    var date by remember(existingEntry, initialDate) {
        mutableStateOf(
            if (existingEntry != null) {
                CalendarDate(existingEntry.year, existingEntry.month, existingEntry.day)
            } else {
                initialDate
            }
        )
    }
    var title by remember(existingEntry) { mutableStateOf(existingEntry?.title.orEmpty()) }
    var content by remember(existingEntry) { mutableStateOf(existingEntry?.content.orEmpty()) }
    var tag by remember(existingEntry, initialIsEvent) {
        mutableStateOf(
            existingEntry?.tag ?: if (initialIsEvent) "Event" else "Achievement"
        )
    }
    var reminderEnabled by remember(existingEntry, initialIsEvent) {
        mutableStateOf(existingEntry?.reminderEnabled ?: initialIsEvent)
    }
    // Default future event reminder time: 1:00 PM (13:00), customizable per event
    var reminderHour by remember(existingEntry) {
        mutableIntStateOf(existingEntry?.reminderHour ?: 13)
    }
    var reminderMinute by remember(existingEntry) {
        mutableIntStateOf(existingEntry?.reminderMinute ?: 0)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    fun stepDialogDate(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, date.year)
            set(Calendar.MONTH, date.month)
            set(Calendar.DAY_OF_MONTH, date.day)
            add(Calendar.DAY_OF_MONTH, delta)
        }
        date = CalendarDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH),
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    val dow = ToDoTrakarViewModel.getDayOfWeekShort(date.year, date.month, date.day)
    val monthShort = ToDoTrakarViewModel.MONTH_SHORT_NAMES[date.month]
    val tagOptions = if (isEvent) EVENT_TAGS else NOTE_TAGS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    isEditing && isEvent -> "Edit Future Event"
                    isEditing -> "Edit Flash Bank Note"
                    isEvent -> "Schedule Future Event"
                    else -> "Add Flash Bank Note"
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isEditing) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isEvent,
                            onClick = {
                                isEvent = false
                                if (tag !in NOTE_TAGS) tag = "Achievement"
                                reminderEnabled = false
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.NoteAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text("Daily Note")
                        }
                        SegmentedButton(
                            selected = isEvent,
                            onClick = {
                                isEvent = true
                                if (tag !in EVENT_TAGS) tag = "Event"
                                reminderEnabled = true
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text("Future Event")
                        }
                    }
                }

                // Target Date Selector with < > arrows + Calendar Picker
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { stepDialogDate(-1) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_day)
                                )
                            }
                            Column {
                                Text(
                                    text = date.toDisplayNumeric(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "$dow, $monthShort ${date.day}, ${date.year}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { stepDialogDate(1) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_day)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dialog_pick_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = stringResource(R.string.cd_pick_date),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Date", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(if (isEvent) "Event title" else "Headline / Achievement")
                    },
                    placeholder = {
                        Text(
                            if (isEvent) "e.g., Semester Exam or Milestone Review"
                            else "e.g., Completed 10-day streak or Important Day"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flash_entry_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = {
                        Text(if (isEvent) "Event notes (optional)" else "Write your note")
                    },
                    placeholder = {
                        Text("Write what you achieved today or details to remember...")
                    },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flash_entry_content_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tag",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tagOptions.forEach { option ->
                            FilterChip(
                                selected = tag == option,
                                onClick = { tag = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }

                // Event Reminder Time Controls (Custom special time per event, default 1:00 PM)
                if (isEvent) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Event Notification",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Rings offline at exact time (default 01:00 PM)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = reminderEnabled,
                                    onCheckedChange = { reminderEnabled = it },
                                    modifier = Modifier.testTag("flash_event_reminder_switch")
                                )
                            }

                            if (reminderEnabled) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = HabitReminderScheduler.formatReminderTime(
                                            reminderHour,
                                            reminderMinute
                                        ),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.testTag("flash_event_time_display")
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { reminderHour = (reminderHour + 23) % 24 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("flash_time_minus_1h")
                                        ) { Text("-1h") }
                                        OutlinedButton(
                                            onClick = { reminderHour = (reminderHour + 1) % 24 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("flash_time_plus_1h")
                                        ) { Text("+1h") }
                                        OutlinedButton(
                                            onClick = { reminderMinute = (reminderMinute + 55) % 60 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("flash_time_minus_5m")
                                        ) { Text("-5m") }
                                        OutlinedButton(
                                            onClick = { reminderMinute = (reminderMinute + 5) % 60 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("flash_time_plus_5m")
                                        ) { Text("+5m") }
                                        OutlinedButton(
                                            onClick = { reminderMinute = (reminderMinute + 59) % 60 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("flash_time_minus_1m")
                                        ) { Text("-1m") }
                                        OutlinedButton(
                                            onClick = { reminderMinute = (reminderMinute + 1) % 60 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("flash_time_plus_1m")
                                        ) { Text("+1m") }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    EVENT_TIME_PRESETS.forEach { (label, hm) ->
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
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isNotEmpty()) {
                        onSave(
                            FlashBankEntryEntity(
                                id = existingEntry?.id ?: 0,
                                entryType = if (isEvent) {
                                    FlashBankEntryEntity.TYPE_EVENT
                                } else {
                                    FlashBankEntryEntity.TYPE_NOTE
                                },
                                year = date.year,
                                month = date.month,
                                day = date.day,
                                title = trimmedTitle,
                                content = content.trim(),
                                tag = tag,
                                reminderEnabled = if (isEvent) reminderEnabled else false,
                                reminderHour = reminderHour.coerceIn(0, 23),
                                reminderMinute = reminderMinute.coerceIn(0, 59),
                                createdAt = existingEntry?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_flash_entry_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existingEntry != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(existingEntry.id) },
                        modifier = Modifier.testTag("delete_flash_entry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )

    if (showDatePicker) {
        FlashBankCalendarPickerDialog(
            initialDate = date,
            onDismiss = { showDatePicker = false },
            onDateSelected = { y, m, d ->
                date = CalendarDate(y, m, d)
                showDatePicker = false
            }
        )
    }
}
