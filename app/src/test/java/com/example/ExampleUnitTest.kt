package com.example

import com.example.data.AtuCatalog
import com.example.data.AtuRepository
import com.example.data.CourseEntity
import com.example.data.SessionPreferences
import com.example.data.TimetableClassEntity
import com.example.notifications.AtuNotificationService
import com.example.notifications.SemesterReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `calculateGpa computes expected 3_45 Second Class Upper`() {
        val sampleCourses = listOf(
            CourseEntity(code = "ICT 101", title = "Intro to ICT", credits = 3, grade = "A"),
            CourseEntity(code = "COMS 102", title = "Communication Skills", credits = 2, grade = "B"),
            CourseEntity(code = "MATH 103", title = "Applied Maths I", credits = 3, grade = "B+"),
            CourseEntity(code = "CSD 104", title = "Structured Programming", credits = 3, grade = "A"),
            CourseEntity(code = "EE 105", title = "Digital Electronics", credits = 3, grade = "B"),
            CourseEntity(code = "BTECH 108", title = "Entrepreneurship", credits = 3, grade = "B+"),
            CourseEntity(code = "LIB 100", title = "Information Literacy", credits = 3, grade = "B")
        )

        val summary = AtuCatalog.calculateGpa(sampleCourses)
        assertEquals(20, summary.totalCredits)
        assertEquals(69.0, summary.totalGradePoints, 0.001)
        assertEquals(3.45, summary.cgpa, 0.001)
        assertEquals("Second Class Upper", summary.classification)
    }

    @Test
    fun `deriveNameFromEmail formats student name cleanly`() {
        assertEquals("Emmanuel Owusu", SessionPreferences.deriveNameFromEmail("emmanuel.owusu@atu.edu.gh"))
        assertEquals("Ama Boateng", SessionPreferences.deriveNameFromEmail("ama_boateng@atu.edu.gh"))
    }

    @Test
    fun `hashPassword matches identical salt and password and differs for wrong password`() {
        val salt = "a1b2c3d4"
        val hash1 = AtuRepository.hashPassword(salt, "atuSecret2026")
        val hash2 = AtuRepository.hashPassword(salt, "atuSecret2026")
        val wrongHash = AtuRepository.hashPassword(salt, "wrongPassword")
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, wrongHash)
    }

    @Test
    fun `timetable entity distinguishes regular classes from synced planner events`() {
        val regularClass = TimetableClassEntity(
            dayOfWeek = "Mon",
            courseCode = "INF 101",
            courseTitle = "Intro to Informatics",
            timeSlot = "8:00 AM - 10:00 AM",
            lecturer = "Dr. Mensah",
            room = "ICT Lab 1"
        )
        val examEvent = TimetableClassEntity(
            dayOfWeek = "Fri",
            courseCode = "INF 101",
            courseTitle = "Final Exam",
            timeSlot = "9:00 AM",
            lecturer = "Exam Hall",
            room = "Main Auditorium",
            entryType = TimetableClassEntity.ENTRY_EXAM
        )
        val deadlineEvent = TimetableClassEntity(
            dayOfWeek = "Wed",
            courseCode = "INF 102",
            courseTitle = "Mini Project Submission",
            timeSlot = "5:00 PM",
            lecturer = "Submission",
            room = "SIP Portal",
            entryType = TimetableClassEntity.ENTRY_DEADLINE
        )

        assertFalse(regularClass.isPlannerEvent)
        assertTrue(examEvent.isPlannerEvent)
        assertTrue(deadlineEvent.isPlannerEvent)
    }

    @Test
    fun `computeTriggerMillis subtracts lead minutes from future event timestamp`() {
        val futureEvent = System.currentTimeMillis() + 3_600_000L * 24L
        val trigger = SemesterReminderScheduler.computeTriggerMillis(futureEvent, leadMinutes = 120)
        assertEquals(futureEvent - 120 * 60_000L, trigger)
    }

    @Test
    fun `campus map catalog covers library, lecture halls, admin offices, and CIBT transit`() {
        val categories = AtuCatalog.campusLocations.map { it.category }.toSet()
        assertTrue(categories.contains("Library"))
        assertTrue(categories.contains("Lecture Halls"))
        assertTrue(categories.contains("Admin"))
        assertTrue(categories.contains("CIBT"))
        assertTrue(AtuCatalog.cibtTransitOptions.isNotEmpty())
        assertEquals("loc_ict_labs", AtuCatalog.findCampusLocationForRoom("ICT Lab 2")?.id)
        assertEquals("loc_cibt", AtuCatalog.findCampusLocationForRoom("CIBT Hall 3")?.id)
    }

    @Test
    fun `live class jitsi room naming and link extraction work properly`() {
        val generated = AtuCatalog.generateJitsiRoomName("INF 101")
        assertTrue(generated.startsWith("ATUONE-INF101-"))
        assertEquals(18, generated.length)

        assertEquals(
            "ATUONE-INF101-LIVE",
            AtuCatalog.extractJitsiRoomName("https://meet.jit.si/ATUONE-INF101-LIVE?jwt=abc")
        )
        assertEquals(
            "ATUONE-MATH103-9X2A",
            AtuCatalog.extractJitsiRoomName("ATUONE-MATH103-9X2A")
        )

        val liveSchedule = AtuCatalog.buildTodayLiveClasses(emptyList(), currentHourOfDay = 9)
        assertTrue(liveSchedule.any { it.courseCode == "INF101" && it.statusLabel == "LIVE NOW - Join" })
        assertTrue(liveSchedule.any { it.courseCode == "COMS102" })
        assertTrue(liveSchedule.any { it.courseCode == "MATH103" })
    }

    @Test
    fun `e_library has 12 seeded books and portal shortcuts contain no fake ATU URLs`() {
        val books = AtuCatalog.seededLibraryBooks()
        assertEquals(12, books.size)
        assertTrue(books.any { it.title.contains("Percy Jackson") && it.pages == 999 })
        assertTrue(books.any { it.courseCode == "INF101" && it.pages == 320 })
        assertTrue(AtuCatalog.seededLeaderboard().size >= 3)

        val urls = AtuCatalog.portalShortcuts.map { it.url }
        assertTrue(urls.contains("https://icampus.atu.edu.gh"))
        assertFalse(urls.any { it.contains("vclass.atu.edu.gh") || it.contains("library.atu.edu.gh") })
    }

    @Test
    fun `notification service computes exact 15_minute trigger and parses timetable start times`() {
        assertEquals(8 to 0, AtuCatalog.parseStartTime("08:00 AM - 10:00 AM"))
        assertEquals(13 to 30, AtuCatalog.parseStartTime("01:30 PM - 03:30 PM"))
        assertEquals(14 to 0, AtuCatalog.parseStartTime("14:00"))
        assertEquals(12 to 0, AtuCatalog.parseStartTime("12:00 PM"))
        assertEquals(0 to 0, AtuCatalog.parseStartTime("12:00 AM"))

        val baseNow = 1_700_000_000_000L
        val futureClassStart = baseNow + 3_600_000L
        val trigger = AtuNotificationService.computeAlertTriggerMillis(
            eventTimestampMillis = futureClassStart,
            leadMinutes = AtuNotificationService.ALERT_LEAD_MINUTES,
            nowMillis = baseNow
        )
        assertEquals(futureClassStart - 15 * 60_000L, trigger)

        val nextWed = AtuCatalog.nextOccurrenceTimestampMillis("Wed", 9, 0, nowMillis = baseNow)
        assertTrue(nextWed > baseNow)
    }

    @Test
    fun `past question cache entity preserves questions serialization cleanly`() {
        val sampleQuestions = listOf(
            "Q1. Define operating systems.",
            "Q2. Convert 10110 binary to decimal."
        )
        val serialized = sampleQuestions.joinToString(com.example.data.PastQuestionPdfEntity.QUESTION_DELIMITER)
        val entity = com.example.data.PastQuestionPdfEntity(
            id = "pdf_test_1",
            courseId = "course_ict",
            fileName = "ICT101_Test.pdf",
            semester = "Semester 1",
            year = "2025",
            pages = 8,
            sizeLabel = "1.2 MB",
            questionsSerialized = serialized,
            isDownloaded = true
        )

        assertEquals(sampleQuestions, entity.sampleQuestionsList())
        assertTrue(entity.isDownloaded)
    }

    @Test
    fun `fcm topic manager builds sanitized programme topics and sanitizes custom topics`() {
        val topic = com.example.notifications.FcmTopicManager.buildProgramTopic(
            program = "BTech Applied Informatics (INF)",
            level = "Level 200"
        )
        assertEquals("atu_prog_inf_l200", topic)
        assertEquals(
            "atu_deadline_alerts",
            com.example.notifications.FcmTopicManager.sanitizeTopic(" ATU Deadline/Alerts! ")
        )
    }

    @Test
    fun `fcm payload parser validates routes and defaults deadlines safely`() {
        val deadline = com.example.notifications.ParsedFcmAlert.fromPayload(
            data = mapOf(
                "type" to "DEADLINE",
                "title" to "Fee Payment Closes Friday",
                "body" to "Pay semester balance on SIP before 5 PM.",
                "route" to "unknown_external_route"
            ),
            notificationTitle = null,
            notificationBody = null,
            fallbackId = "fcm_test_1"
        )
        assertTrue(deadline.isDeadline)
        assertTrue(deadline.urgent)
        assertEquals(com.example.ui.navigation.AtuRoutes.TIMETABLE, deadline.targetRoute)

        val news = com.example.notifications.ParsedFcmAlert.fromPayload(
            data = mapOf(
                "type" to "CAMPUS_NEWS",
                "route" to "live_class"
            ),
            notificationTitle = "SRC General Assembly",
            notificationBody = "Starts at 2 PM at Main Auditorium",
            fallbackId = "fcm_test_2"
        )
        assertFalse(news.isDeadline)
        assertEquals("SRC General Assembly", news.title)
        assertEquals(com.example.ui.navigation.AtuRoutes.LIVE_CLASS, news.targetRoute)
    }

    @Test
    fun `shouldDeliverAlertToStudent scopes ALL to everyone and CLASS to matching course or program and level`() {
        // ALL scope matches any student regardless of course/program/level
        assertTrue(
            AtuNotificationService.shouldDeliverAlertToStudent(
                audienceScope = "ALL",
                courseCode = "",
                targetProgram = "",
                targetLevel = "",
                studentProgram = "BTech Electrical Engineering (ETE)",
                studentLevel = "Level 400",
                studentCourseCodes = listOf("ETE 401")
            )
        )

        // CLASS scope matches enrolled course code ignoring case and whitespace
        assertTrue(
            AtuNotificationService.shouldDeliverAlertToStudent(
                audienceScope = "CLASS",
                courseCode = "inf101",
                targetProgram = "",
                targetLevel = "",
                studentProgram = "BTech Applied Informatics (INF)",
                studentLevel = "Level 100",
                studentCourseCodes = listOf("INF 101", "COMS 102")
            )
        )
        assertEquals("INF101", AtuNotificationService.normalizeCourseCode("inf 101"))

        // CLASS scope matches targetProgram + targetLevel even without matching course code
        assertTrue(
            AtuNotificationService.shouldDeliverAlertToStudent(
                audienceScope = "CLASS",
                courseCode = "COMS 299",
                targetProgram = "COMS",
                targetLevel = "Level 200",
                studentProgram = "BTech Computer Science (COMS)",
                studentLevel = "200",
                studentCourseCodes = listOf("COMS 201")
            )
        )

        // CLASS scope excludes unrelated student course/program/level
        assertFalse(
            AtuNotificationService.shouldDeliverAlertToStudent(
                audienceScope = "CLASS",
                courseCode = "INF 101",
                targetProgram = "INF",
                targetLevel = "Level 100",
                studentProgram = "BTech Electrical Engineering (ETE)",
                studentLevel = "Level 300",
                studentCourseCodes = listOf("ETE 301", "MATH 302")
            )
        )
    }

    @Test
    fun `campus location utils validates maps key, formats distance and ETA, and prioritizes live pins`() {
        assertFalse(com.example.utils.CampusLocationUtils.isMapsApiKeyConfigured(""))
        assertFalse(com.example.utils.CampusLocationUtils.isMapsApiKeyConfigured("   "))
        assertFalse(com.example.utils.CampusLocationUtils.isMapsApiKeyConfigured("MAPS_API_KEY_DEFAULT_VALUE"))
        assertTrue(com.example.utils.CampusLocationUtils.isMapsApiKeyConfigured("AIzaSyRealConfiguredKey123"))

        // ATU Tudu Main Gate -> ATU Library (~100-300m) and -> CIBT (~1km+)
        val toLibrary = com.example.utils.CampusLocationUtils.distanceMeters(5.5540, -0.2055, 5.5547, -0.2047)
        assertTrue(toLibrary in 90.0..250.0)
        assertTrue(com.example.utils.CampusLocationUtils.formatDistance(toLibrary).endsWith(" m"))
        assertTrue(com.example.utils.CampusLocationUtils.estimateWalkMinutes(toLibrary) >= 1)

        val toCibt = com.example.utils.CampusLocationUtils.distanceMeters(5.5540, -0.2055, 5.5650, -0.2090)
        assertTrue(toCibt > 1000.0)
        assertTrue(com.example.utils.CampusLocationUtils.formatDistance(toCibt).endsWith(" km"))
        assertTrue(com.example.utils.CampusLocationUtils.estimateWalkMinutes(toCibt) >= 10)

        val customAdminPin = com.example.data.CampusLocation(
            id = "loc_admin_secret_lab",
            name = "Robotics Annex",
            shortLabel = "RobLab",
            category = "Lecture Halls",
            mapX = 0.5f,
            mapY = 0.5f,
            latitude = 5.5546,
            longitude = -0.2049,
            walkMinutesFromGate = 6,
            distanceLabel = "340 m",
            openHours = "8:00 AM - 6:00 PM",
            roomsAndServices = "Room R-204, Drone Lab",
            directionsSummary = "Hidden behind B-Block workshop.",
            stepsFromGate = listOf("Turn left behind the printing press."),
            hardToFind = true,
            floorLevel = "2nd Floor, East Wing",
            landmarkHint = "Green metal staircase beside the generator house"
        )
        val pool = listOf(customAdminPin) + AtuCatalog.campusLocations
        assertEquals(
            "loc_admin_secret_lab",
            com.example.utils.CampusLocationUtils.findLocationForRoom("R-204", pool)?.id
        )
        assertEquals(
            "loc_admin_secret_lab",
            com.example.utils.CampusLocationUtils.findLocationForRoom("East Wing", pool)?.id
        )
        assertEquals(
            "loc_admin_secret_lab",
            com.example.utils.CampusLocationUtils.findLocationForRoom("generator house", pool)?.id
        )
    }

    @Test
    fun `campus map directions helpers, key resolution, photoUrl check, and starter places work cleanly`() {
        // Arrival threshold strictly < 20m
        assertTrue(com.example.utils.CampusLocationUtils.hasArrived(0.0))
        assertTrue(com.example.utils.CampusLocationUtils.hasArrived(19.9))
        assertFalse(com.example.utils.CampusLocationUtils.hasArrived(20.0))
        assertFalse(com.example.utils.CampusLocationUtils.hasArrived(120.0))

        // Settings key overrides placeholder/env key
        assertEquals(
            "AIzaSettingsKey",
            com.example.utils.CampusLocationUtils.resolveEffectiveMapsApiKey("MAPS_API_KEY_DEFAULT_VALUE", "AIzaSettingsKey")
        )
        assertEquals(
            "AIzaBuildKey",
            com.example.utils.CampusLocationUtils.resolveEffectiveMapsApiKey("AIzaBuildKey", "  ")
        )
        assertEquals(
            "",
            com.example.utils.CampusLocationUtils.resolveEffectiveMapsApiKey("MAPS_API_KEY_DEFAULT_VALUE", "")
        )

        // Photo URL validator
        assertTrue(com.example.utils.CampusLocationUtils.isValidOptionalPhotoUrl(""))
        assertTrue(com.example.utils.CampusLocationUtils.isValidOptionalPhotoUrl("https://atu.edu.gh/campus.jpg"))
        assertFalse(com.example.utils.CampusLocationUtils.isValidOptionalPhotoUrl("javascript:alert(1)"))

        // Google encoded polyline decoder (canonical 3-point sample from Google documentation)
        val decoded = com.example.utils.CampusLocationUtils.decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].first, 0.001)
        assertEquals(-120.2, decoded[0].second, 0.001)
        assertEquals(43.252, decoded[2].first, 0.001)
        assertEquals(-126.453, decoded[2].second, 0.001)

        // All 9 requested starter places exist with exact descriptions
        val byName = AtuCatalog.campusLocations.associateBy { it.name }
        listOf(
            "CIBT Campus",
            "Canteen",
            "K-Block",
            "N-Block",
            "B-Tech Block",
            "New Auditorium",
            "Old Auditorium",
            "Banks",
            "Clinic"
        ).forEach { expected ->
            assertTrue("Missing starter place: $expected", byName.keys.any { it.startsWith(expected) })
        }
        assertEquals("Library and Labs inside", byName["B-Tech Block"]?.roomsAndServices)
    }

    @Test
    fun `walking step helpers strip HTML, build fallback steps, and advance active step by live distance`() {
        val cleaned = com.example.utils.CampusLocationUtils.stripHtmlInstructions(
            "Head <b>north</b> on Liberia Rd<div style=\"font-size:0.9em\">Pass the &amp; ATU Gate&nbsp;&#39;Main&#39;</div>"
        )
        assertEquals("Head north on Liberia Rd Pass the & ATU Gate 'Main'", cleaned)

        val loc = com.example.data.CampusLocation(
            id = "loc_test_steps",
            name = "Test Block",
            shortLabel = "Test",
            category = "Block",
            mapX = 0.5f,
            mapY = 0.5f,
            latitude = 5.5545,
            longitude = -0.2055,
            walkMinutesFromGate = 4,
            distanceLabel = "250 m",
            openHours = "8 AM - 5 PM",
            roomsAndServices = "Labs",
            directionsSummary = "Inside campus",
            stepsFromGate = listOf("Walk straight past the gate", "Turn left at the fountain"),
            hardToFind = true,
            floorLevel = "2nd Floor",
            landmarkHint = "Blue signboard"
        )
        val fallback = com.example.utils.CampusLocationUtils.buildFallbackWalkingSteps(loc, 250.0, 4)
        assertEquals(4, fallback.size)
        assertEquals("straight", fallback[0].maneuver)
        assertEquals("turn-left", fallback[1].maneuver)
        assertTrue(fallback[2].instruction.contains("Blue signboard"))
        assertTrue(fallback[3].instruction.contains("2nd Floor"))

        val apiSteps = listOf(
            com.example.utils.WalkingStep("Start walking", "50 m", "1 min", "straight", endLat = 5.5540, endLng = -0.2055),
            com.example.utils.WalkingStep("Turn right", "80 m", "1 min", "turn-right", endLat = 5.5550, endLng = -0.2055)
        )
        // Student standing right on step 0's endLat/endLng (0m away <= 18m) advances to step 1
        assertEquals(1, com.example.utils.CampusLocationUtils.findActiveStepIndex(apiSteps, 5.5540, -0.2055))
        // Student far from step 0's endLat/endLng stays on step 0
        assertEquals(0, com.example.utils.CampusLocationUtils.findActiveStepIndex(apiSteps, 5.5530, -0.2055))
    }

    @Test
    fun `timetable utils detects live class, upcoming today, weekend wrap, and matches room pin`() {
        val range = com.example.utils.TimetableUtils.parseTimeRange("08:00 AM - 10:00 AM")
        assertEquals(8 to 0, range.first)
        assertEquals(10 to 0, range.second)

        val classes = listOf(
            TimetableClassEntity(
                id = 1,
                dayOfWeek = "Mon",
                courseCode = "INF 101",
                courseTitle = "Intro to Informatics",
                timeSlot = "08:00 AM - 10:00 AM",
                lecturer = "Dr. Mensah",
                room = "B-Tech Block"
            ),
            TimetableClassEntity(
                id = 2,
                dayOfWeek = "Mon",
                courseCode = "COMS 102",
                courseTitle = "Communication Skills",
                timeSlot = "11:00 AM - 01:00 PM",
                lecturer = "Mrs. Boateng",
                room = "K-Block"
            )
        )

        // Monday 09:00 AM -> INF 101 is In Progress
        val monLive = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 21, 9, 0, 0) // Monday
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val liveInfo = com.example.utils.TimetableUtils.findNextClass(classes, AtuCatalog.campusLocations, monLive)
        assertTrue(liveInfo != null && liveInfo.isLiveNow)
        assertEquals("INF 101", liveInfo?.entry?.courseCode)
        assertEquals("loc_btech_block", liveInfo?.matchedLocation?.id)

        // Monday 10:30 AM -> COMS 102 starts in 30 min
        val monSoon = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 21, 10, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val soonInfo = com.example.utils.TimetableUtils.findNextClass(classes, AtuCatalog.campusLocations, monSoon)
        assertTrue(soonInfo != null && soonInfo.startsSoon && !soonInfo.isLiveNow)
        assertEquals("Starts in 30 min", soonInfo?.statusLabel)
        assertEquals("loc_k_block", soonInfo?.matchedLocation?.id)

        // Saturday 02:00 PM -> wraps to Monday 8:00 AM
        val sat = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 26, 14, 0, 0) // Saturday
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val nextWeek = com.example.utils.TimetableUtils.findNextClass(classes, AtuCatalog.campusLocations, sat)
        assertTrue(nextWeek != null && !nextWeek.isToday)
        assertTrue(nextWeek!!.statusLabel.startsWith("Next: Mon"))
    }

    @Test
    fun `findNextUpcomingExam ignores past exams and deadlines and computes exact DD HH MM SS`() {
        val now = 1_700_000_000_000L
        val twoDaysThreeHrsFiveMinNineSec = ((2L * 24L + 3L) * 3600L + 5L * 60L + 9L) * 1000L
        val events = listOf(
            TimetableClassEntity(
                id = 10,
                dayOfWeek = "Mon",
                courseCode = "INF 100",
                courseTitle = "Past Exam",
                timeSlot = "09:00 AM",
                lecturer = "Hall",
                room = "Old Auditorium",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventTimestampMillis = now - 60_000L
            ),
            TimetableClassEntity(
                id = 11,
                dayOfWeek = "Tue",
                courseCode = "INF 102",
                courseTitle = "Project Deadline",
                timeSlot = "05:00 PM",
                lecturer = "SIP",
                room = "Online",
                entryType = TimetableClassEntity.ENTRY_DEADLINE,
                eventTimestampMillis = now + 3_600_000L
            ),
            TimetableClassEntity(
                id = 12,
                dayOfWeek = "Fri",
                courseCode = "MATH 103",
                courseTitle = "Applied Maths Final Exam",
                timeSlot = "09:00 AM",
                lecturer = "Exam Hall",
                room = "New Auditorium",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventTimestampMillis = now + twoDaysThreeHrsFiveMinNineSec
            ),
            TimetableClassEntity(
                id = 13,
                dayOfWeek = "Mon",
                courseCode = "INF 105",
                courseTitle = "Later Exam",
                timeSlot = "09:00 AM",
                lecturer = "Exam Hall",
                room = "K-Block",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventTimestampMillis = now + twoDaysThreeHrsFiveMinNineSec + 86_400_000L
            )
        )

        val info = com.example.utils.TimetableUtils.findNextUpcomingExam(events, AtuCatalog.campusLocations, now)
        assertTrue(info != null)
        assertEquals("MATH 103", info?.entry?.courseCode)
        assertEquals(2L, info?.days)
        assertEquals(3L, info?.hours)
        assertEquals(5L, info?.minutes)
        assertEquals(9L, info?.seconds)
        assertFalse(info!!.isToday)
        assertEquals("loc_new_auditorium", info.matchedLocation?.id)
    }

    @Test
    fun `evaluateExamCelebration distinguishes no exams, active exam start, and all exams completed`() {
        val now = 1_700_000_000_000L
        assertEquals(
            com.example.utils.ExamCelebrationState.NONE,
            com.example.utils.TimetableUtils.evaluateExamCelebration(emptyList(), now)
        )

        val upcomingOnly = listOf(
            TimetableClassEntity(
                id = 1,
                dayOfWeek = "Mon",
                courseCode = "INF 101",
                courseTitle = "Future Exam",
                timeSlot = "09:00 AM",
                lecturer = "Hall",
                room = "K-Block",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventTimestampMillis = now + 86_400_000L
            )
        )
        assertEquals(
            com.example.utils.ExamCelebrationState.NONE,
            com.example.utils.TimetableUtils.evaluateExamCelebration(upcomingOnly, now)
        )

        val examJustStarted = upcomingOnly + TimetableClassEntity(
            id = 2,
            dayOfWeek = "Fri",
            courseCode = "MATH 103",
            courseTitle = "Starting Now",
            timeSlot = "09:00 AM",
            lecturer = "Hall",
            room = "New Auditorium",
            entryType = TimetableClassEntity.ENTRY_EXAM,
            eventTimestampMillis = now - 15_000L
        )
        assertEquals(
            com.example.utils.ExamCelebrationState.EXAM_STARTED,
            com.example.utils.TimetableUtils.evaluateExamCelebration(examJustStarted, now)
        )

        val allCompleted = listOf(
            TimetableClassEntity(
                id = 3,
                dayOfWeek = "Thu",
                courseCode = "COMS 102",
                courseTitle = "Finished Exam",
                timeSlot = "09:00 AM",
                lecturer = "Hall",
                room = "Old Auditorium",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventTimestampMillis = now - 3_600_000L
            )
        )
        assertEquals(
            com.example.utils.ExamCelebrationState.ALL_EXAMS_COMPLETED,
            com.example.utils.TimetableUtils.evaluateExamCelebration(allCompleted, now)
        )
    }

    @Test
    fun `shareTextUtils formats campus pins, exam countdowns, and live class links cleanly`() {
        val loc = com.example.data.CampusLocation(
            id = "loc_share_test",
            name = "B-Tech Block",
            shortLabel = "B-Tech",
            category = "Block",
            mapX = 0.5f,
            mapY = 0.5f,
            latitude = 5.5542,
            longitude = -0.2051,
            walkMinutesFromGate = 3,
            distanceLabel = "180 m",
            openHours = "7:00 AM - 8:00 PM",
            roomsAndServices = "Library and Labs inside",
            directionsSummary = "Near main gate",
            stepsFromGate = emptyList(),
            floorLevel = "2nd Floor",
            landmarkHint = "Next to Canteen"
        )
        val pinText = com.example.utils.ShareTextUtils.buildCampusPinShareText(loc)
        assertTrue(pinText.contains("B-Tech Block"))
        assertTrue(pinText.contains("2nd Floor"))
        assertTrue(pinText.contains("Next to Canteen"))
        assertTrue(pinText.contains("https://maps.google.com/?q=5.5542,-0.2051"))

        val examInfo = com.example.utils.ExamCountdownInfo(
            entry = TimetableClassEntity(
                id = 99,
                dayOfWeek = "Fri",
                courseCode = "INF 101",
                courseTitle = "Intro to Informatics",
                timeSlot = "09:00 AM",
                lecturer = "Exam Hall",
                room = "New Auditorium",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventDateLabel = "Fri, Dec 25"
            ),
            remainingMillis = 0L,
            days = 2L,
            hours = 4L,
            minutes = 15L,
            seconds = 30L,
            isToday = false,
            isImminent = false,
            matchedLocation = loc
        )
        val examText = com.example.utils.ShareTextUtils.buildExamCountdownShareText(examInfo)
        assertTrue(examText.contains("INF 101"))
        assertTrue(examText.contains("2d 4h 15m"))
        assertTrue(examText.contains("New Auditorium"))
        assertTrue(examText.contains("https://maps.google.com/?q=5.5542,-0.2051"))

        val liveItem = com.example.data.LiveClassScheduleItem(
            id = "live_test",
            courseCode = "COMS102",
            courseTitle = "Communication Skills",
            timeLabel = "10:00 AM - 12:00 PM",
            lecturer = "Mrs. Boateng",
            level = "Level 100",
            roomName = "ATUONE-COMS102-LIVE",
            status = com.example.data.LiveClassStatus.LIVE_NOW,
            statusLabel = "LIVE NOW - Join",
            participantsCount = 24
        )
        val liveText = com.example.utils.ShareTextUtils.buildLiveClassShareText(liveItem)
        assertTrue(liveText.contains("COMS102"))
        assertTrue(liveText.contains("https://meet.jit.si/ATUONE-COMS102-LIVE"))
    }

    @Test
    fun `gpaPlannerUtils handles achievable, stretch, reached, impossible, invalid, and distinct semesters`() {
        val current = com.example.data.GpaSummary(
            cgpa = 3.20,
            totalCredits = 15,
            totalGradePoints = 48.0,
            classification = "Second Class Upper",
            encouragement = "Keep it up"
        )

        val achievable = com.example.utils.GpaPlannerUtils.calculateTargetGpaPlan(current, 3.30, 15)
        assertEquals(com.example.utils.TargetGpaStatus.ACHIEVABLE, achievable.status)
        assertEquals(3.40, achievable.requiredGpa, 0.001)

        val stretch = com.example.utils.GpaPlannerUtils.calculateTargetGpaPlan(current, 3.50, 15)
        assertEquals(com.example.utils.TargetGpaStatus.STRETCH, stretch.status)
        assertEquals(3.80, stretch.requiredGpa, 0.001)

        val impossible = com.example.utils.GpaPlannerUtils.calculateTargetGpaPlan(current, 3.80, 15)
        assertEquals(com.example.utils.TargetGpaStatus.IMPOSSIBLE, impossible.status)
        assertTrue(impossible.requiredGpa > 4.0)

        val reached = com.example.utils.GpaPlannerUtils.calculateTargetGpaPlan(current, 1.50, 15)
        assertEquals(com.example.utils.TargetGpaStatus.ALREADY_REACHED, reached.status)

        val invalid = com.example.utils.GpaPlannerUtils.calculateTargetGpaPlan(current, 4.50, 15)
        assertEquals(com.example.utils.TargetGpaStatus.INVALID, invalid.status)

        val semesters = com.example.utils.GpaPlannerUtils.distinctSemesters(
            listOf(
                CourseEntity(code = "A", title = "A", credits = 3, grade = "A", semester = "Sem 2"),
                CourseEntity(code = "B", title = "B", credits = 3, grade = "B", semester = "Sem 1"),
                CourseEntity(code = "C", title = "C", credits = 3, grade = "A", semester = "Sem 1")
            )
        )
        assertEquals(listOf("Sem 1", "Sem 2"), semesters)
    }

    @Test
    fun `isStaffPortalDeepLink strictly accepts only atuone staff-portal scheme and host`() {
        assertTrue(com.example.ui.AtuViewModel.isStaffPortalDeepLink("atuone", "staff-portal"))
        assertTrue(com.example.ui.AtuViewModel.isStaffPortalDeepLink("ATUONE", "STAFF-PORTAL"))
        assertFalse(com.example.ui.AtuViewModel.isStaffPortalDeepLink("https", "staff-portal"))
        assertFalse(com.example.ui.AtuViewModel.isStaffPortalDeepLink("atuone", "home"))
        assertFalse(com.example.ui.AtuViewModel.isStaffPortalDeepLink("javascript", "staff-portal"))
        assertFalse(com.example.ui.AtuViewModel.isStaffPortalDeepLink(null, "staff-portal"))
        assertFalse(com.example.ui.AtuViewModel.isStaffPortalDeepLink("atuone", null))
    }

    @Test
    fun `attendanceTrackerUtils computes 75 percent eligibility, recovery classes, skip margin, and json roundtrip`() {
        val noData = com.example.utils.CourseAttendanceRecord("INF101", "Computing", 0, 0)
        assertEquals(com.example.utils.AttendanceStatus.NO_DATA, noData.status)
        assertEquals(0, noData.classesNeededFor75())
        assertEquals(0, noData.classesCanSkipSafely())

        val below = com.example.utils.CourseAttendanceRecord("INF102", "Networks", attended = 6, missed = 4)
        assertEquals(com.example.utils.AttendanceStatus.BELOW_75, below.status)
        assertEquals(60f, below.percentage, 0.01f)
        assertEquals(6, below.classesNeededFor75())
        assertEquals(0, below.classesCanSkipSafely())

        val atRisk = com.example.utils.CourseAttendanceRecord("INF103", "OOP", attended = 3, missed = 1)
        assertEquals(com.example.utils.AttendanceStatus.AT_RISK, atRisk.status)
        assertEquals(0, atRisk.classesNeededFor75())
        assertEquals(0, atRisk.classesCanSkipSafely())

        val safe = com.example.utils.CourseAttendanceRecord("INF104", "DB", attended = 9, missed = 1)
        assertEquals(com.example.utils.AttendanceStatus.SAFE, safe.status)
        assertEquals(2, safe.classesCanSkipSafely())

        val raw = com.example.utils.AttendanceTrackerUtils.serialize(listOf(below, safe))
        val parsed = com.example.utils.AttendanceTrackerUtils.deserialize(raw)
        assertEquals(2, parsed.size)
        assertEquals("INF102", parsed[0].courseCode)
        assertEquals(6, parsed[0].attended)

        val merged = com.example.utils.AttendanceTrackerUtils.mergeWithTimetableCourses(
            stored = listOf(safe),
            timetableCourses = listOf("inf 104" to "DB Systems", "MATH101" to "Calculus")
        )
        assertEquals(2, merged.size)
        assertEquals("INF104", merged[0].courseCode)
        assertEquals("MATH101", merged[1].courseCode)
    }

    @Test
    fun `announcementFilterUtils builds categories and filters by keyword, category, and urgent flag`() {
        val sample = listOf(
            com.example.data.CampusAnnouncement("1", "Mid-Sem Exam Hall Allocation", "Exams", "Today", "CIBT Block B", "Check seat numbers", "Full list posted", isUrgent = true),
            com.example.data.CampusAnnouncement("2", "SRC Cultural Night", "SRC", "Fri", "Main Auditorium", "Join the celebration", "Music and food", isUrgent = false),
            com.example.data.CampusAnnouncement("3", "Tuition Fee Deadline", "Fees", "Mon", "SIP Portal", "Pay balance before Friday", "Avoid late penalty", isUrgent = true)
        )

        val cats = com.example.utils.AnnouncementFilterUtils.buildCategories(sample)
        assertEquals(listOf("All", "Urgent", "Exams", "Fees", "SRC"), cats)

        val urgent = com.example.utils.AnnouncementFilterUtils.filter(sample, "Urgent", "")
        assertEquals(listOf("1", "3"), urgent.map { it.id })

        val byHall = com.example.utils.AnnouncementFilterUtils.filter(sample, "All", "cibt")
        assertEquals(listOf("1"), byHall.map { it.id })

        val combined = com.example.utils.AnnouncementFilterUtils.filter(sample, "Fees", "penalty")
        assertEquals(listOf("3"), combined.map { it.id })

        val empty = com.example.utils.AnnouncementFilterUtils.filter(sample, "SRC", "exam")
        assertTrue(empty.isEmpty())
    }
}



