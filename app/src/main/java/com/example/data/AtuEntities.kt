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
    val program: String = "BTech Applied Informatics (INF)",
    val level: String = "Level 100",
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
    val isUserCustom: Boolean = false,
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
    val cachedFilePath: String = "",
    val downloadedAt: Long = 0L,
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

@Entity(tableName = "cached_pq_courses")
data class PastQuestionCourseEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val department: String,
    val level: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_pq_pdfs")
data class PastQuestionPdfEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val fileName: String,
    val semester: String,
    val year: String,
    val pages: Int,
    val sizeLabel: String,
    val questionsSerialized: String,
    val isDownloaded: Boolean = false,
    val cachedFilePath: String = "",
    val cachedAt: Long = System.currentTimeMillis()
) {
    fun sampleQuestionsList(): List<String> =
        questionsSerialized.split(QUESTION_DELIMITER).filter { it.isNotBlank() }

    companion object {
        const val QUESTION_DELIMITER = "|||Q|||"
    }
}

@Entity(tableName = "cache_sync_status")
data class CacheSyncStatusEntity(
    @PrimaryKey val cacheKey: String,
    val label: String,
    val itemCount: Int,
    val lastSyncedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val KEY_TIMETABLE = "timetable"
        const val KEY_LIBRARY_BOOKS = "library_books"
        const val KEY_PAST_QUESTIONS = "past_questions"
    }
}

@Entity(tableName = "campus_announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val dateLabel: String,
    val location: String,
    val summary: String,
    val fullDetails: String,
    val isUrgent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toCampusAnnouncement(): CampusAnnouncement = CampusAnnouncement(
        id = id,
        title = title,
        category = category,
        dateLabel = dateLabel,
        location = location,
        summary = summary,
        fullDetails = fullDetails,
        isUrgent = isUrgent
    )
}

@Entity(tableName = "campus_hostels")
data class HostelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rating: Double = 4.6,
    val distanceLabel: String,
    val pricePerSemesterGhs: Int,
    val badge: String,
    val amenitiesSerialized: String,
    val nearTudu: Boolean = true,
    val availableNow: Boolean = true,
    val phone: String,
    val whatsappDigits: String,
    val address: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toHostelListing(): HostelListing = HostelListing(
        id = id,
        name = name,
        rating = rating,
        distanceLabel = distanceLabel,
        pricePerSemesterGhs = pricePerSemesterGhs,
        badge = badge,
        amenities = amenitiesSerialized.split(",").map { it.trim() }.filter { it.isNotBlank() },
        nearTudu = nearTudu,
        availableNow = availableNow,
        phone = phone,
        whatsappDigits = whatsappDigits,
        address = address,
        description = description
    )
}

@Entity(tableName = "live_classes")
data class LiveClassEntity(
    @PrimaryKey val id: String,
    val courseCode: String,
    val courseTitle: String,
    val timeLabel: String,
    val lecturer: String,
    val level: String,
    val roomName: String,
    val statusName: String = LiveClassStatus.UPCOMING.name,
    val participantsCount: Int = 18,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val dayOfWeek: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toLiveClassScheduleItem(): LiveClassScheduleItem {
        val statusEnum = when (statusName.uppercase()) {
            LiveClassStatus.LIVE_NOW.name -> LiveClassStatus.LIVE_NOW
            LiveClassStatus.ENDED.name -> LiveClassStatus.ENDED
            else -> LiveClassStatus.UPCOMING
        }
        val statusLabel = when (statusEnum) {
            LiveClassStatus.LIVE_NOW -> "LIVE NOW - Join"
            LiveClassStatus.ENDED -> "Ended"
            LiveClassStatus.UPCOMING -> "Starts in 30 mins"
        }
        return LiveClassScheduleItem(
            id = id,
            courseCode = courseCode,
            courseTitle = courseTitle,
            timeLabel = timeLabel,
            lecturer = lecturer,
            level = level,
            roomName = roomName,
            status = statusEnum,
            statusLabel = statusLabel,
            participantsCount = participantsCount,
            startHour = startHour,
            startMinute = startMinute,
            dayOfWeek = dayOfWeek
        )
    }
}

@Entity(tableName = "campus_locations")
data class CampusLocationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortLabel: String,
    val category: String,
    val isCibt: Boolean = false,
    val mapX: Float = 0.5f,
    val mapY: Float = 0.5f,
    val latitude: Double = 5.5538,
    val longitude: Double = -0.2060,
    val walkMinutesFromGate: Int = 3,
    val distanceLabel: String = "200m from Tudu Gate",
    val openHours: String = "Mon–Fri • 8:00 AM – 5:00 PM",
    val roomsAndServices: String = "",
    val directionsSummary: String = "",
    val stepsSerialized: String = "",
    val hardToFind: Boolean = false,
    val floorLevel: String = "",
    val landmarkHint: String = "",
    val photoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toCampusLocation(): CampusLocation = CampusLocation(
        id = id,
        name = name,
        shortLabel = shortLabel,
        category = category,
        isCibt = isCibt,
        mapX = mapX.coerceIn(0.05f, 0.95f),
        mapY = mapY.coerceIn(0.05f, 0.95f),
        latitude = latitude,
        longitude = longitude,
        walkMinutesFromGate = walkMinutesFromGate.coerceAtLeast(1),
        distanceLabel = distanceLabel,
        openHours = openHours,
        roomsAndServices = roomsAndServices,
        directionsSummary = directionsSummary,
        stepsFromGate = stepsSerialized.split(STEP_DELIMITER).map { it.trim() }.filter { it.isNotBlank() },
        hardToFind = hardToFind,
        floorLevel = floorLevel,
        landmarkHint = landmarkHint,
        photoUrl = photoUrl
    )

    companion object {
        const val STEP_DELIMITER = "|||STEP|||"

        fun fromCampusLocation(loc: CampusLocation, createdAt: Long = System.currentTimeMillis()): CampusLocationEntity =
            CampusLocationEntity(
                id = loc.id,
                name = loc.name,
                shortLabel = loc.shortLabel,
                category = loc.category,
                isCibt = loc.isCibt,
                mapX = loc.mapX,
                mapY = loc.mapY,
                latitude = loc.latitude,
                longitude = loc.longitude,
                walkMinutesFromGate = loc.walkMinutesFromGate,
                distanceLabel = loc.distanceLabel,
                openHours = loc.openHours,
                roomsAndServices = loc.roomsAndServices,
                directionsSummary = loc.directionsSummary,
                stepsSerialized = loc.stepsFromGate.joinToString(STEP_DELIMITER),
                hardToFind = loc.hardToFind,
                floorLevel = loc.floorLevel,
                landmarkHint = loc.landmarkHint,
                photoUrl = loc.photoUrl,
                createdAt = createdAt
            )
    }
}


