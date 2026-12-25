package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AtuCatalog
import com.example.data.CourseEntity
import com.example.data.GpaSummary
import com.example.data.PastQuestionCourseEntity
import com.example.data.PastQuestionPdfEntity
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuOfflineStatusBanner
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuTheme
import java.util.Locale

@Composable
fun CgpaCalculatorScreen(
    uiState: AtuUiState,
    onAddCourse: (code: String, title: String, credits: Int, grade: String, semester: String) -> Unit,
    onDeleteCourse: (Int) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    var courseCode by remember { mutableStateOf("") }
    var courseTitle by remember { mutableStateOf("") }
    var selectedCredits by remember { mutableIntStateOf(3) }
    var selectedGrade by remember { mutableStateOf("A") }
    var selectedSemester by remember { mutableStateOf("Sem 1") }
    var semesterFilter by remember { mutableStateOf("All") }
    var showScaleDialog by remember { mutableStateOf(false) }

    val availableSemesters = remember(uiState.courses) {
        com.example.utils.GpaPlannerUtils.distinctSemesters(uiState.courses)
    }
    val effectiveFilter = if (semesterFilter == "All" || availableSemesters.contains(semesterFilter)) {
        semesterFilter
    } else {
        "All"
    }
    val filteredCourses = remember(uiState.courses, effectiveFilter) {
        if (effectiveFilter == "All") uiState.courses
        else uiState.courses.filter { it.semester.trim().ifBlank { "Sem 1" } == effectiveFilter }
    }
    val filteredSummary = remember(filteredCourses) {
        AtuCatalog.calculateGpa(filteredCourses)
    }
    val semesterChoices = listOf("Sem 1", "Sem 2", "Sem 3")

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
                title = "GPA Calculator",
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = { showScaleDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cgpa_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "ATU grading scale",
                            tint = colors.goldAccent
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.blue.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CgpaGaugeRing(
                                gpaSummary = uiState.gpaSummary,
                                sizeDp = 176,
                                largeMode = true
                            )
                            AtuBadge(
                                text = uiState.gpaSummary.classification,
                                backgroundColor = colors.goldContainer,
                                contentColor = colors.goldAccent
                            )
                            Text(
                                text = uiState.gpaSummary.encouragement,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatMiniPill("Courses", "${uiState.courses.size}")
                                StatMiniPill("Credits", "${uiState.gpaSummary.totalCredits}")
                                StatMiniPill(
                                    "Grade Pts",
                                    String.format(Locale.US, "%.1f", uiState.gpaSummary.totalGradePoints)
                                )
                            }
                        }
                    }
                }

                item {
                    TargetGpaPlannerCard(currentSummary = uiState.gpaSummary)
                }

                item {
                    AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Add Course",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )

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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = courseCode,
                                    onValueChange = { courseCode = it },
                                    label = { Text("Code") },
                                    placeholder = { Text("INF 101", color = colors.textMuted) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cgpa_course_code_input")
                                )
                                OutlinedTextField(
                                    value = courseTitle,
                                    onValueChange = { courseTitle = it },
                                    label = { Text("Title") },
                                    placeholder = { Text("Informatics", color = colors.textMuted) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .testTag("cgpa_course_title_input")
                                )
                            }

                            Text(
                                text = "Credit Hours",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1, 2, 3, 4).forEach { credit ->
                                    AtuFilterPill(
                                        label = "$credit Cr",
                                        selected = selectedCredits == credit,
                                        onClick = { selectedCredits = credit },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Text(
                                text = "Grade (ATU 4.0 Scale)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AtuCatalog.gradeScale, key = { it.label }) { option ->
                                    AtuFilterPill(
                                        label = "${option.label} (${option.points})",
                                        selected = selectedGrade == option.label,
                                        onClick = { selectedGrade = option.label }
                                    )
                                }
                            }

                            Text(
                                text = "Semester",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                semesterChoices.forEach { sem ->
                                    AtuFilterPill(
                                        label = sem,
                                        selected = selectedSemester == sem,
                                        onClick = { selectedSemester = sem },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("cgpa_add_sem_${sem.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onAddCourse(courseCode, courseTitle, selectedCredits, selectedGrade, selectedSemester)
                                    if (courseCode.isNotBlank() || courseTitle.isNotBlank()) {
                                        courseCode = ""
                                        courseTitle = ""
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("cgpa_add_course_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.blue,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add Course & Calculate GPA",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    AtuSectionHeader(
                        title = if (effectiveFilter == "All") {
                            "Your Courses (${uiState.courses.size})"
                        } else {
                            "$effectiveFilter Courses (${filteredCourses.size})"
                        },
                        subtitle = if (effectiveFilter == "All") {
                            "GH/ATU Scale: A=4.0, B+=3.5, B=3.0, C+=2.5, C=2.0, D+=1.5, D=1.0, F=0"
                        } else {
                            "Semester GPA: ${String.format(Locale.US, "%.2f", filteredSummary.cgpa)} • ${filteredSummary.totalCredits} Credits (${filteredSummary.classification})"
                        },
                        actionLabel = if (uiState.courses.isNotEmpty()) "Clear All" else null,
                        onActionClick = onClearAll
                    )
                }

                if (availableSemesters.isNotEmpty()) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("cgpa_semester_filter_row")
                        ) {
                            item {
                                AtuFilterPill(
                                    label = "All (${uiState.courses.size})",
                                    selected = effectiveFilter == "All",
                                    onClick = { semesterFilter = "All" },
                                    modifier = Modifier.testTag("cgpa_filter_all")
                                )
                            }
                            items(availableSemesters, key = { it }) { sem ->
                                val semCount = uiState.courses.count {
                                    it.semester.trim().ifBlank { "Sem 1" } == sem
                                }
                                AtuFilterPill(
                                    label = "$sem ($semCount)",
                                    selected = effectiveFilter == sem,
                                    onClick = { semesterFilter = sem },
                                    modifier = Modifier.testTag("cgpa_filter_${sem.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }

                if (filteredCourses.isEmpty()) {
                    item {
                        AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Calculate,
                                    contentDescription = null,
                                    tint = colors.gold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (effectiveFilter == "All") "No courses added yet" else "No courses in $effectiveFilter",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Enter a course code, credits, and grade above to compute your CGPA.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredCourses, key = { it.id }) { course ->
                        CourseRowCard(
                            course = course,
                            onDelete = { onDeleteCourse(course.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showScaleDialog) {
        AlertDialog(
            onDismissRequest = { showScaleDialog = false },
            containerColor = colors.card,
            title = { Text("ATU 4.0 Grading Scale", color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AtuCatalog.gradeScale.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${option.label} — ${option.description}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${option.points}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "First Class: 3.60–4.00 • Second Upper: 3.00–3.59 • Second Lower: 2.50–2.99 • Third Class: 2.00–2.49",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showScaleDialog = false }) {
                    Text("Got it", color = colors.goldAccent)
                }
            }
        )
    }
}

@Composable
private fun CgpaGaugeRing(
    gpaSummary: GpaSummary,
    sizeDp: Int,
    largeMode: Boolean = false
) {
    val colors = AtuTheme.colors
    val targetProgress = (gpaSummary.cgpa / 4.0).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 650),
        label = "cgpa_arc"
    )

    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = if (largeMode) 14.dp.toPx() else 9.dp.toPx()
            drawArc(
                color = colors.border,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(colors.blue, colors.gold, colors.goldAccent)
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.2f", gpaSummary.cgpa),
                style = if (largeMode) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "/ 4.00",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun StatMiniPill(label: String, value: String) {
    val colors = AtuTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.input,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = colors.goldAccent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun CourseRowCard(
    course: CourseEntity,
    onDelete: () -> Unit
) {
    val colors = AtuTheme.colors
    val gradePoints = AtuCatalog.pointsForGrade(course.grade)
    AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (gradePoints >= 3.5) colors.goldContainer else colors.blueContainer,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = course.grade,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (gradePoints >= 3.5) colors.goldAccent else colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${course.code} — ${course.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${course.credits} Credit Hours • ${String.format(Locale.US, "%.1f", gradePoints * course.credits)} pts",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cgpa_delete_course_${course.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete ${course.code}",
                    tint = colors.error
                )
            }
        }
    }
}

@Composable
fun PastQuestionsScreen(
    uiState: AtuUiState,
    listState: LazyListState = rememberLazyListState(),
    scrollResetTick: Int = 0,
    onToggleDownload: (paperId: String, fileName: String) -> Unit
) {
    val colors = AtuTheme.colors
    var selectedCourseId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var savedOfflineOnly by remember { mutableStateOf(false) }
    var previewPdf by remember { mutableStateOf<PastQuestionPdfEntity?>(null) }
    var quizPdf by remember { mutableStateOf<PastQuestionPdfEntity?>(null) }
    val pdfsListState = rememberLazyListState()

    val cachedCourses = remember(uiState.pastQuestionCourses) {
        if (uiState.pastQuestionCourses.isNotEmpty()) {
            uiState.pastQuestionCourses
        } else {
            AtuCatalog.pastQuestionCourses.map {
                PastQuestionCourseEntity(
                    id = it.id,
                    code = it.code,
                    title = it.title,
                    department = it.department,
                    level = it.level
                )
            }
        }
    }

    val cachedPdfsByCourse = remember(uiState.pastQuestionPdfs, uiState.downloadedPaperIds) {
        val rawPdfs = if (uiState.pastQuestionPdfs.isNotEmpty()) {
            uiState.pastQuestionPdfs
        } else {
            AtuCatalog.pastQuestionCourses.flatMap { course ->
                course.pdfs.map { pdf ->
                    PastQuestionPdfEntity(
                        id = pdf.id,
                        courseId = course.id,
                        fileName = pdf.fileName,
                        semester = pdf.semester,
                        year = pdf.year,
                        pages = pdf.pages,
                        sizeLabel = pdf.sizeLabel,
                        questionsSerialized = pdf.sampleQuestions.joinToString(PastQuestionPdfEntity.QUESTION_DELIMITER),
                        isDownloaded = uiState.downloadedPaperIds.contains(pdf.id)
                    )
                }
            }
        }
        rawPdfs.groupBy { it.courseId }
    }

    val selectedCourse = remember(selectedCourseId, cachedCourses) {
        cachedCourses.find { it.id == selectedCourseId }
    }

    val totalSavedPdfs = remember(cachedPdfsByCourse, uiState.downloadedPaperIds) {
        cachedPdfsByCourse.values.flatten().count { it.isDownloaded || uiState.downloadedPaperIds.contains(it.id) }
    }

    LaunchedEffect(scrollResetTick) {
        if (scrollResetTick > 0) {
            if (selectedCourse == null) {
                listState.animateScrollToItem(0)
            } else {
                pdfsListState.animateScrollToItem(0)
            }
        }
    }

    if (selectedCourse != null) {
        BackHandler {
            selectedCourseId = null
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
            if (selectedCourse == null) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Past Questions",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                        AtuBadge(
                            text = "Cached in Room",
                            backgroundColor = colors.success.copy(alpha = 0.16f),
                            contentColor = colors.success,
                            icon = Icons.Filled.CloudDone
                        )
                    }
                    Text(
                        text = "Select a course to view and save past question PDFs offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    AtuOfflineStatusBanner(
                        isOnline = uiState.isOnline,
                        cachedSummary = "${cachedCourses.size} courses • $totalSavedPdfs offline PDFs available"
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter courses (ICT, Maths, Communication…)", color = colors.textMuted) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.blue) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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
                            .testTag("past_questions_search")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AtuFilterPill(
                            label = "All Courses (${cachedCourses.size})",
                            selected = !savedOfflineOnly,
                            onClick = { savedOfflineOnly = false }
                        )
                        AtuFilterPill(
                            label = "Saved Offline ($totalSavedPdfs)",
                            selected = savedOfflineOnly,
                            onClick = { savedOfflineOnly = true },
                            modifier = Modifier.testTag("pq_filter_offline")
                        )
                    }
                }

                val filteredCourses = remember(searchQuery, savedOfflineOnly, cachedCourses, cachedPdfsByCourse, uiState.downloadedPaperIds) {
                    cachedCourses.filter { course ->
                        val matchesQuery = searchQuery.isBlank() ||
                            course.code.contains(searchQuery, ignoreCase = true) ||
                            course.title.contains(searchQuery, ignoreCase = true) ||
                            course.department.contains(searchQuery, ignoreCase = true)
                        val pdfs = cachedPdfsByCourse[course.id].orEmpty()
                        val hasSaved = pdfs.any { it.isDownloaded || uiState.downloadedPaperIds.contains(it.id) }
                        matchesQuery && (!savedOfflineOnly || hasSaved)
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredCourses.isEmpty()) {
                        item {
                            AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (savedOfflineOnly) {
                                        "No past question PDFs saved offline yet. Open any course and tap Download to keep PDFs offline."
                                    } else {
                                        "No courses match \"$searchQuery\"."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        items(filteredCourses, key = { it.id }) { course ->
                            val pdfs = cachedPdfsByCourse[course.id].orEmpty()
                            val savedCount = pdfs.count { it.isDownloaded || uiState.downloadedPaperIds.contains(it.id) }
                            AtuSurfaceCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pq_course_${course.id}"),
                                onClick = { selectedCourseId = course.id }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AtuIconCircle(
                                        icon = Icons.Filled.FolderOpen,
                                        tint = colors.gold,
                                        backgroundColor = colors.goldContainer,
                                        sizeDp = 50
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = course.code,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = course.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            AtuBadge(
                                                text = "${pdfs.size} PDFs",
                                                backgroundColor = colors.blueContainer,
                                                contentColor = colors.textPrimary
                                            )
                                            if (savedCount > 0) {
                                                AtuBadge(
                                                    text = "$savedCount Offline",
                                                    backgroundColor = colors.success.copy(alpha = 0.16f),
                                                    contentColor = colors.success
                                                )
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${course.code} PDFs",
                                        tint = colors.gold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val coursePdfs = cachedPdfsByCourse[selectedCourse.id].orEmpty()
                AtuTopBar(
                    title = "${selectedCourse.code} PDFs",
                    onBack = { selectedCourseId = null }
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${selectedCourse.title} • ${selectedCourse.level}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.goldAccent
                    )
                    AtuOfflineStatusBanner(
                        isOnline = uiState.isOnline,
                        cachedSummary = "Questions & PDFs cached locally in Room"
                    )
                }

                LazyColumn(
                    state = pdfsListState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(coursePdfs, key = { it.id }) { pdf ->
                        val isDownloaded = pdf.isDownloaded || uiState.downloadedPaperIds.contains(pdf.id)
                        AtuSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { previewPdf = pdf }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AtuIconCircle(
                                        icon = Icons.Filled.PictureAsPdf,
                                        tint = colors.gold,
                                        backgroundColor = colors.goldContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pdf.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${pdf.year} • ${pdf.semester} • ${pdf.pages} pages • ${pdf.sizeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { quizPdf = pdf },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.gold),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("pq_quiz_${pdf.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Quiz,
                                            contentDescription = null,
                                            tint = colors.goldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Quick Quiz",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.goldAccent,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    Button(
                                        onClick = { onToggleDownload(pdf.id, pdf.fileName) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDownloaded) colors.success.copy(alpha = 0.16f) else colors.blue,
                                            contentColor = if (isDownloaded) colors.success else Color.White
                                        ),
                                        border = if (isDownloaded) BorderStroke(1.dp, colors.success) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("pq_download_${pdf.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
                                            contentDescription = if (isDownloaded) "Saved offline" else "Download PDF",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isDownloaded) "Offline" else "Download",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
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

    previewPdf?.let { pdf ->
        val isDownloaded = pdf.isDownloaded || uiState.downloadedPaperIds.contains(pdf.id)
        AlertDialog(
            onDismissRequest = { previewPdf = null },
            containerColor = colors.card,
            title = { Text(pdf.fileName, color = colors.goldAccent, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${pdf.year} • ${pdf.semester} • ${pdf.pages} pages" +
                            if (isDownloaded) " • Offline Ready" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDownloaded) colors.success else colors.blue
                    )
                    pdf.sampleQuestionsList().forEach { q ->
                        Surface(
                            color = colors.input,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                text = q,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            quizPdf = pdf
                            previewPdf = null
                        },
                        border = BorderStroke(1.dp, colors.gold),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Quiz", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onToggleDownload(pdf.id, pdf.fileName)
                            previewPdf = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (isDownloaded) "Remove" else "Download")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { previewPdf = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }

    quizPdf?.let { pdf ->
        val courseCode = cachedCourses.find { it.id == pdf.courseId }?.code ?: "ATU"
        PastQuestionQuizDialog(
            courseCode = courseCode,
            pdf = pdf,
            onDismiss = { quizPdf = null }
        )
    }
}
