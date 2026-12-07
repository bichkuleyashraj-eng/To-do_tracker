package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlashBankEntryEntity
import com.example.notifications.HabitReminderScheduler
import com.example.ui.CalendarDate
import com.example.ui.FlashBankViewMode
import com.example.ui.ToDoTrakarUiState
import com.example.ui.ToDoTrakarViewModel
import com.example.ui.components.ExactAlarmPermissionBannerCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun FlashBankScreen(
    uiState: ToDoTrakarUiState,
    onStepDay: (Int) -> Unit,
    onSelectDate: (year: Int, month: Int, day: Int) -> Unit,
    onOpenDatePicker: () -> Unit,
    onJumpToday: () -> Unit,
    onSetViewMode: (FlashBankViewMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddNote: () -> Unit,
    onAddEvent: () -> Unit,
    onEditEntry: (FlashBankEntryEntity) -> Unit,
    onToggleEventReminder: (FlashBankEntryEntity) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate = uiState.flashBankDate
    val isViewingToday = selectedDate == uiState.today
    val dow = ToDoTrakarViewModel.getDayOfWeekShort(selectedDate.year, selectedDate.month, selectedDate.day)
    val monthShort = ToDoTrakarViewModel.MONTH_SHORT_NAMES[selectedDate.month]

    // Surrounding 7-day strip centered on the currently viewed date
    val weekDates = remember(selectedDate) {
        (-3..3).map { offset ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, selectedDate.year)
                set(Calendar.MONTH, selectedDate.month)
                set(Calendar.DAY_OF_MONTH, selectedDate.day)
                add(Calendar.DAY_OF_MONTH, offset)
            }
            CalendarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH),
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Quick Add Note & Add Event
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.flash_bank_title),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = stringResource(R.string.flash_bank_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddNote,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flash_add_note_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.flash_bank_add_note))
                    }
                    OutlinedButton(
                        onClick = onAddEvent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flash_add_event_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.flash_bank_add_event))
                    }
                }
            }
        }

        // Exact-Time Alarm Helper Banner (Android 12+ when exact alarms not yet permitted)
        if (!uiState.canScheduleExactAlarms) {
            item {
                ExactAlarmPermissionBannerCard(onEnableExactAlarms = onOpenExactAlarmSettings)
            }
        }

        // Date Navigation Bar: Left < > Arrows + Right-Side Calendar Date Bar + 7-Day Strip
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (isViewingToday) 1.4.dp else 1.dp,
                    color = if (isViewingToday) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left side: < > previous/next day arrows + Today shortcut
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onStepDay(-1) },
                                        modifier = Modifier.testTag("prev_flash_day_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.cd_prev_day)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onStepDay(1) },
                                        modifier = Modifier.testTag("next_flash_day_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.cd_next_day)
                                        )
                                    }
                                }
                            }

                            if (!isViewingToday) {
                                TextButton(
                                    onClick = onJumpToday,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("flash_jump_today_button")
                                ) {
                                    Text("Today")
                                }
                            }
                        }

                        // Right side: Calendar Date Bar showing selected date & opening DatePicker
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenDatePicker)
                                .testTag("flash_date_bar_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = selectedDate.toDisplayNumeric(),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (isViewingToday) {
                                            "Today • $dow, $monthShort ${selectedDate.day}"
                                        } else {
                                            "$dow, $monthShort ${selectedDate.day}, ${selectedDate.year}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = stringResource(R.string.cd_pick_date),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // 7-Day Interactive Strip with Note/Event Indicator Dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekDates.forEach { d ->
                            val isSelected = d == selectedDate
                            val isTodayChip = d == uiState.today
                            val dateKey = d.toDateKey()
                            val hasNote = dateKey in uiState.flashBankNoteDateKeys
                            val hasEvent = dateKey in uiState.flashBankEventDateKeys
                            val chipDow = ToDoTrakarViewModel.getDayOfWeekShort(d.year, d.month, d.day)

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDate(d.year, d.month, d.day) },
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isTodayChip -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = chipDow,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = d.day.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.height(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hasNote) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.tertiary
                                                    )
                                            )
                                        }
                                        if (hasEvent) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.secondary
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Segmented Sub-View Switcher: Selected Day | Upcoming | All Notes
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.flashBankViewMode == FlashBankViewMode.SELECTED_DAY,
                    onClick = { onSetViewMode(FlashBankViewMode.SELECTED_DAY) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("flash_tab_selected_day")
                ) {
                    Text(stringResource(R.string.flash_bank_tab_day), maxLines = 1)
                }
                SegmentedButton(
                    selected = uiState.flashBankViewMode == FlashBankViewMode.UPCOMING_EVENTS,
                    onClick = { onSetViewMode(FlashBankViewMode.UPCOMING_EVENTS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("flash_tab_upcoming")
                ) {
                    Text(
                        text = "${stringResource(R.string.flash_bank_tab_events)} (${uiState.upcomingFlashBankEvents.size})",
                        maxLines = 1
                    )
                }
                SegmentedButton(
                    selected = uiState.flashBankViewMode == FlashBankViewMode.ALL_NOTES,
                    onClick = { onSetViewMode(FlashBankViewMode.ALL_NOTES) },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("flash_tab_all")
                ) {
                    Text(stringResource(R.string.flash_bank_tab_all), maxLines = 1)
                }
            }
        }

        when (uiState.flashBankViewMode) {
            FlashBankViewMode.SELECTED_DAY -> {
                val events = uiState.flashBankEventsForSelectedDate
                val notes = uiState.flashBankNotesForSelectedDate

                // Events Scheduled on Selected Date
                if (events.isNotEmpty()) {
                    item {
                        Text(
                            text = "Events on ${selectedDate.toDisplayNumeric()} (${events.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    items(items = events, key = { "day_event_${it.id}" }) { event ->
                        FlashBankEventCard(
                            entry = event,
                            today = uiState.today,
                            showDateBadge = false,
                            onJumpToDate = null,
                            onToggleReminder = { onToggleEventReminder(event) },
                            onEdit = { onEditEntry(event) }
                        )
                    }
                }

                // Daily Notes on Selected Date
                if (notes.isNotEmpty()) {
                    item {
                        Text(
                            text = "Notes on ${selectedDate.toDisplayNumeric()} (${notes.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(items = notes, key = { "day_note_${it.id}" }) { note ->
                        FlashBankNoteCard(
                            entry = note,
                            showDateBadge = false,
                            onJumpToDate = null,
                            onEdit = { onEditEntry(note) }
                        )
                    }
                }

                // Empty State for Selected Date
                if (events.isEmpty() && notes.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "No notes or events for ${selectedDate.toDisplayNumeric()}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Save achievements, important-day memories, or schedule a future event notification for this date — stored 100% offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            FlashBankViewMode.UPCOMING_EVENTS -> {
                if (uiState.upcomingFlashBankEvents.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "No upcoming events scheduled",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Tap 'Add Event' above to schedule a future milestone with a custom reminder time (default 01:00 PM).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.upcomingFlashBankEvents,
                        key = { "upcoming_${it.id}" }
                    ) { event ->
                        FlashBankEventCard(
                            entry = event,
                            today = uiState.today,
                            showDateBadge = true,
                            onJumpToDate = { onSelectDate(event.year, event.month, event.day) },
                            onToggleReminder = { onToggleEventReminder(event) },
                            onEdit = { onEditEntry(event) }
                        )
                    }
                }
            }

            FlashBankViewMode.ALL_NOTES -> {
                item {
                    OutlinedTextField(
                        value = uiState.flashBankSearchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search notes, tags, or date (e.g., 12-01-2026)") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (uiState.flashBankSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flash_search_input")
                    )
                }

                if (uiState.allFlashBankEntries.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NoteAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = if (uiState.flashBankSearchQuery.isBlank()) {
                                        "Your Flash Bank is ready"
                                    } else {
                                        "No matching notes or events"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "All daily achievements, important days, and future events across every year will appear here offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.allFlashBankEntries,
                        key = { "all_${it.id}" }
                    ) { entry ->
                        if (entry.isEvent) {
                            FlashBankEventCard(
                                entry = entry,
                                today = uiState.today,
                                showDateBadge = true,
                                onJumpToDate = { onSelectDate(entry.year, entry.month, entry.day) },
                                onToggleReminder = { onToggleEventReminder(entry) },
                                onEdit = { onEditEntry(entry) }
                            )
                        } else {
                            FlashBankNoteCard(
                                entry = entry,
                                showDateBadge = true,
                                onJumpToDate = { onSelectDate(entry.year, entry.month, entry.day) },
                                onEdit = { onEditEntry(entry) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun FlashBankNoteCard(
    entry: FlashBankEntryEntity,
    showDateBadge: Boolean,
    onJumpToDate: (() -> Unit)?,
    onEdit: () -> Unit
) {
    val dateNumeric = CalendarDate(entry.year, entry.month, entry.day).toDisplayNumeric()
    val savedClock = remember(entry.createdAt) {
        SimpleDateFormat("hh:mm a", Locale.US).format(Date(entry.createdAt))
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = entry.tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (showDateBadge) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = onJumpToDate != null) { onJumpToDate?.invoke() }
                        ) {
                            Text(
                                text = dateNumeric,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = savedClock,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_flash_entry),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (entry.content.isNotBlank()) {
                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FlashBankEventCard(
    entry: FlashBankEntryEntity,
    today: CalendarDate,
    showDateBadge: Boolean,
    onJumpToDate: (() -> Unit)?,
    onToggleReminder: () -> Unit,
    onEdit: () -> Unit
) {
    val eventDate = CalendarDate(entry.year, entry.month, entry.day)
    val diffDays = eventDate.toEpochDayOrdinal() - today.toEpochDayOrdinal()
    val countdownLabel = when {
        diffDays == 0L -> "Today"
        diffDays == 1L -> "Tomorrow"
        diffDays > 1L -> "In ${diffDays}d"
        else -> "Past"
    }
    val timeLabel = HabitReminderScheduler.formatReminderTime(entry.reminderHour, entry.reminderMinute)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            text = countdownLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (showDateBadge) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = onJumpToDate != null) { onJumpToDate?.invoke() }
                        ) {
                            Text(
                                text = eventDate.toDisplayNumeric(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleReminder) {
                        Icon(
                            imageVector = if (entry.reminderEnabled) {
                                Icons.Default.NotificationsActive
                            } else {
                                Icons.Default.NotificationsOff
                            },
                            contentDescription = stringResource(R.string.cd_toggle_event_alarm),
                            tint = if (entry.reminderEnabled) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.cd_edit_flash_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (entry.content.isNotBlank()) {
                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
