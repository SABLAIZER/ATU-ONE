package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SessionPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
}
