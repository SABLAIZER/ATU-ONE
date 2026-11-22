package com.example

import com.example.data.AtuCatalog
import com.example.data.AtuRepository
import com.example.data.CourseEntity
import com.example.data.SessionPreferences
import com.example.data.TimetableClassEntity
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
}
