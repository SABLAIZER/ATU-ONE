package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AtuCatalog
import com.example.data.AtuDatabase
import com.example.data.LiveClassScheduleItem
import com.example.data.SessionPreferences
import com.example.data.TimetableClassEntity
import com.example.ui.navigation.AtuRoutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object AtuNotificationService {

    const val ALERT_LEAD_MINUTES = 15
    const val CHANNEL_LIVE_CLASS_ALERTS = "atu_live_class_alerts"
    const val CHANNEL_EXAM_ALERTS = SemesterReminderReceiver.CHANNEL_ID
    const val CHANNEL_CAMPUS_NEWS = "atu_campus_news_alerts"
    const val CHANNEL_DEADLINE_ALERTS = "atu_deadline_alerts"

    const val EXTRA_TARGET_ROUTE = "extra_target_route"
    const val EXTRA_FCM_ROUTE = "route"
    const val EXTRA_ALERT_TITLE = "extra_alert_title"
    const val EXTRA_ALERT_BODY = "extra_alert_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_LIVE_ROOM = "extra_live_room"

    fun ensureChannels(context: Context) {
        SemesterReminderReceiver.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_LIVE_CLASS_ALERTS) == null) {
                val liveChannel = NotificationChannel(
                    CHANNEL_LIVE_CLASS_ALERTS,
                    "Live Class 15-Min Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts 15 minutes before ATU ONE live classes begin"
                    enableVibration(true)
                }
                manager.createNotificationChannel(liveChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_CAMPUS_NEWS) == null) {
                val newsChannel = NotificationChannel(
                    CHANNEL_CAMPUS_NEWS,
                    "Campus News & Notices",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Important ATU campus announcements, events, and SRC updates"
                    enableVibration(true)
                }
                manager.createNotificationChannel(newsChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_DEADLINE_ALERTS) == null) {
                val deadlineChannel = NotificationChannel(
                    CHANNEL_DEADLINE_ALERTS,
                    "Academic & Fee Deadlines",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Urgent registration, fee payment, exam, and assignment deadline alerts"
                    enableVibration(true)
                }
                manager.createNotificationChannel(deadlineChannel)
            }
        }
    }

    fun resolveAllowedRoute(rawRoute: String?, fallback: String = AtuRoutes.HOME): String {
        val candidate = rawRoute?.trim()?.lowercase().orEmpty()
        return when (candidate) {
            AtuRoutes.HOME,
            AtuRoutes.TIMETABLE,
            AtuRoutes.QUESTIONS,
            AtuRoutes.HOSTEL,
            AtuRoutes.PROFILE,
            AtuRoutes.CGPA_CALCULATOR,
            AtuRoutes.STUDENT_PORTAL,
            AtuRoutes.CAMPUS_MAP,
            AtuRoutes.LIVE_CLASS,
            AtuRoutes.E_LIBRARY -> candidate
            else -> fallback
        }
    }

    fun normalizeCourseCode(raw: String): String =
        raw.uppercase().filter { it.isLetterOrDigit() }

    /**
     * Determines whether a Firestore alert should be delivered to a specific student.
     * - audienceScope == "ALL" -> always delivered to all students.
     * - audienceScope == "CLASS" -> delivered only if the student matches the course code
     *   (from their enrolled courses or timetable) OR matches targetProgram + targetLevel.
     */
    fun shouldDeliverAlertToStudent(
        audienceScope: String,
        courseCode: String,
        targetProgram: String,
        targetLevel: String,
        studentProgram: String,
        studentLevel: String,
        studentCourseCodes: Collection<String>
    ): Boolean {
        if (!audienceScope.equals("CLASS", ignoreCase = true)) return true
        val normTargetCourse = normalizeCourseCode(courseCode)
        val normalizedStudentCourses = studentCourseCodes.map { normalizeCourseCode(it) }.filter { it.isNotBlank() }
        if (normTargetCourse.isNotBlank() && normalizedStudentCourses.any { it == normTargetCourse || it.contains(normTargetCourse) || normTargetCourse.contains(it) }) {
            return true
        }
        val cleanTargetProg = targetProgram.trim()
        val cleanTargetLvl = targetLevel.trim()
        val programMatches = cleanTargetProg.isBlank() ||
            studentProgram.equals(cleanTargetProg, ignoreCase = true) ||
            studentProgram.contains(cleanTargetProg, ignoreCase = true) ||
            cleanTargetProg.contains(studentProgram.substringAfterLast("(").substringBefore(")").ifBlank { studentProgram }, ignoreCase = true)
        val levelMatches = cleanTargetLvl.isBlank() ||
            studentLevel.equals(cleanTargetLvl, ignoreCase = true) ||
            studentLevel.filter { it.isDigit() } == cleanTargetLvl.filter { it.isDigit() }
        return (cleanTargetProg.isNotBlank() || cleanTargetLvl.isNotBlank()) && programMatches && levelMatches
    }

    fun computeAlertTriggerMillis(
        eventTimestampMillis: Long,
        leadMinutes: Int = ALERT_LEAD_MINUTES,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val leadMillis = leadMinutes.coerceAtLeast(0) * 60_000L
        return (eventTimestampMillis - leadMillis).coerceAtLeast(nowMillis + 5_000L)
    }

    fun liveClassRequestCode(liveClassId: String): Int =
        30_000 + (liveClassId.hashCode() and 0x0FFF)

    fun scheduleLiveClass15MinAlert(
        context: Context,
        item: LiveClassScheduleItem,
        customStartTimestampMillis: Long? = null
    ) {
        ensureChannels(context)
        val now = System.currentTimeMillis()
        val startMillis = customStartTimestampMillis ?: AtuCatalog.nextOccurrenceTimestampMillis(
            dayOfWeek = item.dayOfWeek,
            hourOfDay = item.startHour,
            minute = item.startMinute,
            nowMillis = now
        )
        val triggerAt = computeAlertTriggerMillis(startMillis, ALERT_LEAD_MINUTES, now)
        val requestCode = liveClassRequestCode(item.id)
        val title = "Live Class in 15 mins: ${item.courseCode}"
        val body = "${item.courseTitle} (${item.lecturer}) starts in 15 minutes. Tap to enter ${item.roomName}."

        val intent = Intent(context, LiveClassAlertReceiver::class.java).apply {
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_ALERT_TITLE, title)
            putExtra(EXTRA_ALERT_BODY, body)
            putExtra(EXTRA_TARGET_ROUTE, AtuRoutes.LIVE_CLASS)
            putExtra(EXTRA_LIVE_ROOM, item.roomName)
        }
        scheduleAlarm(context, requestCode, triggerAt, intent)
    }

    fun cancelLiveClassAlert(context: Context, liveClassId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = liveClassRequestCode(liveClassId)
        val intent = Intent(context, LiveClassAlertReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        runCatching {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun syncAll15MinuteAlerts(
        context: Context,
        notificationsEnabled: Boolean,
        timetableClasses: List<TimetableClassEntity>,
        mutedLiveClassIds: Set<String>
    ) {
        ensureChannels(context)
        val liveClasses = AtuCatalog.buildTodayLiveClasses(timetableClasses)
        val plannerEvents = timetableClasses.filter { it.isPlannerEvent }

        if (!notificationsEnabled) {
            liveClasses.forEach { cancelLiveClassAlert(context, it.id) }
            plannerEvents.forEach { SemesterReminderScheduler.cancelReminder(context, it.id) }
            return
        }

        liveClasses.forEach { liveItem ->
            if (mutedLiveClassIds.contains(liveItem.id)) {
                cancelLiveClassAlert(context, liveItem.id)
            } else {
                scheduleLiveClass15MinAlert(context, liveItem)
            }
        }

        plannerEvents.forEach { event ->
            if (event.reminderEnabled) {
                val typeLabel = if (event.entryType == TimetableClassEntity.ENTRY_EXAM) "Exam" else "Project Deadline"
                SemesterReminderScheduler.scheduleReminder(
                    context = context,
                    eventId = event.id,
                    title = "ATU $typeLabel: ${event.courseCode}",
                    body = "${event.courseTitle} • ${event.eventDateLabel} (${event.timeSlot}) at ${event.room}",
                    eventTimestampMillis = event.eventTimestampMillis,
                    leadMinutes = event.reminderLeadMinutes
                )
            } else {
                SemesterReminderScheduler.cancelReminder(context, event.id)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun postNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        targetRoute: String = AtuRoutes.HOME,
        liveRoom: String? = null
    ) {
        ensureChannels(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            if (!liveRoom.isNullOrBlank()) {
                putExtra(EXTRA_LIVE_ROOM, liveRoom)
            }
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (targetRoute == AtuRoutes.LIVE_CLASS) {
            builder.addAction(0, "Join Live Class", contentPendingIntent)
        } else if (targetRoute == AtuRoutes.TIMETABLE) {
            builder.addAction(0, "View Timetable", contentPendingIntent)
        } else if (targetRoute == AtuRoutes.HOME) {
            builder.addAction(0, "View Notice", contentPendingIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun postCampusAlertNotification(
        context: Context,
        title: String,
        body: String,
        isDeadline: Boolean,
        targetRoute: String? = null,
        notificationId: Int = ((System.currentTimeMillis() and 0x7FFF).toInt() + if (isDeadline) 60_000 else 50_000)
    ) {
        val channelId = if (isDeadline) CHANNEL_DEADLINE_ALERTS else CHANNEL_CAMPUS_NEWS
        val defaultRoute = if (isDeadline) AtuRoutes.TIMETABLE else AtuRoutes.HOME
        val safeRoute = resolveAllowedRoute(targetRoute, fallback = defaultRoute)
        postNotification(
            context = context,
            notificationId = notificationId,
            channelId = channelId,
            title = title.trim().ifBlank { if (isDeadline) "ATU Deadline Alert" else "ATU Campus News" },
            body = body.trim().ifBlank { "Tap to open ATU ONE for details." },
            targetRoute = safeRoute
        )
    }

    fun sendImmediateTestAlert(
        context: Context,
        isLiveClass: Boolean,
        courseCode: String,
        title: String
    ) {
        if (isLiveClass) {
            postNotification(
                context = context,
                notificationId = 9001,
                channelId = CHANNEL_LIVE_CLASS_ALERTS,
                title = "Live Class in 15 mins: $courseCode",
                body = "$title starts in 15 minutes. Tap to enter the ATU ONE Live Class room.",
                targetRoute = AtuRoutes.LIVE_CLASS
            )
        } else {
            postNotification(
                context = context,
                notificationId = 9002,
                channelId = CHANNEL_EXAM_ALERTS,
                title = "Exam Reminder (15 mins): $courseCode",
                body = "$title starts in 15 minutes. Bring your ATU Student ID!",
                targetRoute = AtuRoutes.TIMETABLE
            )
        }
    }

    internal fun scheduleAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }
}

class LiveClassAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AtuNotificationService.EXTRA_NOTIFICATION_ID, 30_001)
        val title = intent.getStringExtra(AtuNotificationService.EXTRA_ALERT_TITLE)
            ?: "ATU ONE Live Class in 15 mins"
        val body = intent.getStringExtra(AtuNotificationService.EXTRA_ALERT_BODY)
            ?: "Your ATU live lecture starts in 15 minutes. Tap to join."
        val route = intent.getStringExtra(AtuNotificationService.EXTRA_TARGET_ROUTE)
            ?: AtuRoutes.LIVE_CLASS
        val room = intent.getStringExtra(AtuNotificationService.EXTRA_LIVE_ROOM)

        AtuNotificationService.postNotification(
            context = context,
            notificationId = id,
            channelId = AtuNotificationService.CHANNEL_LIVE_CLASS_ALERTS,
            title = title,
            body = body,
            targetRoute = route,
            liveRoom = room
        )
    }
}

class AtuBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val session = SessionPreferences(context).sessionFlow.first()
                val classes = AtuDatabase.getInstance(context).atuDao().observeTimetableClasses().first()
                AtuNotificationService.syncAll15MinuteAlerts(
                    context = context,
                    notificationsEnabled = session.notificationsEnabled,
                    timetableClasses = classes,
                    mutedLiveClassIds = session.mutedLiveClassIds
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
