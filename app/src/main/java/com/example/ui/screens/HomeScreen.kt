package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AtuCatalog
import com.example.data.CampusAnnouncement
import com.example.data.TimetableClassEntity
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuBrandMark
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuOfflineStatusBanner
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuStudentAvatar
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuThemeToggleButton
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.example.utils.AnnouncementFilterUtils
import com.example.utils.TimetableUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(
    uiState: AtuUiState,
    listState: LazyListState = rememberLazyListState(),
    scrollResetTick: Int = 0,
    onToggleTheme: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenTimetableForDay: (String) -> Unit,
    onAddPlannerEvent: (
        entryType: String,
        dayOfWeek: String,
        courseCode: String,
        title: String,
        dateLabel: String,
        eventTimestampMillis: Long,
        timeSlot: String,
        location: String,
        reminderEnabled: Boolean,
        reminderLeadMinutes: Int
    ) -> Unit,
    onTogglePlannerReminder: (TimetableClassEntity) -> Unit,
    onDeletePlannerEvent: (Int) -> Unit,
    onSendTestExamAlert: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onOpenCgpa: () -> Unit,
    onOpenPastQuestions: () -> Unit,
    onOpenHostels: () -> Unit,
    onOpenStudentPortal: () -> Unit,
    onOpenCampusMap: (locationId: String?, cibtMode: Boolean) -> Unit,
    onOpenLiveClass: () -> Unit,
    onOpenELibrary: () -> Unit,
    onOpenProfile: () -> Unit,
    onNotifyMeNextUpdate: (String) -> Unit,
    onDismissWhatsNew: () -> Unit,
    onDismissWelcomeBack: () -> Unit = {}
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedAnnouncement by remember { mutableStateOf<CampusAnnouncement?>(null) }
    var plannerFilter by remember { mutableStateOf("All") }
    var plannerExpanded by remember { mutableStateOf(false) }
    var announcementsExpanded by remember { mutableStateOf(false) }
    var announcementSearch by remember { mutableStateOf("") }
    var announcementCategory by remember { mutableStateOf(AnnouncementFilterUtils.FILTER_ALL) }
    var showAddPlannerDialog by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
        if (!granted) {
            onStatusMessage("Saved reminder in app; enable notifications in Settings for lock-screen alerts")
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

    LaunchedEffect(scrollResetTick) {
        if (scrollResetTick > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val todayKey = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            else -> "Mon"
        }
    }

    val todaysClasses = remember(uiState.timetableClasses, todayKey) {
        uiState.timetableClasses.filter { it.dayOfWeek == todayKey }
    }

    val nextClassInfo = remember(uiState.timetableClasses, uiState.campusLocations) {
        TimetableUtils.findNextClass(uiState.timetableClasses, uiState.campusLocations)
    }

    val filteredPlannerEvents = remember(uiState.plannerEvents, plannerFilter) {
        when (plannerFilter) {
            "Exams" -> uiState.plannerEvents.filter { it.entryType == TimetableClassEntity.ENTRY_EXAM }
            "Deadlines" -> uiState.plannerEvents.filter { it.entryType == TimetableClassEntity.ENTRY_DEADLINE }
            else -> uiState.plannerEvents
        }
    }

    val matchingCourses = remember(searchQuery, uiState.pastQuestionCourses) {
        if (searchQuery.isBlank()) emptyList()
        else if (uiState.pastQuestionCourses.isNotEmpty()) {
            uiState.pastQuestionCourses.filter {
                it.code.contains(searchQuery, ignoreCase = true) ||
                    it.title.contains(searchQuery, ignoreCase = true)
            }.map { it.code to it.title }
        } else {
            AtuCatalog.pastQuestionCourses.filter {
                it.code.contains(searchQuery, ignoreCase = true) ||
                    it.title.contains(searchQuery, ignoreCase = true)
            }.map { it.code to it.title }
        }
    }

    val matchingHostels = remember(searchQuery, uiState.hostels) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val source = uiState.hostels.ifEmpty { AtuCatalog.hostels }
            source.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.address.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val matchingPlanner = remember(searchQuery, uiState.plannerEvents) {
        if (searchQuery.isBlank()) emptyList()
        else uiState.plannerEvents.filter {
            it.courseCode.contains(searchQuery, ignoreCase = true) ||
                it.courseTitle.contains(searchQuery, ignoreCase = true) ||
                it.room.contains(searchQuery, ignoreCase = true)
        }
    }

    val matchingLocations = remember(searchQuery, uiState.campusLocations) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val source = uiState.campusLocations.ifEmpty { AtuCatalog.campusLocations }
            source.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.shortLabel.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true) ||
                    it.roomsAndServices.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val matchingBooks = remember(searchQuery, uiState.libraryBooks) {
        if (searchQuery.isBlank()) emptyList()
        else uiState.libraryBooks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.courseCode.contains(searchQuery, ignoreCase = true) ||
                it.authorOrUploader.contains(searchQuery, ignoreCase = true)
        }
    }

    val studentName = uiState.session.fullName.ifBlank { "Student" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AtuBrandMark(compact = true)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Hello, $studentName 👋",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.session.program} • ${uiState.session.level}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AtuThemeToggleButton(
                            isDarkTheme = uiState.session.isDarkTheme,
                            onToggle = onToggleTheme
                        )
                        AtuStudentAvatar(
                            photoPath = uiState.session.profilePhotoPath,
                            contentDescription = "Open Profile",
                            sizeDp = 48,
                            modifier = Modifier
                                .clickable(onClick = onOpenProfile)
                                .testTag("home_profile_avatar")
                        )
                    }
                }
            }

            if (uiState.showWelcomeBackBanner) {
                item {
                    AtuSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_welcome_back_banner"),
                        borderColor = colors.gold.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Welcome back, $studentName!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.session.program} • ${uiState.session.level} (${uiState.session.studentId.ifBlank { "ATU Student" }})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onDismissWelcomeBack,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss welcome message",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!uiState.isOnline) {
                item {
                    val offlineBooks = remember(uiState.libraryBooks) {
                        uiState.libraryBooks.count { it.isDownloaded }
                    }
                    val offlinePdfs = remember(uiState.pastQuestionPdfs, uiState.downloadedPaperIds) {
                        uiState.pastQuestionPdfs.count {
                            it.isDownloaded || uiState.downloadedPaperIds.contains(it.id)
                        }
                    }
                    val latestSyncMillis = remember(uiState.cacheStatuses) {
                        uiState.cacheStatuses.maxOfOrNull { it.lastSyncedAt } ?: 0L
                    }
                    val lastSyncedLabel = remember(latestSyncMillis) {
                        if (latestSyncMillis <= 0L) ""
                        else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(latestSyncMillis))
                    }
                    AtuOfflineStatusBanner(
                        isOnline = uiState.isOnline,
                        cachedSummary = "${uiState.timetableClasses.size} timetable • $offlineBooks books • $offlinePdfs papers ready",
                        lastSyncedLabel = lastSyncedLabel
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search classes, exams, deadlines, hostels…",
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.blue)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar")
                )
            }

            if (searchQuery.isNotBlank()) {
                item {
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.blue.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Search Results",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.goldAccent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (matchingCourses.isEmpty() && matchingHostels.isEmpty() && matchingPlanner.isEmpty() && matchingLocations.isEmpty() && matchingBooks.isEmpty()) {
                            Text(
                                text = "No matching items for \"$searchQuery\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                matchingBooks.take(4).forEach { book ->
                                    SearchResultRow(
                                        "E-Library • ${book.courseCode}",
                                        "${book.title} • ${book.authorOrUploader}"
                                    ) { onOpenELibrary() }
                                }
                                matchingLocations.forEach { loc ->
                                    SearchResultRow(
                                        "Campus Map • ${loc.shortLabel}",
                                        "${loc.name} (${loc.distanceLabel})"
                                    ) { onOpenCampusMap(loc.id, loc.isCibt) }
                                }
                                matchingPlanner.forEach { ev ->
                                    val tag = if (ev.entryType == TimetableClassEntity.ENTRY_EXAM) "Exam" else "Deadline"
                                    SearchResultRow(
                                        "$tag • ${ev.courseCode} (${ev.dayOfWeek})",
                                        "${ev.courseTitle} • ${ev.eventDateLabel}"
                                    ) { onOpenTimetableForDay(ev.dayOfWeek) }
                                }
                                matchingCourses.forEach { (code, title) ->
                                    SearchResultRow("Past Questions • $code", title, onOpenPastQuestions)
                                }
                                matchingHostels.forEach { hostel ->
                                    SearchResultRow("Hostel • ${hostel.name}", "GHS ${hostel.pricePerSemesterGhs}/sem", onOpenHostels)
                                }
                            }
                        }
                    }
                }
            }

            if (searchQuery.isBlank()) {
                item {
                    val campusSpots = uiState.campusLocations.ifEmpty { AtuCatalog.campusLocations }
                    val hardToFindCount = campusSpots.count { it.hardToFind }
                    FresherQuickStartCard(
                        hardToFindCount = hardToFindCount,
                        totalLocationsCount = campusSpots.size,
                        onFindBlock = { onOpenCampusMap(null, false) },
                        onWayToCibt = { onOpenCampusMap("loc_cibt", true) },
                        onOpenTimetable = onOpenTimetable,
                        onOpenELibrary = onOpenELibrary
                    )
                }
            }

            // Card 1: Smart Next Class alongside Live Exam Countdown (side-by-side on wide screens, stacked on phones)
            item {
                val accent = when {
                    nextClassInfo?.isLiveNow == true -> colors.success
                    nextClassInfo?.startsSoon == true -> colors.gold
                    else -> colors.blue
                }
                val nextClassCard: @Composable (Modifier) -> Unit = { cardMod ->
                    AtuSurfaceCard(
                        modifier = cardMod
                            .fillMaxWidth()
                            .testTag("home_todays_classes_card"),
                        borderColor = accent.copy(alpha = 0.65f),
                        onClick = onOpenTimetable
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
                                AtuIconCircle(
                                    icon = Icons.Filled.CalendarMonth,
                                    tint = accent,
                                    backgroundColor = accent.copy(alpha = 0.16f),
                                    sizeDp = 42
                                )
                                Column {
                                    Text(
                                        text = if (nextClassInfo != null) "Next Class" else "Today's Classes",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$todayKey • ${todaysClasses.size} today • ${AtuCatalog.programShortCode(uiState.session.program)} ${uiState.session.level}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.goldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "Schedule",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.blue,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val info = nextClassInfo
                        if (info == null) {
                            Text(
                                text = "No classes scheduled yet. Tap to add your Mon–Fri timetable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.input,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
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
                                            AtuBadge(
                                                text = info.statusLabel,
                                                backgroundColor = accent.copy(alpha = 0.16f),
                                                contentColor = if (info.startsSoon) colors.goldAccent else accent
                                            )
                                            Text(
                                                text = info.entry.timeSlot,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        Text(
                                            text = "${info.entry.courseCode} • ${info.entry.courseTitle}",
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
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = colors.goldAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = buildString {
                                                    append(info.entry.room)
                                                    val hint = info.matchedLocation?.floorLevel?.takeIf { it.isNotBlank() }
                                                        ?: info.matchedLocation?.landmarkHint?.takeIf { it.isNotBlank() }
                                                    if (hint != null) append(" • $hint")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onOpenCampusMap(
                                                info.matchedLocation?.id,
                                                info.matchedLocation?.isCibt == true
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.blue,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .height(48.dp)
                                            .testTag("home_find_next_class_map_button")
                                    ) {
                                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Find on Map", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenTimetable,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.gold),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .height(48.dp)
                                            .testTag("home_open_full_timetable_button")
                                    ) {
                                        Text("Timetable", color = colors.goldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                val examCard: @Composable (Modifier) -> Unit = { cardMod ->
                    HomeExamCountdownCard(
                        plannerEvents = uiState.plannerEvents,
                        campusLocations = uiState.campusLocations,
                        onAddExam = { showAddPlannerDialog = true },
                        onOpenExamDayOnTimetable = onOpenTimetableForDay,
                        onFindExamHallOnMap = { locId, isCibt ->
                            onOpenCampusMap(locId, isCibt)
                        },
                        modifier = cardMod
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 560.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            nextClassCard(Modifier.weight(1f))
                            examCard(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            nextClassCard(Modifier)
                            examCard(Modifier)
                        }
                    }
                }
            }

            // Card 2: Collapsible Semester Planner (default collapsed to keep Home short)
            item {
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_semester_planner_card"),
                    borderColor = colors.gold.copy(alpha = 0.6f),
                    onClick = { plannerExpanded = !plannerExpanded }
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
                                icon = Icons.Filled.EventNote,
                                tint = colors.gold,
                                backgroundColor = colors.goldContainer,
                                sizeDp = 42
                            )
                            Column {
                                Text(
                                    text = "Semester Planner",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = null,
                                        tint = colors.blue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${uiState.plannerEvents.size} events • Synced",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.blue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    plannerExpanded = true
                                    showAddPlannerDialog = true
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("planner_add_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add planner event", tint = colors.blue)
                            }
                            Icon(
                                imageVector = if (plannerExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (plannerExpanded) "Collapse planner" else "Expand planner",
                                tint = colors.textSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = plannerExpanded) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(listOf("All", "Exams", "Deadlines")) { tab ->
                            AtuFilterPill(
                                label = tab,
                                selected = plannerFilter == tab,
                                onClick = { plannerFilter = tab }
                            )
                        }
                        item {
                            AtuFilterPill(
                                label = "Test 15m Alert",
                                selected = false,
                                onClick = { runWithNotificationPermission { onSendTestExamAlert() } }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredPlannerEvents.isEmpty()) {
                        Text(
                            text = "No exam dates or project deadlines yet. Tap + Add to set a reminder and sync with your Timetable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredPlannerEvents.forEach { event ->
                                val isExam = event.entryType == TimetableClassEntity.ENTRY_EXAM
                                val countdown = formatCountdownLabel(event.eventTimestampMillis, event.eventDateLabel)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.input,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isExam) colors.error.copy(alpha = 0.45f) else colors.gold.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenTimetableForDay(event.dayOfWeek) }
                                        .testTag("planner_event_${event.id}")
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
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AtuBadge(
                                                    text = if (isExam) "EXAM" else "DEADLINE",
                                                    backgroundColor = if (isExam) colors.error.copy(alpha = 0.16f) else colors.goldContainer,
                                                    contentColor = if (isExam) colors.error else colors.goldAccent
                                                )
                                                AtuBadge(
                                                    text = "${event.courseCode} • ${event.dayOfWeek}",
                                                    backgroundColor = colors.blueContainer,
                                                    contentColor = colors.textPrimary
                                                )
                                            }
                                            Text(
                                                text = countdown,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isExam) colors.error else colors.goldAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Text(
                                            text = event.courseTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = "${event.eventDateLabel.ifBlank { event.dayOfWeek }} • ${event.timeSlot} • ${event.room}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (event.reminderEnabled) {
                                                    "Reminder: ${formatLeadTimeLabel(event.reminderLeadMinutes)} before"
                                                } else {
                                                    "Reminder off"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (event.reminderEnabled) colors.success else colors.textMuted
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        if (!event.reminderEnabled) {
                                                            runWithNotificationPermission { onTogglePlannerReminder(event) }
                                                        } else {
                                                            onTogglePlannerReminder(event)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("planner_bell_${event.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (event.reminderEnabled) {
                                                            Icons.Filled.NotificationsActive
                                                        } else {
                                                            Icons.Outlined.NotificationsNone
                                                        },
                                                        contentDescription = if (event.reminderEnabled) "Disable reminder" else "Enable reminder",
                                                        tint = if (event.reminderEnabled) colors.gold else colors.textMuted,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                                            data = CalendarContract.Events.CONTENT_URI
                                                            putExtra(CalendarContract.Events.TITLE, "${event.courseCode}: ${event.courseTitle}")
                                                            putExtra(CalendarContract.Events.EVENT_LOCATION, event.room)
                                                            putExtra(CalendarContract.Events.DESCRIPTION, "ATU Semester Planner (${event.lecturer}) • ${event.timeSlot}")
                                                            if (event.eventTimestampMillis > 0L) {
                                                                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.eventTimestampMillis)
                                                                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.eventTimestampMillis + 3_600_000L)
                                                            }
                                                        }
                                                        val launched = runCatching { context.startActivity(calIntent) }.isSuccess
                                                        if (!launched) {
                                                            onStatusMessage("Synced with Timetable (${event.dayOfWeek})")
                                                        }
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.EventAvailable,
                                                        contentDescription = "Export to device calendar",
                                                        tint = colors.blue,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeletePlannerEvent(event.id) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DeleteOutline,
                                                        contentDescription = "Delete planner event",
                                                        tint = colors.error,
                                                        modifier = Modifier.size(20.dp)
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
                    }
                }
            }

            // Card 3: GPA Calculator
            item {
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_gpa_card"),
                    borderColor = colors.gold.copy(alpha = 0.55f),
                    onClick = onOpenCgpa
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AtuIconCircle(
                            icon = Icons.Filled.Calculate,
                            tint = colors.gold,
                            backgroundColor = colors.goldContainer,
                            sizeDp = 52
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GPA Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Current CGPA: ${String.format(Locale.US, "%.2f", uiState.gpaSummary.cgpa)} • ${uiState.gpaSummary.classification}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${uiState.courses.size} courses • ${uiState.gpaSummary.totalCredits} credits",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Button(
                            onClick = onOpenCgpa,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.blue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Calculate", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Quick Feature Access: Student Portal, Marketplace, Past Questions, Hostels
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AtuSectionHeader(
                        title = "ATU Campus Hub",
                        subtitle = "Direct access to all student tools"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeFeatureTile(
                            title = "Student Portal",
                            subtitle = "Fees & SIP Links",
                            icon = Icons.Filled.AccountBalance,
                            tint = colors.blue,
                            bg = colors.blueContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_portal_tile"),
                            onClick = onOpenStudentPortal
                        )
                        HomeFeatureTile(
                            title = "Live Class (VClass)",
                            subtitle = "Jitsi Lecture Room",
                            icon = Icons.Filled.VideoCall,
                            tint = colors.gold,
                            bg = colors.goldContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_live_class_tile"),
                            onClick = onOpenLiveClass
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeFeatureTile(
                            title = "E-Library",
                            subtitle = "${uiState.libraryBooks.size} Books & Notes",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            tint = colors.gold,
                            bg = colors.goldContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_elibrary_tile"),
                            onClick = onOpenELibrary
                        )
                        HomeFeatureTile(
                            title = "Past Questions",
                            subtitle = "Offline Course PDFs",
                            icon = Icons.Filled.Description,
                            tint = colors.blue,
                            bg = colors.blueContainer,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenPastQuestions
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeFeatureTile(
                            title = "Hostel Finder",
                            subtitle = "Near ATU Tudu",
                            icon = Icons.Filled.Apartment,
                            tint = colors.blue,
                            bg = colors.blueContainer,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenHostels
                        )
                        val walletProtected = uiState.session.biometricLockEnabled && !uiState.isSensitiveSectionUnlocked
                        HomeFeatureTile(
                            title = "Wallet & Profile",
                            subtitle = if (walletProtected) {
                                "Locked • Tap to unlock"
                            } else {
                                "GHS ${String.format(Locale.US, "%,.0f", uiState.walletBalanceGhs)} • Settings"
                            },
                            icon = if (walletProtected) Icons.Filled.Fingerprint else Icons.Filled.AccountBalanceWallet,
                            tint = colors.gold,
                            bg = colors.goldContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_wallet_profile_tile"),
                            onClick = onOpenProfile
                        )
                    }
                    AtuSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_campus_map_card"),
                        borderColor = colors.blue.copy(alpha = 0.55f),
                        onClick = { onOpenCampusMap("loc_library", false) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AtuIconCircle(
                                    icon = Icons.Filled.Map,
                                    tint = colors.blue,
                                    backgroundColor = colors.blueContainer,
                                    sizeDp = 46
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Campus Map & CIBT Guide",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Locate Library, Lecture Halls, Admin & CIBT Adabraka route",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onOpenCampusMap("loc_library", false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_explore_atu_map_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.blue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ATU Map", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onOpenCampusMap("loc_cibt", true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_way_to_cibt_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.gold)
                                ) {
                                    Icon(
                                        Icons.Filled.DirectionsBus,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Way to CIBT", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Card 4: Collapsible Announcements with Search & Category Filter
            item {
                val announcements = uiState.announcements.ifEmpty { AtuCatalog.announcements }
                val announcementCategories = remember(announcements) {
                    AnnouncementFilterUtils.buildCategories(announcements)
                }
                val filteredAnnouncements = remember(announcements, announcementCategory, announcementSearch) {
                    AnnouncementFilterUtils.filter(announcements, announcementCategory, announcementSearch)
                }
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_announcements_card"),
                    onClick = { announcementsExpanded = !announcementsExpanded }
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
                            AtuIconCircle(
                                icon = Icons.Filled.Campaign,
                                tint = colors.gold,
                                backgroundColor = colors.goldContainer,
                                sizeDp = 40
                            )
                            Column {
                                Text(
                                    text = "Announcements",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (!uiState.isOnline) {
                                        "${announcements.size} notices saved offline"
                                    } else {
                                        "${announcements.size} latest ATU notices"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (!uiState.isOnline) {
                            AtuBadge(
                                text = "Offline Ready",
                                backgroundColor = colors.goldContainer,
                                contentColor = colors.goldAccent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Icon(
                            imageVector = if (announcementsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (announcementsExpanded) "Collapse announcements" else "Expand announcements",
                            tint = colors.textSecondary
                        )
                    }

                    AnimatedVisibility(visible = announcementsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = announcementSearch,
                                onValueChange = { announcementSearch = it },
                                placeholder = {
                                    Text(
                                        "Filter notices by keyword or hall…",
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.blue)
                                },
                                trailingIcon = {
                                    if (announcementSearch.isNotEmpty()) {
                                        IconButton(
                                            onClick = { announcementSearch = "" },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear announcement search", tint = colors.textSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.input,
                                    unfocusedContainerColor = colors.input,
                                    focusedBorderColor = colors.blue,
                                    unfocusedBorderColor = colors.border,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("announcements_search_input")
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(announcementCategories, key = { it }) { cat ->
                                    AtuFilterPill(
                                        label = cat,
                                        selected = announcementCategory.equals(cat, ignoreCase = true),
                                        onClick = { announcementCategory = cat },
                                        modifier = Modifier.testTag("announcement_filter_$cat")
                                    )
                                }
                            }

                            if (filteredAnnouncements.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.input,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No notices match your filter.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                        TextButton(
                                            onClick = {
                                                announcementSearch = ""
                                                announcementCategory = AnnouncementFilterUtils.FILTER_ALL
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("announcements_reset_filters_button")
                                        ) {
                                            Text("Reset Filters", color = colors.blue, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                filteredAnnouncements.forEach { ann ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.input,
                                        border = BorderStroke(
                                            1.dp,
                                            if (ann.isUrgent) colors.gold.copy(alpha = 0.6f) else colors.border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedAnnouncement = ann }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    AtuBadge(
                                                        text = ann.category,
                                                        backgroundColor = if (ann.isUrgent) colors.goldContainer else colors.blueContainer,
                                                        contentColor = if (ann.isUrgent) colors.goldAccent else colors.textPrimary
                                                    )
                                                    Text(
                                                        text = ann.dateLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.goldAccent
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = ann.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = colors.textPrimary
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = ann.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Read notice",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddPlannerDialog) {
        AddSemesterEventDialog(
            onConfirm = { type, day, code, title, dateLabel, timestampMillis, time, location, reminderOn, leadMins ->
                val saveAction = {
                    onAddPlannerEvent(
                        type,
                        day,
                        code,
                        title,
                        dateLabel,
                        timestampMillis,
                        time,
                        location,
                        reminderOn,
                        leadMins
                    )
                    showAddPlannerDialog = false
                }
                if (reminderOn) {
                    runWithNotificationPermission(saveAction)
                } else {
                    saveAction()
                }
            },
            onDismiss = { showAddPlannerDialog = false }
        )
    }

    selectedAnnouncement?.let { ann ->
        AlertDialog(
            onDismissRequest = { selectedAnnouncement = null },
            containerColor = colors.card,
            title = { Text(ann.title, color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${ann.dateLabel} • ${ann.location}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.blue
                    )
                    Text(
                        text = ann.fullDetails,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAnnouncement = null }) {
                    Text("Close", color = colors.goldAccent)
                }
            }
        )
    }

    if (!uiState.session.whatsNewV1Seen) {
        AlertDialog(
            onDismissRequest = onDismissWhatsNew,
            containerColor = colors.card,
            icon = {
                AtuIconCircle(
                    icon = Icons.Filled.NewReleases,
                    tint = colors.goldAccent,
                    backgroundColor = colors.goldContainer,
                    sizeDp = 50
                )
            },
            title = {
                Text(
                    text = "Welcome to ATU ONE",
                    color = colors.goldAccent,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Find any ATU block, canteen, clinic, or CIBT route with live turn-by-turn walking directions, manage your timetable, join VClass, and read E-Library notes offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissWhatsNew,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White),
                    modifier = Modifier.testTag("whats_new_dismiss_button")
                ) {
                    Text("Let's Go", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FresherQuickStartCard(
    hardToFindCount: Int,
    totalLocationsCount: Int,
    onFindBlock: () -> Unit,
    onWayToCibt: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenELibrary: () -> Unit
) {
    val colors = AtuTheme.colors
    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_fresher_quick_start_card"),
        borderColor = colors.gold.copy(alpha = 0.65f)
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
                        icon = Icons.Filled.Map,
                        tint = colors.gold,
                        backgroundColor = colors.goldContainer,
                        sizeDp = 42
                    )
                    Column {
                        Text(
                            text = "New to ATU? Quick Start",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hardToFindCount > 0) {
                                "$totalLocationsCount campus spots • $hardToFindCount with landmark hints"
                            } else {
                                "$totalLocationsCount pinned spots with live walking steps"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                AtuBadge(
                    text = "FRESHERS",
                    backgroundColor = colors.goldContainer,
                    contentColor = colors.goldAccent
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FresherActionChip(
                        label = "Find a Block",
                        icon = Icons.Filled.LocationOn,
                        onClick = onFindBlock,
                        testTag = "fresher_chip_find_block"
                    )
                }
                item {
                    FresherActionChip(
                        label = "Way to CIBT",
                        icon = Icons.Filled.DirectionsBus,
                        onClick = onWayToCibt,
                        testTag = "fresher_chip_cibt"
                    )
                }
                item {
                    FresherActionChip(
                        label = "My Timetable",
                        icon = Icons.Filled.CalendarMonth,
                        onClick = onOpenTimetable,
                        testTag = "fresher_chip_timetable"
                    )
                }
                item {
                    FresherActionChip(
                        label = "E-Library",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        onClick = onOpenELibrary,
                        testTag = "fresher_chip_elibrary"
                    )
                }
            }
        }
    }
}

@Composable
private fun FresherActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = AtuTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.input,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.goldAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSemesterEventDialog(
    onConfirm: (
        entryType: String,
        dayOfWeek: String,
        courseCode: String,
        title: String,
        dateLabel: String,
        eventTimestampMillis: Long,
        timeSlot: String,
        location: String,
        reminderEnabled: Boolean,
        reminderLeadMinutes: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    var entryType by remember { mutableStateOf(TimetableClassEntity.ENTRY_EXAM) }
    var courseCode by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var selectedDateMillis by remember {
        mutableLongStateOf(System.currentTimeMillis() + 7L * 86_400_000L)
    }
    var dayOfWeek by remember { mutableStateOf(weekdayFromUtcMillis(selectedDateMillis)) }
    var timeSlot by remember { mutableStateOf("09:00 AM") }
    var location by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var leadMinutes by remember { mutableIntStateOf(15) }
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDate = remember(selectedDateMillis) {
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(Date(selectedDateMillis))
    }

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
        title = { Text("Add Exam or Deadline", color = colors.goldAccent) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AtuFilterPill(
                        label = "Exam Date",
                        selected = entryType == TimetableClassEntity.ENTRY_EXAM,
                        onClick = { entryType = TimetableClassEntity.ENTRY_EXAM },
                        modifier = Modifier.weight(1f)
                    )
                    AtuFilterPill(
                        label = "Project Deadline",
                        selected = entryType == TimetableClassEntity.ENTRY_DEADLINE,
                        onClick = { entryType = TimetableClassEntity.ENTRY_DEADLINE },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text("Course Code") },
                    placeholder = { Text("e.g. INF 101", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("planner_course_input")
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (entryType == TimetableClassEntity.ENTRY_EXAM) "Exam Title" else "Project Title") },
                    placeholder = {
                        Text(
                            if (entryType == TimetableClassEntity.ENTRY_EXAM) "e.g. End-of-Semester Exam" else "e.g. Database Design Project",
                            color = colors.textMuted
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("planner_title_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.blue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Date: $formattedDate", color = colors.textPrimary)
                }

                Text(
                    text = "Sync to Timetable Day (Mon–Fri)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AtuCatalog.weekDays) { d ->
                        AtuFilterPill(
                            label = d,
                            selected = dayOfWeek == d,
                            onClick = { dayOfWeek = d }
                        )
                    }
                }

                OutlinedTextField(
                    value = timeSlot,
                    onValueChange = { timeSlot = it },
                    label = { Text("Time") },
                    placeholder = { Text("09:00 AM", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (entryType == TimetableClassEntity.ENTRY_EXAM) "Venue / Hall" else "Submission Portal / Room") },
                    placeholder = {
                        Text(
                            if (entryType == TimetableClassEntity.ENTRY_EXAM) "Main Auditorium" else "ATU ONE Portal",
                            color = colors.textMuted
                        )
                    },
                    singleLine = true,
                    colors = fieldColors
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Set Reminder Alert", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Notify before event starts", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AtuNavyDeep,
                            checkedTrackColor = colors.gold
                        )
                    )
                }

                if (reminderEnabled) {
                    Text(
                        text = "Alert Timing (always includes 15m alert)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            listOf(
                                15 to "15 mins",
                                30 to "30 mins",
                                120 to "2 hrs",
                                1440 to "1 day"
                            )
                        ) { (mins, label) ->
                            AtuFilterPill(
                                label = label,
                                selected = leadMinutes == mins,
                                onClick = { leadMinutes = mins }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combinedMillis = combineDateAndTimeSlot(selectedDateMillis, timeSlot)
                    onConfirm(
                        entryType,
                        dayOfWeek,
                        courseCode,
                        title,
                        formattedDate,
                        combinedMillis,
                        timeSlot,
                        location,
                        reminderEnabled,
                        leadMinutes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White),
                modifier = Modifier.testTag("planner_save_button")
            ) {
                Text("Sync & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateMillis = utcMillisToLocalNoon(utcMillis)
                            dayOfWeek = weekdayFromUtcMillis(selectedDateMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = colors.blue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun combineDateAndTimeSlot(dateMillis: Long, timeSlot: String): Long {
    val (hour, minute) = AtuCatalog.parseStartTime(timeSlot)
    val cal = Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun utcMillisToLocalNoon(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return localCal.timeInMillis
}

private fun weekdayFromUtcMillis(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Mon"
        Calendar.TUESDAY -> "Tue"
        Calendar.WEDNESDAY -> "Wed"
        Calendar.THURSDAY -> "Thu"
        Calendar.FRIDAY -> "Fri"
        else -> "Fri"
    }
}

private fun formatCountdownLabel(timestampMillis: Long, fallback: String): String {
    if (timestampMillis <= 0L) return fallback
    val diffDays = ((timestampMillis - System.currentTimeMillis()) / 86_400_000L).toInt()
    return when {
        diffDays < 0 -> "Past"
        diffDays == 0 -> "Today"
        diffDays == 1 -> "Tomorrow"
        else -> "In $diffDays days"
    }
}

private fun formatLeadTimeLabel(leadMinutes: Int): String = when {
    leadMinutes >= 1440 -> "${leadMinutes / 1440} day"
    leadMinutes >= 60 -> "${leadMinutes / 60} hrs"
    else -> "$leadMinutes mins"
}

@Composable
private fun HomeFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AtuTheme.colors
    AtuSurfaceCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AtuIconCircle(icon = icon, tint = tint, backgroundColor = bg, sizeDp = 42)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = AtuTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.input,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.goldAccent)
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = colors.blue,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
