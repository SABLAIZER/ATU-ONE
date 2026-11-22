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
}
