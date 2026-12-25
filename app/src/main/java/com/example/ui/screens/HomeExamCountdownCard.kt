package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CampusLocation
import com.example.data.TimetableClassEntity
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuTheme
import com.example.utils.ExamCelebrationState
import com.example.utils.TimetableUtils
import kotlinx.coroutines.delay

@Composable
fun HomeExamCountdownCard(
    plannerEvents: List<TimetableClassEntity>,
    campusLocations: List<CampusLocation>,
    onAddExam: () -> Unit,
    onOpenExamDayOnTimetable: (String) -> Unit,
    onFindExamHallOnMap: (locationId: String?, isCibt: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confettiBurstKey by remember { mutableIntStateOf(0) }
    var lastCelebrationState by remember { mutableStateOf(ExamCelebrationState.NONE) }

    val totalExamsCount = remember(plannerEvents) {
        plannerEvents.count {
            it.entryType == TimetableClassEntity.ENTRY_EXAM && it.eventTimestampMillis > 0L
        }
    }

    val hasUpcomingExam = remember(plannerEvents, nowMillis) {
        plannerEvents.any {
            it.entryType == TimetableClassEntity.ENTRY_EXAM && it.eventTimestampMillis > nowMillis
        }
    }

    LaunchedEffect(hasUpcomingExam) {
        if (!hasUpcomingExam) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val celebrationState = remember(plannerEvents, nowMillis) {
        TimetableUtils.evaluateExamCelebration(plannerEvents, nowMillis)
    }

    LaunchedEffect(celebrationState, totalExamsCount) {
        if (celebrationState != ExamCelebrationState.NONE && celebrationState != lastCelebrationState) {
            confettiBurstKey++
        }
        lastCelebrationState = celebrationState
    }

    val examInfo = remember(plannerEvents, campusLocations, nowMillis) {
        TimetableUtils.findNextUpcomingExam(
            plannerEvents = plannerEvents,
            locations = campusLocations,
            nowMillis = nowMillis
        )
    }

    val isCelebrating = celebrationState != ExamCelebrationState.NONE
    val iconScale by animateFloatAsState(
        targetValue = if (isCelebrating) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "exam_celebration_icon_scale"
    )

    val accent = when {
        celebrationState == ExamCelebrationState.ALL_EXAMS_COMPLETED -> colors.success
        celebrationState == ExamCelebrationState.EXAM_STARTED -> colors.success
        examInfo?.isToday == true -> colors.error
        examInfo?.isImminent == true -> colors.gold
        else -> colors.goldAccent
    }

    Box(modifier = modifier.fillMaxWidth()) {
        AtuSurfaceCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_exam_countdown_card"),
            borderColor = accent.copy(alpha = if (isCelebrating) 0.9f else 0.65f),
            onClick = {
                when {
                    celebrationState == ExamCelebrationState.ALL_EXAMS_COMPLETED -> confettiBurstKey++
                    examInfo != null -> onOpenExamDayOnTimetable(examInfo.entry.dayOfWeek)
                    else -> onAddExam()
                }
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.scale(iconScale)) {
                        AtuIconCircle(
                            icon = if (isCelebrating) Icons.Filled.Celebration else Icons.Filled.Timer,
                            tint = accent,
                            backgroundColor = accent.copy(alpha = 0.16f),
                            sizeDp = 42
                        )
                    }
                    Column {
                        Text(
                            text = when (celebrationState) {
                                ExamCelebrationState.ALL_EXAMS_COMPLETED -> "Exams Complete!"
                                ExamCelebrationState.EXAM_STARTED -> "Exam Time!"
                                ExamCelebrationState.NONE -> "Exam Countdown"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                celebrationState == ExamCelebrationState.ALL_EXAMS_COMPLETED ->
                                    "$totalExamsCount semester ${if (totalExamsCount == 1) "exam" else "exams"} finished"
                                examInfo != null ->
                                    examInfo.entry.eventDateLabel.ifBlank { examInfo.entry.dayOfWeek }
                                else -> "Next semester exam"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (examInfo != null) {
                        IconButton(
                            onClick = {
                                val text = com.example.utils.ShareTextUtils.buildExamCountdownShareText(examInfo)
                                com.example.utils.ShareTextUtils.sharePlainText(
                                    context = context,
                                    text = text,
                                    chooserTitle = "Share Exam Countdown"
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_exam_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share exam countdown on WhatsApp",
                                tint = colors.success,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (isCelebrating) {
                        IconButton(
                            onClick = { confettiBurstKey++ },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_exam_replay_confetti_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = "Replay confetti celebration",
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (isCelebrating || examInfo != null) {
                        AtuBadge(
                            text = when {
                                celebrationState == ExamCelebrationState.ALL_EXAMS_COMPLETED -> "DONE"
                                celebrationState == ExamCelebrationState.EXAM_STARTED -> "NOW"
                                examInfo?.isToday == true -> "TODAY"
                                examInfo?.isImminent == true -> "SOON"
                                else -> "LIVE"
                            },
                            backgroundColor = accent.copy(alpha = 0.16f),
                            contentColor = accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                celebrationState == ExamCelebrationState.ALL_EXAMS_COMPLETED -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.success.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_exam_all_done_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Congratulations! You made it through!",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.success,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "All $totalExamsCount scheduled semester ${if (totalExamsCount == 1) "exam is" else "exams are"} complete. Tap the card anytime to replay confetti.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onAddExam,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_exam_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Next Semester Exam", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                    }
                }

                examInfo == null -> {
                    Text(
                        text = "No upcoming exam dates saved yet. Add your exam schedule to start a live countdown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onAddExam,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_exam_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Exam Date", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (celebrationState == ExamCelebrationState.EXAM_STARTED) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.success.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_exam_started_banner")
                            ) {
                                Text(
                                    text = "Countdown reached zero — good luck in your exam!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.success,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CountdownUnitBox(
                                value = examInfo.days.toString().padStart(2, '0'),
                                label = "DAYS",
                                accent = accent,
                                modifier = Modifier.weight(1f)
                            )
                            CountdownUnitBox(
                                value = examInfo.hours.toString().padStart(2, '0'),
                                label = "HRS",
                                accent = accent,
                                modifier = Modifier.weight(1f)
                            )
                            CountdownUnitBox(
                                value = examInfo.minutes.toString().padStart(2, '0'),
                                label = "MIN",
                                accent = accent,
                                modifier = Modifier.weight(1f)
                            )
                            CountdownUnitBox(
                                value = examInfo.seconds.toString().padStart(2, '0'),
                                label = "SEC",
                                accent = accent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.input,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${examInfo.entry.courseCode} • ${examInfo.entry.courseTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (examInfo.matchedLocation != null) Icons.Filled.LocationOn else Icons.Filled.EventNote,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${examInfo.entry.timeSlot} • ${examInfo.entry.room}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (examInfo.matchedLocation != null) {
                            Button(
                                onClick = {
                                    onFindExamHallOnMap(
                                        examInfo.matchedLocation.id,
                                        examInfo.matchedLocation.isCibt
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.blue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_exam_countdown_map_button")
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Find Exam Hall on Map", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        CelebrationConfettiOverlay(
            triggerKey = confettiBurstKey,
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
private fun CountdownUnitBox(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = AtuTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.input,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = colors.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
