package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,
    val title: String,
    val credits: Int,
    val grade: String,
    val semester: String = "Sem 1",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_papers")
data class DownloadedPaperEntity(
    @PrimaryKey val paperId: String,
    val downloadedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val subtitle: String,
    val amountGhs: Double,
    val isCredit: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "campus_bookmarks")
data class CampusBookmarkEntity(
    @PrimaryKey val itemId: String,
    val category: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "student_accounts")
data class StudentAccountEntity(
    @PrimaryKey val studentId: String,
    val email: String,
    val phoneNumber: String,
    val fullName: String,
    val passwordSalt: String,
    val passwordHash: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "timetable_classes")
data class TimetableClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayOfWeek: String,
    val courseCode: String,
    val courseTitle: String,
    val timeSlot: String,
    val lecturer: String,
    val room: String,
    val entryType: String = ENTRY_CLASS,
    val eventDateLabel: String = "",
    val eventTimestampMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 15,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isPlannerEvent: Boolean
        get() = entryType == ENTRY_EXAM || entryType == ENTRY_DEADLINE

    companion object {
        const val ENTRY_CLASS = "CLASS"
        const val ENTRY_EXAM = "EXAM"
        const val ENTRY_DEADLINE = "DEADLINE"
    }
}

@Entity(tableName = "marketplace_items")
data class MarketplaceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,
    val priceGhs: Int,
    val sellerName: String,
    val sellerLevel: String,
    val whatsappNumber: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "library_books")
data class LibraryBookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val authorOrUploader: String,
    val courseCode: String,
    val level: String,
    val category: String,
    val pages: Int,
    val downloads: Int,
    val rating: Double,
    val description: String,
    val coverColorHex: Long,
    val isSaved: Boolean = false,
    val isDownloaded: Boolean = false,
    val pdfUri: String = "",
    val driveLink: String = "",
    val samplePagesText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "library_leaderboard")
data class UploaderLeaderboardEntity(
    @PrimaryKey val studentId: String,
    val studentName: String,
    val booksUploaded: Int,
    val points: Int,
    val updatedAt: Long = System.currentTimeMillis()
)
