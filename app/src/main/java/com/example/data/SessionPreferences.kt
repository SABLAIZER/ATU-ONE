package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "atu_one_session")

data class StudentSession(
    val isLoggedIn: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val email: String = "",
    val phoneNumber: String = "",
    val studentId: String = "",
    val fullName: String = "",
    val program: String = "BTech Applied Informatics (INF)",
    val level: String = "Level 100",
    val feesPaidGhs: Double = 2850.0,
    val totalFeesGhs: Double = 3500.0,
    val rememberMe: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val mutedLiveClassIds: Set<String> = emptySet(),
    val isDarkTheme: Boolean = true,
    val profilePhotoPath: String = "",
    val whatsNewV1Seen: Boolean = false,
    val biometricLockEnabled: Boolean = true,
    val walletBalanceGhs: Double = 0.0,
    val cloudUid: String = "",
    val campusNewsAlertsEnabled: Boolean = true,
    val deadlineAlertsEnabled: Boolean = true,
    val fcmToken: String = "",
    val seenPushAlertIds: Set<String> = emptySet(),
    val isLecturerSession: Boolean = false,
    val lecturerStaffId: String = "",
    val googleMapsApiKey: String = ""
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val HAS_ONBOARDED = booleanPreferencesKey("has_onboarded")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone_number")
        val STUDENT_ID = stringPreferencesKey("student_id")
        val FULL_NAME = stringPreferencesKey("full_name")
        val PROGRAM = stringPreferencesKey("program")
        val LEVEL = stringPreferencesKey("level")
        val FEES_PAID = doublePreferencesKey("fees_paid_ghs")
        val TOTAL_FEES = doublePreferencesKey("total_fees_ghs")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val MUTED_LIVE_CLASS_IDS = stringPreferencesKey("muted_live_class_ids")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val WHATS_NEW_V1_SEEN = booleanPreferencesKey("whats_new_v1_0_seen")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val WALLET_BALANCE = doublePreferencesKey("wallet_balance_ghs")
        val LEGACY_WALLET_BALANCE = doublePreferencesKey("demo_wallet_balance_ghs")
        val CLOUD_UID = stringPreferencesKey("cloud_uid")
        val CAMPUS_NEWS_ALERTS = booleanPreferencesKey("fcm_campus_news_alerts")
        val DEADLINE_ALERTS = booleanPreferencesKey("fcm_deadline_alerts")
        val FCM_TOKEN = stringPreferencesKey("fcm_registration_token")
        val SEEN_PUSH_ALERT_IDS = stringPreferencesKey("seen_push_alert_ids")
        val IS_LECTURER_SESSION = booleanPreferencesKey("is_lecturer_session")
        val LECTURER_STAFF_ID = stringPreferencesKey("lecturer_staff_id")
        val GOOGLE_MAPS_API_KEY = stringPreferencesKey("google_maps_api_key")
    }

    val sessionFlow: Flow<StudentSession> = context.dataStore.data.map { prefs ->
        val mutedRaw = prefs[Keys.MUTED_LIVE_CLASS_IDS].orEmpty()
        val mutedSet = if (mutedRaw.isBlank()) {
            emptySet()
        } else {
            mutedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        val seenAlertsRaw = prefs[Keys.SEEN_PUSH_ALERT_IDS].orEmpty()
        val seenAlertsSet = if (seenAlertsRaw.isBlank()) {
            emptySet()
        } else {
            seenAlertsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        val persistedBalance = prefs[Keys.WALLET_BALANCE] ?: prefs[Keys.LEGACY_WALLET_BALANCE] ?: 0.0
        StudentSession(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            hasCompletedOnboarding = prefs[Keys.HAS_ONBOARDED] ?: false,
            email = prefs[Keys.EMAIL] ?: "",
            phoneNumber = prefs[Keys.PHONE] ?: "",
            studentId = prefs[Keys.STUDENT_ID] ?: "",
            fullName = prefs[Keys.FULL_NAME] ?: "",
            program = prefs[Keys.PROGRAM] ?: "BTech Applied Informatics (INF)",
            level = prefs[Keys.LEVEL] ?: "Level 100",
            feesPaidGhs = prefs[Keys.FEES_PAID] ?: 2850.0,
            totalFeesGhs = prefs[Keys.TOTAL_FEES] ?: 3500.0,
            rememberMe = prefs[Keys.REMEMBER_ME] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            mutedLiveClassIds = mutedSet,
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            profilePhotoPath = prefs[Keys.PROFILE_PHOTO_PATH] ?: "",
            whatsNewV1Seen = prefs[Keys.WHATS_NEW_V1_SEEN] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: true,
            walletBalanceGhs = persistedBalance.coerceAtLeast(0.0),
            cloudUid = prefs[Keys.CLOUD_UID] ?: "",
            campusNewsAlertsEnabled = prefs[Keys.CAMPUS_NEWS_ALERTS] ?: true,
            deadlineAlertsEnabled = prefs[Keys.DEADLINE_ALERTS] ?: true,
            fcmToken = prefs[Keys.FCM_TOKEN] ?: "",
            seenPushAlertIds = seenAlertsSet,
            isLecturerSession = prefs[Keys.IS_LECTURER_SESSION] ?: false,
            lecturerStaffId = prefs[Keys.LECTURER_STAFF_ID] ?: "",
            googleMapsApiKey = prefs[Keys.GOOGLE_MAPS_API_KEY] ?: ""
        )
    }

    suspend fun completeOnboarding() {
        context.dataStore.edit { it[Keys.HAS_ONBOARDED] = true }
    }

    suspend fun signIn(
        fullName: String,
        email: String,
        phoneNumber: String,
        studentId: String,
        program: String,
        level: String,
        rememberMe: Boolean,
        walletBalanceGhs: Double? = null,
        feesPaidGhs: Double? = null,
        totalFeesGhs: Double? = null,
        cloudUid: String? = null
    ) {
        val resolvedName = fullName.trim().ifBlank { deriveNameFromEmail(email) }
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.HAS_ONBOARDED] = true
            prefs[Keys.EMAIL] = email.trim()
            prefs[Keys.PHONE] = phoneNumber.trim()
            prefs[Keys.STUDENT_ID] = studentId.trim().uppercase()
            prefs[Keys.FULL_NAME] = resolvedName
            if (program.isNotBlank()) prefs[Keys.PROGRAM] = program.trim()
            if (level.isNotBlank()) prefs[Keys.LEVEL] = level.trim()
            prefs[Keys.REMEMBER_ME] = rememberMe
            if (walletBalanceGhs != null) {
                prefs[Keys.WALLET_BALANCE] = walletBalanceGhs.coerceAtLeast(0.0)
            }
            if (feesPaidGhs != null) {
                prefs[Keys.FEES_PAID] = feesPaidGhs.coerceAtLeast(0.0)
            }
            if (totalFeesGhs != null) {
                prefs[Keys.TOTAL_FEES] = totalFeesGhs.coerceAtLeast(0.0)
            }
            if (cloudUid != null) {
                prefs[Keys.CLOUD_UID] = cloudUid
            }
            prefs[Keys.IS_LECTURER_SESSION] = false
        }
    }

    suspend fun signInAsLecturer(
        fullName: String,
        email: String,
        staffId: String,
        department: String,
        cloudUid: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.HAS_ONBOARDED] = true
            prefs[Keys.IS_LECTURER_SESSION] = true
            prefs[Keys.FULL_NAME] = fullName.trim().ifBlank { deriveNameFromEmail(email) }
            prefs[Keys.EMAIL] = email.trim()
            prefs[Keys.LECTURER_STAFF_ID] = staffId.trim().uppercase()
            if (department.isNotBlank()) prefs[Keys.PROGRAM] = department.trim()
            prefs[Keys.CLOUD_UID] = cloudUid
        }
    }

    suspend fun updateProfile(
        fullName: String,
        program: String,
        level: String,
        phoneNumber: String? = null
    ) {
        context.dataStore.edit { prefs ->
            if (fullName.isNotBlank()) prefs[Keys.FULL_NAME] = fullName.trim()
            if (program.isNotBlank()) prefs[Keys.PROGRAM] = program.trim()
            if (level.isNotBlank()) prefs[Keys.LEVEL] = level.trim()
            if (phoneNumber != null) prefs[Keys.PHONE] = phoneNumber.trim()
        }
    }

    suspend fun setCloudUid(uid: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOUD_UID] = uid
        }
    }

    suspend fun recordFeePayment(amountGhs: Double) {
        context.dataStore.edit { prefs ->
            val currentPaid = prefs[Keys.FEES_PAID] ?: 2850.0
            val total = prefs[Keys.TOTAL_FEES] ?: 3500.0
            prefs[Keys.FEES_PAID] = (currentPaid + amountGhs).coerceAtMost(total)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS] = enabled
        }
    }

    suspend fun setCampusNewsAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAMPUS_NEWS_ALERTS] = enabled
        }
    }

    suspend fun setDeadlineAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEADLINE_ALERTS] = enabled
        }
    }

    suspend fun setFcmToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FCM_TOKEN] = token.trim()
        }
    }

    suspend fun markPushAlertSeen(alertId: String) {
        val clean = alertId.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_PUSH_ALERT_IDS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (!current.contains(clean)) {
                current.add(0, clean)
            }
            prefs[Keys.SEEN_PUSH_ALERT_IDS] = current.take(100).joinToString(",")
        }
    }

    suspend fun toggleLiveClassAlert(liveClassId: String): Boolean {
        var nowEnabled = true
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_LIVE_CLASS_IDS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (current.contains(liveClassId)) {
                current.remove(liveClassId)
                nowEnabled = true
            } else {
                current.add(liveClassId)
                nowEnabled = false
            }
            prefs[Keys.MUTED_LIVE_CLASS_IDS] = current.joinToString(",")
        }
        return nowEnabled
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun setProfilePhotoPath(path: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROFILE_PHOTO_PATH] = path
        }
    }

    suspend fun markWhatsNewV1Seen() {
        context.dataStore.edit { prefs ->
            prefs[Keys.WHATS_NEW_V1_SEEN] = true
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_LOCK_ENABLED] = enabled
        }
    }

    suspend fun adjustWalletBalance(deltaGhs: Double): Double {
        var updated = 0.0
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.WALLET_BALANCE] ?: prefs[Keys.LEGACY_WALLET_BALANCE] ?: 0.0
            updated = (current + deltaGhs).coerceAtLeast(0.0)
            prefs[Keys.WALLET_BALANCE] = updated
        }
        return updated
    }

    suspend fun setWalletBalance(balanceGhs: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WALLET_BALANCE] = balanceGhs.coerceAtLeast(0.0)
        }
    }

    suspend fun setGoogleMapsApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GOOGLE_MAPS_API_KEY] = apiKey.trim()
        }
    }

    suspend fun signOut() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
            prefs[Keys.IS_LECTURER_SESSION] = false
            prefs[Keys.CLOUD_UID] = ""
        }
    }

    internal suspend fun clearForTest() {
        context.dataStore.edit { it.clear() }
    }

    companion object {
        fun deriveNameFromEmail(email: String): String {
            val localPart = email.substringBefore("@").trim()
            if (localPart.isBlank()) return "ATU Student"
            return localPart
                .split(".", "_", "-")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" ") { part ->
                    part.replaceFirstChar { ch -> ch.uppercase() }
                }
                .ifBlank { "ATU Student" }
        }
    }
}
