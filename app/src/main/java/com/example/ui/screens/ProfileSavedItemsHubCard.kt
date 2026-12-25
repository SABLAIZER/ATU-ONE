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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AtuCatalog
import com.example.data.LibraryBookEntity
import com.example.data.PastQuestionPdfEntity
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuTheme

private enum class SavedItemKind(val label: String) {
    HOSTEL("Hostel"),
    BOOK("Book"),
    PAPER("Past Q")
}

private data class SavedHubEntry(
    val key: String,
    val kind: SavedItemKind,
    val title: String,
    val subtitle: String,
    val onOpen: () -> Unit,
    val onRemove: () -> Unit
)

@Composable
fun ProfileSavedItemsHubCard(
    uiState: AtuUiState,
    onOpenHostels: () -> Unit,
    onOpenELibrary: () -> Unit,
    onOpenPastQuestions: () -> Unit,
    onRemoveHostelBookmark: (id: String, name: String) -> Unit,
    onRemoveSavedBook: (LibraryBookEntity) -> Unit,
    onRemoveOfflinePaper: (paperId: String, fileName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AtuTheme.colors
    var selectedTab by remember { mutableStateOf("All") }

    val savedHostels = remember(uiState.hostels, uiState.bookmarkIds) {
        val pool = uiState.hostels.ifEmpty { AtuCatalog.hostels }
        pool.filter { uiState.bookmarkIds.contains(it.id) }
    }

    val savedBooks = remember(uiState.libraryBooks) {
        uiState.libraryBooks.filter { it.isSaved }
    }

    val savedPapers = remember(uiState.pastQuestionPdfs, uiState.downloadedPaperIds) {
        val pool = if (uiState.pastQuestionPdfs.isNotEmpty()) {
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
        pool.filter { it.isDownloaded || uiState.downloadedPaperIds.contains(it.id) }
    }

    val totalCount = savedHostels.size + savedBooks.size + savedPapers.size
    val tabs = listOf(
        "All" to totalCount,
        "Hostels" to savedHostels.size,
        "Books" to savedBooks.size,
        "Past Qs" to savedPapers.size
    )

    val displayedEntries = remember(selectedTab, savedHostels, savedBooks, savedPapers) {
        val all = buildList {
            savedHostels.forEach { h ->
                add(
                    SavedHubEntry(
                        key = "hostel_${h.id}",
                        kind = SavedItemKind.HOSTEL,
                        title = h.name,
                        subtitle = "GHS ${h.pricePerSemesterGhs}/sem • ${h.distanceLabel}",
                        onOpen = onOpenHostels,
                        onRemove = { onRemoveHostelBookmark(h.id, h.name) }
                    )
                )
            }
            savedBooks.forEach { b ->
                add(
                    SavedHubEntry(
                        key = "book_${b.id}",
                        kind = SavedItemKind.BOOK,
                        title = b.title,
                        subtitle = "${b.courseCode} • ${b.pages} pages",
                        onOpen = onOpenELibrary,
                        onRemove = { onRemoveSavedBook(b) }
                    )
                )
            }
            savedPapers.forEach { p ->
                add(
                    SavedHubEntry(
                        key = "paper_${p.id}",
                        kind = SavedItemKind.PAPER,
                        title = p.fileName,
                        subtitle = "${p.year} • ${p.semester} • Offline PDF",
                        onOpen = onOpenPastQuestions,
                        onRemove = { onRemoveOfflinePaper(p.id, p.fileName) }
                    )
                )
            }
        }
        when (selectedTab) {
            "Hostels" -> all.filter { it.kind == SavedItemKind.HOSTEL }
            "Books" -> all.filter { it.kind == SavedItemKind.BOOK }
            "Past Qs" -> all.filter { it.kind == SavedItemKind.PAPER }
            else -> all
        }
    }

    AtuSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_saved_items_hub_card"),
        borderColor = colors.gold.copy(alpha = 0.5f)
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
                        icon = Icons.Filled.Bookmark,
                        tint = colors.gold,
                        backgroundColor = colors.goldContainer,
                        sizeDp = 42
                    )
                    Column {
                        Text(
                            text = "Saved Items Hub",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your bookmarked hostels, books & offline papers",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                AtuBadge(
                    text = "$totalCount Saved",
                    backgroundColor = colors.goldContainer,
                    contentColor = colors.goldAccent
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs, key = { it.first }) { (tab, count) ->
                    AtuFilterPill(
                        label = "$tab ($count)",
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("saved_hub_tab_${tab.lowercase().replace(" ", "_")}")
                    )
                }
            }

            if (displayedEntries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.input,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_hub_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (selectedTab) {
                                "Hostels" -> "No saved hostels yet"
                                "Books" -> "No saved E-Library books yet"
                                "Past Qs" -> "No offline past questions yet"
                                else -> "Nothing saved yet"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bookmark hostels, save books, or download past question PDFs to access them fast right here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                when (selectedTab) {
                                    "Hostels" -> onOpenHostels()
                                    "Books" -> onOpenELibrary()
                                    "Past Qs" -> onOpenPastQuestions()
                                    else -> onOpenHostels()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.gold),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = when (selectedTab) {
                                    "Hostels" -> "Browse Hostels"
                                    "Books" -> "Open E-Library"
                                    "Past Qs" -> "Browse Past Qs"
                                    else -> "Explore Hostels"
                                },
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedEntries.forEach { entry ->
                        val icon: ImageVector
                        val tint: Color
                        when (entry.kind) {
                            SavedItemKind.HOSTEL -> {
                                icon = Icons.Filled.Apartment
                                tint = colors.goldAccent
                            }
                            SavedItemKind.BOOK -> {
                                icon = Icons.AutoMirrored.Filled.MenuBook
                                tint = colors.blue
                            }
                            SavedItemKind.PAPER -> {
                                icon = Icons.Filled.PictureAsPdf
                                tint = colors.success
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.input,
                            border = BorderStroke(1.dp, colors.border),
                            onClick = entry.onOpen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_hub_item_${entry.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = entry.kind.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.kind.label} • ${entry.subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = entry.onOpen,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Open", color = colors.blue, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = entry.onRemove,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("saved_hub_remove_${entry.key}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove ${entry.title}",
                                        tint = colors.textMuted,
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
