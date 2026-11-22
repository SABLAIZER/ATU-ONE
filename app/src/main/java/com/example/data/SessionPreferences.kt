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
    val program: String = "BTech Applied Informatics",
    val level: String = "Level 100",
    val feesPaidGhs: Double = 2850.0,
    val totalFeesGhs: Double = 3500.0,
    val rememberMe: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val mutedLiveClassIds: Set<String> = emptySet(),
    val isDarkTheme: Boolean = true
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
    }

    val sessionFlow: Flow<StudentSession> = context.dataStore.data.map { prefs ->
        val mutedRaw = prefs[Keys.MUTED_LIVE_CLASS_IDS].orEmpty()
        val mutedSet = if (mutedRaw.isBlank()) {
            emptySet()
        } else {
            mutedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        StudentSession(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            hasCompletedOnboarding = prefs[Keys.HAS_ONBOARDED] ?: false,
            email = prefs[Keys.EMAIL] ?: "",
            phoneNumber = prefs[Keys.PHONE] ?: "",
            studentId = prefs[Keys.STUDENT_ID] ?: "",
            fullName = prefs[Keys.FULL_NAME] ?: "",
            program = prefs[Keys.PROGRAM] ?: "BTech Applied Informatics",
            level = prefs[Keys.LEVEL] ?: "Level 100",
            feesPaidGhs = prefs[Keys.FEES_PAID] ?: 2850.0,
            totalFeesGhs = prefs[Keys.TOTAL_FEES] ?: 3500.0,
            rememberMe = prefs[Keys.REMEMBER_ME] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            mutedLiveClassIds = mutedSet,
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true
        )
    }

    suspend fun completeOnboarding() {
        context.dataStore.edit { it[Keys.HAS_ONBOARDED] = true }
    }

    suspend fun signIn(
        email: String,
        phoneNumber: String,
        studentId: String,
        rememberMe: Boolean
    ) {
        val derivedName = deriveNameFromEmail(email)
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.HAS_ONBOARDED] = true
            prefs[Keys.EMAIL] = email.trim()
            prefs[Keys.PHONE] = phoneNumber.trim()
            prefs[Keys.STUDENT_ID] = studentId.trim().uppercase()
            prefs[Keys.FULL_NAME] = derivedName
            prefs[Keys.REMEMBER_ME] = rememberMe
        }
    }

    suspend fun updateProfile(fullName: String, program: String, level: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = fullName.trim()
            prefs[Keys.PROGRAM] = program.trim()
            prefs[Keys.LEVEL] = level.trim()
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

    suspend fun signOut() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
        }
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
