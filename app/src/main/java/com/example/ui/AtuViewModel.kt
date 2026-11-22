package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AtuCatalog
import com.example.data.AtuDatabase
import com.example.data.AtuRepository
import com.example.data.AuthAttemptResult
import com.example.data.CourseEntity
import com.example.data.GpaSummary
import com.example.data.MarketplaceItemEntity
import com.example.data.PortalShortcut
import com.example.data.SessionPreferences
import com.example.data.StudentSession
import com.example.data.TimetableClassEntity
import com.example.data.WalletTransactionEntity
import com.example.notifications.SemesterReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthFlowStage {
    SPLASH,
    ONBOARDING,
    SIGN_IN,
    MAIN
}

data class SignInUiState(
    val isSignUpMode: Boolean = false,
    val email: String = "",
    val phoneNumber: String = "",
    val studentId: String = "",
    val password: String = "",
    val rememberMe: Boolean = true,
    val emailError: String? = null,
    val phoneError: String? = null,
    val studentIdError: String? = null,
    val passwordError: String? = null,
    val authError: String? = null,
    val isSubmitting: Boolean = false
)

private data class RoomBundle(
    val courses: List<CourseEntity>,
    val downloadedPaperIds: Set<String>,
    val bookmarkIds: Set<String>,
    val transactions: List<WalletTransactionEntity>,
    val timetableClasses: List<TimetableClassEntity>,
    val marketplaceItems: List<MarketplaceItemEntity>
)

private data class AuthUiBundle(
    val splashDone: Boolean,
    val showSignIn: Boolean,
    val session: StudentSession,
    val signInState: SignInUiState,
    val activePortal: PortalShortcut,
    val statusMessage: String?,
    val selectedTimetableDay: String
)

data class AtuUiState(
    val authStage: AuthFlowStage = AuthFlowStage.SPLASH,
    val session: StudentSession = StudentSession(),
    val courses: List<CourseEntity> = emptyList(),
    val gpaSummary: GpaSummary = AtuCatalog.calculateGpa(emptyList()),
    val downloadedPaperIds: Set<String> = emptySet(),
    val bookmarkIds: Set<String> = emptySet(),
    val transactions: List<WalletTransactionEntity> = emptyList(),
    val walletBalanceGhs: Double = 0.0,
    val timetableClasses: List<TimetableClassEntity> = emptyList(),
    val plannerEvents: List<TimetableClassEntity> = emptyList(),
    val selectedTimetableDay: String = "Mon",
    val marketplaceItems: List<MarketplaceItemEntity> = emptyList(),
    val activePortalUrl: String = AtuCatalog.portalShortcuts.first().url,
    val activePortalTitle: String = AtuCatalog.portalShortcuts.first().title,
    val signInState: SignInUiState = SignInUiState(),
    val statusBannerMessage: String? = null
)

class AtuViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AtuRepository(
        dao = AtuDatabase.getInstance(application).atuDao(),
        sessionPreferences = SessionPreferences(application)
    )

    private val splashDone = MutableStateFlow(false)
    private val forceSignInView = MutableStateFlow(false)
    private val signInState = MutableStateFlow(SignInUiState())
    private val activePortal = MutableStateFlow(AtuCatalog.portalShortcuts.first())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val selectedTimetableDay = MutableStateFlow("Mon")
    private var prefilledFromRemember = false

    private val roomBundleFlow = combine(
        repository.coursesFlow,
        repository.downloadedPaperIdsFlow,
        repository.bookmarkIdsFlow,
        repository.transactionsFlow,
        repository.timetableClassesFlow,
        repository.marketplaceItemsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val courses = values[0] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val downloaded = (values[1] as List<String>).toSet()
        @Suppress("UNCHECKED_CAST")
        val bookmarks = (values[2] as List<String>).toSet()
        @Suppress("UNCHECKED_CAST")
        val txs = values[3] as List<WalletTransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val timetable = values[4] as List<TimetableClassEntity>
        @Suppress("UNCHECKED_CAST")
        val market = values[5] as List<MarketplaceItemEntity>

        RoomBundle(
            courses = courses,
            downloadedPaperIds = downloaded,
            bookmarkIds = bookmarks,
            transactions = txs,
            timetableClasses = timetable,
            marketplaceItems = market
        )
    }

    private val authUiBundleFlow = combine(
        splashDone,
        forceSignInView,
        repository.sessionFlow,
        signInState,
        activePortal,
        statusMessage,
        selectedTimetableDay
    ) { values ->
        val isSplash = values[0] as Boolean
        val showAuth = values[1] as Boolean
        val session = values[2] as StudentSession
        val signIn = values[3] as SignInUiState
        val portal = values[4] as PortalShortcut
        val banner = values[5] as String?
        val day = values[6] as String
        AuthUiBundle(isSplash, showAuth, session, signIn, portal, banner, day)
    }

    val uiState: StateFlow<AtuUiState> = combine(
        roomBundleFlow,
        authUiBundleFlow
    ) { room, auth ->
        if (!prefilledFromRemember && auth.session.rememberMe && auth.session.studentId.isNotBlank() && auth.signInState.studentId.isBlank()) {
            prefilledFromRemember = true
            signInState.update {
                it.copy(
                    studentId = auth.session.studentId,
                    rememberMe = auth.session.rememberMe
                )
            }
        }

        val stage = when {
            !auth.splashDone -> AuthFlowStage.SPLASH
            auth.session.isLoggedIn -> AuthFlowStage.MAIN
            auth.showSignIn -> AuthFlowStage.SIGN_IN
            else -> AuthFlowStage.ONBOARDING
        }

        val balance = room.transactions.sumOf { if (it.isCredit) it.amountGhs else -it.amountGhs }
        val plannerEvents = room.timetableClasses
            .filter { it.isPlannerEvent }
            .sortedBy { if (it.eventTimestampMillis > 0L) it.eventTimestampMillis else Long.MAX_VALUE }

        AtuUiState(
            authStage = stage,
            session = auth.session,
            courses = room.courses,
            gpaSummary = AtuCatalog.calculateGpa(room.courses),
            downloadedPaperIds = room.downloadedPaperIds,
            bookmarkIds = room.bookmarkIds,
            transactions = room.transactions,
            walletBalanceGhs = balance.coerceAtLeast(0.0),
            timetableClasses = room.timetableClasses,
            plannerEvents = plannerEvents,
            selectedTimetableDay = auth.selectedTimetableDay,
            marketplaceItems = room.marketplaceItems,
            activePortalUrl = auth.activePortal.url,
            activePortalTitle = auth.activePortal.title,
            signInState = auth.signInState,
            statusBannerMessage = auth.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AtuUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeedData()
            delay(1000)
            splashDone.value = true
        }
    }

    // Clicking "Get Started" sends users without an account to Sign Up (never auto-logs into a random account)
    fun onGetStartedFromOnboarding() {
        viewModelScope.launch {
            repository.completeOnboarding()
            val hasAccount = repository.hasRegisteredAccount()
            signInState.update {
                it.copy(
                    isSignUpMode = !hasAccount,
                    emailError = null,
                    phoneError = null,
                    studentIdError = null,
                    passwordError = null,
                    authError = null
                )
            }
            forceSignInView.value = true
        }
    }

    // Clicking "Login" opens the Sign-In screen
    fun onLoginFromOnboarding() {
        viewModelScope.launch {
            repository.completeOnboarding()
            signInState.update {
                it.copy(
                    isSignUpMode = false,
                    emailError = null,
                    phoneError = null,
                    studentIdError = null,
                    passwordError = null,
                    authError = null
                )
            }
            forceSignInView.value = true
        }
    }

    fun setAuthMode(isSignUp: Boolean) {
        signInState.update {
            it.copy(
                isSignUpMode = isSignUp,
                emailError = null,
                phoneError = null,
                studentIdError = null,
                passwordError = null,
                authError = null
            )
        }
    }

    fun onBackToOnboarding() {
        forceSignInView.value = false
    }

    fun updateEmail(value: String) {
        signInState.update { it.copy(email = value, emailError = null, authError = null) }
    }

    fun updatePhoneNumber(value: String) {
        signInState.update { it.copy(phoneNumber = value, phoneError = null, authError = null) }
    }

    fun updateStudentId(value: String) {
        signInState.update { it.copy(studentId = value, studentIdError = null, authError = null) }
    }

    fun updatePassword(value: String) {
        signInState.update { it.copy(password = value, passwordError = null, authError = null) }
    }

    fun updateRememberMe(checked: Boolean) {
        signInState.update { it.copy(rememberMe = checked) }
    }

    fun submitSignIn() {
        val current = signInState.value
        val studentId = current.studentId.trim()
        val password = current.password

        val idErr = when {
            studentId.isBlank() -> "Enter your ATU Student ID"
            studentId.length < 5 -> "Student ID must be at least 5 characters"
            else -> null
        }
        val passwordErr = when {
            password.isBlank() -> "Enter your password"
            password.length < 6 -> "Password must be at least 6 characters"
            else -> null
        }

        if (current.isSignUpMode) {
            val email = current.email.trim()
            val phone = current.phoneNumber.trim()
            val digitsOnly = phone.filter { it.isDigit() }

            val emailErr = when {
                email.isBlank() -> "Enter your ATU email address"
                !email.contains("@") || !email.substringAfter("@").contains(".") ->
                    "Enter a valid email (e.g. name@atu.edu.gh)"
                else -> null
            }
            val phoneErr = when {
                phone.isBlank() -> "Enter your phone number"
                digitsOnly.length < 9 || digitsOnly.length > 15 ->
                    "Enter a valid phone number (e.g. 024 123 4567)"
                else -> null
            }

            if (emailErr != null || phoneErr != null || idErr != null || passwordErr != null) {
                signInState.update {
                    it.copy(
                        emailError = emailErr,
                        phoneError = phoneErr,
                        studentIdError = idErr,
                        passwordError = passwordErr,
                        authError = null
                    )
                }
                return
            }

            viewModelScope.launch {
                signInState.update { it.copy(isSubmitting = true, authError = null) }
                when (val res = repository.registerAccount(email, phone, studentId, password, current.rememberMe)) {
                    is AuthAttemptResult.Success -> {
                        signInState.update { it.copy(isSubmitting = false, password = "", authError = null) }
                    }
                    is AuthAttemptResult.Failure -> {
                        signInState.update { it.copy(isSubmitting = false, authError = res.message) }
                    }
                }
            }
        } else {
            if (idErr != null || passwordErr != null) {
                signInState.update {
                    it.copy(
                        studentIdError = idErr,
                        passwordError = passwordErr,
                        authError = null
                    )
                }
                return
            }

            viewModelScope.launch {
                signInState.update { it.copy(isSubmitting = true, authError = null) }
                when (val res = repository.signInWithCredentials(studentId, password, current.rememberMe)) {
                    is AuthAttemptResult.Success -> {
                        signInState.update { it.copy(isSubmitting = false, password = "", authError = null) }
                    }
                    is AuthAttemptResult.Failure -> {
                        signInState.update { it.copy(isSubmitting = false, authError = res.message) }
                    }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            signInState.update {
                it.copy(
                    isSignUpMode = false,
                    password = "",
                    passwordError = null,
                    authError = null
                )
            }
            forceSignInView.value = true
        }
    }

    fun updateProfile(fullName: String, program: String, level: String) {
        viewModelScope.launch {
            repository.updateProfile(fullName, program, level)
            showStatus("Student profile updated")
        }
    }

    fun payFeeInstallment(amountGhs: Double) {
        if (amountGhs <= 0) return
        viewModelScope.launch {
            if (amountGhs > uiState.value.walletBalanceGhs) {
                showStatus("Insufficient wallet balance — top up first")
                return@launch
            }
            repository.recordFeePayment(amountGhs)
            showStatus("Fee payment of GHS ${String.format("%.2f", amountGhs)} recorded!")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(isDark)
        }
    }

    fun toggleTheme() {
        val nextDark = !uiState.value.session.isDarkTheme
        setDarkTheme(nextDark)
    }

    fun addCourse(code: String, title: String, credits: Int, grade: String, semester: String) {
        if (code.isBlank() && title.isBlank()) {
            showStatus("Enter a course code or title")
            return
        }
        viewModelScope.launch {
            val cleanCode = code.ifBlank { title.take(8).uppercase() }
            val cleanTitle = title.ifBlank { cleanCode }
            repository.addCourse(cleanCode, cleanTitle, credits, grade, semester)
            showStatus("Added $cleanCode ($grade)")
        }
    }

    fun deleteCourse(id: Int) {
        viewModelScope.launch { repository.deleteCourse(id) }
    }

    fun clearAllCourses() {
        viewModelScope.launch {
            repository.clearAllCourses()
            showStatus("All courses cleared")
        }
    }

    fun selectTimetableDay(day: String) {
        selectedTimetableDay.value = day
    }

    fun addTimetableClass(
        dayOfWeek: String,
        courseCode: String,
        courseTitle: String,
        timeSlot: String,
        lecturer: String,
        room: String
    ) {
        if (courseCode.isBlank() && courseTitle.isBlank()) {
            showStatus("Enter a course code or name")
            return
        }
        viewModelScope.launch {
            repository.addTimetableClass(
                dayOfWeek = dayOfWeek,
                courseCode = courseCode.ifBlank { "INF 100" },
                courseTitle = courseTitle,
                timeSlot = timeSlot.ifBlank { "10:00 AM - 12:00 PM" },
                lecturer = lecturer,
                room = room
            )
            selectedTimetableDay.value = dayOfWeek
            showStatus("Added class to $dayOfWeek timetable")
        }
    }

    fun addPlannerEvent(
        entryType: String,
        dayOfWeek: String,
        courseCode: String,
        title: String,
        dateLabel: String,
        eventTimestampMillis: Long,
        timeSlot: String,
        location: String,
        reminderEnabled: Boolean,
        reminderLeadMinutes: Int
    ) {
        if (courseCode.isBlank() && title.isBlank()) {
            showStatus("Enter a course code or event title")
            return
        }
        viewModelScope.launch {
            val cleanCode = courseCode.ifBlank { "INF 100" }.trim().uppercase()
            val cleanTitle = title.ifBlank { cleanCode }.trim()
            val eventId = repository.addPlannerEvent(
                entryType = entryType,
                dayOfWeek = dayOfWeek,
                courseCode = cleanCode,
                title = cleanTitle,
                dateLabel = dateLabel,
                eventTimestampMillis = eventTimestampMillis,
                timeSlot = timeSlot,
                location = location,
                reminderEnabled = reminderEnabled,
                reminderLeadMinutes = reminderLeadMinutes
            )
            if (reminderEnabled) {
                val typeLabel = if (entryType == TimetableClassEntity.ENTRY_EXAM) "Exam" else "Project Deadline"
                SemesterReminderScheduler.scheduleReminder(
                    context = getApplication(),
                    eventId = eventId,
                    title = "ATU $typeLabel: $cleanCode",
                    body = "$cleanTitle • $dateLabel ($timeSlot) at ${location.ifBlank { "Campus" }}",
                    eventTimestampMillis = eventTimestampMillis,
                    leadMinutes = reminderLeadMinutes
                )
            }
            val kind = if (entryType == TimetableClassEntity.ENTRY_EXAM) "Exam" else "Deadline"
            val reminderNote = if (reminderEnabled) " with reminder" else ""
            showStatus("$kind synced to $dayOfWeek Timetable$reminderNote")
        }
    }

    fun togglePlannerReminder(item: TimetableClassEntity) {
        val nextEnabled = !item.reminderEnabled
        viewModelScope.launch {
            repository.updatePlannerReminder(item.id, nextEnabled)
            if (nextEnabled) {
                val typeLabel = if (item.entryType == TimetableClassEntity.ENTRY_EXAM) "Exam" else "Project Deadline"
                SemesterReminderScheduler.scheduleReminder(
                    context = getApplication(),
                    eventId = item.id,
                    title = "ATU $typeLabel: ${item.courseCode}",
                    body = "${item.courseTitle} • ${item.eventDateLabel} (${item.timeSlot})",
                    eventTimestampMillis = item.eventTimestampMillis,
                    leadMinutes = item.reminderLeadMinutes
                )
                showStatus("Reminder set for ${item.courseCode}")
            } else {
                SemesterReminderScheduler.cancelReminder(getApplication(), item.id)
                showStatus("Reminder turned off for ${item.courseCode}")
            }
        }
    }

    fun deleteTimetableClass(id: Int) {
        viewModelScope.launch {
            SemesterReminderScheduler.cancelReminder(getApplication(), id)
            repository.deleteTimetableClass(id)
        }
    }

    fun addMarketplaceItem(
        title: String,
        category: String,
        priceGhs: Int,
        whatsappNumber: String,
        description: String
    ) {
        if (title.isBlank() || priceGhs <= 0) {
            showStatus("Enter item name and valid price")
            return
        }
        val session = uiState.value.session
        viewModelScope.launch {
            repository.addMarketplaceItem(
                title = title,
                category = category,
                priceGhs = priceGhs,
                sellerName = session.fullName,
                sellerLevel = session.level,
                whatsappNumber = whatsappNumber.ifBlank { session.phoneNumber },
                description = description
            )
            showStatus("Listed \"$title\" on ATU Marketplace")
        }
    }

    fun deleteMarketplaceItem(id: Int) {
        viewModelScope.launch { repository.deleteMarketplaceItem(id) }
    }

    fun togglePaperDownload(paperId: String, fileName: String? = null) {
        val isDownloaded = uiState.value.downloadedPaperIds.contains(paperId)
        viewModelScope.launch {
            repository.togglePaperDownload(paperId, isDownloaded)
            val label = fileName ?: "PDF"
            showStatus(if (isDownloaded) "Removed $label" else "Downloaded $label offline")
        }
    }

    fun toggleBookmark(itemId: String, category: String, label: String) {
        val isSaved = uiState.value.bookmarkIds.contains(itemId)
        viewModelScope.launch {
            repository.toggleBookmark(itemId, category, isSaved)
            showStatus(if (isSaved) "Removed $label" else "Saved $label")
        }
    }

    fun topUpWallet(amountGhs: Double, provider: String) {
        if (amountGhs <= 0) return
        viewModelScope.launch {
            repository.addWalletTransaction(
                title = "Top Up Via Mobile Money",
                subtitle = "$provider • Instant Credit",
                amountGhs = amountGhs,
                isCredit = true
            )
            showStatus("Credited GHS ${String.format("%.2f", amountGhs)} via $provider")
        }
    }

    fun withdrawFromWallet(amountGhs: Double, destination: String) {
        if (amountGhs <= 0 || amountGhs > uiState.value.walletBalanceGhs) {
            showStatus("Insufficient wallet balance")
            return
        }
        viewModelScope.launch {
            repository.addWalletTransaction(
                title = "Withdraw to $destination",
                subtitle = "Mobile Money Transfer",
                amountGhs = amountGhs,
                isCredit = false
            )
            showStatus("Sent GHS ${String.format("%.2f", amountGhs)} to $destination")
        }
    }

    fun selectPortalShortcut(shortcut: PortalShortcut) {
        activePortal.value = shortcut
    }

    fun showStatus(message: String) {
        statusMessage.value = message
    }

    fun clearStatus() {
        statusMessage.value = null
    }
}
