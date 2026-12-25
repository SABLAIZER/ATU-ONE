package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.GpaSummary
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuTheme
import com.example.utils.GpaPlannerUtils
import com.example.utils.TargetGpaStatus
import java.util.Locale

@Composable
fun TargetGpaPlannerCard(
    currentSummary: GpaSummary,
    modifier: Modifier = Modifier
) {
    val colors = AtuTheme.colors
    var targetText by remember { mutableStateOf("3.50") }
    var upcomingCredits by remember { mutableIntStateOf(15) }

    val targetValue = targetText.toDoubleOrNull() ?: -1.0
    val plan = remember(currentSummary, targetValue, upcomingCredits) {
        GpaPlannerUtils.calculateTargetGpaPlan(
            currentSummary = currentSummary,
            targetCgpa = targetValue,
            upcomingCredits = upcomingCredits
        )
    }

    val statusColor = when (plan.status) {
        TargetGpaStatus.ALREADY_REACHED, TargetGpaStatus.ACHIEVABLE -> colors.success
        TargetGpaStatus.STRETCH -> colors.goldAccent
        TargetGpaStatus.IMPOSSIBLE -> colors.error
        TargetGpaStatus.INVALID -> colors.textMuted
    }
    val statusBadge = when (plan.status) {
        TargetGpaStatus.ALREADY_REACHED -> "REACHED"
        TargetGpaStatus.ACHIEVABLE -> "ON TRACK"
        TargetGpaStatus.STRETCH -> "STRETCH"
        TargetGpaStatus.IMPOSSIBLE -> "ABOVE 4.0"
        TargetGpaStatus.INVALID -> "CHECK INPUT"
    }

    val presets = listOf(
        "3.60" to "First Class (3.60)",
        "3.00" to "2nd Upper (3.00)",
        "2.50" to "2nd Lower (2.50)"
    )
    val creditChoices = listOf(9, 12, 15, 18, 21)

    AtuSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cgpa_target_planner_card"),
        borderColor = statusColor.copy(alpha = 0.55f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    AtuIconCircle(
                        icon = Icons.Filled.Flag,
                        tint = colors.gold,
                        backgroundColor = colors.goldContainer,
                        sizeDp = 40
                    )
                    Column {
                        Text(
                            text = "Target GPA Planner",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "See the GPA needed next semester",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                AtuBadge(
                    text = statusBadge,
                    backgroundColor = statusColor.copy(alpha = 0.16f),
                    contentColor = statusColor
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { (value, label) ->
                    AtuFilterPill(
                        label = label,
                        selected = targetText == value,
                        onClick = { targetText = value },
                        modifier = Modifier.testTag("cgpa_target_preset_$value")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }.take(4)
                        targetText = cleaned
                    },
                    label = { Text("Target CGPA") },
                    placeholder = { Text("3.60", color = colors.textMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedLabelColor = colors.goldAccent,
                        unfocusedLabelColor = colors.textSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cgpa_target_input")
                )
                Column(modifier = Modifier.weight(1.4f)) {
                    Text(
                        text = "Upcoming Credits",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(creditChoices) { cr ->
                            AtuFilterPill(
                                label = "$cr",
                                selected = upcomingCredits == cr,
                                onClick = { upcomingCredits = cr },
                                modifier = Modifier.testTag("cgpa_upcoming_cr_$cr")
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cgpa_target_result_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TrendingUp,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = plan.headline,
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = plan.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        if (currentSummary.totalCredits > 0 && plan.status != TargetGpaStatus.INVALID) {
                            Text(
                                text = "Based on ${currentSummary.totalCredits} completed credits • Current CGPA ${
                                    String.format(Locale.US, "%.2f", currentSummary.cgpa)
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
