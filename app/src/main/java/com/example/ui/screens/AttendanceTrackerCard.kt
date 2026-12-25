package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TimetableClassEntity
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.example.utils.AttendanceStatus
import com.example.utils.AttendanceStorage
import com.example.utils.AttendanceTrackerUtils
import com.example.utils.CourseAttendanceRecord
import java.util.Locale

@Composable
fun AttendanceTrackerCard(
    timetableClasses: List<TimetableClassEntity>,
    modifier: Modifier = Modifier
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val timetableCourses = remember(timetableClasses) {
        timetableClasses
            .filter { !it.isPlannerEvent && it.courseCode.isNotBlank() }
            .distinctBy { AttendanceTrackerUtils.normalizeCode(it.courseCode) }
            .map { it.courseCode to it.courseTitle }
    }

    var storedRecords by remember { mutableStateOf(AttendanceStorage.load(context)) }
    val records = remember(storedRecords, timetableCourses) {
        AttendanceTrackerUtils.mergeWithTimetableCourses(storedRecords, timetableCourses)
    }

    val below75Count = remember(records) { records.count { it.status == AttendanceStatus.BELOW_75 } }
    val atRiskCount = remember(records) { records.count { it.status == AttendanceStatus.AT_RISK } }

    fun persistUpdate(updatedList: List<CourseAttendanceRecord>) {
        storedRecords = updatedList
        AttendanceStorage.save(context, updatedList)
    }

    fun updateCourse(courseCode: String, transform: (CourseAttendanceRecord) -> CourseAttendanceRecord) {
        val code = AttendanceTrackerUtils.normalizeCode(courseCode)
        val updated = records.map { if (it.courseCode == code) transform(it) else it }
        persistUpdate(updated)
    }

    val borderAccent = when {
        below75Count > 0 -> colors.error.copy(alpha = 0.7f)
        atRiskCount > 0 -> colors.gold.copy(alpha = 0.65f)
        else -> colors.border
    }

    val badgeTriple = when {
        below75Count > 0 -> Triple("$below75Count Below 75%", colors.error.copy(alpha = 0.16f), colors.error)
        atRiskCount > 0 -> Triple("$atRiskCount Near 75%", colors.goldContainer, colors.goldAccent)
        records.any { it.total > 0 } -> Triple("Exam Eligible", colors.success.copy(alpha = 0.16f), colors.success)
        else -> Triple("75% Rule", colors.blueContainer, colors.blue)
    }

    AtuSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("attendance_tracker_card"),
        borderColor = borderAccent,
        onClick = { expanded = !expanded }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AtuIconCircle(
                        icon = if (below75Count > 0) Icons.Filled.WarningAmber else Icons.Filled.FactCheck,
                        tint = if (below75Count > 0) colors.error else colors.gold,
                        backgroundColor = if (below75Count > 0) colors.error.copy(alpha = 0.15f) else colors.goldContainer,
                        sizeDp = 40
                    )
                    Column {
                        Text(
                            text = "Attendance Tracker",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${records.size} courses • 75% exam eligibility guard",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                AtuBadge(
                    text = badgeTriple.first,
                    backgroundColor = badgeTriple.second,
                    contentColor = badgeTriple.third
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse attendance tracker" else "Expand attendance tracker",
                    tint = colors.textSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            if (below75Count > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$below75Count ${if (below75Count == 1) "course is" else "courses are"} below 75% attendance. Attend upcoming lectures to stay exam-eligible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (records.isEmpty()) {
                        Text(
                            text = "Add classes to your timetable or tap + Track Course below to start tracking attendance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        records.forEach { rec ->
                            AttendanceCourseRow(
                                record = rec,
                                onMarkPresent = {
                                    updateCourse(rec.courseCode) { it.copy(attended = it.attended + 1) }
                                },
                                onMarkAbsent = {
                                    updateCourse(rec.courseCode) { it.copy(missed = it.missed + 1) }
                                },
                                onReset = {
                                    updateCourse(rec.courseCode) { it.copy(attended = 0, missed = 0) }
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("attendance_add_course_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.blue)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = colors.blue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Track Another Course", color = colors.blue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAttendanceCourseDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { code, title ->
                val cleanCode = AttendanceTrackerUtils.normalizeCode(code)
                if (cleanCode.isNotBlank() && records.none { it.courseCode == cleanCode }) {
                    persistUpdate(records + CourseAttendanceRecord(cleanCode, title.trim().ifBlank { cleanCode }))
                }
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AttendanceCourseRow(
    record: CourseAttendanceRecord,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
    onReset: () -> Unit
) {
    val colors = AtuTheme.colors
    val statusColor = when (record.status) {
        AttendanceStatus.BELOW_75 -> colors.error
        AttendanceStatus.AT_RISK -> colors.goldAccent
        AttendanceStatus.SAFE -> colors.success
        AttendanceStatus.NO_DATA -> colors.blue
    }
    val pctLabel = if (record.total == 0) "—" else String.format(Locale.US, "%.0f%%", record.percentage)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.input,
        border = BorderStroke(
            1.dp,
            if (record.status == AttendanceStatus.BELOW_75) colors.error.copy(alpha = 0.5f) else colors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("attendance_row_${record.courseCode}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.courseCode,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${record.courseTitle} • ${record.attended}/${record.total} attended",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = pctLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (record.total > 0) {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = "Reset ${record.courseCode} attendance",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Progress bar with 75% exam eligibility marker
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.border.copy(alpha = 0.6f))
            ) {
                val fraction = (record.percentage / 100f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(statusColor)
                )
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * 0.75f)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(AtuNavyDeep.copy(alpha = 0.85f))
                )
            }

            Text(
                text = record.guidanceLine(),
                style = MaterialTheme.typography.labelSmall,
                color = if (record.status == AttendanceStatus.BELOW_75) colors.error else colors.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onMarkPresent,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.success,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("attendance_present_${record.courseCode}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Present", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onMarkAbsent,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.75f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("attendance_absent_${record.courseCode}")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = colors.error, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Absent", color = colors.error, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AddAttendanceCourseDialog(
    onDismiss: () -> Unit,
    onAdd: (code: String, title: String) -> Unit
) {
    val colors = AtuTheme.colors
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Track Course Attendance", color = colors.goldAccent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Course Code") },
                    placeholder = { Text("e.g. INF205") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Course Title") },
                    placeholder = { Text("e.g. Database Systems") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                enabled = code.trim().length >= 2,
                onClick = { onAdd(code, title) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Add Course", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
