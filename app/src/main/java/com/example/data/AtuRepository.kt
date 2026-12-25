package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.security.SecureRandom

sealed class AuthAttemptResult {
    data object Success : AuthAttemptResult()
    data class Failure(val message: String) : AuthAttemptResult()
}

class AtuRepository(
    private val dao: AtuDao,
    private val sessionPreferences: SessionPreferences,
    private val offlineCacheStorage: OfflineCacheStorage? = null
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
    val pastQuestionCoursesFlow: Flow<List<PastQuestionCourseEntity>> = dao.observePastQuestionCourses()
    val pastQuestionPdfsFlow: Flow<List<PastQuestionPdfEntity>> = dao.observePastQuestionPdfs()
    val cacheSyncStatusesFlow: Flow<List<CacheSyncStatusEntity>> = dao.observeCacheSyncStatuses()
    val announcementsFlow: Flow<List<AnnouncementEntity>> = dao.observeAnnouncements()
    val hostelsFlow: Flow<List<HostelEntity>> = dao.observeHostels()
    val liveClassesFlow: Flow<List<LiveClassEntity>> = dao.observeLiveClasses()
    val campusLocationsFlow: Flow<List<CampusLocationEntity>> = dao.observeCampusLocations()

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
            val session = sessionPreferences.sessionFlow.first()
            dao.insertTimetableClasses(
                AtuCatalog.personalizedTimetableFor(
                    program = session.program,
                    level = session.level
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

        val existingTransactions = dao.observeTransactions().first()
        val hasLegacyFakeSeed = existingTransactions.any { it.title == "ATU Scholarship Stipend" }
        if (existingTransactions.isEmpty() || hasLegacyFakeSeed) {
            if (hasLegacyFakeSeed) {
                dao.clearTransactions()
            }
            val now = System.currentTimeMillis()
            dao.insertTransactions(
                listOf(
                    WalletTransactionEntity(
                        title = "Top-up",
                        subtitle = "MTN MoMo • Today",
                        amountGhs = 50.00,
                        isCredit = true,
                        createdAt = now - 600_000L
                    ),
                    WalletTransactionEntity(
                        title = "Paid for Past Questions",
                        subtitle = "Exam Prep • Yesterday",
                        amountGhs = 10.00,
                        isCredit = false,
                        createdAt = now - 86_400_000L
                    ),
                    WalletTransactionEntity(
                        title = "Earned for Uploading Book",
                        subtitle = "E-Library Bonus",
                        amountGhs = 5.00,
                        isCredit = true,
                        createdAt = now - 86_400_000L * 2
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

        if (dao.getPastQuestionCourseCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertPastQuestionCourses(
                AtuCatalog.pastQuestionCourses.map { course ->
                    PastQuestionCourseEntity(
                        id = course.id,
                        code = course.code,
                        title = course.title,
                        department = course.department,
                        level = course.level,
                        cachedAt = now
                    )
                }
            )
        }

        if (dao.getPastQuestionPdfCount() == 0) {
            val now = System.currentTimeMillis()
            val downloadedIds = dao.observeDownloadedPaperIds().first().toSet()
            val cachedPdfs = AtuCatalog.pastQuestionCourses.flatMap { course ->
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
                        isDownloaded = downloadedIds.contains(pdf.id),
                        cachedAt = now
                    )
                }
            }
            dao.insertPastQuestionPdfs(cachedPdfs)
        }

        if (dao.getAnnouncementCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertAnnouncements(
                AtuCatalog.announcements.mapIndexed { idx, ann ->
                    AnnouncementEntity(
                        id = ann.id,
                        title = ann.title,
                        category = ann.category,
                        dateLabel = ann.dateLabel,
                        location = ann.location,
                        summary = ann.summary,
                        fullDetails = ann.fullDetails,
                        isUrgent = ann.isUrgent,
                        createdAt = now - idx * 1000L
                    )
                }
            )
        }

        if (dao.getHostelCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertHostels(
                AtuCatalog.hostels.mapIndexed { idx, hostel ->
                    HostelEntity(
                        id = hostel.id,
                        name = hostel.name,
                        rating = hostel.rating,
                        distanceLabel = hostel.distanceLabel,
                        pricePerSemesterGhs = hostel.pricePerSemesterGhs,
                        badge = hostel.badge,
                        amenitiesSerialized = hostel.amenities.joinToString(", "),
                        nearTudu = hostel.nearTudu,
                        availableNow = hostel.availableNow,
                        phone = hostel.phone,
                        whatsappDigits = hostel.whatsappDigits,
                        address = hostel.address,
                        description = hostel.description,
                        createdAt = now - idx * 1000L
                    )
                }
            )
        }

        if (dao.getLiveClassCount() == 0) {
            val now = System.currentTimeMillis()
            val defaults = AtuCatalog.buildTodayLiveClasses(emptyList())
            dao.insertLiveClasses(
                defaults.mapIndexed { idx, item ->
                    LiveClassEntity(
                        id = item.id,
                        courseCode = item.courseCode,
                        courseTitle = item.courseTitle,
                        timeLabel = item.timeLabel,
                        lecturer = item.lecturer,
                        level = item.level,
                        roomName = item.roomName,
                        statusName = item.status.name,
                        participantsCount = item.participantsCount,
                        startHour = item.startHour,
                        startMinute = item.startMinute,
                        dayOfWeek = item.dayOfWeek,
                        createdAt = now - idx * 1000L
                    )
                }
            )
        }

        val existingLocationIds = dao.getCampusLocationIds().toSet()
        val missingStarterLocations = AtuCatalog.campusLocations.filter { it.id !in existingLocationIds }
        if (missingStarterLocations.isNotEmpty()) {
            val now = System.currentTimeMillis()
            dao.insertCampusLocations(
                missingStarterLocations.mapIndexed { idx, loc ->
                    CampusLocationEntity.fromCampusLocation(loc, createdAt = now - idx * 1000L)
                }
            )
        }

        if (dao.getCacheSyncStatusCount() == 0) {
            syncCacheMetadata()
        }
    }

    suspend fun hasRegisteredAccount(): Boolean = dao.getAccountCount() > 0

    suspend fun completeOnboarding() = sessionPreferences.completeOnboarding()

    suspend fun registerAccount(
        fullName: String,
        email: String,
        phoneNumber: String,
        studentId: String,
        program: String,
        level: String,
        password: String,
        rememberMe: Boolean,
        cloudUid: String? = null
    ): AuthAttemptResult {
        val normalizedId = studentId.trim().uppercase()
        val cleanEmail = email.trim()
        val cleanPhone = phoneNumber.trim()
        val cleanProgram = program.trim().ifBlank { "BTech Applied Informatics (INF)" }
        val cleanLevel = level.trim().ifBlank { "Level 100" }
        val existing = dao.getAccountByStudentId(normalizedId)
        if (existing != null) {
            return AuthAttemptResult.Failure(
                "Student ID $normalizedId is already registered. Switch to Login to access your account."
            )
        }
        val salt = generateSaltHex()
        val hash = hashPassword(salt, password)
        val cleanName = fullName.trim().ifBlank { SessionPreferences.deriveNameFromEmail(cleanEmail) }
        dao.upsertAccount(
            StudentAccountEntity(
                studentId = normalizedId,
                email = cleanEmail,
                phoneNumber = cleanPhone,
                fullName = cleanName,
                program = cleanProgram,
                level = cleanLevel,
                passwordSalt = salt,
                passwordHash = hash
            )
        )
        sessionPreferences.signIn(
            fullName = cleanName,
            email = cleanEmail,
            phoneNumber = cleanPhone,
            studentId = normalizedId,
            program = cleanProgram,
            level = cleanLevel,
            rememberMe = rememberMe,
            cloudUid = cloudUid
        )
        replacePersonalizedTimetable(cleanProgram, cleanLevel)
        return AuthAttemptResult.Success
    }

    suspend fun signInWithCredentials(
        studentId: String,
        password: String,
        rememberMe: Boolean,
        cloudUid: String? = null
    ): AuthAttemptResult {
        val normalizedId = studentId.trim().uppercase()
        val account = dao.getAccountByStudentId(normalizedId)
            ?: return AuthAttemptResult.Failure(
                "No local account found for Student ID $normalizedId. Create an account or Continue with Google to restore from another device."
            )
        val candidateHash = hashPassword(account.passwordSalt, password)
        if (!MessageDigest.isEqual(candidateHash.toByteArray(), account.passwordHash.toByteArray())) {
            return AuthAttemptResult.Failure("Incorrect 4-digit PIN / password for Student ID $normalizedId.")
        }
        sessionPreferences.signIn(
            fullName = account.fullName,
            email = account.email,
            phoneNumber = account.phoneNumber,
            studentId = account.studentId,
            program = account.program,
            level = account.level,
            rememberMe = rememberMe,
            cloudUid = cloudUid
        )
        replacePersonalizedTimetable(account.program, account.level)
        return AuthAttemptResult.Success
    }

    suspend fun getAccountByStudentId(studentId: String): StudentAccountEntity? =
        dao.getAccountByStudentId(studentId.trim().uppercase())

    suspend fun getSavedLibraryBookIds(): List<String> = dao.getSavedLibraryBookIds()

    suspend fun setCloudUid(uid: String) = sessionPreferences.setCloudUid(uid)

    suspend fun applyCloudRestore(bundle: CloudAccountBundle, cloudUid: String) {
        val acc = bundle.account
        val cleanStudentId = acc.studentId.trim().uppercase()
        val cleanName = acc.fullName.trim().ifBlank { SessionPreferences.deriveNameFromEmail(acc.email) }
        val cleanProgram = acc.program.trim().ifBlank { "BTech Applied Informatics (INF)" }
        val cleanLevel = acc.level.trim().ifBlank { "Level 100" }

        if (cleanStudentId.isNotBlank()) {
            dao.upsertAccount(
                StudentAccountEntity(
                    studentId = cleanStudentId,
                    email = acc.email,
                    phoneNumber = acc.phoneNumber,
                    fullName = cleanName,
                    program = cleanProgram,
                    level = cleanLevel,
                    passwordSalt = acc.pinSalt,
                    passwordHash = acc.pinHash
                )
            )
        }

        sessionPreferences.signIn(
            fullName = cleanName,
            email = acc.email,
            phoneNumber = acc.phoneNumber,
            studentId = cleanStudentId,
            program = cleanProgram,
            level = cleanLevel,
            rememberMe = true,
            walletBalanceGhs = acc.walletBalanceGhs,
            feesPaidGhs = acc.feesPaidGhs,
            totalFeesGhs = acc.totalFeesGhs,
            cloudUid = cloudUid
        )

        ensureSeedData()
        dao.clearAllSavedLibraryBooks()
        if (acc.savedBookIds.isNotEmpty()) {
            dao.markLibraryBooksSaved(acc.savedBookIds)
        }

        if (bundle.transactions.isNotEmpty()) {
            dao.clearTransactions()
            dao.insertTransactions(
                bundle.transactions.map { tx ->
                    WalletTransactionEntity(
                        title = tx.title,
                        subtitle = tx.subtitle,
                        amountGhs = tx.amountGhs,
                        isCredit = tx.credit,
                        createdAt = tx.createdAtMillis
                    )
                }
            )
        }

        replacePersonalizedTimetable(cleanProgram, cleanLevel)
        if (bundle.timetableEntries.isNotEmpty()) {
            dao.insertTimetableClasses(
                bundle.timetableEntries.map { entry ->
                    TimetableClassEntity(
                        dayOfWeek = entry.dayOfWeek,
                        courseCode = entry.courseCode,
                        courseTitle = entry.courseTitle,
                        timeSlot = entry.timeSlot,
                        lecturer = entry.lecturer,
                        room = entry.room,
                        entryType = entry.entryType,
                        eventDateLabel = entry.eventDateLabel,
                        eventTimestampMillis = entry.eventTimestampMillis,
                        reminderEnabled = entry.reminderEnabled,
                        reminderLeadMinutes = entry.reminderLeadMinutes,
                        isUserCustom = true
                    )
                }
            )
            syncTimetableCacheStatus()
        }
    }

    suspend fun verifyPasswordForStudent(
        studentId: String,
        password: String
    ): AuthAttemptResult {
        val normalizedId = studentId.trim().uppercase()
        if (normalizedId.isBlank()) {
            return AuthAttemptResult.Failure("No active student ID found for this session.")
        }
        if (password.isBlank()) {
            return AuthAttemptResult.Failure("Enter your 4-digit PIN.")
        }
        val account = dao.getAccountByStudentId(normalizedId)
            ?: return AuthAttemptResult.Failure("Account record not found. Please log out and log in again.")
        if (account.passwordSalt.isBlank() || account.passwordHash.isBlank()) {
            return AuthAttemptResult.Failure("No PIN set yet. Please unlock with biometrics or device PIN.")
        }
        val candidateHash = hashPassword(account.passwordSalt, password)
        return if (MessageDigest.isEqual(candidateHash.toByteArray(), account.passwordHash.toByteArray())) {
            AuthAttemptResult.Success
        } else {
            AuthAttemptResult.Failure("Incorrect 4-digit PIN.")
        }
    }

    suspend fun updateProfile(
        fullName: String,
        program: String,
        level: String,
        phoneNumber: String? = null
    ) {
        val previous = sessionPreferences.sessionFlow.first()
        sessionPreferences.updateProfile(fullName, program, level, phoneNumber)
        val cleanName = fullName.trim().ifBlank { previous.fullName }
        val cleanProgram = program.trim().ifBlank { previous.program }
        val cleanLevel = level.trim().ifBlank { previous.level }
        val cleanPhone = phoneNumber?.trim() ?: previous.phoneNumber
        if (previous.studentId.isNotBlank()) {
            dao.getAccountByStudentId(previous.studentId)?.let { existingAcc ->
                dao.upsertAccount(
                    existingAcc.copy(
                        fullName = cleanName,
                        program = cleanProgram,
                        level = cleanLevel,
                        phoneNumber = cleanPhone
                    )
                )
            }
        }
        if (cleanProgram != previous.program || cleanLevel != previous.level) {
            replacePersonalizedTimetable(cleanProgram, cleanLevel)
        }
    }

    private suspend fun replacePersonalizedTimetable(program: String, level: String) {
        dao.deleteSeededTimetableClasses()
        dao.insertTimetableClasses(AtuCatalog.personalizedTimetableFor(program, level))
        syncTimetableCacheStatus()
    }

    suspend fun recordFeePayment(amountGhs: Double): Double {
        val updatedBalance = sessionPreferences.adjustWalletBalance(-amountGhs)
        sessionPreferences.recordFeePayment(amountGhs)
        dao.insertTransaction(
            WalletTransactionEntity(
                title = "Tuition Fee Installment",
                subtitle = "Student Portal SIP • Today",
                amountGhs = amountGhs,
                isCredit = false
            )
        )
        return updatedBalance
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        sessionPreferences.setNotificationsEnabled(enabled)

    suspend fun setCampusNewsAlertsEnabled(enabled: Boolean) =
        sessionPreferences.setCampusNewsAlertsEnabled(enabled)

    suspend fun setDeadlineAlertsEnabled(enabled: Boolean) =
        sessionPreferences.setDeadlineAlertsEnabled(enabled)

    suspend fun setFcmToken(token: String) =
        sessionPreferences.setFcmToken(token)

    suspend fun markPushAlertSeen(alertId: String) =
        sessionPreferences.markPushAlertSeen(alertId)

    suspend fun toggleLiveClassAlert(liveClassId: String): Boolean =
        sessionPreferences.toggleLiveClassAlert(liveClassId)

    suspend fun setDarkTheme(isDark: Boolean) =
        sessionPreferences.setDarkTheme(isDark)

    suspend fun updateProfilePhoto(uriString: String): String {
        val savedPath = offlineCacheStorage?.saveProfileAvatar(uriString).orEmpty()
        if (savedPath.isNotBlank()) {
            sessionPreferences.setProfilePhotoPath(savedPath)
        }
        return savedPath
    }

    suspend fun clearProfilePhoto() {
        offlineCacheStorage?.clearProfileAvatars()
        sessionPreferences.setProfilePhotoPath("")
    }

    suspend fun markWhatsNewV1Seen() =
        sessionPreferences.markWhatsNewV1Seen()

    suspend fun setBiometricLockEnabled(enabled: Boolean) =
        sessionPreferences.setBiometricLockEnabled(enabled)

    suspend fun signInAsLecturer(
        fullName: String,
        email: String,
        staffId: String,
        department: String,
        cloudUid: String
    ) = sessionPreferences.signInAsLecturer(
        fullName = fullName,
        email = email,
        staffId = staffId,
        department = department,
        cloudUid = cloudUid
    )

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
    ): TimetableClassEntity {
        val created = System.currentTimeMillis()
        val entry = TimetableClassEntity(
            dayOfWeek = dayOfWeek,
            courseCode = courseCode.trim().uppercase(),
            courseTitle = courseTitle.trim().ifBlank { courseCode.trim().uppercase() },
            timeSlot = timeSlot.trim(),
            lecturer = lecturer.trim().ifBlank { "TBA" },
            room = room.trim().ifBlank { "TBA" },
            isUserCustom = true,
            createdAt = created
        )
        val rowId = dao.insertTimetableClassReturningId(entry)
        syncTimetableCacheStatus()
        return entry.copy(id = rowId.toInt())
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
        syncTimetableCacheStatus()
        return rowId.toInt()
    }

    suspend fun updatePlannerReminder(id: Int, enabled: Boolean) =
        dao.updateTimetableReminder(id, enabled)

    suspend fun deleteTimetableClass(id: Int) {
        dao.deleteTimetableClassById(id)
        syncTimetableCacheStatus()
    }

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
        val now = System.currentTimeMillis()
        val existingPdf = dao.getPastQuestionPdfById(paperId)
        if (currentlyDownloaded) {
            dao.removeDownloadedPaper(paperId)
            existingPdf?.cachedFilePath?.takeIf { it.isNotBlank() }?.let {
                offlineCacheStorage?.removeCachedFile(it)
            }
            dao.updatePastQuestionPdfOffline(
                pdfId = paperId,
                downloaded = false,
                cachedFilePath = "",
                cachedAt = now
            )
        } else {
            dao.markPaperDownloaded(DownloadedPaperEntity(paperId = paperId, downloadedAt = now))
            val cachedPath = if (existingPdf != null) {
                offlineCacheStorage?.cachePastQuestionBundle(existingPdf) ?: ""
            } else {
                ""
            }
            dao.updatePastQuestionPdfOffline(
                pdfId = paperId,
                downloaded = true,
                cachedFilePath = cachedPath,
                cachedAt = now
            )
        }
        syncPastQuestionsCacheStatus()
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

    suspend fun topUpWallet(
        amountGhs: Double,
        provider: String,
        momoNumber: String
    ): Pair<Double, WalletTransactionEntity> {
        val updatedBalance = sessionPreferences.adjustWalletBalance(amountGhs)
        val cleanNum = momoNumber.trim()
        val numLabel = if (cleanNum.length >= 4) {
            "${cleanNum.take(3)}•••${cleanNum.takeLast(3)}"
        } else {
            cleanNum.ifBlank { "MoMo" }
        }
        val tx = WalletTransactionEntity(
            title = "Top-up",
            subtitle = "$provider ($numLabel) • Today",
            amountGhs = amountGhs,
            isCredit = true
        )
        dao.insertTransaction(tx)
        return updatedBalance to tx
    }

    suspend fun toggleLibraryBookSaved(bookId: String, currentlySaved: Boolean) {
        dao.updateLibraryBookSaved(bookId, !currentlySaved)
    }

    suspend fun downloadLibraryBook(bookId: String) {
        val now = System.currentTimeMillis()
        val book = dao.getLibraryBookById(bookId)
        if (book == null) {
            dao.incrementLibraryBookDownload(bookId)
            syncLibraryCacheStatus()
            return
        }
        val localPath = when {
            book.cachedFilePath.isNotBlank() -> book.cachedFilePath
            book.pdfUri.isNotBlank() -> offlineCacheStorage?.cacheBookPdfLocally(bookId, book.pdfUri) ?: ""
            else -> ""
        }
        dao.updateLibraryBookOfflineState(
            bookId = bookId,
            downloaded = true,
            incrementDownloads = !book.isDownloaded,
            cachedFilePath = localPath,
            downloadedAt = now
        )
        syncLibraryCacheStatus()
    }

    suspend fun removeLibraryBookOffline(bookId: String) {
        val book = dao.getLibraryBookById(bookId)
        book?.cachedFilePath?.takeIf { it.isNotBlank() }?.let {
            offlineCacheStorage?.removeCachedFile(it)
        }
        dao.updateLibraryBookOfflineState(
            bookId = bookId,
            downloaded = false,
            incrementDownloads = false,
            cachedFilePath = "",
            downloadedAt = 0L
        )
        syncLibraryCacheStatus()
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
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanCode = courseCode.trim().uppercase().ifBlank { "GEN100" }
        val cleanAuthor = uploaderName.trim().ifBlank { "ATU Student" }
        val cleanStudentId = uploaderStudentId.trim().uppercase().ifBlank { "ATU-STUDENT" }
        val id = "book_user_$now"
        val cleanPdfUri = pdfUri.trim()
        val cachedPdfPath = if (cleanPdfUri.isNotBlank()) {
            offlineCacheStorage?.cacheBookPdfLocally(id, cleanPdfUri) ?: ""
        } else {
            ""
        }
        val coverPalette = listOf(0xFF0077CC, 0xFF0A7E64, 0xFF6A3DE8, 0xFFD97706, 0xFF2563EB)
        val book = LibraryBookEntity(
            id = id,
            title = cleanTitle,
            authorOrUploader = cleanAuthor,
            courseCode = cleanCode,
            level = level,
            category = category,
            pages = if (cleanPdfUri.isNotBlank()) 48 else 64,
            downloads = 1,
            rating = 5.0,
            description = description.trim().ifBlank { "Student-contributed study resource for $cleanCode." },
            coverColorHex = coverPalette.random(),
            isSaved = true,
            isDownloaded = cachedPdfPath.isNotBlank(),
            pdfUri = cleanPdfUri,
            driveLink = driveLink.trim(),
            samplePagesText = "$cleanTitle\nUploaded by $cleanAuthor ($cleanStudentId)\n\n${description.trim().ifBlank { "Shared via ATU ONE E-Library." }}|||PAGE|||Study Notes & Summary\n\nCourse: $cleanCode • $level • $category\n\nThank you for contributing to the ATU ONE student knowledge base!",
            cachedFilePath = cachedPdfPath,
            downloadedAt = if (cachedPdfPath.isNotBlank()) now else 0L
        )
        dao.insertLibraryBook(book)

        val existing = dao.getUploaderById(cleanStudentId)
        val updated = if (existing != null) {
            existing.copy(
                studentName = cleanAuthor,
                booksUploaded = existing.booksUploaded + 1,
                points = existing.points + 50,
                updatedAt = now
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
        syncLibraryCacheStatus()
    }

    suspend fun refreshOfflineCache() {
        ensureSeedData()
        val now = System.currentTimeMillis()
        val books = dao.observeLibraryBooks().first()
        books.filter { it.isDownloaded && it.pdfUri.isNotBlank() && it.cachedFilePath.isBlank() }
            .forEach { book ->
                val localPath = offlineCacheStorage?.cacheBookPdfLocally(book.id, book.pdfUri) ?: ""
                if (localPath.isNotBlank()) {
                    dao.updateLibraryBookOfflineState(
                        bookId = book.id,
                        downloaded = true,
                        incrementDownloads = false,
                        cachedFilePath = localPath,
                        downloadedAt = if (book.downloadedAt > 0L) book.downloadedAt else now
                    )
                }
            }
        val pdfs = dao.observePastQuestionPdfs().first()
        pdfs.filter { it.isDownloaded && it.cachedFilePath.isBlank() }
            .forEach { pdf ->
                val localPath = offlineCacheStorage?.cachePastQuestionBundle(pdf) ?: ""
                if (localPath.isNotBlank()) {
                    dao.updatePastQuestionPdfOffline(
                        pdfId = pdf.id,
                        downloaded = true,
                        cachedFilePath = localPath,
                        cachedAt = now
                    )
                }
            }
        syncCacheMetadata()
    }

    private suspend fun syncCacheMetadata() {
        val now = System.currentTimeMillis()
        dao.insertCacheSyncStatuses(
            listOf(
                CacheSyncStatusEntity(
                    cacheKey = CacheSyncStatusEntity.KEY_TIMETABLE,
                    label = "Timetable & Planner",
                    itemCount = dao.getTimetableCount(),
                    lastSyncedAt = now
                ),
                CacheSyncStatusEntity(
                    cacheKey = CacheSyncStatusEntity.KEY_LIBRARY_BOOKS,
                    label = "E-Library Books",
                    itemCount = dao.getLibraryBookCount(),
                    lastSyncedAt = now
                ),
                CacheSyncStatusEntity(
                    cacheKey = CacheSyncStatusEntity.KEY_PAST_QUESTIONS,
                    label = "Past Question PDFs",
                    itemCount = dao.getPastQuestionPdfCount(),
                    lastSyncedAt = now
                )
            )
        )
    }

    private suspend fun syncTimetableCacheStatus() {
        dao.upsertCacheSyncStatus(
            CacheSyncStatusEntity(
                cacheKey = CacheSyncStatusEntity.KEY_TIMETABLE,
                label = "Timetable & Planner",
                itemCount = dao.getTimetableCount(),
                lastSyncedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun syncLibraryCacheStatus() {
        dao.upsertCacheSyncStatus(
            CacheSyncStatusEntity(
                cacheKey = CacheSyncStatusEntity.KEY_LIBRARY_BOOKS,
                label = "E-Library Books",
                itemCount = dao.getLibraryBookCount(),
                lastSyncedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun syncPastQuestionsCacheStatus() {
        dao.upsertCacheSyncStatus(
            CacheSyncStatusEntity(
                cacheKey = CacheSyncStatusEntity.KEY_PAST_QUESTIONS,
                label = "Past Question PDFs",
                itemCount = dao.getPastQuestionPdfCount(),
                lastSyncedAt = System.currentTimeMillis()
            )
        )
    }

    // --- Admin Portal Local + Cloud Merge Helpers ---

    suspend fun mergeCloudCampusContent(content: CloudSharedContent) {
        if (content.announcements.isNotEmpty()) {
            dao.insertAnnouncements(content.announcements)
        }
        if (content.libraryBooks.isNotEmpty()) {
            val savedIds = dao.getSavedLibraryBookIds().toSet()
            dao.insertLibraryBooks(
                content.libraryBooks.map { book ->
                    book.copy(isSaved = savedIds.contains(book.id))
                }
            )
            syncLibraryCacheStatus()
        }
        if (content.hostels.isNotEmpty()) {
            dao.insertHostels(content.hostels)
        }
        if (content.liveClasses.isNotEmpty()) {
            dao.insertLiveClasses(content.liveClasses)
        }
        if (content.campusLocations.isNotEmpty()) {
            dao.insertCampusLocations(content.campusLocations)
        }
        if (content.pastQuestionCourses.isNotEmpty()) {
            dao.insertPastQuestionCourses(content.pastQuestionCourses)
        }
        if (content.pastQuestionPdfs.isNotEmpty()) {
            val merged = content.pastQuestionPdfs.map { cloudPdf ->
                val existing = dao.getPastQuestionPdfById(cloudPdf.id)
                if (existing != null) {
                    cloudPdf.copy(
                        isDownloaded = existing.isDownloaded,
                        cachedFilePath = existing.cachedFilePath
                    )
                } else {
                    cloudPdf
                }
            }
            dao.insertPastQuestionPdfs(merged)
            syncPastQuestionsCacheStatus()
        }
    }

    suspend fun mergeCloudCampusLocations(locations: List<CampusLocationEntity>) {
        if (locations.isNotEmpty()) {
            dao.insertCampusLocations(locations)
        }
    }

    suspend fun mergeCloudAnnouncements(announcements: List<AnnouncementEntity>) {
        if (announcements.isNotEmpty()) {
            dao.insertAnnouncements(announcements)
        }
    }

    suspend fun saveAlertAsAnnouncement(
        id: String,
        title: String,
        category: String,
        location: String,
        body: String,
        isUrgent: Boolean
    ) {
        val cleanBody = body.trim().ifBlank { title.trim() }
        dao.insertAnnouncement(
            AnnouncementEntity(
                id = "alert_ann_$id",
                title = title.trim().ifBlank { "ATU Alert" },
                category = category.trim().ifBlank { "Campus" },
                dateLabel = "Live Alert",
                location = location.trim().ifBlank { "ATU Campus" },
                summary = cleanBody.take(240),
                fullDetails = cleanBody,
                isUrgent = isUrgent,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveAdminCampusLocation(
        id: String? = null,
        name: String,
        shortLabel: String,
        category: String,
        isCibt: Boolean,
        mapX: Float,
        mapY: Float,
        latitude: Double,
        longitude: Double,
        walkMinutesFromGate: Int,
        distanceLabel: String,
        openHours: String,
        roomsAndServices: String,
        directionsSummary: String,
        stepsFromGate: List<String> = emptyList(),
        hardToFind: Boolean = false,
        floorLevel: String = "",
        landmarkHint: String = "",
        photoUrl: String = ""
    ): CampusLocationEntity {
        val now = System.currentTimeMillis()
        val cleanName = name.trim()
        val cleanDirections = directionsSummary.trim().ifBlank {
            "Walk from ATU Tudu Main Gate along the central avenue toward $cleanName."
        }
        val normalizedSteps = stepsFromGate
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                listOf(
                    "Start at ATU Tudu Main Gate (Barnes Road).",
                    cleanDirections
                )
            }
        val entity = CampusLocationEntity(
            id = id?.trim()?.takeIf { it.isNotEmpty() } ?: "loc_admin_$now",
            name = cleanName,
            shortLabel = shortLabel.trim().ifBlank { cleanName.take(14) },
            category = category.trim().ifBlank { "Other" },
            isCibt = isCibt,
            mapX = mapX.coerceIn(0.08f, 0.92f),
            mapY = mapY.coerceIn(0.16f, 0.86f),
            latitude = latitude,
            longitude = longitude,
            walkMinutesFromGate = walkMinutesFromGate.coerceIn(0, 120),
            distanceLabel = distanceLabel.trim().ifBlank { "${(walkMinutesFromGate.coerceAtLeast(1) * 75)}m from Tudu Gate" },
            openHours = openHours.trim().ifBlank { "Mon–Fri • 8:00 AM – 5:00 PM" },
            roomsAndServices = roomsAndServices.trim().ifBlank { "Official ATU facility" },
            directionsSummary = cleanDirections,
            stepsSerialized = normalizedSteps.joinToString(CampusLocationEntity.STEP_DELIMITER),
            hardToFind = hardToFind,
            floorLevel = floorLevel.trim().take(80),
            landmarkHint = landmarkHint.trim().take(300),
            photoUrl = photoUrl.trim().take(500),
            createdAt = now
        )
        dao.insertCampusLocation(entity)
        return entity
    }

    suspend fun setGoogleMapsApiKey(apiKey: String) = sessionPreferences.setGoogleMapsApiKey(apiKey)

    suspend fun deleteCampusLocation(id: String) = dao.deleteCampusLocationById(id)

    suspend fun saveAdminAnnouncement(
        title: String,
        category: String,
        dateLabel: String,
        location: String,
        summary: String,
        fullDetails: String,
        isUrgent: Boolean
    ): AnnouncementEntity {
        val now = System.currentTimeMillis()
        val entity = AnnouncementEntity(
            id = "ann_admin_$now",
            title = title.trim(),
            category = category.trim().ifBlank { "Campus" },
            dateLabel = dateLabel.trim().ifBlank { "Today" },
            location = location.trim().ifBlank { "ATU Tudu Campus" },
            summary = summary.trim().ifBlank { title.trim() },
            fullDetails = fullDetails.trim().ifBlank { summary.trim().ifBlank { title.trim() } },
            isUrgent = isUrgent,
            createdAt = now
        )
        dao.insertAnnouncement(entity)
        return entity
    }

    suspend fun deleteAnnouncement(id: String) = dao.deleteAnnouncementById(id)

    suspend fun saveAdminLibraryBook(
        title: String,
        authorOrLecturer: String,
        courseCode: String,
        level: String,
        category: String,
        pages: Int,
        description: String,
        driveLink: String
    ): LibraryBookEntity {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanCode = courseCode.trim().uppercase().ifBlank { "GEN100" }
        val cleanAuthor = authorOrLecturer.trim().ifBlank { "ATU Faculty" }
        val palette = listOf(0xFF0077CC, 0xFF0A7E64, 0xFF6A3DE8, 0xFFD97706, 0xFF1E3A8A)
        val book = LibraryBookEntity(
            id = "book_admin_$now",
            title = cleanTitle,
            authorOrUploader = cleanAuthor,
            courseCode = cleanCode,
            level = level,
            category = category,
            pages = pages.coerceIn(1, 10000),
            downloads = 1,
            rating = 5.0,
            description = description.trim().ifBlank { "Official ATU ONE resource for $cleanCode." },
            coverColorHex = palette.random(),
            isSaved = false,
            isDownloaded = false,
            driveLink = driveLink.trim(),
            samplePagesText = "$cleanTitle\nPublished by $cleanAuthor\n\n${description.trim().ifBlank { "Official course guide for $cleanCode." }}|||PAGE|||Chapter 1 Summary\n\nCourse: $cleanCode • $level",
            createdAt = now
        )
        dao.insertLibraryBook(book)
        syncLibraryCacheStatus()
        return book
    }

    suspend fun deleteLibraryBook(id: String) {
        dao.deleteLibraryBookById(id)
        syncLibraryCacheStatus()
    }

    suspend fun saveAdminHostel(
        name: String,
        distanceLabel: String,
        pricePerSemesterGhs: Int,
        badge: String,
        amenitiesLabel: String,
        nearTudu: Boolean,
        availableNow: Boolean,
        phone: String,
        address: String,
        description: String
    ): HostelEntity {
        val now = System.currentTimeMillis()
        val entity = HostelEntity(
            id = "hostel_admin_$now",
            name = name.trim(),
            rating = 4.7,
            distanceLabel = distanceLabel.trim().ifBlank { "Near ATU Tudu Gate" },
            pricePerSemesterGhs = pricePerSemesterGhs.coerceIn(100, 50000),
            badge = badge.trim().ifBlank { "Verified" },
            amenitiesSerialized = amenitiesLabel.trim().ifBlank { "Wi-Fi, Security, Water Flow" },
            nearTudu = nearTudu,
            availableNow = availableNow,
            phone = phone.trim().ifBlank { "024 000 0000" },
            whatsappDigits = normalizeGhanaWhatsApp(phone),
            address = address.trim().ifBlank { "Barnes Road, Tudu" },
            description = description.trim().ifBlank { "Verified ATU student hostel listing." },
            createdAt = now
        )
        dao.insertHostel(entity)
        return entity
    }

    suspend fun deleteHostel(id: String) = dao.deleteHostelById(id)

    suspend fun saveAdminLiveClass(
        courseCode: String,
        courseTitle: String,
        timeLabel: String,
        lecturer: String,
        level: String,
        roomName: String,
        status: LiveClassStatus
    ): LiveClassEntity {
        val now = System.currentTimeMillis()
        val cleanCode = courseCode.trim().uppercase().ifBlank { "INF101" }
        val cleanRoom = AtuCatalog.extractJitsiRoomName(roomName)
            .ifBlank { AtuCatalog.generateJitsiRoomName(cleanCode) }
        val (hour, minute) = AtuCatalog.parseStartTime(timeLabel)
        val entity = LiveClassEntity(
            id = "live_admin_$now",
            courseCode = cleanCode,
            courseTitle = courseTitle.trim().ifBlank { "$cleanCode Live Lecture" },
            timeLabel = "${timeLabel.trim().ifBlank { "10:00 AM" }} • ${lecturer.trim().ifBlank { "ATU Lecturer" }}",
            lecturer = lecturer.trim().ifBlank { "ATU Lecturer" },
            level = level.trim().ifBlank { "Level 100" },
            roomName = cleanRoom,
            statusName = status.name,
            participantsCount = if (status == LiveClassStatus.LIVE_NOW) 28 else 14,
            startHour = hour,
            startMinute = minute,
            dayOfWeek = "",
            createdAt = now
        )
        dao.insertLiveClass(entity)
        return entity
    }

    suspend fun updateLiveClassStatus(id: String, status: LiveClassStatus) =
        dao.updateLiveClassStatus(id, status.name)

    suspend fun deleteLiveClass(id: String) = dao.deleteLiveClassById(id)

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
