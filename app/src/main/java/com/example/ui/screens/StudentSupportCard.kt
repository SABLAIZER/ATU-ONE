package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CloudSupportTicket
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SupportCategories = listOf(
    "ACCOUNT" to "Account",
    "FEES" to "Fees",
    "TIMETABLE" to "Timetable",
    "MAP" to "Map",
    "LIVE_CLASS" to "Live Class",
    "PAST_QUESTIONS" to "Past Qs",
    "OTHER" to "Other"
)

@Composable
fun StudentSupportCard(
    isCloudLinked: Boolean,
    tickets: List<CloudSupportTicket>,
    isSubmitting: Boolean,
    onConnectGoogle: () -> Unit,
    onRefreshTickets: () -> Unit,
    onSubmitTicket: (category: String, subject: String, message: String, onSuccess: () -> Unit) -> Unit
) {
    val colors = AtuTheme.colors
    var showCreateDialog by remember { mutableStateOf(false) }

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_support_card"),
        borderColor = colors.gold.copy(alpha = 0.5f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AtuIconCircle(
                        icon = Icons.Filled.SupportAgent,
                        tint = colors.gold,
                        backgroundColor = colors.goldContainer,
                        sizeDp = 42
                    )
                    Column {
                        Text(
                            text = "Help & Support",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isCloudLinked) {
                                "Send issues straight to the ATU ONE admin desk"
                            } else {
                                "Link Google Cloud Sync to submit & track issues"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                if (isCloudLinked) {
                    IconButton(
                        onClick = onRefreshTickets,
                        modifier = Modifier.testTag("profile_support_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh support tickets",
                            tint = colors.blue
                        )
                    }
                }
            }

            if (isCloudLinked) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_support_open_dialog"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.blue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Contact Support / Report Issue", fontWeight = FontWeight.Bold)
                }

                if (tickets.isEmpty()) {
                    Text(
                        text = "No support tickets yet. Report login, fees, timetable, map, or app issues anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tickets.take(5).forEach { ticket ->
                            SupportTicketRow(ticket = ticket)
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onConnectGoogle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_support_connect_google"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.blue)
                ) {
                    Text(
                        text = "Connect Google to Contact Support",
                        color = colors.blue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateSupportTicketDialog(
            isSubmitting = isSubmitting,
            onDismiss = { if (!isSubmitting) showCreateDialog = false },
            onSubmit = { category, subject, message ->
                onSubmitTicket(category, subject, message) {
                    showCreateDialog = false
                }
            }
        )
    }
}

@Composable
private fun SupportTicketRow(ticket: CloudSupportTicket) {
    val colors = AtuTheme.colors
    val dateText = remember(ticket.createdAtMillis) {
        if (ticket.createdAtMillis <= 0L) "Just now"
        else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(ticket.createdAtMillis))
    }
    val (statusLabel, statusBg, statusFg) = when (ticket.status.uppercase()) {
        "RESOLVED" -> Triple("RESOLVED", colors.success.copy(alpha = 0.16f), colors.success)
        "IN_PROGRESS" -> Triple("IN PROGRESS", colors.blueContainer, colors.blue)
        else -> Triple("OPEN", colors.goldContainer, colors.goldAccent)
    }
    val catLabel = SupportCategories.firstOrNull { it.first == ticket.category }?.second ?: "Other"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.input,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_ticket_item_${ticket.docId}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ticket.subject,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AtuBadge(
                    text = statusLabel,
                    backgroundColor = statusBg,
                    contentColor = statusFg
                )
            }
            Text(
                text = "$catLabel • $dateText",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Text(
                text = ticket.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (ticket.adminReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.success.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Admin Reply",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.success,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = ticket.adminReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateSupportTicketDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (category: String, subject: String, message: String) -> Unit
) {
    val colors = AtuTheme.colors
    var selectedCategory by remember { mutableStateOf("ACCOUNT") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Report an Issue", color = colors.goldAccent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportCategories.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedCategory == key,
                            onClick = { selectedCategory = key },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.gold,
                                selectedLabelColor = AtuNavyDeep
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        if (it.length <= 120) subject = it
                        errorText = null
                    },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g. Timetable reminder not ringing") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_dialog_subject_input"),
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
                    value = message,
                    onValueChange = {
                        if (it.length <= 1500) message = it
                        errorText = null
                    },
                    label = { Text("Describe the issue") },
                    placeholder = { Text("Tell us what happened so the admin can help quickly.") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_dialog_message_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val trimmedSub = subject.trim()
                    val trimmedMsg = message.trim()
                    when {
                        trimmedSub.length < 2 -> errorText = "Enter a short subject (at least 2 characters)."
                        trimmedMsg.length < 5 -> errorText = "Describe your issue (at least 5 characters)."
                        else -> onSubmit(selectedCategory, trimmedSub, trimmedMsg)
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("support_dialog_submit_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.blue,
                    contentColor = Color.White
                )
            ) {
                Text(if (isSubmitting) "Sending..." else "Submit Ticket", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
