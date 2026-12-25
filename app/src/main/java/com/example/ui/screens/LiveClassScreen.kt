package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.AtuCatalog
import com.example.data.LiveClassScheduleItem
import com.example.data.LiveClassStatus
import com.example.ui.ActiveLiveRoom
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import org.json.JSONObject

private data class LiveChatMessage(
    val sender: String,
    val text: String,
    val timeLabel: String
)

private class JitsiBridge(
    private val onParticipantDelta: (Int) -> Unit,
    private val onRoomReady: () -> Unit,
    private val onHangupRequested: () -> Unit
) {
    @JavascriptInterface
    fun onParticipantCountChanged(count: Int) {
        onParticipantDelta(count.coerceAtLeast(1))
    }

    @JavascriptInterface
    fun onConferenceJoined() {
        onRoomReady()
    }

    @JavascriptInterface
    fun onConferenceLeft() {
        onHangupRequested()
    }
}

@Composable
fun LiveClassScreen(
    uiState: AtuUiState,
    onStartOrJoinRoom: (
        roomName: String,
        courseCode: String,
        courseTitle: String,
        level: String,
        participantName: String,
        participantStudentId: String,
        isLecturerHost: Boolean,
        initialParticipants: Int
    ) -> Unit,
    onLeaveClass: () -> Unit,
    onToggleGlobalNotifications: (Boolean) -> Unit,
    onToggleLiveClassAlert: (LiveClassScheduleItem) -> Unit,
    onScheduleLiveClassAlert: (roomName: String, courseCode: String, topic: String, level: String, startDelayMinutes: Int) -> Unit,
    onSendTestLiveAlert: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeRoom = uiState.activeLiveRoom
    if (activeRoom != null) {
        LiveClassRoomStage(
            room = activeRoom,
            onLeaveClass = onLeaveClass,
            onStatusMessage = onStatusMessage
        )
    } else {
        LiveClassLobby(
            uiState = uiState,
            onStartOrJoinRoom = onStartOrJoinRoom,
            onToggleGlobalNotifications = onToggleGlobalNotifications,
            onToggleLiveClassAlert = onToggleLiveClassAlert,
            onScheduleLiveClassAlert = onScheduleLiveClassAlert,
            onSendTestLiveAlert = onSendTestLiveAlert,
            onStatusMessage = onStatusMessage,
            onBack = onBack
        )
    }
}

