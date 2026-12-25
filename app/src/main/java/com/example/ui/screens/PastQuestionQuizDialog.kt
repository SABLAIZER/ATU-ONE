package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PastQuestionPdfEntity
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuIconCircle
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme

@Composable
fun PastQuestionQuizDialog(
    courseCode: String,
    pdf: PastQuestionPdfEntity,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    val allQuestions = remember(pdf.id, pdf.questionsSerialized) {
        pdf.sampleQuestionsList().filter { it.isNotBlank() }
    }
    var activeQuestions by remember(pdf.id) { mutableStateOf(allQuestions) }
    var currentIndex by remember(pdf.id) { mutableIntStateOf(0) }
    var isCompleted by remember(pdf.id) { mutableStateOf(false) }
    var confettiKey by remember(pdf.id) { mutableIntStateOf(0) }
    // true = Got It (mastered), false = Review Again
    val verdicts = remember(pdf.id) { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            confettiKey++
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.5f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pq_quiz_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                                icon = if (isCompleted) Icons.Filled.Celebration else Icons.Filled.Quiz,
                                tint = if (isCompleted) colors.success else colors.gold,
                                backgroundColor = if (isCompleted) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
                                sizeDp = 42
                            )
                            Column {
                                Text(
                                    text = if (isCompleted) "Practice Complete!" else "Quick Practice Quiz",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$courseCode • ${pdf.year} ${pdf.semester}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.goldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pq_quiz_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close quiz", tint = colors.textSecondary)
                        }
                    }

                    if (activeQuestions.isEmpty()) {
                        Text(
                            text = "No sample questions are cached for this paper yet. Download or preview the PDF to review.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    } else if (isCompleted) {
                        val masteredCount = activeQuestions.indices.count { verdicts[it] == true }
                        val reviewIndices = activeQuestions.indices.filter { verdicts[it] != true }
                        val reviewQuestions = reviewIndices.map { activeQuestions[it] }
                        val pct = ((masteredCount.toFloat() / activeQuestions.size.toFloat()) * 100f).toInt()

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (reviewQuestions.isEmpty()) colors.success.copy(alpha = 0.14f) else colors.goldContainer,
                            border = BorderStroke(
                                1.dp,
                                if (reviewQuestions.isEmpty()) colors.success else colors.gold.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pq_quiz_summary_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$masteredCount / ${activeQuestions.size} Mastered",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (reviewQuestions.isEmpty()) colors.success else colors.goldAccent,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = when {
                                        reviewQuestions.isEmpty() -> "Outstanding! You nailed every practice question ($pct%)."
                                        pct >= 60 -> "Solid progress ($pct%). Retry the ${reviewQuestions.size} question(s) you marked for review."
                                        else -> "Keep practicing ($pct%). Focus on the ${reviewQuestions.size} question(s) below."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                                LinearProgressIndicator(
                                    progress = { masteredCount.toFloat() / activeQuestions.size.coerceAtLeast(1) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    color = if (reviewQuestions.isEmpty()) colors.success else colors.gold,
                                    trackColor = colors.input
                                )
                            }
                        }

                        if (reviewQuestions.isNotEmpty()) {
                            Button(
                                onClick = {
                                    activeQuestions = reviewQuestions
                                    currentIndex = 0
                                    verdicts.clear()
                                    isCompleted = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pq_quiz_retry_missed_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = AtuNavyDeep
                                )
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry ${reviewQuestions.size} Missed", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    activeQuestions = allQuestions
                                    currentIndex = 0
                                    verdicts.clear()
                                    isCompleted = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pq_quiz_restart_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.blue)
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restart", color = colors.blue, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                            ) {
                                Text("Done", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        val total = activeQuestions.size
                        val safeIdx = currentIndex.coerceIn(0, total - 1)
                        val question = activeQuestions[safeIdx]
                        val masteredSoFar = verdicts.values.count { it }
                        val reviewSoFar = verdicts.values.count { !it }
                        val currentVerdict = verdicts[safeIdx]

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question ${safeIdx + 1} of $total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AtuBadge(
                                        text = "$masteredSoFar Got It",
                                        backgroundColor = colors.success.copy(alpha = 0.16f),
                                        contentColor = colors.success
                                    )
                                    AtuBadge(
                                        text = "$reviewSoFar Review",
                                        backgroundColor = colors.goldContainer,
                                        contentColor = colors.goldAccent
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (safeIdx + 1).toFloat() / total.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = colors.gold,
                                trackColor = colors.input
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.input,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = when (currentVerdict) {
                                    true -> colors.success
                                    false -> colors.gold
                                    null -> colors.border
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Think through your answer, then rate how confident you feel:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                                Text(
                                    text = question,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    verdicts[safeIdx] = false
                                    if (safeIdx < total - 1) {
                                        currentIndex = safeIdx + 1
                                    } else {
                                        isCompleted = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pq_quiz_review_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.gold)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Review Again", color = colors.goldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    verdicts[safeIdx] = true
                                    if (safeIdx < total - 1) {
                                        currentIndex = safeIdx + 1
                                    } else {
                                        isCompleted = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pq_quiz_got_it_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.success,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Got It", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (safeIdx > 0) currentIndex = safeIdx - 1 },
                                enabled = safeIdx > 0,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Prev")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (safeIdx < total - 1) {
                                        currentIndex = safeIdx + 1
                                    } else {
                                        isCompleted = true
                                    }
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.blue.copy(alpha = 0.6f))
                            ) {
                                Text(if (safeIdx < total - 1) "Skip" else "Finish", color = colors.blue)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.blue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            CelebrationConfettiOverlay(
                triggerKey = confettiKey,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
