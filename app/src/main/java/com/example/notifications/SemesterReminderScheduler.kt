package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.ui.navigation.AtuRoutes

class SemesterReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getIntExtra(EXTRA_EVENT_ID, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "ATU Semester Reminder"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "You have an upcoming exam or project deadline in 15 minutes."

        AtuNotificationService.postNotification(
            context = context,
            notificationId = eventId + 4000,
            channelId = CHANNEL_ID,
            title = title,
            body = body,
            targetRoute = AtuRoutes.TIMETABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "atu_semester_reminders"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                val existing = manager.getNotificationChannel(CHANNEL_ID)
                if (existing == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Exam & Deadline 15-Min Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Reminders for ATU exam dates and project deadlines"
                        enableVibration(true)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}

object SemesterReminderScheduler {

    fun computeTriggerMillis(eventTimestampMillis: Long, leadMinutes: Int): Long {
        val leadMillis = leadMinutes.coerceAtLeast(0) * 60_000L
        return (eventTimestampMillis - leadMillis).coerceAtLeast(System.currentTimeMillis() + 5_000L)
    }

    fun scheduleReminder(
        context: Context,
        eventId: Int,
        title: String,
        body: String,
        eventTimestampMillis: Long,
        leadMinutes: Int = AtuNotificationService.ALERT_LEAD_MINUTES
    ) {
        AtuNotificationService.ensureChannels(context)
        val intent = Intent(context, SemesterReminderReceiver::class.java).apply {
            putExtra(SemesterReminderReceiver.EXTRA_EVENT_ID, eventId)
            putExtra(SemesterReminderReceiver.EXTRA_TITLE, title)
            putExtra(SemesterReminderReceiver.EXTRA_BODY, body)
        }
        val primaryTrigger = computeTriggerMillis(eventTimestampMillis, leadMinutes)
        AtuNotificationService.scheduleAlarm(
            context = context,
            requestCode = eventId + 10_000,
            triggerAtMillis = primaryTrigger,
            intent = intent
        )

        // Always arm a final 15-minute warning if the primary reminder was scheduled earlier (e.g. 2 hrs or 1 day ahead)
        if (leadMinutes > AtuNotificationService.ALERT_LEAD_MINUTES && eventTimestampMillis > System.currentTimeMillis() + 60_000L) {
            val fifteenMinTrigger = computeTriggerMillis(eventTimestampMillis, AtuNotificationService.ALERT_LEAD_MINUTES)
            val finalWarningIntent = Intent(context, SemesterReminderReceiver::class.java).apply {
                putExtra(SemesterReminderReceiver.EXTRA_EVENT_ID, eventId + 20_000)
                putExtra(SemesterReminderReceiver.EXTRA_TITLE, "Starts in 15 mins • $title")
                putExtra(SemesterReminderReceiver.EXTRA_BODY, body)
            }
            AtuNotificationService.scheduleAlarm(
                context = context,
                requestCode = eventId + 20_000,
                triggerAtMillis = fifteenMinTrigger,
                intent = finalWarningIntent
            )
        }
    }

    fun cancelReminder(context: Context, eventId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(eventId + 10_000, eventId + 20_000).forEach { reqCode ->
            val intent = Intent(context, SemesterReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: return@forEach
            runCatching {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