@Composable
private fun LiveClassLobby(
    uiState: AtuUiState,
    onStartOrJoinRoom: (
        roomName: String,
        courseCode: String,
        courseTitle: String,
        level: String,
        participantName: String,
        participantStudentId: String,
        isLecturerHost: Boolean,
        initialParticipants: Int
    ) -> Unit,
    onToggleGlobalNotifications: (Boolean) -> Unit,
    onToggleLiveClassAlert: (LiveClassScheduleItem) -> Unit,
    onScheduleLiveClassAlert: (roomName: String, courseCode: String, topic: String, level: String, startDelayMinutes: Int) -> Unit,
    onSendTestLiveAlert: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("All") }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
        if (!granted) {
            onStatusMessage("Notification permission needed to show 15-min alerts")
        }
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val todayClasses = remember(uiState.liveClasses, uiState.timetableClasses) {
        val dynamicTimetable = AtuCatalog.buildTodayLiveClasses(uiState.timetableClasses)
        if (uiState.liveClasses.isEmpty()) {
            dynamicTimetable
        } else {
            val existingCodes = uiState.liveClasses.map { it.courseCode.uppercase() }.toSet()
            val extra = dynamicTimetable.filterNot { existingCodes.contains(it.courseCode.uppercase()) }
            uiState.liveClasses + extra
        }
    }
    val armedCount = remember(todayClasses, uiState.session.notificationsEnabled, uiState.session.mutedLiveClassIds) {
        if (!uiState.session.notificationsEnabled) 0
        else todayClasses.count { !uiState.session.mutedLiveClassIds.contains(it.id) }
    }
    val liveFilterOptions = listOf("All", "Live Now", "Upcoming", "Alerts On", "Muted")
    val filteredClasses = remember(
        todayClasses,
        selectedFilter,
        uiState.session.notificationsEnabled,
        uiState.session.mutedLiveClassIds
    ) {
        todayClasses.filter { cls ->
            val isAlertArmed = uiState.session.notificationsEnabled && !uiState.session.mutedLiveClassIds.contains(cls.id)
            when (selectedFilter) {
                "Live Now" -> cls.status == LiveClassStatus.LIVE_NOW
                "Upcoming" -> cls.status == LiveClassStatus.UPCOMING
                "Alerts On" -> isAlertArmed
                "Muted" -> !isAlertArmed
                else -> true
            }
        }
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
        ) {
            AtuTopBar(
                title = "ATU ONE Live Class",
                onBack = onBack,
                trailingAction = { LiveNowPulseBadge() }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.gold.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AtuIconCircle(
                                icon = Icons.Filled.VideoCall,
                                tint = colors.gold,
                                backgroundColor = colors.goldContainer,
                                sizeDp = 46
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Virtual Lecture Hall (Jitsi Meet)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Host or join HD lectures directly inside ATU ONE with mic, camera, chat, screen share & raise hand.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                // 15-Min Pre-Class Notification Service Status Card
                item {
                    AtuSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_15min_alert_card"),
                        borderColor = if (uiState.session.notificationsEnabled) colors.blue.copy(alpha = 0.6f) else colors.border
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        icon = if (uiState.session.notificationsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                        tint = if (uiState.session.notificationsEnabled) colors.blue else colors.textMuted,
                                        backgroundColor = if (uiState.session.notificationsEnabled) colors.blueContainer else colors.input,
                                        sizeDp = 40
                                    )
                                    Column {
                                        Text(
                                            text = "15-Min Pre-Class Alerts",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (uiState.session.notificationsEnabled) {
                                                "$armedCount of ${todayClasses.size} classes armed • Notifies 15 mins before start"
                                            } else {
                                                "Alerts paused • Enable to notify 15 mins before class"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.session.notificationsEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            runWithNotificationPermission { onToggleGlobalNotifications(true) }
                                        } else {
                                            onToggleGlobalNotifications(false)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = AtuNavyDeep,
                                        checkedTrackColor = colors.gold
                                    ),
                                    modifier = Modifier.testTag("live_global_alerts_switch")
                                )
                            }
                            OutlinedButton(
                                onClick = { runWithNotificationPermission { onSendTestLiveAlert() } },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.blue.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("live_test_alert_button")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Preview 15-Min Class Notification", color = colors.blue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Two Big Action Buttons: Create Live Class & Join Live Class
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag("live_create_class_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = AtuNavyDeep
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.VideoCall, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "CREATE LIVE CLASS",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "For Lecturers",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = { showJoinDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag("live_join_class_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.blue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "JOIN LIVE CLASS",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "For Students",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                item {
                    AtuSectionHeader(
                        title = "Today's Live Classes",
                        subtitle = "${filteredClasses.size} of ${todayClasses.size} shown • $armedCount with 15-min reminders active"
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(liveFilterOptions) { option ->
                            AtuFilterPill(
                                label = option,
                                selected = selectedFilter == option,
                                onClick = { selectedFilter = option },
                                modifier = Modifier.testTag("live_filter_${option.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                if (filteredClasses.isEmpty()) {
                    item {
                        AtuSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_empty_filter_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No classes match \"$selectedFilter\"",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Switch filters to see all scheduled VClass sessions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                OutlinedButton(
                                    onClick = { selectedFilter = "All" },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.gold),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Show All Classes", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                items(filteredClasses, key = { it.id }) { item ->
                    val isAlertArmed = uiState.session.notificationsEnabled && !uiState.session.mutedLiveClassIds.contains(item.id)
                    LiveScheduleCard(
                        item = item,
                        alertEnabled = isAlertArmed,
                        onToggleAlert = {
                            runWithNotificationPermission {
                                if (!uiState.session.notificationsEnabled) {
                                    onToggleGlobalNotifications(true)
                                } else {
                                    onToggleLiveClassAlert(item)
                                }
                            }
                        },
                        onJoin = {
                            onStartOrJoinRoom(
                                item.roomName,
                                item.courseCode,
                                item.courseTitle,
                                item.level,
                                uiState.session.fullName,
                                uiState.session.studentId,
                                false,
                                item.participantsCount.coerceAtLeast(1)
                            )
                        },
                        onCopyLink = {
                            val link = AtuCatalog.jitsiMeetingUrl(item.roomName)
                            clipboard.setText(AnnotatedString(link))
                            onStatusMessage("Copied ${item.courseCode} room link")
                        },
                        onShareLink = {
                            val text = com.example.utils.ShareTextUtils.buildLiveClassShareText(item)
                            com.example.utils.ShareTextUtils.sharePlainText(
                                context = context,
                                text = text,
                                chooserTitle = "Share ${item.courseCode} Live Class",
                                onFallback = { onStatusMessage("Unable to open share sheet right now") }
                            )
                        },
                        onOpenExternal = {
                            val link = AtuCatalog.jitsiMeetingUrl(item.roomName)
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                            }.isSuccess
                            if (!ok) onStatusMessage("Opening $link")
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        CreateLiveClassDialog(
            defaultLecturer = uiState.session.fullName.ifBlank { "ATU Lecturer" },
            defaultId = uiState.session.studentId.ifBlank { "HOST" },
            onCopyLink = { link ->
                clipboard.setText(AnnotatedString(link))
                onStatusMessage("Copied Live Class link!")
            },
            onStartClass = { roomName, courseCode, topic, level, delayMinutes, scheduleAlert ->
                showCreateDialog = false
                if (delayMinutes > 0 && scheduleAlert) {
                    runWithNotificationPermission {
                        onScheduleLiveClassAlert(roomName, courseCode, topic, level, delayMinutes)
                    }
                } else {
                    onStartOrJoinRoom(
                        roomName,
                        courseCode,
                        topic,
                        level,
                        uiState.session.fullName.ifBlank { "Lecturer Host" },
                        uiState.session.studentId.ifBlank { "HOST" },
                        true,
                        1
                    )
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    if (showJoinDialog) {
        JoinLiveClassDialog(
            defaultName = uiState.session.fullName,
            defaultStudentId = uiState.session.studentId,
            onJoin = { rawRoom, studentName, studentId ->
                val cleanRoom = AtuCatalog.extractJitsiRoomName(rawRoom)
                if (cleanRoom.isBlank()) {
                    onStatusMessage("Enter a valid Room Code or Jitsi link")
                } else {
                    val codeGuess = cleanRoom.removePrefix("ATUONE-").substringBefore("-").ifBlank { "LIVE" }
                    showJoinDialog = false
                    onStartOrJoinRoom(
                        cleanRoom,
                        codeGuess,
                        "Live Lecture Session",
                        uiState.session.level,
                        studentName,
                        studentId,
                        false,
                        18
                    )
                }
            },
            onDismiss = { showJoinDialog = false }
        )
    }
}

@Composable
private fun LiveNowPulseBadge() {
    val colors = AtuTheme.colors
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.error.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(colors.error)
            )
            Text(
                text = "Live Now",
                style = MaterialTheme.typography.labelMedium,
                color = colors.error,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LiveScheduleCard(
    item: LiveClassScheduleItem,
    alertEnabled: Boolean,
    onToggleAlert: () -> Unit,
    onJoin: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val colors = AtuTheme.colors
    val statusBg = when (item.status) {
        LiveClassStatus.LIVE_NOW -> colors.success.copy(alpha = 0.16f)
        LiveClassStatus.UPCOMING -> colors.goldContainer
        LiveClassStatus.ENDED -> colors.input
    }
    val statusFg = when (item.status) {
        LiveClassStatus.LIVE_NOW -> colors.success
        LiveClassStatus.UPCOMING -> colors.goldAccent
        LiveClassStatus.ENDED -> colors.textMuted
    }

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_schedule_${item.courseCode}"),
        borderColor = if (item.status == LiveClassStatus.LIVE_NOW) colors.success.copy(alpha = 0.55f) else colors.border,
        onClick = onJoin
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AtuBadge(
                        text = item.courseCode,
                        backgroundColor = colors.blueContainer,
                        contentColor = colors.textPrimary
                    )
                    AtuBadge(
                        text = item.statusLabel,
                        backgroundColor = statusBg,
                        contentColor = statusFg
                    )
                    AtuBadge(
                        text = if (alertEnabled) "15m ON" else "Muted",
                        backgroundColor = if (alertEnabled) colors.goldContainer else colors.input,
                        contentColor = if (alertEnabled) colors.goldAccent else colors.textMuted
                    )
                }
                if (item.participantsCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${item.participantsCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Text(
                text = item.courseTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = "${item.timeLabel} • Room: ${item.roomName}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onJoin,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (item.status == LiveClassStatus.ENDED) colors.input else colors.blue,
                        contentColor = if (item.status == LiveClassStatus.ENDED) colors.textPrimary else Color.White
                    )
                ) {
                    Icon(Icons.Filled.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (item.status) {
                            LiveClassStatus.LIVE_NOW -> "Join Live"
                            LiveClassStatus.UPCOMING -> "Waiting Room"
                            LiveClassStatus.ENDED -> "Reopen"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onToggleAlert,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_alert_toggle_${item.courseCode}")
                ) {
                    Icon(
                        imageVector = if (alertEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = if (alertEnabled) "Mute 15-min class alert" else "Enable 15-min class alert",
                        tint = if (alertEnabled) colors.gold else colors.textMuted
                    )
                }
                IconButton(
                    onClick = onShareLink,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_share_${item.courseCode}")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share live class link", tint = colors.success)
                }
                IconButton(
                    onClick = onCopyLink,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy room link", tint = colors.gold)
                }
                IconButton(
                    onClick = onOpenExternal,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in browser", tint = colors.blue)
                }
            }
        }
    }
}

@Composable
private fun CreateLiveClassDialog(
    defaultLecturer: String,
    defaultId: String,
    onCopyLink: (String) -> Unit,
    onStartClass: (roomName: String, courseCode: String, topic: String, level: String, startDelayMinutes: Int, scheduleAlert: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    var courseCode by remember { mutableStateOf("INF101") }
    var topic by remember { mutableStateOf("Introduction to Computing") }
    var level by remember { mutableStateOf("Level 100") }
    var startDelayMinutes by remember { mutableIntStateOf(0) }
    var schedule15MinAlert by remember { mutableStateOf(true) }
    var generatedRoom by remember { mutableStateOf(AtuCatalog.generateJitsiRoomName("INF101")) }

    val meetingLink = AtuCatalog.jitsiMeetingUrl(generatedRoom)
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
        title = { Text("Create Live Class ($defaultLecturer)", color = colors.goldAccent) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { next ->
                        courseCode = next
                        generatedRoom = AtuCatalog.generateJitsiRoomName(next)
                    },
                    label = { Text("Course Code") },
                    placeholder = { Text("e.g. INF101", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("create_live_course_input")
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Lecture Topic") },
                    placeholder = { Text("e.g. Binary Logic & Algorithms", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("create_live_topic_input")
                )
                Text("Select Level", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Level 100", "Level 200", "Level 300", "Level 400")) { lvl ->
                        AtuFilterPill(
                            label = lvl,
                            selected = level == lvl,
                            onClick = { level = lvl }
                        )
                    }
                }

                Text("When does class start?", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0 to "Start Now", 20 to "In 20 mins", 60 to "In 1 hour")) { (mins, lbl) ->
                        AtuFilterPill(
                            label = lbl,
                            selected = startDelayMinutes == mins,
                            onClick = { startDelayMinutes = mins }
                        )
                    }
                }
                if (startDelayMinutes > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Alert students 15 mins before start",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = schedule15MinAlert,
                            onCheckedChange = { schedule15MinAlert = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = AtuNavyDeep, checkedTrackColor = colors.gold)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.input,
                    border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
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
                            Text("Share Code (Host: $defaultId)", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            IconButton(
                                onClick = { generatedRoom = AtuCatalog.generateJitsiRoomName(courseCode) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Regenerate code", tint = colors.gold, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = generatedRoom,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("create_live_share_code")
                        )
                        Text(
                            text = meetingLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.blue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = { onCopyLink(meetingLink) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("create_live_copy_link"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.blue)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link", color = colors.blue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartClass(
                        generatedRoom,
                        courseCode.ifBlank { "INF101" }.uppercase(),
                        topic.ifBlank { "Live Lecture" },
                        level,
                        startDelayMinutes,
                        schedule15MinAlert
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.gold, contentColor = AtuNavyDeep),
                modifier = Modifier.testTag("create_live_start_button")
            ) {
                Text(if (startDelayMinutes > 0) "Schedule Class" else "Start Class", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun JoinLiveClassDialog(
    defaultName: String,
    defaultStudentId: String,
    onJoin: (roomInput: String, name: String, studentId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    var roomInput by remember { mutableStateOf("ATUONE-INF101-LIVE") }
    var name by remember { mutableStateOf(defaultName) }
    var studentId by remember { mutableStateOf(defaultStudentId) }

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
        title = { Text("Join Live Class", color = colors.goldAccent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = roomInput,
                    onValueChange = { roomInput = it },
                    label = { Text("Room Code or Jitsi Link") },
                    placeholder = { Text("ATUONE-INF101-XXXX or https://meet.jit.si/...", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("join_live_room_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("join_live_name_input")
                )
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it },
                    label = { Text("Student ID") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("join_live_id_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(roomInput, name, studentId) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White),
                modifier = Modifier.testTag("join_live_confirm_button")
            ) {
                Text("Join", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveClassRoomStage(
    room: ActiveLiveRoom,
    onLeaveClass: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var micMuted by remember { mutableStateOf(false) }
    var cameraOff by remember { mutableStateOf(false) }
    var handRaised by remember { mutableStateOf(false) }
    var screenSharing by remember { mutableStateOf(false) }
    var participantsCount by remember(room.roomName) { mutableIntStateOf(room.initialParticipants) }
    var showChatSheet by remember { mutableStateOf(false) }
    var pendingPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var hasMediaPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val chatMessages = remember(room.roomName) {
        mutableStateListOf(
            LiveChatMessage(
                sender = "ATU ONE Host",
                text = "Welcome to ${room.courseCode} • ${room.courseTitle} (${room.roomName}).",
                timeLabel = "Now"
            )
        )
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val camOk = results[Manifest.permission.CAMERA] == true
        val micOk = results[Manifest.permission.RECORD_AUDIO] == true
        hasMediaPermissions = camOk && micOk
        pendingPermissionRequest?.let { req ->
            if (camOk || micOk) {
                req.grant(req.resources)
            } else {
                req.deny()
            }
            pendingPermissionRequest = null
        }
    }

    LaunchedEffect(room.roomName) {
        if (!hasMediaPermissions) {
            mediaPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    BackHandler {
        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.dispose();", null)
        onLeaveClass()
    }

    DisposableEffect(room.roomName) {
        onDispose {
            webViewRef?.destroy()
        }
    }

    val meetingUrl = remember(room.roomName) { AtuCatalog.jitsiMeetingUrl(room.roomName) }
    val openRoomInBrowser = {
        val ok = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(meetingUrl)))
        }.isSuccess
        if (!ok) onStatusMessage("Copied link: $meetingUrl")
    }

    val embedHtml = remember(room.roomName, room.participantName) {
        val safeRoomJson = JSONObject.quote(room.roomName)
        val safeNameJson = JSONObject.quote("${room.participantName} (${room.participantStudentId})")
        val encodedName = Uri.encode("${room.participantName} (${room.participantStudentId})")
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <style>
            html, body, #meet {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background: #0A1931;
              overflow: hidden;
              font-family: sans-serif;
              color: #F4F7FC;
            }
            iframe {
              border: 0;
              width: 100%;
              height: 100%;
            }
          </style>
          <script src="https://meet.jit.si/external_api.js"></script>
        </head>
        <body>
          <div id="meet">
            <iframe
              id="jitsi-fallback-frame"
              allow="camera; microphone; fullscreen; display-capture; autoplay"
              src="https://meet.jit.si/${room.roomName}#userInfo.displayName=$encodedName&config.prejoinPageEnabled=false">
            </iframe>
          </div>
          <script>
            (function() {
              try {
                if (typeof JitsiMeetExternalAPI !== 'undefined') {
                  var container = document.getElementById('meet');
                  container.innerHTML = '';
                  var api = new JitsiMeetExternalAPI('meet.jit.si', {
                    roomName: $safeRoomJson,
                    parentNode: container,
                    width: '100%',
                    height: '100%',
                    configOverwrite: {
                      prejoinPageEnabled: false,
                      startWithAudioMuted: false,
                      startWithVideoMuted: false
                    },
                    userInfo: {
                      displayName: $safeNameJson
                    }
                  });
                  window.jitsiApi = api;
                  api.addEventListener('videoConferenceJoined', function() {
                    if (window.AtuJitsi) {
                      window.AtuJitsi.onConferenceJoined();
                      window.AtuJitsi.onParticipantCountChanged(api.getNumberOfParticipants());
                    }
                  });
                  api.addEventListener('participantJoined', function() {
                    if (window.AtuJitsi) {
                      window.AtuJitsi.onParticipantCountChanged(api.getNumberOfParticipants());
                    }
                  });
                  api.addEventListener('participantLeft', function() {
                    if (window.AtuJitsi) {
                      window.AtuJitsi.onParticipantCountChanged(api.getNumberOfParticipants());
                    }
                  });
                  api.addEventListener('readyToClose', function() {
                    if (window.AtuJitsi) {
                      window.AtuJitsi.onConferenceLeft();
                    }
                  });
                }
              } catch (e) {}
            })();
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Live Room Top Bar: Course Name + Participants Count + Share/Browser
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onLeaveClass,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Leave live class",
                        tint = colors.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${room.courseCode} • ${room.courseTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Room: ${room.roomName} • ${room.level}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.blueContainer,
                    border = BorderStroke(1.dp, colors.blue.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("live_participants_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = "Participants", tint = colors.blue, modifier = Modifier.size(16.dp))
                        Text(
                            text = "$participantsCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(meetingUrl))
                        onStatusMessage("Copied room link: $meetingUrl")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy meeting link", tint = colors.gold)
                }
                IconButton(
                    onClick = openRoomInBrowser,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Jitsi in browser", tint = colors.blue)
                }
            }
        }

        // Jitsi Meet Video Area (iframe embed + seamless browser launch option)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("jitsi_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true

                        addJavascriptInterface(
                            JitsiBridge(
                                onParticipantDelta = { count -> participantsCount = count },
                                onRoomReady = { },
                                onHangupRequested = { onLeaveClass() }
                            ),
                            "AtuJitsi"
                        )

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url?.toString().orEmpty()
                                val host = request?.url?.host.orEmpty().lowercase()
                                return if (target.isNotBlank() && !host.contains("jit.si") && !host.contains("jitsi")) {
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                    }
                                    true
                                } else {
                                    false
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                // Never display "Unable to Reach" inside the app; allow instant external browser launch
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                if (request == null) return
                                val camOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                val micOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (camOk && micOk) {
                                    request.grant(request.resources)
                                } else {
                                    pendingPermissionRequest = request
                                    mediaPermissionLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                }
                            }
                        }

                        loadDataWithBaseURL(
                            "https://meet.jit.si",
                            embedHtml,
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewRef = this
                    }
                },
                update = { view -> webViewRef = view }
            )
        }

        // Bottom Interactive Controls Bar: Mic, Camera, Chat, Screen Share, Raise Hand, Leave
        Surface(
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveControlButton(
                    icon = if (micMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    label = if (micMuted) "Unmute" else "Mic",
                    active = !micMuted,
                    activeColor = colors.blue,
                    tag = "live_control_mic",
                    onClick = {
                        micMuted = !micMuted
                        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.executeCommand('toggleAudio');", null)
                        onStatusMessage(if (micMuted) "Microphone muted" else "Microphone unmuted")
                    }
                )
                LiveControlButton(
                    icon = if (cameraOff) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                    label = if (cameraOff) "Cam Off" else "Camera",
                    active = !cameraOff,
                    activeColor = colors.blue,
                    tag = "live_control_camera",
                    onClick = {
                        cameraOff = !cameraOff
                        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.executeCommand('toggleVideo');", null)
                        onStatusMessage(if (cameraOff) "Camera turned off" else "Camera turned on")
                    }
                )
                LiveControlButton(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    label = "Chat",
                    active = showChatSheet,
                    activeColor = colors.gold,
                    tag = "live_control_chat",
                    onClick = {
                        showChatSheet = true
                        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.executeCommand('toggleChat');", null)
                    }
                )
                LiveControlButton(
                    icon = Icons.Filled.PresentToAll,
                    label = "Share",
                    active = screenSharing,
                    activeColor = colors.gold,
                    tag = "live_control_screenshare",
                    onClick = {
                        screenSharing = !screenSharing
                        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.executeCommand('toggleShareScreen');", null)
                        onStatusMessage(if (screenSharing) "Screen share toggled" else "Screen share stopped")
                    }
                )
                LiveControlButton(
                    icon = Icons.Filled.PanTool,
                    label = "Hand",
                    active = handRaised,
                    activeColor = colors.gold,
                    tag = "live_control_raisehand",
                    onClick = {
                        handRaised = !handRaised
                        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.executeCommand('toggleRaiseHand');", null)
                        onStatusMessage(if (handRaised) "Hand raised for lecturer" else "Hand lowered")
                    }
                )
                LiveControlButton(
                    icon = Icons.Filled.CallEnd,
                    label = "Leave",
                    active = true,
                    activeColor = colors.error,
                    tag = "live_control_leave",
                    onClick = {
                        webViewRef?.evaluateJavascript("if (window.jitsiApi) window.jitsiApi.dispose();", null)
                        onLeaveClass()
                    }
                )
            }
        }
    }

    if (showChatSheet) {
        var draft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChatSheet = false },
            containerColor = colors.card,
            title = { Text("Class Chat • ${room.courseCode}", color = colors.goldAccent) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chatMessages.forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.input,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${msg.sender} • ${msg.timeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.goldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Ask lecturer a question…", color = colors.textMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.input,
                                unfocusedContainerColor = colors.input,
                                focusedBorderColor = colors.blue,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val text = draft.trim()
                                if (text.isNotEmpty()) {
                                    chatMessages.add(
                                        LiveChatMessage(
                                            sender = room.participantName,
                                            text = text,
                                            timeLabel = "Just now"
                                        )
                                    )
                                    val quoted = JSONObject.quote(text)
                                    webViewRef?.evaluateJavascript(
                                        "if (window.jitsiApi) window.jitsiApi.executeCommand('sendChatMessage', $quoted);",
                                        null
                                    )
                                    draft = ""
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat", tint = colors.blue)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChatSheet = false }) {
                    Text("Close", color = colors.goldAccent)
                }
            }
        )
    }
}

@Composable
private fun LiveControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val colors = AtuTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) activeColor else colors.input,
            border = BorderStroke(1.dp, if (active) activeColor else colors.border),
            modifier = Modifier
                .size(48.dp)
                .testTag(tag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color.White else colors.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1
        )
    }
}
