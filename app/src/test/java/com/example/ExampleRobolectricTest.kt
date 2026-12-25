package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SessionPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Before
    fun resetSession() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SessionPreferences(context).clearForTest()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ATU ONE", appName)
    }

    @Test
    fun `global theme defaults to dark navy and toggles to light mode`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        assertTrue(prefs.sessionFlow.first().isDarkTheme)

        prefs.setDarkTheme(false)
        assertFalse(prefs.sessionFlow.first().isDarkTheme)

        prefs.setDarkTheme(true)
        assertTrue(prefs.sessionFlow.first().isDarkTheme)
    }

    @Test
    fun `fresh session is not logged into any random account`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)
        val initial = prefs.sessionFlow.first()

        assertFalse(initial.isLoggedIn)
        assertEquals("", initial.studentId)
        assertEquals("", initial.email)
    }

    @Test
    fun `notification service creates live class and exam alert channels and schedules 15m alarms`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.notifications.AtuNotificationService.ensureChannels(context)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            assertTrue(notificationManager.getNotificationChannel(com.example.notifications.AtuNotificationService.CHANNEL_LIVE_CLASS_ALERTS) != null)
            assertTrue(notificationManager.getNotificationChannel(com.example.notifications.AtuNotificationService.CHANNEL_EXAM_ALERTS) != null)
        }

        val sampleExam = com.example.data.TimetableClassEntity(
            id = 42,
            dayOfWeek = "Fri",
            courseCode = "INF 101",
            courseTitle = "Final Exam",
            timeSlot = "09:00 AM",
            lecturer = "Exam Hall",
            room = "Main Auditorium",
            entryType = com.example.data.TimetableClassEntity.ENTRY_EXAM,
            eventTimestampMillis = System.currentTimeMillis() + 3_600_000L,
            reminderEnabled = true,
            reminderLeadMinutes = 15
        )
        com.example.notifications.AtuNotificationService.syncAll15MinuteAlerts(
            context = context,
            notificationsEnabled = true,
            timetableClasses = listOf(sampleExam),
            mutedLiveClassIds = emptySet()
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val shadowAlarmManager = org.robolectric.Shadows.shadowOf(alarmManager)
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())

        com.example.notifications.AtuNotificationService.syncAll15MinuteAlerts(
            context = context,
            notificationsEnabled = false,
            timetableClasses = listOf(sampleExam),
            mutedLiveClassIds = emptySet()
        )
        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun `room caching layer persists timetable, downloaded library books, and past questions offline`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.AtuDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val storage = com.example.data.OfflineCacheStorage(context)
            val repo = com.example.data.AtuRepository(
                dao = db.atuDao(),
                sessionPreferences = SessionPreferences(context),
                offlineCacheStorage = storage
            )

            repo.ensureSeedData()

            val cachedTimetable = repo.timetableClassesFlow.first()
            val cachedBooks = repo.libraryBooksFlow.first()
            val cachedCourses = repo.pastQuestionCoursesFlow.first()
            val cachedPdfs = repo.pastQuestionPdfsFlow.first()
            val statuses = repo.cacheSyncStatusesFlow.first()

            assertTrue(cachedTimetable.size >= 10)
            assertEquals(12, cachedBooks.size)
            assertEquals(4, cachedCourses.size)
            assertTrue(cachedPdfs.size >= 9)
            assertEquals(3, statuses.size)

            // Download a library book for offline reading
            val firstBook = cachedBooks.first()
            assertFalse(firstBook.isDownloaded)
            repo.downloadLibraryBook(firstBook.id)
            val afterDownloadBook = repo.libraryBooksFlow.first().first { it.id == firstBook.id }
            assertTrue(afterDownloadBook.isDownloaded)
            assertTrue(afterDownloadBook.downloads == firstBook.downloads + 1)
            assertTrue(afterDownloadBook.downloadedAt > 0L)

            // Remove book offline copy
            repo.removeLibraryBookOffline(firstBook.id)
            val afterRemoveBook = repo.libraryBooksFlow.first().first { it.id == firstBook.id }
            assertFalse(afterRemoveBook.isDownloaded)
            assertEquals(0L, afterRemoveBook.downloadedAt)

            // Download a past question PDF and verify local offline bundle + Room flag
            val targetPdf = cachedPdfs.first()
            assertFalse(targetPdf.isDownloaded)
            repo.togglePaperDownload(targetPdf.id, currentlyDownloaded = false)
            val updatedPdf = repo.pastQuestionPdfsFlow.first().first { it.id == targetPdf.id }
            assertTrue(updatedPdf.isDownloaded)
            assertTrue(updatedPdf.cachedFilePath.isNotBlank())
            assertTrue(java.io.File(updatedPdf.cachedFilePath).exists())
            assertTrue(repo.downloadedPaperIdsFlow.first().contains(targetPdf.id))

            // Remove offline past question PDF
            repo.togglePaperDownload(targetPdf.id, currentlyDownloaded = true)
            val removedPdf = repo.pastQuestionPdfsFlow.first().first { it.id == targetPdf.id }
            assertFalse(removedPdf.isDownloaded)
            assertEquals("", removedPdf.cachedFilePath)

            // Refresh cache metadata
            repo.refreshOfflineCache()
            val refreshedStatuses = repo.cacheSyncStatusesFlow.first()
            assertTrue(refreshedStatuses.any { it.cacheKey == com.example.data.CacheSyncStatusEntity.KEY_TIMETABLE && it.itemCount == cachedTimetable.size })
            assertTrue(refreshedStatuses.any { it.cacheKey == com.example.data.CacheSyncStatusEntity.KEY_LIBRARY_BOOKS && it.itemCount == 12 })
            assertTrue(refreshedStatuses.any { it.cacheKey == com.example.data.CacheSyncStatusEntity.KEY_PAST_QUESTIONS && it.itemCount == cachedPdfs.size })
        } finally {
            db.close()
        }
    }

    @Test
    fun `v1 launch whats new flag and profile photo path persist in SessionPreferences`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        val initial = prefs.sessionFlow.first()
        assertFalse(initial.whatsNewV1Seen)
        assertEquals("", initial.profilePhotoPath)

        prefs.markWhatsNewV1Seen()
        assertTrue(prefs.sessionFlow.first().whatsNewV1Seen)

        val samplePath = "/data/user/0/com.example/files/atu_profile/avatar_test.jpg"
        prefs.setProfilePhotoPath(samplePath)
        assertEquals(samplePath, prefs.sessionFlow.first().profilePhotoPath)

        prefs.setProfilePhotoPath("")
        assertEquals("", prefs.sessionFlow.first().profilePhotoPath)
    }

    @Test
    fun `biometric lock defaults enabled and password fallback verifies registered student`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        assertTrue(prefs.sessionFlow.first().biometricLockEnabled)
        prefs.setBiometricLockEnabled(false)
        assertFalse(prefs.sessionFlow.first().biometricLockEnabled)
        prefs.setBiometricLockEnabled(true)
        assertTrue(prefs.sessionFlow.first().biometricLockEnabled)

        // Ensure BiometricManager query works safely under Robolectric
        val availability = com.example.security.BiometricAuthHelper.checkBiometricAvailability(context)
        assertTrue(availability in com.example.security.BiometricAvailability.entries)

        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.AtuDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val repo = com.example.data.AtuRepository(
                dao = db.atuDao(),
                sessionPreferences = prefs
            )
            val reg = repo.registerAccount(
                fullName = "Kwame Mensah",
                email = "kwame.mensah@atu.edu.gh",
                phoneNumber = "0241234567",
                studentId = "01234567B",
                program = "BTech Computer Science (COMS)",
                level = "Level 200",
                password = "4321",
                rememberMe = true
            )
            assertTrue(reg is com.example.data.AuthAttemptResult.Success)

            val session = prefs.sessionFlow.first()
            assertTrue(session.isLoggedIn)
            assertTrue(session.rememberMe)
            assertEquals("Kwame Mensah", session.fullName)
            assertEquals("BTech Computer Science (COMS)", session.program)
            assertEquals("Level 200", session.level)

            // Personalized timetable generated for COMS Level 200
            val timetable = repo.timetableClassesFlow.first()
            assertTrue(timetable.any { it.courseCode.startsWith("COMS 2") })

            val validCheck = repo.verifyPasswordForStudent("01234567b", "4321")
            assertTrue(validCheck is com.example.data.AuthAttemptResult.Success)

            val wrongCheck = repo.verifyPasswordForStudent("01234567B", "0000")
            assertTrue(wrongCheck is com.example.data.AuthAttemptResult.Failure)

            val unknownCheck = repo.verifyPasswordForStudent("99999999Z", "4321")
            assertTrue(unknownCheck is com.example.data.AuthAttemptResult.Failure)
        } finally {
            db.close()
        }
    }

    @Test
    fun `wallet starts at zero balance for new users and updates on MoMo top-up`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        assertEquals(0.0, prefs.sessionFlow.first().walletBalanceGhs, 0.001)

        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.AtuDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val repo = com.example.data.AtuRepository(
                dao = db.atuDao(),
                sessionPreferences = prefs
            )
            repo.ensureSeedData()

            // Even with transaction history seeded, new user balance stays GHS 0.00
            assertEquals(0.0, prefs.sessionFlow.first().walletBalanceGhs, 0.001)
            val txs = repo.transactionsFlow.first()
            assertEquals(3, txs.size)
            assertTrue(txs.any { it.title == "Top-up" && it.amountGhs == 50.0 })
            assertTrue(txs.any { it.title == "Paid for Past Questions" && it.amountGhs == 10.0 })
            assertTrue(txs.any { it.title == "Earned for Uploading Book" && it.amountGhs == 5.0 })

            repo.topUpWallet(50.0, "MTN MoMo", "0241234567")
            assertEquals(50.0, prefs.sessionFlow.first().walletBalanceGhs, 0.001)
            assertEquals(4, repo.transactionsFlow.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `admin CRUD operations persist announcements, hostels, and live classes in Room`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.AtuDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val repo = com.example.data.AtuRepository(
                dao = db.atuDao(),
                sessionPreferences = prefs
            )
            repo.ensureSeedData()

            val initialNotices = repo.announcementsFlow.first().size
            val notice = repo.saveAdminAnnouncement(
                title = "Exam Timetable Released",
                category = "Exams",
                dateLabel = "Mon • 9:00 AM",
                location = "Exam Hall",
                summary = "Level 100-400 exam timetable published.",
                fullDetails = "Check SIP and ATU ONE for room numbers.",
                isUrgent = true
            )
            assertEquals(initialNotices + 1, repo.announcementsFlow.first().size)
            repo.deleteAnnouncement(notice.id)
            assertEquals(initialNotices, repo.announcementsFlow.first().size)

            val initialHostels = repo.hostelsFlow.first().size
            val hostel = repo.saveAdminHostel(
                name = "Sablaizer Annex Hostel",
                distanceLabel = "150m from Tudu Gate",
                pricePerSemesterGhs = 2200,
                badge = "Verified",
                amenitiesLabel = "Wi-Fi, Security",
                nearTudu = true,
                availableNow = true,
                phone = "0241112222",
                address = "Barnes Road",
                description = "Clean student rooms."
            )
            assertEquals(initialHostels + 1, repo.hostelsFlow.first().size)
            repo.deleteHostel(hostel.id)
            assertEquals(initialHostels, repo.hostelsFlow.first().size)

            val live = repo.saveAdminLiveClass(
                courseCode = "INF305",
                courseTitle = "Cloud Architecture",
                timeLabel = "04:00 PM",
                lecturer = "Dr. Boateng",
                level = "Level 300",
                roomName = "ATUONE-INF305-LIVE",
                status = com.example.data.LiveClassStatus.UPCOMING
            )
            repo.updateLiveClassStatus(live.id, com.example.data.LiveClassStatus.LIVE_NOW)
            val updatedLive = repo.liveClassesFlow.first().first { it.id == live.id }
            assertEquals("LIVE_NOW", updatedLive.statusName)
            repo.deleteLiveClass(live.id)
            assertFalse(repo.liveClassesFlow.first().any { it.id == live.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun `fcm notification channels are created and push preferences and token persist`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.notifications.AtuNotificationService.ensureChannels(context)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            assertTrue(
                notificationManager.getNotificationChannel(
                    com.example.notifications.AtuNotificationService.CHANNEL_CAMPUS_NEWS
                ) != null
            )
            assertTrue(
                notificationManager.getNotificationChannel(
                    com.example.notifications.AtuNotificationService.CHANNEL_DEADLINE_ALERTS
                ) != null
            )
        }

        val prefs = SessionPreferences(context)
        val initial = prefs.sessionFlow.first()
        assertTrue(initial.campusNewsAlertsEnabled)
        assertTrue(initial.deadlineAlertsEnabled)
        assertEquals("", initial.fcmToken)

        prefs.setCampusNewsAlertsEnabled(false)
        prefs.setDeadlineAlertsEnabled(false)
        prefs.setFcmToken("sample_fcm_token_xyz_12345")

        val updated = prefs.sessionFlow.first()
        assertFalse(updated.campusNewsAlertsEnabled)
        assertFalse(updated.deadlineAlertsEnabled)
        assertEquals("sample_fcm_token_xyz_12345", updated.fcmToken)
    }

    @Test
    fun `campus locations seed and CRUD work in Room and seen push alerts deduplicate cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.AtuDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val repo = com.example.data.AtuRepository(
                dao = db.atuDao(),
                sessionPreferences = prefs
            )
            repo.ensureSeedData()

            val initialCount = repo.campusLocationsFlow.first().size
            assertTrue(initialCount > 0)

            val added = repo.saveAdminCampusLocation(
                name = "ATU Innovation Hub",
                shortLabel = "Inno Hub",
                category = "Campus",
                isCibt = false,
                mapX = 0.55f,
                mapY = 0.42f,
                latitude = 5.5542,
                longitude = -0.2051,
                walkMinutesFromGate = 4,
                distanceLabel = "300m from Tudu Gate",
                openHours = "Mon–Fri • 8:00 AM – 6:00 PM",
                roomsAndServices = "Startup Labs, Co-working",
                directionsSummary = "Walk past the Main Auditorium to the Innovation Hub."
            )
            val afterAdd = repo.campusLocationsFlow.first()
            assertEquals(initialCount + 1, afterAdd.size)
            assertTrue(afterAdd.any { it.id == added.id && it.name == "ATU Innovation Hub" })

            repo.deleteCampusLocation(added.id)
            val afterDelete = repo.campusLocationsFlow.first()
            assertEquals(initialCount, afterDelete.size)
            assertFalse(afterDelete.any { it.id == added.id })
        } finally {
            db.close()
        }

        // Verify seen push alert ID deduplication and cap (100)
        prefs.markPushAlertSeen("alert_1")
        prefs.markPushAlertSeen("alert_2")
        prefs.markPushAlertSeen("alert_1") // duplicate should not increase count
        val seen = prefs.sessionFlow.first().seenPushAlertIds
        assertEquals(setOf("alert_1", "alert_2"), seen)
        assertEquals(2, seen.size)

        for (i in 1..110) {
            prefs.markPushAlertSeen("bulk_alert_$i")
        }
        val cappedSeen = prefs.sessionFlow.first().seenPushAlertIds
        assertEquals(100, cappedSeen.size)
        assertTrue(cappedSeen.contains("bulk_alert_110"))
    }

    @Test
    fun `lecturer session persists staff role without student ID and clears on logout`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        assertFalse(prefs.sessionFlow.first().isLecturerSession)

        prefs.signInAsLecturer(
            fullName = "Dr. Kofi Mensah",
            email = "k.mensah@atu.edu.gh",
            staffId = "atu-lec-014",
            department = "Applied Informatics",
            cloudUid = "lec_uid_123"
        )
        val lecSession = prefs.sessionFlow.first()
        assertTrue(lecSession.isLoggedIn)
        assertTrue(lecSession.isLecturerSession)
        assertEquals("ATU-LEC-014", lecSession.lecturerStaffId)
        assertEquals("Dr. Kofi Mensah", lecSession.fullName)
        assertEquals("Applied Informatics", lecSession.program)
        assertEquals("", lecSession.studentId)

        prefs.signOut()
        val afterLogout = prefs.sessionFlow.first()
        assertFalse(afterLogout.isLoggedIn)
        assertFalse(afterLogout.isLecturerSession)
        assertEquals("", afterLogout.cloudUid)
    }

    @Test
    fun `parseGoogleDirectionsSteps extracts clean turn-by-turn steps and coordinates`() {
        val legJson = org.json.JSONObject(
            """
            {
              "steps": [
                {
                  "html_instructions": "Head <b>north</b> toward Barnes Rd",
                  "distance": { "text": "90 m" },
                  "duration": { "text": "1 min" },
                  "end_location": { "lat": 5.5542, "lng": -0.2054 }
                },
                {
                  "html_instructions": "Turn <b>right</b> onto <b>Tudu Link</b><div style=\"font-size:0.9em\">Destination will be on the left</div>",
                  "distance": { "text": "120 m" },
                  "duration": { "text": "2 mins" },
                  "maneuver": "turn-right",
                  "end_location": { "lat": 5.5549, "lng": -0.2046 }
                }
              ]
            }
            """.trimIndent()
        )
        val steps = com.example.utils.CampusLocationUtils.parseGoogleDirectionsSteps(legJson)
        assertEquals(2, steps.size)
        assertEquals("Head north toward Barnes Rd", steps[0].instruction)
        assertEquals("90 m", steps[0].distanceText)
        assertEquals("1 min", steps[0].durationText)
        assertEquals(5.5542, steps[0].endLat, 0.0001)
        assertEquals(-0.2054, steps[0].endLng, 0.0001)

        assertEquals("Turn right onto Tudu Link Destination will be on the left", steps[1].instruction)
        assertEquals("turn-right", steps[1].maneuver)
        assertEquals("120 m", steps[1].distanceText)
        assertEquals("2 mins", steps[1].durationText)
        assertEquals(5.5549, steps[1].endLat, 0.0001)
        assertEquals(-0.2046, steps[1].endLng, 0.0001)
    }
}
