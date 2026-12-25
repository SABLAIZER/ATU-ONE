package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AtuCatalog
import com.example.data.TimetableClassEntity
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuOfflineStatusBanner
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.example.utils.TimetableUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Surface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TimetableScreen(
    uiState: AtuUiState,
    listState: LazyListState = rememberLazyListState(),
    scrollResetTick: Int = 0,
    onSelectDay: (String) -> Unit,
    onAddClass: (day: String, code: String, title: String, time: String, lecturer: String, room: String) -> Unit,
    onToggleReminder: (TimetableClassEntity) -> Unit,
    onOpenLocationOnMap: (String) -> Unit,
    onDeleteClass: (Int) -> Unit
) {
    val colors = AtuTheme.colors
    val selectedDay = uiState.selectedTimetableDay
    var filterType by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(scrollResetTick) {
        if (scrollResetTick > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val dayClasses = remember(uiState.timetableClasses, selectedDay, filterType) {
        uiState.timetableClasses.filter { item ->
            val matchesDay = item.dayOfWeek == selectedDay
            val matchesType = when (filterType) {
                "Classes" -> !item.isPlannerEvent
                "Exams & Deadlines" -> item.isPlannerEvent
                else -> true
            }
            matchesDay && matchesType
        }
    }

    val nextClassInfo = remember(uiState.timetableClasses, uiState.campusLocations) {
        TimetableUtils.findNextClass(uiState.timetableClasses, uiState.campusLocations)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Timetable",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${uiState.session.program} • ${uiState.session.level} (Mon–Fri + Planner Sync)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.goldAccent
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onOpenLocationOnMap("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("timetable_map_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = "Open campus map",
                            tint = colors.goldAccent
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("timetable_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Class", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AtuCatalog.weekDays.forEach { day ->
                    AtuFilterPill(
                        label = day,
                        selected = selectedDay == day,
                        onClick = { onSelectDay(day) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timetable_day_$day")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            nextClassInfo?.let { info ->
                val accent = when {
                    info.isLiveNow -> colors.success
                    info.startsSoon -> colors.gold
                    else -> colors.blue
                }
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("timetable_next_class_card"),
                    borderColor = accent.copy(alpha = 0.7f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AtuBadge(
                                    text = info.statusLabel,
                                    backgroundColor = accent.copy(alpha = 0.16f),
                                    contentColor = if (info.startsSoon) colors.goldAccent else accent
                                )
                                if (info.matchedLocation?.hardToFind == true) {
                                    AtuBadge(
                                        text = "Hard to Find",
                                        backgroundColor = Color(0xFFFF9800).copy(alpha = 0.2f),
                                        contentColor = Color(0xFFFF9800),
                                        icon = Icons.Filled.WarningAmber
                                    )
                                }
                            }
                            Text(
                                text = info.entry.dayOfWeek,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${info.entry.courseCode} • ${info.entry.courseTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${info.entry.timeSlot} • ${info.entry.room}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                info.matchedLocation?.let { loc ->
                                    if (loc.floorLevel.isNotBlank() || loc.landmarkHint.isNotBlank()) {
                                        Text(
                                            text = listOf(loc.floorLevel, loc.landmarkHint)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.goldAccent
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onOpenLocationOnMap(info.entry.room) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.blue,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("timetable_next_class_map_button")
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Find on Map", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(4.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All", "Classes", "Exams & Deadlines")) { typeFilter ->
                    AtuFilterPill(
                        label = typeFilter,
                        selected = filterType == typeFilter,
                        onClick = { filterType = typeFilter }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!uiState.isOnline) {
                val latestSyncMillis = remember(uiState.cacheStatuses) {
                    uiState.cacheStatuses.maxOfOrNull { it.lastSyncedAt } ?: 0L
                }
                val lastSyncedLabel = remember(latestSyncMillis) {
                    if (latestSyncMillis <= 0L) ""
                    else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(latestSyncMillis))
                }
                AtuOfflineStatusBanner(
                    isOnline = uiState.isOnline,
                    cachedSummary = "${uiState.timetableClasses.size} classes & planner deadlines saved offline",
                    lastSyncedLabel = lastSyncedLabel,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AtuBadge(
                        text = "${uiState.timetableClasses.size} Entries Cached in Room",
                        backgroundColor = colors.success.copy(alpha = 0.14f),
                        contentColor = colors.success,
                        icon = Icons.Filled.CloudDone
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (dayClasses.isEmpty()) {
                    item {
                        AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = colors.gold,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "No entries on $selectedDay",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Tap + Add Class or add an Exam / Deadline in the Dashboard Semester Planner.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(dayClasses, key = { it.id }) { item ->
                        TimetableClassCard(
                            item = item,
                            onToggleReminder = { onToggleReminder(item) },
                            onLocateRoom = { onOpenLocationOnMap(item.room) },
                            onDelete = { onDeleteClass(item.id) }
                        )
                    }
                }
                item {
                    AttendanceTrackerCard(timetableClasses = uiState.timetableClasses)
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = AtuGold,
            contentColor = AtuNavyDeep,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("timetable_fab_add")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add new class")
        }
    }

    if (showAddDialog) {
        AddTimetableClassDialog(
            initialDay = selectedDay,
            onConfirm = { day, code, title, time, lecturer, room ->
                onAddClass(day, code, title, time, lecturer, room)
                onSelectDay(day)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun TimetableClassCard(
    item: TimetableClassEntity,
    onToggleReminder: () -> Unit,
    onLocateRoom: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AtuTheme.colors
    val isExam = item.entryType == TimetableClassEntity.ENTRY_EXAM
    val isDeadline = item.entryType == TimetableClassEntity.ENTRY_DEADLINE

    AtuSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = when {
            isExam -> colors.error.copy(alpha = 0.55f)
            isDeadline -> colors.gold.copy(alpha = 0.6f)
            else -> colors.blue.copy(alpha = 0.45f)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isExam) {
                        AtuBadge(
                            text = "EXAM",
                            backgroundColor = colors.error.copy(alpha = 0.16f),
                            contentColor = colors.error
                        )
                    } else if (isDeadline) {
                        AtuBadge(
                            text = "DEADLINE",
                            backgroundColor = colors.goldContainer,
                            contentColor = colors.goldAccent
                        )
                    }
                    AtuBadge(
                        text = item.courseCode,
                        backgroundColor = colors.goldContainer,
                        contentColor = colors.goldAccent
                    )
                    Surface(
                        onClick = onLocateRoom,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        border = BorderStroke(0.dp, Color.Transparent),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        AtuBadge(
                            text = item.room,
                            backgroundColor = colors.blueContainer,
                            contentColor = colors.textPrimary,
                            icon = Icons.Filled.LocationOn
                        )
                    }
                }
                Text(
                    text = item.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                if (item.isPlannerEvent && item.eventDateLabel.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.EventNote, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = item.eventDateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                    Text(
                        text = item.timeSlot,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                    Text(
                        text = item.lecturer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (item.isPlannerEvent) {
                    IconButton(
                        onClick = onToggleReminder,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (item.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                            contentDescription = "Toggle reminder",
                            tint = if (item.reminderEnabled) colors.gold else colors.textMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove class",
                        tint = colors.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTimetableClassDialog(
    initialDay: String,
    onConfirm: (day: String, code: String, title: String, time: String, lecturer: String, room: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    var day by remember { mutableStateOf(initialDay) }
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var lecturer by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.input,
        unfocusedContainerColor = colors.input,
        focusedBorderColor = colors.blue,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.goldAccent,
        unfocusedLabelColor = colors.textSecondary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Add New Class", color = colors.goldAccent) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AtuCatalog.weekDays) { d ->
                        AtuFilterPill(
                            label = d,
                            selected = day == d,
                            onClick = { day = d }
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Course Code") },
                    placeholder = { Text("e.g. INF 105", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Course Name") },
                    placeholder = { Text("e.g. Systems Analysis", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Time") },
                    placeholder = { Text("e.g. 02:00 PM - 04:00 PM", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = lecturer,
                    onValueChange = { lecturer = it },
                    label = { Text("Lecturer") },
                    placeholder = { Text("e.g. Dr. Kwaku Boateng", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room / Lab") },
                    placeholder = { Text("e.g. ICT Lab 2", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(day, code, title, time, lecturer, room) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
            ) {
                Text("Save Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
