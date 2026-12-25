package com.example.notifications

import android.util.Log
import com.example.data.AnnouncementEntity
import com.example.data.AtuDatabase
import com.example.data.FirestoreSyncRepository
import com.example.data.SessionPreferences
import com.example.ui.navigation.AtuRoutes
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ParsedFcmAlert(
    val alertId: String,
    val title: String,
    val body: String,
    val alertType: String,
    val category: String,
    val dateLabel: String,
    val location: String,
    val targetRoute: String,
    val urgent: Boolean
) {
    val isDeadline: Boolean
        get() = alertType.equals(TYPE_DEADLINE, ignoreCase = true) ||
            category.equals("Exams", ignoreCase = true) ||
            category.equals("Deadlines", ignoreCase = true)

    companion object {
        const val TYPE_CAMPUS_NEWS = "CAMPUS_NEWS"
        const val TYPE_DEADLINE = "DEADLINE"

        fun fromPayload(
            data: Map<String, String>,
            notificationTitle: String?,
            notificationBody: String?,
            fallbackId: String
        ): ParsedFcmAlert {
            val rawType = (data["type"] ?: data["alertType"]).orEmpty().trim().uppercase()
            val normalizedType = if (rawType == TYPE_DEADLINE || rawType == "DEADLINE_ALERT") {
                TYPE_DEADLINE
            } else {
                TYPE_CAMPUS_NEWS
            }
            val title = (data["title"] ?: notificationTitle).orEmpty()
                .trim()
                .take(140)
                .ifBlank {
                    if (normalizedType == TYPE_DEADLINE) "ATU Deadline Alert" else "ATU Campus News"
                }
            val body = (data["body"] ?: data["summary"] ?: notificationBody).orEmpty()
                .trim()
                .take(500)
                .ifBlank { "Open ATU ONE for full details." }
            val category = data["category"].orEmpty()
                .trim()
                .take(40)
                .ifBlank { if (normalizedType == TYPE_DEADLINE) "Deadlines" else "Campus" }
            val dateLabel = data["dateLabel"].orEmpty().trim().take(60).ifBlank { "Just now" }
            val location = data["location"].orEmpty().trim().take(100).ifBlank { "ATU Tudu Campus" }
            val defaultRoute = if (normalizedType == TYPE_DEADLINE) AtuRoutes.TIMETABLE else AtuRoutes.HOME
            val safeRoute = AtuNotificationService.resolveAllowedRoute(data["route"], fallback = defaultRoute)
            val urgent = data["urgent"].equals("true", ignoreCase = true) ||
                data["priority"].equals("high", ignoreCase = true) ||
                normalizedType == TYPE_DEADLINE
            val alertId = data["alertId"].orEmpty()
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(80)
                .ifBlank { fallbackId }

            return ParsedFcmAlert(
                alertId = alertId,
                title = title,
                body = body,
                alertType = normalizedType,
                category = category,
                dateLabel = dateLabel,
                location = location,
                targetRoute = safeRoute,
                urgent = urgent
            )
        }
    }
}

class AtuFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        Log.d(TAG, "Received refreshed FCM token")
        serviceScope.launch {
            runCatching {
                val prefs = SessionPreferences(applicationContext)
                prefs.setFcmToken(token)
                val session = prefs.sessionFlow.first()
                if (Firebase.auth.currentUser != null) {
                    val syncRepo = FirestoreSyncRepository(applicationContext)
                    syncRepo.upsertFcmDeviceToken(
                        deviceId = FcmTopicManager.resolveDeviceId(applicationContext),
                        fcmToken = token,
                        campusNewsAlertsEnabled = session.campusNewsAlertsEnabled,
                        deadlineAlertsEnabled = session.deadlineAlertsEnabled,
                        programTopic = FcmTopicManager.buildProgramTopic(session.program, session.level)
                    )
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to persist refreshed FCM token: ${e.message}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val parsed = ParsedFcmAlert.fromPayload(
            data = message.data,
            notificationTitle = message.notification?.title,
            notificationBody = message.notification?.body,
            fallbackId = "fcm_${System.currentTimeMillis()}"
        )

        serviceScope.launch {
            runCatching {
                val session = SessionPreferences(applicationContext).sessionFlow.first()
                val allowed = if (parsed.isDeadline) {
                    session.deadlineAlertsEnabled
                } else {
                    session.campusNewsAlertsEnabled
                }

                // Persist campus news/deadline alerts into Room so students see them offline
                val dao = AtuDatabase.getInstance(applicationContext).atuDao()
                dao.insertAnnouncement(
                    AnnouncementEntity(
                        id = parsed.alertId,
                        title = parsed.title,
                        category = parsed.category,
                        dateLabel = parsed.dateLabel,
                        location = parsed.location,
                        summary = parsed.body.take(240),
                        fullDetails = parsed.body,
                        isUrgent = parsed.urgent,
                        createdAt = System.currentTimeMillis()
                    )
                )

                if (allowed) {
                    AtuNotificationService.postCampusAlertNotification(
                        context = applicationContext,
                        title = parsed.title,
                        body = parsed.body,
                        isDeadline = parsed.isDeadline,
                        targetRoute = parsed.targetRoute
                    )
                }
            }.onFailure { e ->
                Log.w(TAG, "Error handling incoming FCM message: ${e.message}")
            }
        }
    }

    companion object {
        private const val TAG = "AtuFcmService"
    }
}
