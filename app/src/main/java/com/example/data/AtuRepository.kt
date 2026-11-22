package com.example.data

import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.security.SecureRandom

sealed class AuthAttemptResult {
    data object Success : AuthAttemptResult()
    data class Failure(val message: String) : AuthAttemptResult()
}

class AtuRepository(
    private val dao: AtuDao,
    private val sessionPreferences: SessionPreferences
) {
    val sessionFlow: Flow<StudentSession> = sessionPreferences.sessionFlow
    val coursesFlow: Flow<List<CourseEntity>> = dao.observeCourses()
    val downloadedPaperIdsFlow: Flow<List<String>> = dao.observeDownloadedPaperIds()
    val transactionsFlow: Flow<List<WalletTransactionEntity>> = dao.observeTransactions()
    val bookmarkIdsFlow: Flow<List<String>> = dao.observeBookmarkIds()
    val timetableClassesFlow: Flow<List<TimetableClassEntity>> = dao.observeTimetableClasses()
    val marketplaceItemsFlow: Flow<List<MarketplaceItemEntity>> = dao.observeMarketplaceItems()
    val libraryBooksFlow: Flow<List<LibraryBookEntity>> = dao.observeLibraryBooks()
    val topUploadersFlow: Flow<List<UploaderLeaderboardEntity>> = dao.observeTopUploaders()

    suspend fun ensureSeedData() {
        if (dao.getCourseCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertCourses(
                listOf(
                    CourseEntity(code = "INF 101", title = "Intro to Applied Informatics", credits = 3, grade = "A", semester = "Sem 1", createdAt = now - 7000),
                    CourseEntity(code = "COMS 102", title = "Communication Skills", credits = 2, grade = "B", semester = "Sem 1", createdAt = now - 6000),
                    CourseEntity(code = "MATH 103", title = "Applied Maths I", credits = 3, grade = "B+", semester = "Sem 1", createdAt = now - 5000),
                    CourseEntity(code = "INF 102", title = "Structured Programming", credits = 3, grade = "A", semester = "Sem 1", createdAt = now - 4000),
                    CourseEntity(code = "INF 104", title = "Database Fundamentals", credits = 3, grade = "B", semester = "Sem 2", createdAt = now - 3000),
                    CourseEntity(code = "BTECH 108", title = "Entrepreneurship", credits = 3, grade = "B+", semester = "Sem 2", createdAt = now - 2000),
                    CourseEntity(code = "LIB 100", title = "Information Literacy", credits = 3, grade = "B", semester = "Sem 2", createdAt = now - 1000)
                )
            )
        }

        if (dao.getTimetableCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertTimetableClasses(
                listOf(
                    TimetableClassEntity(
                        dayOfWeek = "Mon",
                        courseCode = "INF 101",
                        courseTitle = "Intro to Applied Informatics",
                        timeSlot = "08:00 AM - 10:00 AM",
                        lecturer = "Dr. Kwaku Boateng",
                        room = "ICT Lab 2",
                        createdAt = now - 10000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Mon",
                        courseCode = "COMS 102",
                        courseTitle = "Communication Skills",
                        timeSlot = "11:00 AM - 01:00 PM",
                        lecturer = "Mrs. Abigail Mensah",
                        room = "A-Block 104",
                        createdAt = now - 9000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Tue",
                        courseCode = "MATH 103",
                        courseTitle = "Applied Mathematics I",
                        timeSlot = "08:30 AM - 10:30 AM",
                        lecturer = "Mr. Samuel Osei",
                        room = "Lecture Theatre B",
                        createdAt = now - 8000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Tue",
                        courseCode = "INF 102",
                        courseTitle = "Structured Programming (Lab)",
                        timeSlot = "01:30 PM - 03:30 PM",
                        lecturer = "Dr. Esi Appiah",
                        room = "Computing Lab 1",
                        createdAt = now - 7000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Wed",
                        courseCode = "INF 104",
                        courseTitle = "Database Fundamentals",
                        timeSlot = "09:00 AM - 11:00 AM",
                        lecturer = "Mr. Isaac Tetteh",
                        room = "ICT Lab 3",
                        createdAt = now - 6000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Wed",
                        courseCode = "LIB 100",
                        courseTitle = "Information Literacy",
                        timeSlot = "02:00 PM - 03:30 PM",
                        lecturer = "Ms. Akosua Darko",
                        room = "E-Library Hall",
                        createdAt = now - 5000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Thu",
                        courseCode = "INF 102",
                        courseTitle = "Structured Programming",
                        timeSlot = "08:00 AM - 10:00 AM",
                        lecturer = "Dr. Esi Appiah",
                        room = "A-Block 201",
                        createdAt = now - 4000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Thu",
                        courseCode = "MATH 103",
                        courseTitle = "Applied Maths Tutorial",
                        timeSlot = "11:30 AM - 01:00 PM",
                        lecturer = "Mr. Samuel Osei",
                        room = "Room C-12",
                        createdAt = now - 3000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Fri",
                        courseCode = "BTECH 108",
                        courseTitle = "Entrepreneurship & Innovation",
                        timeSlot = "09:00 AM - 11:00 AM",
                        lecturer = "Dr. Nana Yaw Frimpong",
                        room = "Main Auditorium",
                        createdAt = now - 2000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Fri",
                        courseCode = "INF 101",
                        courseTitle = "Applied Informatics Seminar",
                        timeSlot = "01:00 PM - 02:30 PM",
                        lecturer = "Dr. Kwaku Boateng",
                        room = "ICT Lab 2",
                        createdAt = now - 1000
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Wed",
                        courseCode = "INF 102",
                        courseTitle = "Structured Programming Project",
                        timeSlot = "11:59 PM",
                        lecturer = "Project Deadline",
                        room = "ATU ONE Submission",
                        entryType = TimetableClassEntity.ENTRY_DEADLINE,
                        eventDateLabel = "In 6 days",
                        eventTimestampMillis = now + 6L * 86_400_000L,
                        reminderEnabled = true,
                        reminderLeadMinutes = 15,
                        createdAt = now - 500
                    ),
                    TimetableClassEntity(
                        dayOfWeek = "Fri",
                        courseCode = "INF 101",
                        courseTitle = "Intro to Applied Informatics Exam",
                        timeSlot = "09:00 AM - 11:30 AM",
                        lecturer = "Final Examination",
                        room = "Main Auditorium",
                        entryType = TimetableClassEntity.ENTRY_EXAM,
                        eventDateLabel = "In 14 days",
                        eventTimestampMillis = now + 14L * 86_400_000L,
                        reminderEnabled = true,
                        reminderLeadMinutes = 15,
                        createdAt = now - 250
                    )
                )
            )
        }

        if (dao.getMarketplaceCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertMarketplaceItems(
                listOf(
                    MarketplaceItemEntity(
                        title = "HP EliteBook 840 G6 (Core i5, 16GB/512GB)",
                        category = "Laptops",
                        priceGhs = 3600,
                        sellerName = "Kofi Asante",
                        sellerLevel = "BTech CS • L300",
                        whatsappNumber = "233245678901",
                        description = "Clean UK-used laptop, battery lasts 6+ hrs, ideal for Applied Informatics & coding labs.",
                        createdAt = now - 5000
                    ),
                    MarketplaceItemEntity(
                        title = "Handwoven Bonwire Kente Stole & Sash",
                        category = "Kente",
                        priceGhs = 280,
                        sellerName = "Akua Adjei",
                        sellerLevel = "Fashion Design • L200",
                        whatsappNumber = "233501234567",
                        description = "Authentic ATU graduation & SRC Week Kente stoles with custom navy & gold weave.",
                        createdAt = now - 4000
                    ),
                    MarketplaceItemEntity(
                        title = "Party Jollof + Grilled Chicken & Kelewele",
                        category = "Food",
                        priceGhs = 35,
                        sellerName = "Auntie Efua Kitchen",
                        sellerLevel = "Campus Vendor • Tudu Gate",
                        whatsappNumber = "233249876543",
                        description = "Hot lunch packs delivered straight to A-Block or ATU Hall Annex between lectures.",
                        createdAt = now - 3000
                    ),
                    MarketplaceItemEntity(
                        title = "Knotless Braids & Campus Hair Styling",
                        category = "Services",
                        priceGhs = 90,
                        sellerName = "Ama Boateng",
                        sellerLevel = "Fashion • L200",
                        whatsappNumber = "233552345678",
                        description = "Neat knotless braids and quick campus touch-ups at ATU Hall Annex.",
                        createdAt = now - 2000
                    ),
                    MarketplaceItemEntity(
                        title = "Scientific Calculator Casio fx-991EX",
                        category = "Books & Tech",
                        priceGhs = 140,
                        sellerName = "Daniel Tetteh",
                        sellerLevel = "Electrical Eng • L300",
                        whatsappNumber = "233203456789",
                        description = "Original Casio fx-991EX in box, perfect for Applied Maths I & Engineering exams.",
                        createdAt = now - 1000
                    )
                )
            )
        }

        if (dao.getTransactionCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertTransactions(
                listOf(
                    WalletTransactionEntity(
                        title = "ATU Scholarship Stipend",
                        subtitle = "Credited to ATU Wallet",
                        amountGhs = 1170.50,
                        isCredit = true,
                        createdAt = now - 86_400_000L * 3
                    ),
                    WalletTransactionEntity(
                        title = "Paid - Laptop Repair (Kwame)",
                        subtitle = "Marketplace • Yesterday",
                        amountGhs = 120.00,
                        isCredit = false,
                        createdAt = now - 86_400_000L
                    ),
                    WalletTransactionEntity(
                        title = "Top Up Via Mobile Money",
                        subtitle = "MTN MoMo • Today",
                        amountGhs = 200.00,
                        isCredit = true,
                        createdAt = now - 3_600_000L
                    )
                )
            )
        }

        if (dao.getLibraryBookCount() == 0) {
            dao.insertLibraryBooks(AtuCatalog.seededLibraryBooks())
        }

        if (dao.getLeaderboardCount() == 0) {
            dao.insertUploaders(AtuCatalog.seededLeaderboard())
        }
    }

    suspend fun hasRegisteredAccount(): Boolean = dao.getAccountCount() > 0

    suspend fun completeOnboarding() = sessionPreferences.completeOnboarding()

    suspend fun registerAccount(
        email: String,
        phoneNumber: String,
        studentId: String,
        password: String,
        rememberMe: Boolean
    ): AuthAttemptResult {
        val normalizedId = studentId.trim().uppercase()
        val cleanEmail = email.trim()
        val cleanPhone = phoneNumber.trim()
        val existing = dao.getAccountByStudentId(normalizedId)
        if (existing != null) {
            return AuthAttemptResult.Failure(
                "Student ID $normalizedId is already registered. Switch to Sign In to log in."
            )
        }
        val salt = generateSaltHex()
        val hash = hashPassword(salt, password)
        val fullName = SessionPreferences.deriveNameFromEmail(cleanEmail)
        dao.upsertAccount(
            StudentAccountEntity(
                studentId = normalizedId,
                email = cleanEmail,
                phoneNumber = cleanPhone,
                fullName = fullName,
                passwordSalt = salt,
                passwordHash = hash
            )
        )
        sessionPreferences.signIn(cleanEmail, cleanPhone, normalizedId, rememberMe)
        return AuthAttemptResult.Success
    }

    suspend fun signInWithCredentials(
        studentId: String,
        password: String,
        rememberMe: Boolean
    ): AuthAttemptResult {
        val normalizedId = studentId.trim().uppercase()
        val account = dao.getAccountByStudentId(normalizedId)
            ?: return AuthAttemptResult.Failure(
                "No account found for Student ID $normalizedId. Please Sign Up first."
            )
        val candidateHash = hashPassword(account.passwordSalt, password)
        if (!MessageDigest.isEqual(candidateHash.toByteArray(), account.passwordHash.toByteArray())) {
            return AuthAttemptResult.Failure("Incorrect password for Student ID $normalizedId.")
        }
        sessionPreferences.signIn(
            email = account.email,
            phoneNumber = account.phoneNumber,
            studentId = account.studentId,
            rememberMe = rememberMe
        )
        return AuthAttemptResult.Success
    }

    suspend fun updateProfile(fullName: String, program: String, level: String) =
        sessionPreferences.updateProfile(fullName, program, level)

    suspend fun recordFeePayment(amountGhs: Double) {
        sessionPreferences.recordFeePayment(amountGhs)
        dao.insertTransaction(
            WalletTransactionEntity(
                title = "ATU Tuition Fee Installment",
                subtitle = "Student Portal SIP • Cleared",
                amountGhs = amountGhs,
                isCredit = false
            )
        )
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        sessionPreferences.setNotificationsEnabled(enabled)

    suspend fun toggleLiveClassAlert(liveClassId: String): Boolean =
        sessionPreferences.toggleLiveClassAlert(liveClassId)

    suspend fun setDarkTheme(isDark: Boolean) =
        sessionPreferences.setDarkTheme(isDark)

    suspend fun signOut() = sessionPreferences.signOut()

    suspend fun addCourse(code: String, title: String, credits: Int, grade: String, semester: String) {
        dao.insertCourse(
            CourseEntity(
                code = code.trim().uppercase(),
                title = title.trim().ifBlank { code.trim().uppercase() },
                credits = credits.coerceIn(1, 6),
                grade = grade,
                semester = semester
            )
        )
    }

    suspend fun deleteCourse(id: Int) = dao.deleteCourseById(id)

    suspend fun clearAllCourses() = dao.clearAllCourses()

    suspend fun addTimetableClass(
        dayOfWeek: String,
        courseCode: String,
        courseTitle: String,
        timeSlot: String,
        lecturer: String,
        room: String
    ) {
        dao.insertTimetableClass(
            TimetableClassEntity(
                dayOfWeek = dayOfWeek,
                courseCode = courseCode.trim().uppercase(),
                courseTitle = courseTitle.trim().ifBlank { courseCode.trim().uppercase() },
                timeSlot = timeSlot.trim(),
                lecturer = lecturer.trim().ifBlank { "TBA" },
                room = room.trim().ifBlank { "TBA" }
            )
        )
    }

    suspend fun addPlannerEvent(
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
    ): Int {
        val defaultSubtitle = if (entryType == TimetableClassEntity.ENTRY_EXAM) {
            "Final Examination"
        } else {
            "Project Deadline"
        }
        val rowId = dao.insertTimetableClassReturningId(
            TimetableClassEntity(
                dayOfWeek = dayOfWeek,
                courseCode = courseCode.trim().uppercase(),
                courseTitle = title.trim().ifBlank { courseCode.trim().uppercase() },
                timeSlot = timeSlot.trim().ifBlank { "09:00 AM" },
                lecturer = defaultSubtitle,
                room = location.trim().ifBlank { if (entryType == TimetableClassEntity.ENTRY_EXAM) "Main Auditorium" else "ATU ONE Portal" },
                entryType = entryType,
                eventDateLabel = dateLabel.trim(),
                eventTimestampMillis = eventTimestampMillis,
                reminderEnabled = reminderEnabled,
                reminderLeadMinutes = reminderLeadMinutes
            )
        )
        return rowId.toInt()
    }

    suspend fun updatePlannerReminder(id: Int, enabled: Boolean) =
        dao.updateTimetableReminder(id, enabled)

    suspend fun deleteTimetableClass(id: Int) = dao.deleteTimetableClassById(id)

    suspend fun addMarketplaceItem(
        title: String,
        category: String,
        priceGhs: Int,
        sellerName: String,
        sellerLevel: String,
        whatsappNumber: String,
        description: String
    ) {
        dao.insertMarketplaceItem(
            MarketplaceItemEntity(
                title = title.trim(),
                category = category,
                priceGhs = priceGhs.coerceAtLeast(1),
                sellerName = sellerName.trim().ifBlank { "ATU Student" },
                sellerLevel = sellerLevel.trim().ifBlank { "Level 100" },
                whatsappNumber = normalizeGhanaWhatsApp(whatsappNumber),
                description = description.trim().ifBlank { "Available on ATU Tudu campus." }
            )
        )
    }

    suspend fun deleteMarketplaceItem(id: Int) = dao.deleteMarketplaceItemById(id)

    suspend fun togglePaperDownload(paperId: String, currentlyDownloaded: Boolean) {
        if (currentlyDownloaded) {
            dao.removeDownloadedPaper(paperId)
        } else {
            dao.markPaperDownloaded(DownloadedPaperEntity(paperId = paperId))
        }
    }

    suspend fun toggleBookmark(itemId: String, category: String, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.removeBookmark(itemId)
        } else {
            dao.addBookmark(CampusBookmarkEntity(itemId = itemId, category = category))
        }
    }

    suspend fun addWalletTransaction(
        title: String,
        subtitle: String,
        amountGhs: Double,
        isCredit: Boolean
    ) {
        dao.insertTransaction(
            WalletTransactionEntity(
                title = title,
                subtitle = subtitle,
                amountGhs = amountGhs,
                isCredit = isCredit
            )
        )
    }

    suspend fun toggleLibraryBookSaved(bookId: String, currentlySaved: Boolean) {
        dao.updateLibraryBookSaved(bookId, !currentlySaved)
    }

    suspend fun downloadLibraryBook(bookId: String) {
        dao.incrementLibraryBookDownload(bookId)
    }

    suspend fun uploadLibraryBook(
        title: String,
        courseCode: String,
        level: String,
        category: String,
        description: String,
        pdfUri: String,
        driveLink: String,
        uploaderName: String,
        uploaderStudentId: String
    ) {
        val cleanTitle = title.trim()
        val cleanCode = courseCode.trim().uppercase().ifBlank { "GEN100" }
        val cleanAuthor = uploaderName.trim().ifBlank { "ATU Student" }
        val cleanStudentId = uploaderStudentId.trim().uppercase().ifBlank { "ATU-STUDENT" }
        val id = "book_user_${System.currentTimeMillis()}"
        val coverPalette = listOf(0xFF0077CC, 0xFF0A7E64, 0xFF6A3DE8, 0xFFD97706, 0xFF2563EB)
        val book = LibraryBookEntity(
            id = id,
            title = cleanTitle,
            authorOrUploader = cleanAuthor,
            courseCode = cleanCode,
            level = level,
            category = category,
            pages = if (pdfUri.isNotBlank()) 48 else 64,
            downloads = 1,
            rating = 5.0,
            description = description.trim().ifBlank { "Student-contributed study resource for $cleanCode." },
            coverColorHex = coverPalette.random(),
            isSaved = true,
            isDownloaded = false,
            pdfUri = pdfUri.trim(),
            driveLink = driveLink.trim(),
            samplePagesText = "$cleanTitle\nUploaded by $cleanAuthor ($cleanStudentId)\n\n${description.trim().ifBlank { "Shared via ATU ONE E-Library." }}|||PAGE|||Study Notes & Summary\n\nCourse: $cleanCode • $level • $category\n\nThank you for contributing to the ATU ONE student knowledge base!"
        )
        dao.insertLibraryBook(book)

        val existing = dao.getUploaderById(cleanStudentId)
        val updated = if (existing != null) {
            existing.copy(
                studentName = cleanAuthor,
                booksUploaded = existing.booksUploaded + 1,
                points = existing.points + 50,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            UploaderLeaderboardEntity(
                studentId = cleanStudentId,
                studentName = cleanAuthor,
                booksUploaded = 1,
                points = 50
            )
        }
        dao.upsertUploader(updated)
    }

    companion object {
        private fun generateSaltHex(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun hashPassword(salt: String, password: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val input = "$salt:$password".toByteArray(Charsets.UTF_8)
            return digest.digest(input).joinToString("") { "%02x".format(it) }
        }

        fun normalizeGhanaWhatsApp(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.startsWith("233") -> digits
                digits.startsWith("0") && digits.length >= 10 -> "233" + digits.drop(1)
                digits.isBlank() -> "233241234567"
                else -> digits
            }
        }
    }
}
