package com.example.notifications

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.data.AtuCatalog
import com.example.data.FirestoreSyncRepository
import com.example.data.SessionPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

object FcmTopicManager {
    private const val TAG = "FcmTopicManager"

    const val TOPIC_CAMPUS_NEWS = "atu_campus_news"
    const val TOPIC_DEADLINE_ALERTS = "atu_deadline_alerts"

    private val TOPIC_SAFE_REGEX = Regex("[^a-zA-Z0-9_\\-]")

    fun buildProgramTopic(program: String, level: String): String {
        val shortCode = AtuCatalog.programShortCode(program)
            .lowercase()
            .replace(TOPIC_SAFE_REGEX, "")
            .ifBlank { "gen" }
        val levelDigits = level.filter { it.isDigit() }.ifBlank { "100" }
        return "atu_prog_${shortCode}_l${levelDigits}".take(64)
    }

    fun sanitizeTopic(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(TOPIC_SAFE_REGEX, "_").trim('_')
        return cleaned.take(64).ifBlank { TOPIC_CAMPUS_NEWS }
    }

    fun resolveDeviceId(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val source = if (androidId.isNotBlank()) androidId else context.packageName
        val digest = MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
        return "dev_" + digest.take(12).joinToString("") { "%02x".format(it) }
    }

    suspend fun syncTopicSubscriptions(
        campusNewsEnabled: Boolean,
        deadlineAlertsEnabled: Boolean,
        program: String,
        level: String
    ) {
        val messaging = runCatching { Firebase.messaging }.getOrNull() ?: return
        runCatching {
            if (campusNewsEnabled) {
                messaging.subscribeToTopic(TOPIC_CAMPUS_NEWS).await()
            } else {
                messaging.unsubscribeFromTopic(TOPIC_CAMPUS_NEWS).await()
            }
            if (deadlineAlertsEnabled) {
                messaging.subscribeToTopic(TOPIC_DEADLINE_ALERTS).await()
            } else {
                messaging.unsubscribeFromTopic(TOPIC_DEADLINE_ALERTS).await()
            }
            val progTopic = buildProgramTopic(program, level)
            if (campusNewsEnabled || deadlineAlertsEnabled) {
                messaging.subscribeToTopic(progTopic).await()
            } else {
                messaging.unsubscribeFromTopic(progTopic).await()
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.d(TAG, "FCM topic sync deferred: ${e.message}")
        }
    }

    suspend fun fetchAndSyncToken(
        context: Context,
        sessionPreferences: SessionPreferences,
        firestoreSync: FirestoreSyncRepository,
        campusNewsEnabled: Boolean,
        deadlineAlertsEnabled: Boolean,
        program: String,
        level: String
    ): String? {
        val token = try {
            Firebase.messaging.token.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "FCM token unavailable: ${e.message}")
            return null
        }

        if (token.isNotBlank()) {
            sessionPreferences.setFcmToken(token)
            if (Firebase.auth.currentUser != null) {
                firestoreSync.upsertFcmDeviceToken(
                    deviceId = resolveDeviceId(context),
                    fcmToken = token,
                    campusNewsAlertsEnabled = campusNewsEnabled,
                    deadlineAlertsEnabled = deadlineAlertsEnabled,
                    programTopic = buildProgramTopic(program, level)
                )
            }
        }
        return token
    }
}
