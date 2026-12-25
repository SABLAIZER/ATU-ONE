package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtuCatalog
import com.example.data.LibraryBookEntity
import com.example.data.UploaderLeaderboardEntity
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuOfflineStatusBanner
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val libraryFilterTabs = listOf(
    "All",
    "Offline",
    "Textbooks",
    "Storybooks",
    "Lecture Notes",
    "Projects",
    "My Saved"
)

@Composable
fun ELibraryScreen(
    uiState: AtuUiState,
    onToggleSaveBook: (LibraryBookEntity) -> Unit,
    onDownloadBook: (LibraryBookEntity) -> Unit,
    onUploadBook: (
        title: String,
        courseCode: String,
        level: String,
        category: String,
        description: String,
        pdfUri: String,
        driveLink: String
    ) -> Unit,
    onStatusMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val readerPrefs = remember(context) {
        context.getSharedPreferences("atu_elibrary_prefs", android.content.Context.MODE_PRIVATE)
    }
    var lastReadBookId by remember {
        mutableStateOf(readerPrefs.getString("last_read_book_id", "").orEmpty())
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("All") }
    var readingBook by remember { mutableStateOf<LibraryBookEntity?>(null) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var rewardBannerVisible by remember { mutableStateOf(false) }

    val openBook: (LibraryBookEntity) -> Unit = { book ->
        lastReadBookId = book.id
        readerPrefs.edit()
            .putString("last_read_book_id", book.id)
            .putLong("last_read_book_at", System.currentTimeMillis())
            .apply()
        readingBook = book
    }

    val lastReadBook = remember(uiState.libraryBooks, lastReadBookId) {
        if (lastReadBookId.isBlank()) null
        else uiState.libraryBooks.find { it.id == lastReadBookId }
    }

    val filteredBooks = remember(uiState.libraryBooks, searchQuery, selectedTab) {
        uiState.libraryBooks.filter { book ->
            val tabMatches = when (selectedTab) {
                "All" -> true
                "Offline" -> book.isDownloaded
                "My Saved" -> book.isSaved
                else -> book.category.equals(selectedTab, ignoreCase = true)
            }
            val q = searchQuery.trim()
            val queryMatches = q.isBlank() ||
                book.title.contains(q, ignoreCase = true) ||
                book.courseCode.contains(q, ignoreCase = true) ||
                book.authorOrUploader.contains(q, ignoreCase = true) ||
                book.category.contains(q, ignoreCase = true)
            tabMatches && queryMatches
        }
    }
    val offlineBookCount = remember(uiState.libraryBooks) {
        uiState.libraryBooks.count { it.isDownloaded }
    }

    if (readingBook != null) {
        val currentBook = uiState.libraryBooks.find { it.id == readingBook!!.id } ?: readingBook!!
        InAppBookReaderScreen(
            book = currentBook,
            onToggleSave = { onToggleSaveBook(currentBook) },
            onDownload = { onDownloadBook(currentBook) },
            onStatusMessage = onStatusMessage,
            onClose = { readingBook = null }
        )
        return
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
                title = "ATU ONE E-Library",
                onBack = onBack,
                trailingAction = {
                    AtuBadge(
                        text = "${uiState.libraryBooks.size} Books",
                        backgroundColor = colors.goldContainer,
                        contentColor = colors.goldAccent
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!uiState.isOnline) {
                    item {
                        AtuOfflineStatusBanner(
                            isOnline = uiState.isOnline,
                            cachedSummary = "${uiState.libraryBooks.size} books cached • $offlineBookCount marked offline"
                        )
                    }
                }

                if (rewardBannerVisible) {
                    item {
                        AtuSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = colors.gold,
                            containerColor = colors.goldContainer
                        ) {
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
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.goldAccent)
                                    Text(
                                        text = "Thank you! You earned +50 Points",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.goldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(onClick = { rewardBannerVisible = false }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss reward", tint = colors.goldAccent)
                                }
                            }
                        }
                    }
                }

                if (lastReadBook != null) {
                    item {
                        AtuSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("elibrary_resume_reading_card"),
                            borderColor = colors.gold.copy(alpha = 0.65f),
                            onClick = { openBook(lastReadBook) }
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
                                            icon = Icons.AutoMirrored.Filled.MenuBook,
                                            tint = colors.gold,
                                            backgroundColor = colors.goldContainer,
                                            sizeDp = 42
                                        )
                                        Column {
                                            Text(
                                                text = "Continue Reading",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.goldAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = lastReadBook.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${lastReadBook.courseCode} • ${lastReadBook.pages} pages" +
                                                    if (lastReadBook.isDownloaded) " • Offline Ready" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            lastReadBookId = ""
                                            readerPrefs.edit().remove("last_read_book_id").remove("last_read_book_at").apply()
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("elibrary_resume_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Hide continue reading card",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = { openBook(lastReadBook) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.gold,
                                        contentColor = AtuNavyDeep
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("elibrary_resume_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Resume Reading", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search title, course code (INF101, MATH103) or lecturer…",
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
                            .testTag("elibrary_search_bar")
                    )
                }

                // Filter Tabs
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("elibrary_filter_tabs")
                    ) {
                        items(libraryFilterTabs) { tab ->
                            AtuFilterPill(
                                label = tab,
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }
                }

                // Top 3 Uploaders Leaderboard
                if (uiState.topUploaders.isNotEmpty()) {
                    item {
                        TopUploadersLeaderboardCard(uploaders = uiState.topUploaders.take(3))
                    }
                }

                item {
                    AtuSectionHeader(
                        title = if (selectedTab == "All") "Library Collection" else selectedTab,
                        subtitle = "${filteredBooks.size} available in ATU ONE E-Library"
                    )
                }

                if (filteredBooks.isEmpty()) {
                    item {
                        AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = colors.gold,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = when (selectedTab) {
                                        "Offline" -> "No offline books downloaded yet"
                                        "My Saved" -> "No saved books yet"
                                        else -> "No matching books found"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = when (selectedTab) {
                                        "Offline" -> "Tap DOWNLOAD on any book to store it in Room for offline reading."
                                        "My Saved" -> "Tap SAVE on any textbook, storybook, or note to keep it handy."
                                        else -> "Try another course code or upload your own study material below."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(filteredBooks, key = { it.id }) { book ->
                        LibraryBookCard(
                            book = book,
                            onReadNow = { openBook(book) },
                            onSave = { onToggleSaveBook(book) },
                            onDownload = { onDownloadBook(book) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(6.dp)) }
            }

            // Big Gold UPLOAD BOOK Button pinned cleanly at bottom
            Surface(
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Button(
                        onClick = { showUploadDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("elibrary_upload_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = AtuNavyDeep
                        )
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "UPLOAD BOOK (+50 Points)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        UploadBookDialog(
            onSubmit = { title, code, level, category, desc, pdfUri, driveLink ->
                onUploadBook(title, code, level, category, desc, pdfUri, driveLink)
                showUploadDialog = false
                rewardBannerVisible = true
            },
            onDismiss = { showUploadDialog = false }
        )
    }
}

@Composable
private fun TopUploadersLeaderboardCard(
    uploaders: List<UploaderLeaderboardEntity>
) {
    val colors = AtuTheme.colors
    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("elibrary_leaderboard_card"),
        borderColor = colors.gold.copy(alpha = 0.55f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.gold)
                Column {
                    Text(
                        text = "Top Student Uploaders",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Share notes & earn +50 Points per upload",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uploaders.forEachIndexed { index, uploader ->
                    val rankLabel = "#${index + 1}"
                    val accent = when (index) {
                        0 -> colors.goldAccent
                        1 -> colors.blue
                        else -> colors.success
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.input,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rankLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${uploader.points} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = uploader.studentName,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uploader.booksUploaded} books",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryBookCard(
    book: LibraryBookEntity,
    onReadNow: () -> Unit,
    onSave: () -> Unit,
    onDownload: () -> Unit
) {
    val colors = AtuTheme.colors
    val coverColor = Color(book.coverColorHex)
    val coverBrush = Brush.verticalGradient(
        listOf(coverColor, coverColor.copy(alpha = 0.72f))
    )

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("elibrary_book_${book.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Colorful Book Cover with big Course Code
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(82.dp)
                        .height(112.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(coverBrush)
                            .padding(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ATU ONE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = book.courseCode,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = book.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtuBadge(
                            text = "${book.courseCode} • ${book.level}",
                            backgroundColor = colors.blueContainer,
                            contentColor = colors.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = "Rating", tint = colors.gold, modifier = Modifier.size(15.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", book.rating),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = book.authorOrUploader,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${book.pages} pages • ${book.downloads} downloads • ${book.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Buttons: READ NOW, SAVE, DOWNLOAD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onReadNow,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.blue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("READ NOW", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(1.dp, if (book.isSaved) colors.gold else colors.border)
                ) {
                    Icon(
                        imageVector = if (book.isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Save book",
                        tint = if (book.isSaved) colors.gold else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (book.isSaved) "SAVED" else "SAVE",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (book.isSaved) colors.goldAccent else colors.textPrimary,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(1.dp, if (book.isDownloaded) colors.success else colors.border)
                ) {
                    Icon(
                        imageVector = if (book.isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                        contentDescription = "Download book",
                        tint = if (book.isDownloaded) colors.success else colors.blue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (book.isDownloaded) "OFFLINE" else "DOWNLOAD",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (book.isDownloaded) colors.success else colors.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InAppBookReaderScreen(
    book: LibraryBookEntity,
    onToggleSave: () -> Unit,
    onDownload: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val colors = AtuTheme.colors

    var nightMode by remember { mutableStateOf(colors.isDark) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var currentPageIndex by remember { mutableIntStateOf(0) }

    var pdfPageCount by remember { mutableIntStateOf(0) }
    var renderedPdfBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val hasLocalPdf = book.cachedFilePath.isNotBlank() || book.pdfUri.isNotBlank()

    // Try opening app-cached PDF File first, then SAF pdfUri with Android PdfRenderer
    val pdfHolder = remember(book.cachedFilePath, book.pdfUri) {
        if (!hasLocalPdf) null
        else runCatching {
            val cachedFile = if (book.cachedFilePath.isNotBlank()) File(book.cachedFilePath) else null
            val pfd = when {
                cachedFile != null && cachedFile.exists() ->
                    ParcelFileDescriptor.open(cachedFile, ParcelFileDescriptor.MODE_READ_ONLY)
                book.pdfUri.isNotBlank() ->
                    context.contentResolver.openFileDescriptor(Uri.parse(book.pdfUri), "r")
                else -> null
            }
            if (pfd != null) pfd to PdfRenderer(pfd) else null
        }.getOrNull()
    }

    DisposableEffect(pdfHolder) {
        pdfPageCount = pdfHolder?.second?.pageCount ?: 0
        onDispose {
            runCatching { pdfHolder?.second?.close() }
            runCatching { pdfHolder?.first?.close() }
        }
    }

    LaunchedEffect(pdfHolder, currentPageIndex) {
        val renderer = pdfHolder?.second
        if (renderer != null && renderer.pageCount > 0) {
            val safeIndex = currentPageIndex.coerceIn(0, renderer.pageCount - 1)
            renderedPdfBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    renderer.openPage(safeIndex).use { page ->
                        val width = (page.width * 2).coerceIn(600, 1800)
                        val height = (page.height * 2).coerceIn(800, 2600)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
    }

    val textPages = remember(book.id, book.samplePagesText) {
        val raw = book.samplePagesText.split("|||PAGE|||").filter { it.isNotBlank() }
        if (raw.isNotEmpty()) raw else listOf(
            "${book.title}\nBy ${book.authorOrUploader}\n\n${book.description}\n\nCourse: ${book.courseCode} • ${book.level} • ${book.pages} pages"
        )
    }

    val totalPages = if (pdfPageCount > 0) pdfPageCount else textPages.size

    BackHandler(onBack = onClose)

    val readerBg = if (nightMode) Color(0xFF071224) else Color(0xFFFAF6EE)
    val readerCardBg = if (nightMode) Color(0xFF0E203E) else Color.White
    val readerTextColor = if (nightMode) Color(0xFFF3F6FC) else Color(0xFF1A2233)
    val readerSecondaryColor = if (nightMode) Color(0xFFAEC0DB) else Color(0xFF4C5970)
    val barBg = if (nightMode) Color(0xFF0A1931) else Color(0xFFEDE7DA)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Reader Top Toolbar
        Surface(
            color = barBg,
            border = BorderStroke(1.dp, if (nightMode) colors.border else Color(0xFFD6CEBD)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_close_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close reader", tint = readerTextColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = readerTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${book.courseCode} • Page ${currentPageIndex + 1} of $totalPages (${book.pages} total)",
                        style = MaterialTheme.typography.labelSmall,
                        color = readerSecondaryColor,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { nightMode = !nightMode },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_night_mode_button")
                ) {
                    Icon(
                        imageVector = if (nightMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "Toggle reader night mode",
                        tint = if (nightMode) colors.gold else colors.blue
                    )
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (book.isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Bookmark book",
                        tint = if (book.isSaved) colors.gold else readerSecondaryColor
                    )
                }
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (book.isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                        contentDescription = "Download offline",
                        tint = if (book.isDownloaded) colors.success else colors.blue
                    )
                }
            }
        }

        // Reader Canvas Area (PDF page or formatted multi-page book)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = readerCardBg,
                border = BorderStroke(1.dp, if (nightMode) colors.border else Color(0xFFD8D0C0)),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (renderedPdfBitmap != null) {
                        Image(
                            bitmap = renderedPdfBitmap!!,
                            contentDescription = "PDF Page ${currentPageIndex + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth((zoomScale.coerceIn(0.6f, 1.5f) / 1.5f).coerceIn(0.65f, 1f))
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        val pageText = textPages[currentPageIndex.coerceIn(0, textPages.lastIndex)]
                        Text(
                            text = "PAGE ${currentPageIndex + 1} / $totalPages",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pageText,
                            color = readerTextColor,
                            fontSize = (16f * zoomScale).sp,
                            lineHeight = (24f * zoomScale).sp
                        )
                        if (book.driveLink.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    val ok = runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(book.driveLink)))
                                    }.isSuccess
                                    if (!ok) onStatusMessage("Invalid Drive link")
                                },
                                border = BorderStroke(1.dp, colors.blue)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Attached Drive PDF", color = colors.blue)
                            }
                        }
                    }
                }
            }
        }

        // Reader Bottom Controls: Prev Page, Page Indicator, Zoom Out/In, Next Page
        Surface(
            color = barBg,
            border = BorderStroke(1.dp, if (nightMode) colors.border else Color(0xFFD6CEBD)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                    enabled = currentPageIndex > 0,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous page",
                        tint = if (currentPageIndex > 0) readerTextColor else readerSecondaryColor.copy(alpha = 0.4f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.75f) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_zoom_out")
                    ) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out", tint = readerTextColor)
                    }
                    Text(
                        text = "${(zoomScale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = readerTextColor,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.8f) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_zoom_in")
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in", tint = readerTextColor)
                    }
                }

                Text(
                    text = "${currentPageIndex + 1} / $totalPages",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.goldAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("reader_page_number")
                )

                IconButton(
                    onClick = { if (currentPageIndex < totalPages - 1) currentPageIndex++ },
                    enabled = currentPageIndex < totalPages - 1,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_next_page")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next page",
                        tint = if (currentPageIndex < totalPages - 1) readerTextColor else readerSecondaryColor.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadBookDialog(
    onSubmit: (
        title: String,
        courseCode: String,
        level: String,
        category: String,
        description: String,
        pdfUri: String,
        driveLink: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = AtuTheme.colors

    var title by remember { mutableStateOf("") }
    var courseCode by remember { mutableStateOf(AtuCatalog.libraryCourseCodes.first()) }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var level by remember { mutableStateOf("Level 100") }
    var category by remember { mutableStateOf(AtuCatalog.libraryCategories.first()) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var pickedPdfUri by remember { mutableStateOf("") }
    var pickedPdfLabel by remember { mutableStateOf("") }
    var driveLink by remember { mutableStateOf("") }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            pickedPdfUri = uri.toString()
            pickedPdfLabel = uri.lastPathSegment?.substringAfterLast("/") ?: "Selected PDF"
        }
    }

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
        title = { Text("Upload Book / Notes (+50 Points)", color = colors.goldAccent) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Book / Note Title") },
                    placeholder = { Text("e.g. INF103 Database Revision Notes", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.testTag("upload_book_title_input")
                )

                // Course Code Dropdown
                ExposedDropdownMenuBox(
                    expanded = courseMenuExpanded,
                    onExpandedChange = { courseMenuExpanded = !courseMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Course Code") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded) },
                        colors = fieldColors,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = courseMenuExpanded,
                        onDismissRequest = { courseMenuExpanded = false }
                    ) {
                        AtuCatalog.libraryCourseCodes.forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code) },
                                onClick = {
                                    courseCode = code
                                    courseMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text("Level", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Level 100", "Level 200", "Level 300", "Level 400", "All Levels")) { lvl ->
                        AtuFilterPill(
                            label = lvl,
                            selected = level == lvl,
                            onClick = { level = lvl }
                        )
                    }
                }

                // Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Resource Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                        colors = fieldColors,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        AtuCatalog.libraryCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    placeholder = { Text("Topics covered, semester, edition…", color = colors.textMuted) },
                    minLines = 2,
                    maxLines = 3,
                    colors = fieldColors
                )

                OutlinedButton(
                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.blue)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (pickedPdfLabel.isNotBlank()) "PDF: $pickedPdfLabel" else "Upload PDF from Device",
                        color = colors.blue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedTextField(
                    value = driveLink,
                    onValueChange = { driveLink = it },
                    label = { Text("Or Paste Drive Link") },
                    placeholder = { Text("https://drive.google.com/...", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSubmit(title, courseCode, level, category, description, pickedPdfUri, driveLink)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.gold, contentColor = AtuNavyDeep),
                modifier = Modifier.testTag("upload_book_submit_button")
            ) {
                Text("Upload", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
