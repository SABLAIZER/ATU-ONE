package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class FirestoreOperationType {
    CREATE,
    UPDATE,
    DELETE,
    GET,
    LIST,
    WRITE
}

fun handleFirestoreError(
    error: Exception,
    operationType: FirestoreOperationType,
    path: String?
): Nothing {
    val auth = Firebase.auth
    val errInfo = mapOf(
        "error" to (error.message ?: error.toString()),
        "authInfo" to mapOf(
            "userId" to auth.currentUser?.uid,
            "email" to auth.currentUser?.email
        ),
        "operationType" to operationType.name.lowercase(),
        "path" to path
    )
    Log.e("FirestoreError", errInfo.toString(), error)
    throw error
}

sealed class GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome()
    data class Cancelled(val message: String) : GoogleSignInOutcome()
    data class Failure(val message: String) : GoogleSignInOutcome()
}

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    suspend fun attemptSilentGoogleSignIn(context: Context): FirebaseUser? {
        val currentUser = Firebase.auth.currentUser
        if (currentUser != null) return currentUser
        return try {
            val clientId = context.getString(R.string.default_web_client_id)
            if (clientId.isBlank()) return null
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = CredentialManager.create(context).getCredential(context, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                authResult.user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Silent Google sign-in skipped: ${e.message}")
            null
        }
    }

    suspend fun signInWithGoogleInteractive(activity: Activity): GoogleSignInOutcome {
        return try {
            val clientId = activity.getString(R.string.default_web_client_id)
            if (clientId.isBlank()) {
                return GoogleSignInOutcome.Failure("Google Sign-In client ID is not configured yet.")
            }
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(clientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            val result = CredentialManager.create(activity).getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Failure("Google Sign-In did not return a Firebase user.")
                }
            } else {
                GoogleSignInOutcome.Failure("Unsupported credential returned by device.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled by user", e)
            GoogleSignInOutcome.Cancelled("Google Sign-In cancelled.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error during Google Sign-In", e)
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Unable to complete Google Sign-In on this device.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google Sign-In error", e)
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    suspend fun signOutGoogle(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching {
                Firebase.auth.signOut()
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CloudUserAccount(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val fullName: String = "",
    val studentId: String = "",
    val program: String = "BTech Applied Informatics (INF)",
    val level: String = "Level 100",
    val phoneNumber: String = "",
    val email: String = "",
    val pinSalt: String = "",
    val pinHash: String = "",
    val walletBalanceGhs: Double = 0.0,
    val feesPaidGhs: Double = 2850.0,
    val totalFeesGhs: Double = 3500.0,
    val savedBookIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWalletTransaction(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val amountGhs: Double = 0.0,
    val credit: Boolean = false,
    val createdAtMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CloudTimetableEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val dayOfWeek: String = "Mon",
    val courseCode: String = "",
    val courseTitle: String = "",
    val timeSlot: String = "",
    val lecturer: String = "",
    val room: String = "",
    val entryType: String = TimetableClassEntity.ENTRY_CLASS,
    val eventDateLabel: String = "",
    val eventTimestampMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 15
)

data class CloudAccountBundle(
    val account: CloudUserAccount,
    val transactions: List<CloudWalletTransaction>,
    val timetableEntries: List<CloudTimetableEntry>
)

@Keep
@IgnoreExtraProperties
data class CloudLecturerProfile(
    @DocumentId val docId: String = "",
    val lecturerUid: String = "",
    val fullName: String = "",
    val email: String = "",
    val department: String = "",
    val assignedCourses: List<String> = emptyList(),
    val active: Boolean = true,
    val grantedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSellerProfile(
    @DocumentId val docId: String = "",
    val sellerUid: String = "",
    val fullName: String = "",
    val studentId: String = "",
    val businessName: String = "",
    val phoneNumber: String = "",
    val active: Boolean = true,
    val approvedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPushAlert(
    @DocumentId val docId: String = "",
    val title: String = "",
    val body: String = "",
    val alertType: String = "CAMPUS_NEWS",
    val topic: String = "atu_campus_news",
    val targetRoute: String = "home",
    val urgent: Boolean = false,
    val status: String = "SENT",
    val audienceScope: String = "ALL",
    val courseCode: String = "",
    val targetProgram: String = "",
    val targetLevel: String = "",
    val createdByRole: String = "ADMIN",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSupportTicket(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val email: String = "",
    val category: String = "OTHER",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    val createdAtMillis: Long = 0L
)

data class CloudSharedContent(
    val announcements: List<AnnouncementEntity> = emptyList(),
    val libraryBooks: List<LibraryBookEntity> = emptyList(),
    val hostels: List<HostelEntity> = emptyList(),
    val liveClasses: List<LiveClassEntity> = emptyList(),
    val campusLocations: List<CampusLocationEntity> = emptyList(),
    val pastQuestionCourses: List<PastQuestionCourseEntity> = emptyList(),
    val pastQuestionPdfs: List<PastQuestionPdfEntity> = emptyList()
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In required before accessing cloud account.")
    }

    suspend fun fetchUserBundle(): Result<CloudAccountBundle?> = try {
        val uid = requireUserId()
        val userPath = "users/$uid"
        val userSnap = try {
            db.collection("users").document(uid).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, userPath)
        }

        if (!userSnap.exists()) {
            Result.success(null)
        } else {
            val account = parseUserAccount(userSnap)
            val txSnap = try {
                db.collection("users").document(uid)
                    .collection("transactions")
                    .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, FirestoreOperationType.LIST, "$userPath/transactions")
            }

            val ttSnap = try {
                db.collection("users").document(uid)
                    .collection("timetable")
                    .limit(100)
                    .get()
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, FirestoreOperationType.LIST, "$userPath/timetable")
            }

            val transactions = txSnap.documents.mapNotNull { parseTransaction(it) }
            val timetable = ttSnap.documents.mapNotNull { parseTimetableEntry(it) }
            Result.success(CloudAccountBundle(account, transactions, timetable))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertUserAccount(
        fullName: String,
        studentId: String,
        program: String,
        level: String,
        phoneNumber: String,
        email: String,
        pinSalt: String,
        pinHash: String,
        walletBalanceGhs: Double,
        feesPaidGhs: Double,
        totalFeesGhs: Double,
        savedBookIds: List<String>
    ): Result<Unit> = try {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        val existingSnap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, "users/$uid")
        }

        val cleanFullName = fullName.trim().ifBlank { "ATU Student" }.take(100)
        val cleanStudentId = studentId.trim().uppercase().take(30)
        val cleanProgram = program.trim().ifBlank { "BTech Applied Informatics (INF)" }.take(100)
        val cleanLevel = level.trim().ifBlank { "Level 100" }.take(30)
        val cleanPhone = phoneNumber.trim().take(30)
        val cleanEmail = email.trim().take(120)
        val cleanSaved = savedBookIds.distinct().take(200)

        if (!existingSnap.exists()) {
            val createPayload = hashMapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanFullName,
                "studentId" to cleanStudentId,
                "program" to cleanProgram,
                "level" to cleanLevel,
                "phoneNumber" to cleanPhone,
                "email" to cleanEmail,
                "pinSalt" to pinSalt.take(64),
                "pinHash" to pinHash.take(128),
                "walletBalanceGhs" to walletBalanceGhs.coerceAtLeast(0.0),
                "feesPaidGhs" to feesPaidGhs.coerceAtLeast(0.0),
                "totalFeesGhs" to totalFeesGhs.coerceAtLeast(0.0),
                "savedBookIds" to cleanSaved,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            try {
                docRef.set(createPayload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, FirestoreOperationType.CREATE, "users/$uid")
            }
        } else {
            val updatePayload = hashMapOf<String, Any?>(
                "fullName" to cleanFullName,
                "studentId" to cleanStudentId,
                "program" to cleanProgram,
                "level" to cleanLevel,
                "phoneNumber" to cleanPhone,
                "email" to cleanEmail,
                "pinSalt" to pinSalt.take(64),
                "pinHash" to pinHash.take(128),
                "walletBalanceGhs" to walletBalanceGhs.coerceAtLeast(0.0),
                "feesPaidGhs" to feesPaidGhs.coerceAtLeast(0.0),
                "totalFeesGhs" to totalFeesGhs.coerceAtLeast(0.0),
                "savedBookIds" to cleanSaved,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            try {
                docRef.update(updatePayload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, FirestoreOperationType.UPDATE, "users/$uid")
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCloudProfile(
        fullName: String,
        program: String,
        level: String,
        phoneNumber: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mapOf<String, Any>(
            "fullName" to fullName.trim().ifBlank { "ATU Student" }.take(100),
            "program" to program.trim().take(100),
            "level" to level.trim().take(30),
            "phoneNumber" to phoneNumber.trim().take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection("users").document(uid).update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.UPDATE, "users/$uid")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCloudWalletAndFees(
        walletBalanceGhs: Double,
        feesPaidGhs: Double
    ): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mapOf<String, Any>(
            "walletBalanceGhs" to walletBalanceGhs.coerceAtLeast(0.0),
            "feesPaidGhs" to feesPaidGhs.coerceAtLeast(0.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection("users").document(uid).update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.UPDATE, "users/$uid")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCloudSavedBookIds(savedBookIds: List<String>): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mapOf<String, Any>(
            "savedBookIds" to savedBookIds.distinct().take(200),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection("users").document(uid).update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.UPDATE, "users/$uid")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recordCloudTransaction(
        txId: String,
        title: String,
        subtitle: String,
        amountGhs: Double,
        credit: Boolean,
        createdAtMillis: Long
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeDocId = txId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            .ifBlank { "tx_$createdAtMillis" }
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "title" to title.trim().ifBlank { "Wallet Transaction" }.take(120),
            "subtitle" to subtitle.trim().take(160),
            "amountGhs" to amountGhs.coerceAtLeast(0.0),
            "credit" to credit,
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection("users").document(uid)
                .collection("transactions")
                .document(safeDocId)
                .set(payload)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.CREATE, "users/$uid/transactions/$safeDocId")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertCloudTimetableEntry(entry: TimetableClassEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeDocId = buildTimetableDocId(entry)
        val docRef = db.collection("users").document(uid)
            .collection("timetable")
            .document(safeDocId)
        val existingSnap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, "users/$uid/timetable/$safeDocId")
        }
        val cleanType = when (entry.entryType) {
            TimetableClassEntity.ENTRY_EXAM,
            TimetableClassEntity.ENTRY_DEADLINE,
            TimetableClassEntity.ENTRY_CLASS -> entry.entryType
            else -> TimetableClassEntity.ENTRY_CLASS
        }
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "dayOfWeek" to entry.dayOfWeek.ifBlank { "Mon" }.take(20),
                "courseCode" to entry.courseCode.ifBlank { "INF101" }.take(30),
                "courseTitle" to entry.courseTitle.ifBlank { entry.courseCode }.take(120),
                "timeSlot" to entry.timeSlot.ifBlank { "09:00 AM" }.take(60),
                "lecturer" to entry.lecturer.take(80),
                "room" to entry.room.take(80),
                "entryType" to cleanType,
                "eventDateLabel" to entry.eventDateLabel.take(60),
                "eventTimestampMillis" to entry.eventTimestampMillis.coerceAtLeast(0L),
                "reminderEnabled" to entry.reminderEnabled,
                "reminderLeadMinutes" to entry.reminderLeadMinutes.coerceAtLeast(0).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, FirestoreOperationType.CREATE, "users/$uid/timetable/$safeDocId")
            }
        } else {
            val updates = hashMapOf<String, Any>(
                "dayOfWeek" to entry.dayOfWeek.ifBlank { "Mon" }.take(20),
                "courseCode" to entry.courseCode.ifBlank { "INF101" }.take(30),
                "courseTitle" to entry.courseTitle.ifBlank { entry.courseCode }.take(120),
                "timeSlot" to entry.timeSlot.ifBlank { "09:00 AM" }.take(60),
                "lecturer" to entry.lecturer.take(80),
                "room" to entry.room.take(80),
                "entryType" to cleanType,
                "eventDateLabel" to entry.eventDateLabel.take(60),
                "eventTimestampMillis" to entry.eventTimestampMillis.coerceAtLeast(0L),
                "reminderEnabled" to entry.reminderEnabled,
                "reminderLeadMinutes" to entry.reminderLeadMinutes.coerceAtLeast(0).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(updates, SetOptions.merge()).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, FirestoreOperationType.UPDATE, "users/$uid/timetable/$safeDocId")
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun syncCustomTimetableList(entries: List<TimetableClassEntity>): Result<Unit> = try {
        entries.filter { it.isUserCustom || it.isPlannerEvent }.forEach { entry ->
            upsertCloudTimetableEntry(entry).getOrThrow()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCloudTimetableEntry(entry: TimetableClassEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeDocId = buildTimetableDocId(entry)
        try {
            db.collection("users").document(uid)
                .collection("timetable")
                .document(safeDocId)
                .delete()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, "users/$uid/timetable/$safeDocId")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun buildTimetableDocId(entry: TimetableClassEntity): String {
        val raw = "tt_${entry.dayOfWeek}_${entry.courseCode}_${entry.entryType}_${entry.createdAt}"
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    }

    private fun parseUserAccount(snap: DocumentSnapshot): CloudUserAccount {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
        val rawSaved = (data["savedBookIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        return CloudUserAccount(
            docId = snap.id,
            userId = data["userId"] as? String ?: snap.id,
            fullName = data["fullName"] as? String ?: "",
            studentId = data["studentId"] as? String ?: "",
            program = data["program"] as? String ?: "BTech Applied Informatics (INF)",
            level = data["level"] as? String ?: "Level 100",
            phoneNumber = data["phoneNumber"] as? String ?: "",
            email = data["email"] as? String ?: "",
            pinSalt = data["pinSalt"] as? String ?: "",
            pinHash = data["pinHash"] as? String ?: "",
            walletBalanceGhs = (data["walletBalanceGhs"] as? Number)?.toDouble() ?: 0.0,
            feesPaidGhs = (data["feesPaidGhs"] as? Number)?.toDouble() ?: 2850.0,
            totalFeesGhs = (data["totalFeesGhs"] as? Number)?.toDouble() ?: 3500.0,
            savedBookIds = rawSaved,
            createdAt = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun parseTransaction(snap: DocumentSnapshot): CloudWalletTransaction? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return CloudWalletTransaction(
            docId = snap.id,
            userId = data["userId"] as? String ?: "",
            title = data["title"] as? String ?: return null,
            subtitle = data["subtitle"] as? String ?: "",
            amountGhs = (data["amountGhs"] as? Number)?.toDouble() ?: 0.0,
            credit = data["credit"] as? Boolean ?: false,
            createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }

    private fun parseTimetableEntry(snap: DocumentSnapshot): CloudTimetableEntry? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return CloudTimetableEntry(
            docId = snap.id,
            userId = data["userId"] as? String ?: "",
            dayOfWeek = data["dayOfWeek"] as? String ?: "Mon",
            courseCode = data["courseCode"] as? String ?: return null,
            courseTitle = data["courseTitle"] as? String ?: "",
            timeSlot = data["timeSlot"] as? String ?: "",
            lecturer = data["lecturer"] as? String ?: "",
            room = data["room"] as? String ?: "",
            entryType = data["entryType"] as? String ?: TimetableClassEntity.ENTRY_CLASS,
            eventDateLabel = data["eventDateLabel"] as? String ?: "",
            eventTimestampMillis = (data["eventTimestampMillis"] as? Number)?.toLong() ?: 0L,
            reminderEnabled = data["reminderEnabled"] as? Boolean ?: false,
            reminderLeadMinutes = (data["reminderLeadMinutes"] as? Number)?.toInt() ?: 15
        )
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = Firebase.auth.currentUser ?: return false
        if (user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    suspend fun fetchAllUsersForAdmin(): Result<List<CloudUserAccount>> = try {
        requireUserId()
        val snap = try {
            db.collection("users").limit(100).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.LIST, "users")
        }
        Result.success(snap.documents.map { parseUserAccount(it) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchSharedCampusContent(): Result<CloudSharedContent> = try {
        requireUserId()
        val annSnap = db.collection("announcements").limit(50).get().await()
        val bookSnap = db.collection("library_books").limit(50).get().await()
        val hostelSnap = db.collection("hostels").limit(50).get().await()
        val liveSnap = db.collection("live_classes").limit(50).get().await()
        val locSnap = runCatching { db.collection("campus_locations").limit(60).get().await() }.getOrNull()
        val pqSnap = runCatching { db.collection("past_questions").limit(100).get().await() }.getOrNull()

        val announcements = annSnap.documents.mapNotNull { parseAnnouncement(it) }
        val books = bookSnap.documents.mapNotNull { parseAdminBook(it) }
        val hostels = hostelSnap.documents.mapNotNull { parseAdminHostel(it) }
        val liveClasses = liveSnap.documents.mapNotNull { parseAdminLiveClass(it) }
        val locations = locSnap?.documents?.mapNotNull { parseCampusLocation(it) }.orEmpty()
        val parsedPqs = pqSnap?.documents?.mapNotNull { parseCloudPastQuestion(it) }.orEmpty()
        val pqCourses = parsedPqs.map { it.first }.distinctBy { it.id }
        val pqPdfs = parsedPqs.map { it.second }
        Result.success(
            CloudSharedContent(
                announcements = announcements,
                libraryBooks = books,
                hostels = hostels,
                liveClasses = liveClasses,
                campusLocations = locations,
                pastQuestionCourses = pqCourses,
                pastQuestionPdfs = pqPdfs
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Real-Time Free Spark-Plan Listeners ---

    fun observePushAlertsFlow(): Flow<List<CloudPushAlert>> =
        db.collection("push_alerts")
            .limit(60)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { parsePushAlert(it) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w("FirestoreSync", "Push alerts listener paused: ${error.message}")
            }

    fun observeCampusLocationsFlow(): Flow<List<CampusLocationEntity>> =
        db.collection("campus_locations")
            .limit(60)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { parseCampusLocation(it) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w("FirestoreSync", "Campus locations listener paused: ${error.message}")
            }

    fun observeAnnouncementsFlow(): Flow<List<AnnouncementEntity>> =
        db.collection("announcements")
            .limit(50)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { parseAnnouncement(it) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w("FirestoreSync", "Announcements listener paused: ${error.message}")
            }

    // --- Lecturer Management ---

    suspend fun checkCurrentLecturerProfile(): CloudLecturerProfile? {
        val uid = Firebase.auth.currentUser?.uid ?: return null
        return try {
            val snap = db.collection("lecturers").document(uid).get().await()
            if (snap.exists()) parseLecturerProfile(snap) else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchAllLecturers(): Result<List<CloudLecturerProfile>> = try {
        requireUserId()
        val snap = db.collection("lecturers").limit(100).get().await()
        Result.success(snap.documents.mapNotNull { parseLecturerProfile(it) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertLecturer(
        lecturerUid: String,
        fullName: String,
        email: String,
        department: String,
        assignedCourses: List<String>,
        active: Boolean = true
    ): Result<CloudLecturerProfile> = try {
        val adminUid = requireUserId()
        val safeUid = sanitizeDocId(lecturerUid)
        val cleanName = fullName.trim().ifBlank { "ATU Lecturer" }.take(100)
        val cleanEmail = email.trim().take(120)
        val cleanDept = department.trim().ifBlank { "General Studies" }.take(100)
        val cleanCourses = assignedCourses
            .map { it.trim().uppercase().replace(Regex("\\s+"), "") }
            .filter { it.length >= 2 }
            .distinct()
            .take(30)
        val docRef = db.collection("lecturers").document(safeUid)
        val existingSnap = docRef.get().await()
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "lecturerUid" to safeUid,
                "fullName" to cleanName,
                "email" to cleanEmail,
                "department" to cleanDept,
                "assignedCourses" to cleanCourses,
                "active" to active,
                "grantedBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "fullName" to cleanName,
                "email" to cleanEmail,
                "department" to cleanDept,
                "assignedCourses" to cleanCourses,
                "active" to active,
                "grantedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(
            CloudLecturerProfile(
                docId = safeUid,
                lecturerUid = safeUid,
                fullName = cleanName,
                email = cleanEmail,
                department = cleanDept,
                assignedCourses = cleanCourses,
                active = active,
                grantedBy = adminUid
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteLecturer(lecturerUid: String): Result<Unit> = try {
        requireUserId()
        db.collection("lecturers").document(sanitizeDocId(lecturerUid)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Verified Student Seller Management ---

    suspend fun fetchAllSellers(): Result<List<CloudSellerProfile>> = try {
        requireUserId()
        val snap = db.collection("sellers").limit(100).get().await()
        Result.success(snap.documents.mapNotNull { parseSellerProfile(it) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertSeller(
        sellerUid: String,
        fullName: String,
        studentId: String,
        businessName: String,
        phoneNumber: String,
        active: Boolean = true
    ): Result<CloudSellerProfile> = try {
        val adminUid = requireUserId()
        val safeUid = sanitizeDocId(sellerUid)
        val cleanName = fullName.trim().ifBlank { "ATU Student" }.take(100)
        val cleanStudentId = studentId.trim().uppercase().take(30)
        val cleanBusiness = businessName.trim().ifBlank { "$cleanName Shop" }.take(100)
        val cleanPhone = phoneNumber.trim().take(30)
        val docRef = db.collection("sellers").document(safeUid)
        val existingSnap = docRef.get().await()
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "sellerUid" to safeUid,
                "fullName" to cleanName,
                "studentId" to cleanStudentId,
                "businessName" to cleanBusiness,
                "phoneNumber" to cleanPhone,
                "active" to active,
                "approvedBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "fullName" to cleanName,
                "studentId" to cleanStudentId,
                "businessName" to cleanBusiness,
                "phoneNumber" to cleanPhone,
                "active" to active,
                "approvedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(
            CloudSellerProfile(
                docId = safeUid,
                sellerUid = safeUid,
                fullName = cleanName,
                studentId = cleanStudentId,
                businessName = cleanBusiness,
                phoneNumber = cleanPhone,
                active = active,
                approvedBy = adminUid
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteSeller(sellerUid: String): Result<Unit> = try {
        requireUserId()
        db.collection("sellers").document(sanitizeDocId(sellerUid)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Admin Campus Map Locations ---

    suspend fun upsertCampusLocation(entity: CampusLocationEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeId = sanitizeDocId(entity.id)
        val docRef = db.collection("campus_locations").document(safeId)
        val existingSnap = docRef.get().await()
        val steps = entity.toCampusLocation().stepsFromGate.take(12)
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "name" to entity.name.trim().ifBlank { "Campus Location" }.take(120),
                "shortLabel" to entity.shortLabel.trim().ifBlank { entity.name.take(16) }.take(40),
                "category" to entity.category.trim().ifBlank { "Campus" }.take(40),
                "cibt" to entity.isCibt,
                "mapX" to entity.mapX.toDouble().coerceIn(0.05, 0.95),
                "mapY" to entity.mapY.toDouble().coerceIn(0.12, 0.90),
                "latitude" to entity.latitude.coerceIn(-90.0, 90.0),
                "longitude" to entity.longitude.coerceIn(-180.0, 180.0),
                "walkMinutesFromGate" to entity.walkMinutesFromGate.coerceIn(0, 180).toLong(),
                "distanceLabel" to entity.distanceLabel.trim().take(100),
                "openHours" to entity.openHours.trim().take(120),
                "roomsAndServices" to entity.roomsAndServices.trim().take(400),
                "directionsSummary" to entity.directionsSummary.trim().take(500),
                "stepsFromGate" to steps,
                "hardToFind" to entity.hardToFind,
                "floorLevel" to entity.floorLevel.trim().take(80),
                "landmarkHint" to entity.landmarkHint.trim().take(300),
                "photoUrl" to entity.photoUrl.trim().take(500),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "name" to entity.name.trim().ifBlank { "Campus Location" }.take(120),
                "shortLabel" to entity.shortLabel.trim().ifBlank { entity.name.take(16) }.take(40),
                "category" to entity.category.trim().ifBlank { "Other" }.take(40),
                "cibt" to entity.isCibt,
                "mapX" to entity.mapX.toDouble().coerceIn(0.05, 0.95),
                "mapY" to entity.mapY.toDouble().coerceIn(0.12, 0.90),
                "latitude" to entity.latitude.coerceIn(-90.0, 90.0),
                "longitude" to entity.longitude.coerceIn(-180.0, 180.0),
                "walkMinutesFromGate" to entity.walkMinutesFromGate.coerceIn(0, 180).toLong(),
                "distanceLabel" to entity.distanceLabel.trim().take(100),
                "openHours" to entity.openHours.trim().take(120),
                "roomsAndServices" to entity.roomsAndServices.trim().take(400),
                "directionsSummary" to entity.directionsSummary.trim().take(500),
                "stepsFromGate" to steps,
                "hardToFind" to entity.hardToFind,
                "floorLevel" to entity.floorLevel.trim().take(80),
                "landmarkHint" to entity.landmarkHint.trim().take(300),
                "photoUrl" to entity.photoUrl.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCampusLocation(id: String): Result<Unit> = try {
        requireUserId()
        db.collection("campus_locations").document(sanitizeDocId(id)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertAnnouncement(entity: AnnouncementEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeId = sanitizeDocId(entity.id)
        val docRef = db.collection("announcements").document(safeId)
        val existingSnap = docRef.get().await()
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "title" to entity.title.trim().take(140).ifBlank { "Campus Notice" },
                "category" to entity.category.trim().take(40).ifBlank { "Campus" },
                "dateLabel" to entity.dateLabel.trim().take(60).ifBlank { "Today" },
                "location" to entity.location.trim().take(100),
                "summary" to entity.summary.trim().take(240).ifBlank { entity.title.trim().take(240) },
                "fullDetails" to entity.fullDetails.trim().take(2000).ifBlank { entity.summary.trim().take(2000) },
                "urgent" to entity.isUrgent,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "title" to entity.title.trim().take(140).ifBlank { "Campus Notice" },
                "category" to entity.category.trim().take(40).ifBlank { "Campus" },
                "dateLabel" to entity.dateLabel.trim().take(60).ifBlank { "Today" },
                "location" to entity.location.trim().take(100),
                "summary" to entity.summary.trim().take(240).ifBlank { entity.title.trim().take(240) },
                "fullDetails" to entity.fullDetails.trim().take(2000).ifBlank { entity.summary.trim().take(2000) },
                "urgent" to entity.isUrgent,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = try {
        requireUserId()
        db.collection("announcements").document(sanitizeDocId(id)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertAdminLibraryBook(book: LibraryBookEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeId = sanitizeDocId(book.id)
        val docRef = db.collection("library_books").document(safeId)
        val existingSnap = docRef.get().await()
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "title" to book.title.trim().take(140).ifBlank { "Study Book" },
                "authorOrUploader" to book.authorOrUploader.trim().take(100).ifBlank { "ATU Admin" },
                "courseCode" to book.courseCode.trim().take(30).ifBlank { "GEN100" },
                "level" to book.level.trim().take(30).ifBlank { "Level 100" },
                "category" to book.category.trim().take(40).ifBlank { "Textbooks" },
                "pages" to book.pages.coerceIn(1, 10000).toLong(),
                "description" to book.description.trim().take(1200),
                "driveLink" to book.driveLink.trim().take(500),
                "coverColorHex" to book.coverColorHex,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "title" to book.title.trim().take(140).ifBlank { "Study Book" },
                "authorOrUploader" to book.authorOrUploader.trim().take(100).ifBlank { "ATU Admin" },
                "courseCode" to book.courseCode.trim().take(30).ifBlank { "GEN100" },
                "level" to book.level.trim().take(30).ifBlank { "Level 100" },
                "category" to book.category.trim().take(40).ifBlank { "Textbooks" },
                "pages" to book.pages.coerceIn(1, 10000).toLong(),
                "description" to book.description.trim().take(1200),
                "driveLink" to book.driveLink.trim().take(500),
                "coverColorHex" to book.coverColorHex,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteAdminLibraryBook(id: String): Result<Unit> = try {
        requireUserId()
        db.collection("library_books").document(sanitizeDocId(id)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertHostel(hostel: HostelEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeId = sanitizeDocId(hostel.id)
        val docRef = db.collection("hostels").document(safeId)
        val existingSnap = docRef.get().await()
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "name" to hostel.name.trim().take(120).ifBlank { "Campus Hostel" },
                "distanceLabel" to hostel.distanceLabel.trim().take(100).ifBlank { "Near ATU Tudu" },
                "pricePerSemesterGhs" to hostel.pricePerSemesterGhs.coerceIn(100, 50000).toLong(),
                "badge" to hostel.badge.trim().take(40),
                "amenitiesLabel" to hostel.amenitiesSerialized.trim().take(240),
                "nearTudu" to hostel.nearTudu,
                "availableNow" to hostel.availableNow,
                "phone" to hostel.phone.trim().take(30),
                "whatsappDigits" to hostel.whatsappDigits.trim().take(20),
                "address" to hostel.address.trim().take(160),
                "description" to hostel.description.trim().take(600),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "name" to hostel.name.trim().take(120).ifBlank { "Campus Hostel" },
                "distanceLabel" to hostel.distanceLabel.trim().take(100).ifBlank { "Near ATU Tudu" },
                "pricePerSemesterGhs" to hostel.pricePerSemesterGhs.coerceIn(100, 50000).toLong(),
                "badge" to hostel.badge.trim().take(40),
                "amenitiesLabel" to hostel.amenitiesSerialized.trim().take(240),
                "nearTudu" to hostel.nearTudu,
                "availableNow" to hostel.availableNow,
                "phone" to hostel.phone.trim().take(30),
                "whatsappDigits" to hostel.whatsappDigits.trim().take(20),
                "address" to hostel.address.trim().take(160),
                "description" to hostel.description.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteHostel(id: String): Result<Unit> = try {
        requireUserId()
        db.collection("hostels").document(sanitizeDocId(id)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertLiveClass(liveClass: LiveClassEntity): Result<Unit> = try {
        val uid = requireUserId()
        val safeId = sanitizeDocId(liveClass.id)
        val docRef = db.collection("live_classes").document(safeId)
        val existingSnap = docRef.get().await()
        val cleanStatus = when (liveClass.statusName.uppercase()) {
            "LIVE_NOW", "UPCOMING", "ENDED" -> liveClass.statusName.uppercase()
            else -> "UPCOMING"
        }
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "courseCode" to liveClass.courseCode.trim().take(30).ifBlank { "INF101" },
                "courseTitle" to liveClass.courseTitle.trim().take(120).ifBlank { "Live Lecture" },
                "timeLabel" to liveClass.timeLabel.trim().take(80).ifBlank { "Today" },
                "lecturer" to liveClass.lecturer.trim().take(80).ifBlank { "Lecturer" },
                "level" to liveClass.level.trim().take(30).ifBlank { "Level 100" },
                "roomName" to liveClass.roomName.trim().take(80).ifBlank { "ATUONE-INF101-LIVE" },
                "status" to cleanStatus,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "courseCode" to liveClass.courseCode.trim().take(30).ifBlank { "INF101" },
                "courseTitle" to liveClass.courseTitle.trim().take(120).ifBlank { "Live Lecture" },
                "timeLabel" to liveClass.timeLabel.trim().take(80).ifBlank { "Today" },
                "lecturer" to liveClass.lecturer.trim().take(80).ifBlank { "Lecturer" },
                "level" to liveClass.level.trim().take(30).ifBlank { "Level 100" },
                "roomName" to liveClass.roomName.trim().take(80).ifBlank { "ATUONE-INF101-LIVE" },
                "status" to cleanStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteLiveClass(id: String): Result<Unit> = try {
        requireUserId()
        db.collection("live_classes").document(sanitizeDocId(id)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertFcmDeviceToken(
        deviceId: String,
        fcmToken: String,
        campusNewsAlertsEnabled: Boolean,
        deadlineAlertsEnabled: Boolean,
        programTopic: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeDeviceId = sanitizeDocId(deviceId)
        val cleanToken = fcmToken.trim()
        require(cleanToken.length in 10..4096) { "Invalid FCM token length" }
        val cleanTopic = programTopic.trim().take(64).ifBlank { "atu_campus_news" }
        val docRef = db.collection("users").document(uid).collection("devices").document(safeDeviceId)
        val existingSnap = docRef.get().await()
        if (!existingSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "fcmToken" to cleanToken,
                "platform" to "ANDROID",
                "campusNewsAlertsEnabled" to campusNewsAlertsEnabled,
                "deadlineAlertsEnabled" to deadlineAlertsEnabled,
                "programTopic" to cleanTopic,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "fcmToken" to cleanToken,
                "campusNewsAlertsEnabled" to campusNewsAlertsEnabled,
                "deadlineAlertsEnabled" to deadlineAlertsEnabled,
                "programTopic" to cleanTopic,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createPushAlert(
        alertId: String,
        title: String,
        body: String,
        alertType: String,
        topic: String,
        targetRoute: String,
        urgent: Boolean,
        audienceScope: String = "ALL",
        courseCode: String = "",
        targetProgram: String = "",
        targetLevel: String = "",
        createdByRole: String = "ADMIN"
    ): Result<CloudPushAlert> = try {
        val uid = requireUserId()
        val safeId = sanitizeDocId(alertId)
        val cleanTitle = title.trim().take(140).ifBlank { "ATU Campus Alert" }
        val cleanBody = body.trim().take(500).ifBlank { cleanTitle }
        val cleanType = if (alertType.equals("DEADLINE", ignoreCase = true)) "DEADLINE" else "CAMPUS_NEWS"
        val cleanTopic = topic.trim().take(64).ifBlank {
            if (cleanType == "DEADLINE") "atu_deadline_alerts" else "atu_campus_news"
        }
        val cleanRoute = targetRoute.trim().take(40).ifBlank {
            if (cleanType == "DEADLINE") "timetable" else "home"
        }
        val cleanScope = if (audienceScope.equals("CLASS", ignoreCase = true)) "CLASS" else "ALL"
        val cleanRole = if (createdByRole.equals("LECTURER", ignoreCase = true)) "LECTURER" else "ADMIN"
        val cleanCourse = courseCode.trim().uppercase().take(30)
        val cleanProgram = targetProgram.trim().take(80)
        val cleanLevel = targetLevel.trim().take(30)
        val docRef = db.collection("push_alerts").document(safeId)
        val payload = hashMapOf<String, Any>(
            "title" to cleanTitle,
            "body" to cleanBody,
            "alertType" to cleanType,
            "topic" to cleanTopic,
            "targetRoute" to cleanRoute,
            "urgent" to urgent,
            "status" to "SENT",
            "audienceScope" to cleanScope,
            "courseCode" to cleanCourse,
            "targetProgram" to cleanProgram,
            "targetLevel" to cleanLevel,
            "createdByRole" to cleanRole,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        Result.success(
            CloudPushAlert(
                docId = safeId,
                title = cleanTitle,
                body = cleanBody,
                alertType = cleanType,
                topic = cleanTopic,
                targetRoute = cleanRoute,
                urgent = urgent,
                status = "SENT",
                audienceScope = cleanScope,
                courseCode = cleanCourse,
                targetProgram = cleanProgram,
                targetLevel = cleanLevel,
                createdByRole = cleanRole,
                createdBy = uid
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchPushAlerts(): Result<List<CloudPushAlert>> = try {
        requireUserId()
        val snap = db.collection("push_alerts").limit(60).get().await()
        val list = snap.documents.mapNotNull { parsePushAlert(it) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deletePushAlert(alertId: String): Result<Unit> = try {
        requireUserId()
        db.collection("push_alerts").document(sanitizeDocId(alertId)).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun parseAnnouncement(snap: DocumentSnapshot): AnnouncementEntity? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val title = data["title"] as? String ?: return null
        return AnnouncementEntity(
            id = snap.id,
            title = title,
            category = data["category"] as? String ?: "Campus",
            dateLabel = data["dateLabel"] as? String ?: "Today",
            location = data["location"] as? String ?: "ATU Campus",
            summary = data["summary"] as? String ?: title,
            fullDetails = data["fullDetails"] as? String ?: title,
            isUrgent = data["urgent"] as? Boolean ?: false,
            createdAt = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                ?: System.currentTimeMillis()
        )
    }

    private fun parseAdminBook(snap: DocumentSnapshot): LibraryBookEntity? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val title = data["title"] as? String ?: return null
        val code = data["courseCode"] as? String ?: "GEN100"
        val desc = data["description"] as? String ?: ""
        return LibraryBookEntity(
            id = snap.id,
            title = title,
            authorOrUploader = data["authorOrUploader"] as? String ?: "ATU Admin",
            courseCode = code,
            level = data["level"] as? String ?: "Level 100",
            category = data["category"] as? String ?: "Textbooks",
            pages = (data["pages"] as? Number)?.toInt() ?: 48,
            downloads = 1,
            rating = 5.0,
            description = desc,
            coverColorHex = (data["coverColorHex"] as? Number)?.toLong() ?: 0xFF0077CC,
            driveLink = data["driveLink"] as? String ?: "",
            samplePagesText = "$title\nPublished via ATU ONE Admin Portal\n\n$desc|||PAGE|||$code Official Study Material"
        )
    }

    private fun parseAdminHostel(snap: DocumentSnapshot): HostelEntity? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val name = data["name"] as? String ?: return null
        return HostelEntity(
            id = snap.id,
            name = name,
            rating = 4.7,
            distanceLabel = data["distanceLabel"] as? String ?: "Near ATU Tudu",
            pricePerSemesterGhs = (data["pricePerSemesterGhs"] as? Number)?.toInt() ?: 2400,
            badge = data["badge"] as? String ?: "Verified",
            amenitiesSerialized = data["amenitiesLabel"] as? String ?: "Wi-Fi, Security",
            nearTudu = data["nearTudu"] as? Boolean ?: true,
            availableNow = data["availableNow"] as? Boolean ?: true,
            phone = data["phone"] as? String ?: "",
            whatsappDigits = data["whatsappDigits"] as? String ?: "",
            address = data["address"] as? String ?: "Tudu, Accra",
            description = data["description"] as? String ?: ""
        )
    }

    private fun parseAdminLiveClass(snap: DocumentSnapshot): LiveClassEntity? {
        val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val code = data["courseCode"] as? String ?: return null
        return LiveClassEntity(
            id = snap.id,
            courseCode = code,
            courseTitle = data["courseTitle"] as? String ?: code,
            timeLabel = data["timeLabel"] as? String ?: "Today",
            lecturer = data["lecturer"] as? String ?: "Lecturer",
            level = data["level"] as? String ?: "Level 100",
            roomName = data["roomName"] as? String ?: "ATUONE-$code-LIVE",
            statusName = data["status"] as? String ?: LiveClassStatus.UPCOMING.name,
            participantsCount = 18
        )
    }

    private fun parsePushAlert(doc: DocumentSnapshot): CloudPushAlert? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val title = data["title"] as? String ?: return null
        return CloudPushAlert(
            docId = doc.id,
            title = title,
            body = data["body"] as? String ?: "",
            alertType = data["alertType"] as? String ?: "CAMPUS_NEWS",
            topic = data["topic"] as? String ?: "atu_campus_news",
            targetRoute = data["targetRoute"] as? String ?: "home",
            urgent = data["urgent"] as? Boolean ?: false,
            status = data["status"] as? String ?: "SENT",
            audienceScope = data["audienceScope"] as? String ?: "ALL",
            courseCode = data["courseCode"] as? String ?: "",
            targetProgram = data["targetProgram"] as? String ?: "",
            targetLevel = data["targetLevel"] as? String ?: "",
            createdByRole = data["createdByRole"] as? String ?: "ADMIN",
            createdBy = data["createdBy"] as? String ?: "",
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun parseLecturerProfile(doc: DocumentSnapshot): CloudLecturerProfile? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val courses = (data["assignedCourses"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        return CloudLecturerProfile(
            docId = doc.id,
            lecturerUid = data["lecturerUid"] as? String ?: doc.id,
            fullName = data["fullName"] as? String ?: "ATU Lecturer",
            email = data["email"] as? String ?: "",
            department = data["department"] as? String ?: "",
            assignedCourses = courses,
            active = data["active"] as? Boolean ?: true,
            grantedBy = data["grantedBy"] as? String ?: "",
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun parseSellerProfile(doc: DocumentSnapshot): CloudSellerProfile? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return CloudSellerProfile(
            docId = doc.id,
            sellerUid = data["sellerUid"] as? String ?: doc.id,
            fullName = data["fullName"] as? String ?: "ATU Student",
            studentId = data["studentId"] as? String ?: "",
            businessName = data["businessName"] as? String ?: "Verified Shop",
            phoneNumber = data["phoneNumber"] as? String ?: "",
            active = data["active"] as? Boolean ?: true,
            approvedBy = data["approvedBy"] as? String ?: "",
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun parseCampusLocation(doc: DocumentSnapshot): CampusLocationEntity? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val name = data["name"] as? String ?: return null
        val steps = (data["stepsFromGate"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        return CampusLocationEntity(
            id = doc.id,
            name = name,
            shortLabel = data["shortLabel"] as? String ?: name.take(14),
            category = data["category"] as? String ?: "Campus",
            isCibt = data["cibt"] as? Boolean ?: false,
            mapX = (data["mapX"] as? Number)?.toFloat() ?: 0.5f,
            mapY = (data["mapY"] as? Number)?.toFloat() ?: 0.5f,
            latitude = (data["latitude"] as? Number)?.toDouble() ?: 5.5535,
            longitude = (data["longitude"] as? Number)?.toDouble() ?: -0.2058,
            walkMinutesFromGate = (data["walkMinutesFromGate"] as? Number)?.toInt() ?: 3,
            distanceLabel = data["distanceLabel"] as? String ?: "Near ATU Tudu Gate",
            openHours = data["openHours"] as? String ?: "Mon-Fri • 8:00 AM - 5:00 PM",
            roomsAndServices = data["roomsAndServices"] as? String ?: "",
            directionsSummary = data["directionsSummary"] as? String ?: "",
            stepsSerialized = steps.joinToString(CampusLocationEntity.STEP_DELIMITER),
            hardToFind = data["hardToFind"] as? Boolean ?: false,
            floorLevel = data["floorLevel"] as? String ?: "",
            landmarkHint = data["landmarkHint"] as? String ?: "",
            photoUrl = data["photoUrl"] as? String ?: "",
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                ?: System.currentTimeMillis()
        )
    }

    suspend fun submitSupportTicket(
        studentName: String,
        studentId: String,
        email: String,
        category: String,
        subject: String,
        message: String
    ): Result<CloudSupportTicket> = try {
        val uid = requireUserId()
        val allowedCategories = setOf(
            "ACCOUNT", "FEES", "TIMETABLE", "MAP", "LIVE_CLASS", "PAST_QUESTIONS", "OTHER"
        )
        val safeCategory = category.uppercase().takeIf { it in allowedCategories } ?: "OTHER"
        val safeName = studentName.trim().ifBlank { "ATU Student" }.take(100)
        val safeStudentId = studentId.trim().take(30)
        val safeEmail = email.trim().take(120)
        val safeSubject = subject.trim().take(120)
        val safeMessage = message.trim().take(1500)

        require(safeSubject.length >= 2) { "Please enter a brief subject (at least 2 characters)." }
        require(safeMessage.length >= 5) { "Please describe your issue (at least 5 characters)." }

        val docRef = db.collection("support_tickets").document()
        val payload = hashMapOf(
            "userId" to uid,
            "studentName" to safeName,
            "studentId" to safeStudentId,
            "email" to safeEmail,
            "category" to safeCategory,
            "subject" to safeSubject,
            "message" to safeMessage,
            "status" to "OPEN",
            "adminReply" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.CREATE, "support_tickets/${docRef.id}")
        }
        Result.success(
            CloudSupportTicket(
                docId = docRef.id,
                userId = uid,
                studentName = safeName,
                studentId = safeStudentId,
                email = safeEmail,
                category = safeCategory,
                subject = safeSubject,
                message = safeMessage,
                status = "OPEN",
                adminReply = "",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchMySupportTickets(): Result<List<CloudSupportTicket>> = try {
        val uid = requireUserId()
        val snap = try {
            db.collection("support_tickets")
                .whereEqualTo("userId", uid)
                .limit(50)
                .get()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.LIST, "support_tickets")
        }
        val items = snap.documents
            .mapNotNull(::parseSupportTicket)
            .sortedByDescending { it.createdAtMillis }
        Result.success(items)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun parseSupportTicket(doc: DocumentSnapshot): CloudSupportTicket? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val subject = data["subject"] as? String ?: return null
        val created = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return CloudSupportTicket(
            docId = doc.id,
            userId = data["userId"] as? String ?: "",
            studentName = data["studentName"] as? String ?: "ATU Student",
            studentId = data["studentId"] as? String ?: "",
            email = data["email"] as? String ?: "",
            category = data["category"] as? String ?: "OTHER",
            subject = subject,
            message = data["message"] as? String ?: "",
            status = data["status"] as? String ?: "OPEN",
            adminReply = data["adminReply"] as? String ?: "",
            createdAtMillis = created?.toDate()?.time ?: 0L
        )
    }

    private fun parseCloudPastQuestion(doc: DocumentSnapshot): Pair<PastQuestionCourseEntity, PastQuestionPdfEntity>? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val code = (data["courseCode"] as? String)?.trim()?.uppercase()?.takeIf { it.isNotBlank() } ?: return null
        val title = (data["courseTitle"] as? String)?.trim().orEmpty().ifBlank { code }
        val courseId = "cloud_course_${code.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
        val now = System.currentTimeMillis()
        val course = PastQuestionCourseEntity(
            id = courseId,
            code = code,
            title = title,
            department = (data["department"] as? String)?.trim().orEmpty().ifBlank { "ATU Department" },
            level = (data["level"] as? String)?.trim().orEmpty().ifBlank { "Level 100" },
            cachedAt = now
        )
        val questions = (data["questions"] as? List<*>)
            ?.filterIsInstance<String>()
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val pdf = PastQuestionPdfEntity(
            id = "cloud_pq_${doc.id}",
            courseId = courseId,
            fileName = (data["fileName"] as? String)?.trim().orEmpty().ifBlank { "${code}_Paper.pdf" },
            semester = (data["semester"] as? String)?.trim().orEmpty().ifBlank { "Semester 1" },
            year = (data["year"] as? String)?.trim().orEmpty().ifBlank { "2025" },
            pages = (data["pages"] as? Number)?.toInt()?.coerceIn(1, 500) ?: 6,
            sizeLabel = (data["sizeLabel"] as? String)?.trim().orEmpty().ifBlank { "1.2 MB" },
            questionsSerialized = questions.joinToString(PastQuestionPdfEntity.QUESTION_DELIMITER),
            isDownloaded = false,
            cachedFilePath = "",
            cachedAt = now
        )
        return course to pdf
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_${System.currentTimeMillis()}" }

    companion object {
        const val ADMIN_EMAIL = "sablaizer@gmail.com"
    }
}
