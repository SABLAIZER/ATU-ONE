package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AtuCatalog
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuBrandMark
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuThemeToggleButton
import com.example.ui.navigation.AtuRoutes
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun LecturerPortalScreen(
    uiState: AtuUiState,
    onToggleTheme: () -> Unit,
    onRefreshCloud: () -> Unit,
    onSendClassAlert: (
        title: String,
        body: String,
        alertType: String,
        courseCode: String,
        targetProgram: String,
        targetLevel: String,
        targetRoute: String,
        urgent: Boolean
    ) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onSetSellerActive: (com.example.data.CloudSellerProfile, Boolean) -> Unit = { _, _ -> },
    onRemoveSeller: (com.example.data.CloudSellerProfile) -> Unit = {},
    onReviewPin: (String) -> Unit = {},
    onClearStatus: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = AtuTheme.colors
    var showSendDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatus()
        }
    }

    val lecturer = uiState.currentLecturerProfile
    val currentUid = Firebase.auth.currentUser?.uid.orEmpty()
    val classAlerts = remember(uiState.adminPushAlerts, currentUid) {
        uiState.adminPushAlerts.filter { alert ->
            alert.audienceScope.equals("CLASS", ignoreCase = true) &&
                (alert.createdBy == currentUid || currentUid.isBlank())
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        containerColor = colors.backgroundDeep,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.card,
                    contentColor = colors.goldAccent
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.backgroundBrush)
                .safeDrawingPadding()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
            ) {
                // Standalone Lecturer Header Bar (no student navigation bar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AtuBrandMark(compact = true)
                        Column {
                            Text(
                                text = if (uiState.isAdminUser) "Admin & Lecturer Portal" else "Lecturer Portal",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isAdminUser) "Private Link Access • Verified Admin" else "Class Broadcasts",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.goldAccent
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.isAdminLoading) {
                            CircularProgressIndicator(
                                color = colors.gold,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .size(20.dp)
                            )
                        } else {
                            IconButton(
                                onClick = onRefreshCloud,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("lecturer_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = "Sync lecturer portal",
                                    tint = colors.goldAccent
                                )
                            }
                        }
                        AtuThemeToggleButton(
                            isDarkTheme = uiState.session.isDarkTheme,
                            onToggle = onToggleTheme
                        )
                        IconButton(
                            onClick = { showLogoutConfirm = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lecturer_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out of Lecturer Portal",
                                tint = colors.error
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AtuSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = colors.blue.copy(alpha = 0.55f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AtuIconCircle(
                                    icon = Icons.Filled.School,
                                    tint = colors.blue,
                                    backgroundColor = colors.blueContainer,
                                    sizeDp = 50
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = lecturer?.fullName?.ifBlank { uiState.session.fullName }
                                                ?: uiState.session.fullName.ifBlank { "ATU Lecturer" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        AtuBadge(
                                            text = "Verified",
                                            backgroundColor = colors.success.copy(alpha = 0.16f),
                                            contentColor = colors.success,
                                            icon = Icons.Filled.VerifiedUser
                                        )
                                    }
                                    val subtitle = buildList {
                                        lecturer?.department?.takeIf { it.isNotBlank() }?.let { add(it) }
                                        uiState.session.lecturerStaffId.takeIf { it.isNotBlank() }?.let { add("ID: $it") }
                                    }.joinToString(" • ").ifBlank { "Academic Faculty" }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        text = "Alerts sent here go ONLY to students enrolled in the selected class or programme & level.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    }

                    if (lecturer != null && lecturer.assignedCourses.isNotEmpty()) {
                        item {
                            AtuSectionHeader(
                                title = "Your Assigned Courses",
                                subtitle = "Approved for class-targeted alerts"
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(lecturer.assignedCourses) { code ->
                                    AtuBadge(
                                        text = code,
                                        backgroundColor = colors.goldContainer,
                                        contentColor = colors.goldAccent,
                                        icon = Icons.Filled.Class
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AtuSectionHeader(
                                title = "Class Announcements (${classAlerts.size})",
                                subtitle = "Live delivery via Firestore"
                            )
                            Button(
                                onClick = { showSendDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.gold,
                                    contentColor = AtuNavyDeep
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("lecturer_send_alert_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send to Class", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    item {
                        AtuSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = colors.gold.copy(alpha = 0.4f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Campaign,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Instant class delivery runs on the free Firebase Spark plan. Students in your class receive a notification as soon as they open or use ATU ONE.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    if (classAlerts.isEmpty()) {
                        item {
                            AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No class alerts sent yet. Tap \"Send to Class\" to notify your students about a quiz, venue change, or deadline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        items(classAlerts, key = { it.docId }) { alert ->
                            val canDelete = alert.createdBy == currentUid
                            AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AtuBadge(
                                                text = alert.courseCode.ifBlank { "CLASS" },
                                                backgroundColor = colors.blueContainer,
                                                contentColor = colors.textPrimary
                                            )
                                            AtuBadge(
                                                text = if (alert.alertType == "DEADLINE") "Deadline" else "Class News",
                                                backgroundColor = if (alert.urgent) {
                                                    colors.error.copy(alpha = 0.16f)
                                                } else {
                                                    colors.goldContainer
                                                },
                                                contentColor = if (alert.urgent) colors.error else colors.goldAccent
                                            )
                                        }
                                        Text(
                                            text = alert.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = alert.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                        val audience = buildList {
                                            if (alert.courseCode.isNotBlank()) add(alert.courseCode)
                                            if (alert.targetProgram.isNotBlank()) add(alert.targetProgram)
                                            if (alert.targetLevel.isNotBlank()) add(alert.targetLevel)
                                        }.joinToString(" • ").ifBlank { "Class Only" }
                                        Text(
                                            text = "Class Target: $audience",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    if (canDelete) {
                                        IconButton(
                                            onClick = { onDeleteAlert(alert.docId) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete class alert",
                                                tint = colors.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.isAdminUser) {
                        item {
                            OwnerReviewQueueCard(
                                sellers = uiState.allSellers,
                                campusLocations = uiState.campusLocations,
                                isLoading = uiState.isAdminLoading,
                                onRefresh = onRefreshCloud,
                                onSetSellerActive = onSetSellerActive,
                                onRemoveSeller = onRemoveSeller,
                                onReviewPinOnMap = onReviewPin
                            )
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { showLogoutConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 18.dp)
                                .testTag("lecturer_bottom_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Logout of Lecturer Portal", color = colors.error, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showSendDialog) {
        LecturerClassAlertDialog(
            assignedCourses = lecturer?.assignedCourses.orEmpty(),
            onSend = { title, body, type, course, program, level, route, urgent ->
                onSendClassAlert(title, body, type, course, program, level, route, urgent)
                showSendDialog = false
            },
            onDismiss = { showSendDialog = false }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = colors.card,
            title = { Text("Logout?", color = colors.textPrimary) },
            text = {
                Text(
                    text = "You will be signed out of the Lecturer Portal and returned to the login screen.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error),
                    modifier = Modifier.testTag("lecturer_confirm_logout_button")
                ) {
                    Text("Logout", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun LecturerClassAlertDialog(
    assignedCourses: List<String>,
    onSend: (
        title: String,
        body: String,
        type: String,
        courseCode: String,
        targetProgram: String,
        targetLevel: String,
        targetRoute: String,
        urgent: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    var courseCode by remember { mutableStateOf(assignedCourses.firstOrNull().orEmpty()) }
    var targetProgram by remember { mutableStateOf("") }
    var targetLevel by remember { mutableStateOf("") }
    var alertType by remember { mutableStateOf("DEADLINE") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var targetRoute by remember { mutableStateOf(AtuRoutes.TIMETABLE) }
    var urgent by remember { mutableStateOf(true) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.input,
        unfocusedContainerColor = colors.input,
        focusedBorderColor = colors.blue,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Send Alert to Your Class", color = colors.goldAccent) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (assignedCourses.isNotEmpty()) {
                    Text(
                        text = "Quick Select Course",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(assignedCourses) { code ->
                            AtuFilterPill(
                                label = code,
                                selected = courseCode.equals(code, ignoreCase = true),
                                onClick = { courseCode = code }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it.uppercase() },
                    label = { Text("Course Code (required, e.g. INF101)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lecturer_course_code_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        AtuFilterPill(
                            label = "Class Update",
                            selected = alertType == "CAMPUS_NEWS",
                            onClick = {
                                alertType = "CAMPUS_NEWS"
                                targetRoute = AtuRoutes.HOME
                            }
                        )
                    }
                    item {
                        AtuFilterPill(
                            label = "Assignment / Quiz",
                            selected = alertType == "DEADLINE",
                            onClick = {
                                alertType = "DEADLINE"
                                targetRoute = AtuRoutes.TIMETABLE
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lecturer_alert_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message for Students") },
                    minLines = 2,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lecturer_alert_body_input")
                )
                Text(
                    text = "Optional Programme Filter",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        AtuFilterPill(
                            label = "Any Programme",
                            selected = targetProgram.isBlank(),
                            onClick = { targetProgram = "" }
                        )
                    }
                    items(AtuCatalog.atuPrograms.take(5)) { prog ->
                        val shortCode = prog.substringAfterLast("(").substringBefore(")").ifBlank { prog }
                        AtuFilterPill(
                            label = shortCode,
                            selected = targetProgram == prog,
                            onClick = { targetProgram = prog }
                        )
                    }
                }
                Text(
                    text = "Optional Level Filter",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        AtuFilterPill(
                            label = "Any Level",
                            selected = targetLevel.isBlank(),
                            onClick = { targetLevel = "" }
                        )
                    }
                    items(AtuCatalog.atuLevels) { lvl ->
                        AtuFilterPill(
                            label = lvl,
                            selected = targetLevel == lvl,
                            onClick = { targetLevel = lvl }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mark Urgent",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = urgent,
                        onCheckedChange = { urgent = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AtuNavyDeep,
                            checkedTrackColor = colors.gold
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSend(title, body, alertType, courseCode, targetProgram, targetLevel, targetRoute, urgent)
                },
                enabled = courseCode.trim().length >= 2 && title.isNotBlank() && body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.gold,
                    contentColor = AtuNavyDeep
                ),
                modifier = Modifier.testTag("lecturer_confirm_send_button")
            ) {
                Text("Send to Class", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
