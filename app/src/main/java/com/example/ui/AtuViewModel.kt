package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnnouncementEntity
import com.example.data.AtuCatalog
import com.example.data.AtuDatabase
import com.example.data.AtuRepository
import com.example.data.AuthAttemptResult
import com.example.data.CacheSyncStatusEntity
import com.example.data.CampusAnnouncement
import com.example.data.CampusLocation
import com.example.data.CampusLocationEntity
import com.example.data.CloudLecturerProfile
import com.example.data.CloudPushAlert
import com.example.data.CloudSellerProfile
import com.example.data.CloudSupportTicket
import com.example.data.CloudUserAccount
import com.example.data.CourseEntity
import com.example.data.FirestoreSyncRepository
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleSignInOutcome
import com.example.data.GpaSummary
import com.example.data.HostelEntity
import com.example.data.HostelListing
import com.example.data.LibraryBookEntity
import com.example.data.LiveClassEntity
import com.example.data.LiveClassScheduleItem
import com.example.data.LiveClassStatus
import com.example.data.MarketplaceItemEntity
import com.example.data.NetworkMonitor
import com.example.data.OfflineCacheStorage
import com.example.data.PastQuestionCourseEntity
import com.example.data.PastQuestionPdfEntity
import com.example.data.PortalShortcut
import com.example.data.SessionPreferences
import com.example.data.StudentSession
import com.example.data.TimetableClassEntity
import com.example.data.UploaderLeaderboardEntity
import com.example.data.WalletTransactionEntity
import com.example.notifications.AtuNotificationService
import com.example.notifications.FcmTopicManager
import com.example.notifications.SemesterReminderScheduler
import com.example.ui.navigation.AtuRoutes
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthFlowStage {
    SPLASH,
    ONBOARDING,
    SIGN_IN,
    LECTURER_SIGN_IN,
    LECTURER_PORTAL,
    MAIN
}

data class LecturerAuthUiState(
    val staffId: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class SignInUiState(
    val isSignUpMode: Boolean = true,
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val studentId: String = "",
    val program: String = AtuCatalog.atuPrograms.first(),
    val level: String = AtuCatalog.atuLevels.first(),
    val password: String = "",
    val rememberMe: Boolean = true,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val studentIdError: String? = null,
    val passwordError: String? = null,
    val authError: String? = null,
    val isSubmitting: Boolean = false,
    val isGoogleSyncing: Boolean = false,
    val googleLinkedEmail: String = ""
)

data class ActiveLiveRoom(
    val roomName: String,
    val courseCode: String,
    val courseTitle: String,
    val level: String,
    val participantName: String,
    val participantStudentId: String,
    val isLecturerHost: Boolean,
    val initialParticipants: Int
)

private data class LibraryAndCacheBundle(
    val books: List<LibraryBookEntity>,
    val uploaders: List<UploaderLeaderboardEntity>,
    val pqCourses: List<PastQuestionCourseEntity>,
    val pqPdfs: List<PastQuestionPdfEntity>,
    val cacheStatuses: List<CacheSyncStatusEntity>,
    val announcements: List<AnnouncementEntity>,
    val hostels: List<HostelEntity>,
    val liveClasses: List<LiveClassEntity>,
    val campusLocations: List<CampusLocationEntity>
)

private data class AdminBundle(
    val isAdminUser: Boolean = false,
    val isLecturerUser: Boolean = false,
    val currentLecturerProfile: CloudLecturerProfile? = null,
    val isVerifiedSeller: Boolean = false,
    val currentSellerBusinessName: String = "",
    val allSellers: List<CloudSellerProfile> = emptyList(),
    val pushAlerts: List<CloudPushAlert> = emptyList(),
    val mySupportTickets: List<CloudSupportTicket> = emptyList(),
    val isSupportSubmitting: Boolean = false,
    val isLoading: Boolean = false
)

private data class RoomBundle(
    val courses: List<CourseEntity>,
    val downloadedPaperIds: Set<String>,
    val bookmarkIds: Set<String>,
    val transactions: List<WalletTransactionEntity>,
    val timetableClasses: List<TimetableClassEntity>,
    val marketplaceItems: List<MarketplaceItemEntity>,
    val libraryBooks: List<LibraryBookEntity>,
    val topUploaders: List<UploaderLeaderboardEntity>,
    val pastQuestionCourses: List<PastQuestionCourseEntity>,
    val pastQuestionPdfs: List<PastQuestionPdfEntity>,
    val cacheStatuses: List<CacheSyncStatusEntity>,
    val announcements: List<CampusAnnouncement>,
    val hostels: List<HostelListing>,
    val liveClasses: List<LiveClassScheduleItem>,
    val campusLocations: List<CampusLocation>
)

private data class AuthUiBundle(
    val splashDone: Boolean,
    val showSignIn: Boolean,
    val session: StudentSession,
    val signInState: SignInUiState,
    val activePortal: PortalShortcut,
    val statusMessage: String?,
    val selectedTimetableDay: String,
    val selectedMapLocationId: String,
    val mapCibtRouteMode: Boolean,
    val activeLiveRoom: ActiveLiveRoom?
)

data class AtuUiState(
    val authStage: AuthFlowStage = AuthFlowStage.SPLASH,
    val session: StudentSession = StudentSession(),
    val isOnline: Boolean = true,
    val showWelcomeBackBanner: Boolean = false,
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
    val libraryBooks: List<LibraryBookEntity> = emptyList(),
    val topUploaders: List<UploaderLeaderboardEntity> = emptyList(),
    val pastQuestionCourses: List<PastQuestionCourseEntity> = emptyList(),
    val pastQuestionPdfs: List<PastQuestionPdfEntity> = emptyList(),
    val cacheStatuses: List<CacheSyncStatusEntity> = emptyList(),
    val announcements: List<CampusAnnouncement> = emptyList(),
    val hostels: List<HostelListing> = emptyList(),
    val liveClasses: List<LiveClassScheduleItem> = emptyList(),
    val campusLocations: List<CampusLocation> = AtuCatalog.campusLocations,
    val isAdminUser: Boolean = false,
    val isLecturerUser: Boolean = false,
    val currentLecturerProfile: CloudLecturerProfile? = null,
    val isVerifiedSeller: Boolean = false,
    val currentSellerBusinessName: String = "",
    val allSellers: List<CloudSellerProfile> = emptyList(),
    val adminPushAlerts: List<CloudPushAlert> = emptyList(),
    val mySupportTickets: List<CloudSupportTicket> = emptyList(),
    val isSupportSubmitting: Boolean = false,
    val isAdminLoading: Boolean = false,
    val lecturerAuthState: LecturerAuthUiState = LecturerAuthUiState(),
    val activeLiveRoom: ActiveLiveRoom? = null,
    val activePortalUrl: String = AtuCatalog.portalShortcuts.first().url,
    val activePortalTitle: String = AtuCatalog.portalShortcuts.first().title,
    val selectedMapLocationId: String = "loc_library",
    val mapCibtRouteMode: Boolean = false,
    val pendingNotificationRoute: String? = null,
    val isSensitiveSectionUnlocked: Boolean = false,
    val isCloudLinked: Boolean = false,
    val isCloudSyncing: Boolean = false,
    val signInState: SignInUiState = SignInUiState(),
    val statusBannerMessage: String? = null
)

class AtuViewModel(application: Application) : AndroidViewModel(application) {

    private val offlineCacheStorage = OfflineCacheStorage(application)
    private val networkMonitor = NetworkMonitor(application)
    private val repository = AtuRepository(
        dao = AtuDatabase.getInstance(application).atuDao(),
        sessionPreferences = SessionPreferences(application),
        offlineCacheStorage = offlineCacheStorage
    )
    private val firestoreSync = FirestoreSyncRepository(application)

    private val splashDone = MutableStateFlow(false)
    private val forceSignInView = MutableStateFlow(true)
    private val showLecturerSignInView = MutableStateFlow(false)
    private val lecturerAuthState = MutableStateFlow(LecturerAuthUiState())
    private val showWelcomeBackBanner = MutableStateFlow(false)
    private val signInState = MutableStateFlow(SignInUiState())
    private val activePortal = MutableStateFlow(AtuCatalog.portalShortcuts.first())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val selectedTimetableDay = MutableStateFlow("Mon")
    private val selectedMapLocationId = MutableStateFlow("loc_library")
    private val mapCibtRouteMode = MutableStateFlow(false)
    private val activeLiveRoom = MutableStateFlow<ActiveLiveRoom?>(null)
    private val pendingNotificationRoute = MutableStateFlow<String?>(null)
    private val sensitiveSectionUnlocked = MutableStateFlow(false)
    private val isCloudSyncing = MutableStateFlow(false)
    private val adminBundleState = MutableStateFlow(AdminBundle())
    private var prefilledFromRemember = false
    private var realtimeSyncJob: Job? = null

    private data class DynamicCatalogQuad(
        val announcements: List<AnnouncementEntity>,
        val hostels: List<HostelEntity>,
        val liveClasses: List<LiveClassEntity>,
        val campusLocations: List<CampusLocationEntity>
    )

    private val dynamicCatalogFlow = combine(
        repository.announcementsFlow,
        repository.hostelsFlow,
        repository.liveClassesFlow,
        repository.campusLocationsFlow
    ) { anns, hostels, lives, locs ->
        DynamicCatalogQuad(anns, hostels, lives, locs)
    }

    private val libraryBundleFlow = combine(
        repository.libraryBooksFlow,
        repository.topUploadersFlow,
        repository.pastQuestionCoursesFlow,
        repository.pastQuestionPdfsFlow,
        repository.cacheSyncStatusesFlow,
        dynamicCatalogFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val books = values[0] as List<LibraryBookEntity>
        @Suppress("UNCHECKED_CAST")
        val uploaders = values[1] as List<UploaderLeaderboardEntity>
        @Suppress("UNCHECKED_CAST")
        val pqCourses = values[2] as List<PastQuestionCourseEntity>
        @Suppress("UNCHECKED_CAST")
        val pqPdfs = values[3] as List<PastQuestionPdfEntity>
        @Suppress("UNCHECKED_CAST")
        val cacheStatuses = values[4] as List<CacheSyncStatusEntity>
        val dyn = values[5] as DynamicCatalogQuad

        LibraryAndCacheBundle(
            books = books,
            uploaders = uploaders,
            pqCourses = pqCourses,
            pqPdfs = pqPdfs,
            cacheStatuses = cacheStatuses,
            announcements = dyn.announcements,
            hostels = dyn.hostels,
            liveClasses = dyn.liveClasses,
            campusLocations = dyn.campusLocations
        )
    }

    private val roomBundleFlow = combine(
        repository.coursesFlow,
        repository.downloadedPaperIdsFlow,
        repository.bookmarkIdsFlow,
        repository.transactionsFlow,
        repository.timetableClassesFlow,
        repository.marketplaceItemsFlow,
        libraryBundleFlow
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
        val libAndCache = values[6] as LibraryAndCacheBundle

        RoomBundle(
            courses = courses,
            downloadedPaperIds = downloaded,
            bookmarkIds = bookmarks,
            transactions = txs,
            timetableClasses = timetable,
            marketplaceItems = market,
            libraryBooks = libAndCache.books,
            topUploaders = libAndCache.uploaders,
            pastQuestionCourses = libAndCache.pqCourses,
            pastQuestionPdfs = libAndCache.pqPdfs,
            cacheStatuses = libAndCache.cacheStatuses,
            announcements = libAndCache.announcements.map { it.toCampusAnnouncement() },
            hostels = libAndCache.hostels.map { it.toHostelListing() },
            liveClasses = libAndCache.liveClasses.map { it.toLiveClassScheduleItem() },
            campusLocations = libAndCache.campusLocations.map { it.toCampusLocation() }
        )
    }

    private val mapStateFlow = combine(selectedMapLocationId, mapCibtRouteMode, activeLiveRoom) { locId, cibtMode, liveRoom ->
        Triple(locId, cibtMode, liveRoom)
    }

    private val authUiBundleFlow = combine(
        splashDone,
        forceSignInView,
        repository.sessionFlow,
        signInState,
        activePortal,
        statusMessage,
        selectedTimetableDay,
        mapStateFlow
    ) { values ->
        val isSplash = values[0] as Boolean
        val showAuth = values[1] as Boolean
        val session = values[2] as StudentSession
        val signIn = values[3] as SignInUiState
        val portal = values[4] as PortalShortcut
        val banner = values[5] as String?
        val day = values[6] as String
        @Suppress("UNCHECKED_CAST")
        val mapTriple = values[7] as Triple<String, Boolean, ActiveLiveRoom?>
        AuthUiBundle(
            splashDone = isSplash,
            showSignIn = showAuth,
            session = session,
            signInState = signIn,
            activePortal = portal,
            statusMessage = banner,
            selectedTimetableDay = day,
            selectedMapLocationId = mapTriple.first,
            mapCibtRouteMode = mapTriple.second,
            activeLiveRoom = mapTriple.third
        )
    }

    private val lecturerUiFlagsFlow = combine(
        showLecturerSignInView,
        lecturerAuthState
    ) { showLec, lecState ->
        Pair(showLec, lecState)
    }

    private val metaFlagsFlow = combine(
        pendingNotificationRoute,
        networkMonitor.observeIsOnline(),
        sensitiveSectionUnlocked,
        showWelcomeBackBanner,
        isCloudSyncing,
        adminBundleState,
        lecturerUiFlagsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val list = listOf(values[0], values[1], values[2], values[3], values[4], values[5], values[6])
        list
    }

    val uiState: StateFlow<AtuUiState> = combine(
        roomBundleFlow,
        authUiBundleFlow,
        metaFlagsFlow
    ) { room, auth, flags ->
        val pendingRoute = flags[0] as String?
        val isOnline = flags[1] as Boolean
        val unlocked = flags[2] as Boolean
        val welcomeBack = flags[3] as Boolean
        val syncing = flags[4] as Boolean
        val adminMeta = flags[5] as AdminBundle
        @Suppress("UNCHECKED_CAST")
        val lecPair = flags[6] as Pair<Boolean, LecturerAuthUiState>
        val showLecSignIn = lecPair.first
        val lecAuthState = lecPair.second

        if (!prefilledFromRemember && auth.session.rememberMe && auth.session.studentId.isNotBlank() && auth.signInState.studentId.isBlank()) {
            prefilledFromRemember = true
            signInState.update {
                it.copy(
                    fullName = auth.session.fullName,
                    studentId = auth.session.studentId,
                    program = auth.session.program,
                    level = auth.session.level,
                    phoneNumber = auth.session.phoneNumber,
                    email = auth.session.email,
                    rememberMe = auth.session.rememberMe
                )
            }
        }

        val stage = when {
            !auth.splashDone -> AuthFlowStage.SPLASH
            auth.session.isLoggedIn && auth.session.isLecturerSession -> AuthFlowStage.LECTURER_PORTAL
            auth.session.isLoggedIn -> AuthFlowStage.MAIN
            showLecSignIn -> AuthFlowStage.LECTURER_SIGN_IN
            auth.showSignIn -> AuthFlowStage.SIGN_IN
            else -> AuthFlowStage.ONBOARDING
        }

        val balance = auth.session.walletBalanceGhs.coerceAtLeast(0.0)
        val plannerEvents = room.timetableClasses
            .filter { it.isPlannerEvent }
            .sortedBy { if (it.eventTimestampMillis > 0L) it.eventTimestampMillis else Long.MAX_VALUE }
        val cloudLinked = auth.session.cloudUid.isNotBlank() || Firebase.auth.currentUser != null

        AtuUiState(
            authStage = stage,
            session = auth.session,
            isOnline = isOnline,
            showWelcomeBackBanner = welcomeBack,
            courses = room.courses,
            gpaSummary = AtuCatalog.calculateGpa(room.courses),
            downloadedPaperIds = room.downloadedPaperIds,
            bookmarkIds = room.bookmarkIds,
            transactions = room.transactions,
            walletBalanceGhs = balance,
            timetableClasses = room.timetableClasses,
            plannerEvents = plannerEvents,
            selectedTimetableDay = auth.selectedTimetableDay,
            marketplaceItems = room.marketplaceItems,
            libraryBooks = room.libraryBooks,
            topUploaders = room.topUploaders,
            pastQuestionCourses = room.pastQuestionCourses,
            pastQuestionPdfs = room.pastQuestionPdfs,
            cacheStatuses = room.cacheStatuses,
            announcements = room.announcements,
            hostels = room.hostels,
            liveClasses = room.liveClasses,
            campusLocations = room.campusLocations.ifEmpty { AtuCatalog.campusLocations },
            isAdminUser = adminMeta.isAdminUser,
            isLecturerUser = adminMeta.isLecturerUser,
            currentLecturerProfile = adminMeta.currentLecturerProfile,
            isVerifiedSeller = adminMeta.isVerifiedSeller,
            currentSellerBusinessName = adminMeta.currentSellerBusinessName,
            allSellers = adminMeta.allSellers,
            adminPushAlerts = adminMeta.pushAlerts,
            mySupportTickets = adminMeta.mySupportTickets,
            isSupportSubmitting = adminMeta.isSupportSubmitting,
            isAdminLoading = adminMeta.isLoading,
            lecturerAuthState = lecAuthState,
            activeLiveRoom = auth.activeLiveRoom,
            activePortalUrl = auth.activePortal.url,
            activePortalTitle = auth.activePortal.title,
            selectedMapLocationId = auth.selectedMapLocationId,
            mapCibtRouteMode = auth.mapCibtRouteMode,
            pendingNotificationRoute = pendingRoute,
            isSensitiveSectionUnlocked = unlocked,
            isCloudLinked = cloudLinked,
            isCloudSyncing = syncing,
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
            val initialSession = repository.sessionFlow.first()
            repository.ensureSeedData()
            if (initialSession.isLoggedIn && initialSession.isLecturerSession) {
                lecturerAuthState.update { it.copy(staffId = initialSession.lecturerStaffId) }
                splashDone.value = true
                runCatching {
                    val user = GoogleAuthHelper.attemptSilentGoogleSignIn(getApplication())
                        ?: Firebase.auth.currentUser
                    if (user != null) {
                        val lec = firestoreSync.checkCurrentLecturerProfile()
                        if (lec?.active == true) {
                            refreshSharedContentAndAdminFlag()
                        } else {
                            // Revoked lecturer — sign out immediately for zero-trust safety
                            GoogleAuthHelper.signOutGoogle(getApplication())
                            repository.signOut()
                            showLecturerSignInView.value = true
                            lecturerAuthState.update {
                                it.copy(errorMessage = "Your lecturer access is no longer active. Please contact the ATU ONE administrator.")
                            }
                        }
                    } else {
                        GoogleAuthHelper.signOutGoogle(getApplication())
                        repository.signOut()
                        showLecturerSignInView.value = true
                    }
                }
            } else if (initialSession.isLoggedIn && initialSession.studentId.isNotBlank()) {
                showWelcomeBackBanner.value = true
                splashDone.value = true
                runCatching {
                    val user = GoogleAuthHelper.attemptSilentGoogleSignIn(getApplication())
                    if (user != null) {
                        if (initialSession.cloudUid.isBlank()) {
                            repository.setCloudUid(user.uid)
                        }
                        refreshSharedContentAndAdminFlag()
                    } else if (Firebase.auth.currentUser != null) {
                        refreshSharedContentAndAdminFlag()
                    }
                }
            } else {
                val hasAccount = repository.hasRegisteredAccount()
                signInState.update { it.copy(isSignUpMode = !hasAccount) }
                forceSignInView.value = true
                splashDone.value = true
            }
        }
        viewModelScope.launch {
            combine(
                repository.sessionFlow,
                repository.timetableClassesFlow
            ) { session, classes ->
                Triple(session.notificationsEnabled, session.mutedLiveClassIds, classes)
            }
                .distinctUntilChanged()
                .collect { (enabled, mutedIds, classes) ->
                    AtuNotificationService.syncAll15MinuteAlerts(
                        context = getApplication(),
                        notificationsEnabled = enabled,
                        timetableClasses = classes,
                        mutedLiveClassIds = mutedIds
                    )
                }
        }
        viewModelScope.launch {
            repository.sessionFlow
                .map { session ->
                    listOf(
                        session.campusNewsAlertsEnabled,
                        session.deadlineAlertsEnabled,
                        session.program,
                        session.level
                    )
                }
                .distinctUntilChanged()
                .collect {
                    val session = repository.sessionFlow.first()
                    FcmTopicManager.syncTopicSubscriptions(
                        campusNewsEnabled = session.campusNewsAlertsEnabled,
                        deadlineAlertsEnabled = session.deadlineAlertsEnabled,
                        program = session.program,
                        level = session.level
                    )
                    FcmTopicManager.fetchAndSyncToken(
                        context = getApplication(),
                        sessionPreferences = SessionPreferences(getApplication()),
                        firestoreSync = firestoreSync,
                        campusNewsEnabled = session.campusNewsAlertsEnabled,
                        deadlineAlertsEnabled = session.deadlineAlertsEnabled,
                        program = session.program,
                        level = session.level
                    )
                }
        }
    }

    fun dismissWelcomeBackBanner() {
        showWelcomeBackBanner.value = false
    }

    fun onGetStartedFromOnboarding() {
        viewModelScope.launch {
            repository.completeOnboarding()
            val hasAccount = repository.hasRegisteredAccount()
            signInState.update {
                it.copy(
                    isSignUpMode = !hasAccount,
                    fullNameError = null,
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

    fun onLoginFromOnboarding() {
        viewModelScope.launch {
            repository.completeOnboarding()
            signInState.update {
                it.copy(
                    isSignUpMode = false,
                    fullNameError = null,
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
                fullNameError = null,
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

    fun updateFullName(value: String) {
        signInState.update { it.copy(fullName = value, fullNameError = null, authError = null) }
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

    fun updateProgram(value: String) {
        signInState.update { it.copy(program = value, authError = null) }
    }

    fun updateLevel(value: String) {
        signInState.update { it.copy(level = value, authError = null) }
    }

    fun updatePassword(value: String) {
        val cleaned = if (signInState.value.isSignUpMode) {
            value.filter { it.isDigit() }.take(4)
        } else {
            value
        }
        signInState.update { it.copy(password = cleaned, passwordError = null, authError = null) }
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
            studentId.length < 3 -> "Student ID must be at least 3 characters"
            else -> null
        }

        if (current.isSignUpMode) {
            val fullName = current.fullName.trim()
            val email = current.email.trim()
            val phone = current.phoneNumber.trim()
            val digitsOnly = phone.filter { it.isDigit() }

            val nameErr = when {
                fullName.isBlank() -> "Enter your full name"
                fullName.length < 2 -> "Enter your full name"
                else -> null
            }
            val emailErr = if (email.isNotBlank() && (!email.contains("@") || !email.substringAfter("@").contains("."))) {
                "Enter a valid email or leave blank"
            } else {
                null
            }
            val phoneErr = when {
                phone.isBlank() -> "Enter your Phone / MoMo number"
                digitsOnly.length < 9 || digitsOnly.length > 15 ->
                    "Enter a valid Ghana phone number (e.g. 024 123 4567)"
                else -> null
            }
            val pinErr = when {
                password.length != 4 || !password.all { it.isDigit() } ->
                    "Create a 4-digit PIN (e.g. 1234)"
                else -> null
            }

            if (nameErr != null || emailErr != null || phoneErr != null || idErr != null || pinErr != null) {
                signInState.update {
                    it.copy(
                        fullNameError = nameErr,
                        emailError = emailErr,
                        phoneError = phoneErr,
                        studentIdError = idErr,
                        passwordError = pinErr,
                        authError = null
                    )
                }
                return
            }

            viewModelScope.launch {
                signInState.update { it.copy(isSubmitting = true, authError = null) }
                val linkedUid = Firebase.auth.currentUser?.uid
                when (
                    val res = repository.registerAccount(
                        fullName = fullName,
                        email = email,
                        phoneNumber = phone,
                        studentId = studentId,
                        program = current.program,
                        level = current.level,
                        password = password,
                        rememberMe = current.rememberMe,
                        cloudUid = linkedUid
                    )
                ) {
                    is AuthAttemptResult.Success -> {
                        if (linkedUid != null) {
                            syncCurrentAccountToCloud(studentId)
                        }
                        showWelcomeBackBanner.value = false
                        signInState.update { it.copy(isSubmitting = false, password = "", authError = null) }
                    }
                    is AuthAttemptResult.Failure -> {
                        signInState.update { it.copy(isSubmitting = false, authError = res.message) }
                    }
                }
            }
        } else {
            val pinErr = when {
                password.isBlank() -> "Enter your 4-digit PIN"
                password.length < 4 -> "PIN must be 4 digits"
                else -> null
            }
            if (idErr != null || pinErr != null) {
                signInState.update {
                    it.copy(
                        studentIdError = idErr,
                        passwordError = pinErr,
                        authError = null
                    )
                }
                return
            }

            viewModelScope.launch {
                signInState.update { it.copy(isSubmitting = true, authError = null) }
                val linkedUid = Firebase.auth.currentUser?.uid
                when (val res = repository.signInWithCredentials(studentId, password, current.rememberMe, linkedUid)) {
                    is AuthAttemptResult.Success -> {
                        showWelcomeBackBanner.value = true
                        signInState.update { it.copy(isSubmitting = false, password = "", authError = null) }
                    }
                    is AuthAttemptResult.Failure -> {
                        signInState.update { it.copy(isSubmitting = false, authError = res.message) }
                    }
                }
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            signInState.update { it.copy(isGoogleSyncing = true, authError = null) }
            isCloudSyncing.value = true
            when (val outcome = GoogleAuthHelper.signInWithGoogleInteractive(activity)) {
                is GoogleSignInOutcome.Success -> {
                    val user = outcome.user
                    refreshSharedContentAndAdminFlag()
                    val bundleResult = firestoreSync.fetchUserBundle()
                    val existingBundle = bundleResult.getOrNull()
                    if (existingBundle != null) {
                        repository.applyCloudRestore(existingBundle, user.uid)
                        showWelcomeBackBanner.value = true
                        signInState.update {
                            it.copy(
                                isGoogleSyncing = false,
                                googleLinkedEmail = user.email.orEmpty(),
                                authError = null
                            )
                        }
                        isCloudSyncing.value = false
                        showStatus("Welcome back, ${existingBundle.account.fullName}! Account restored across devices.")
                    } else if (uiState.value.session.isLoggedIn && uiState.value.session.studentId.isNotBlank()) {
                        // Linking an already logged-in local account from Profile to Google Cloud!
                        repository.setCloudUid(user.uid)
                        syncCurrentAccountToCloud(uiState.value.session.studentId)
                        signInState.update { it.copy(isGoogleSyncing = false, googleLinkedEmail = user.email.orEmpty()) }
                        isCloudSyncing.value = false
                        showStatus("Account backed up to Google Cloud! You can now login on any device.")
                    } else {
                        // First-time Google Sign-In on Create Account screen: prefill & prompt to finish Student ID + PIN
                        val currentForm = signInState.value
                        val hasCompleteForm = currentForm.isSignUpMode &&
                            currentForm.fullName.trim().length >= 2 &&
                            currentForm.studentId.trim().length >= 3 &&
                            currentForm.phoneNumber.filter { it.isDigit() }.length >= 9 &&
                            currentForm.password.length == 4

                        if (hasCompleteForm) {
                            val res = repository.registerAccount(
                                fullName = currentForm.fullName.trim(),
                                email = currentForm.email.ifBlank { user.email.orEmpty() },
                                phoneNumber = currentForm.phoneNumber.trim(),
                                studentId = currentForm.studentId.trim(),
                                program = currentForm.program,
                                level = currentForm.level,
                                password = currentForm.password,
                                rememberMe = currentForm.rememberMe,
                                cloudUid = user.uid
                            )
                            if (res is AuthAttemptResult.Success) {
                                syncCurrentAccountToCloud(currentForm.studentId.trim())
                            }
                            signInState.update {
                                it.copy(
                                    isGoogleSyncing = false,
                                    googleLinkedEmail = user.email.orEmpty(),
                                    password = ""
                                )
                            }
                        } else {
                            signInState.update {
                                it.copy(
                                    isSignUpMode = true,
                                    isGoogleSyncing = false,
                                    fullName = it.fullName.ifBlank { user.displayName.orEmpty() },
                                    email = it.email.ifBlank { user.email.orEmpty() },
                                    googleLinkedEmail = user.email.orEmpty(),
                                    authError = null
                                )
                            }
                            showStatus("Google linked! Fill Student ID, Phone & 4-digit PIN, then tap Create My Account.")
                        }
                        isCloudSyncing.value = false
                    }
                }
                is GoogleSignInOutcome.Cancelled -> {
                    signInState.update { it.copy(isGoogleSyncing = false) }
                    isCloudSyncing.value = false
                }
                is GoogleSignInOutcome.Failure -> {
                    signInState.update {
                        it.copy(
                            isGoogleSyncing = false,
                            authError = outcome.message
                        )
                    }
                    isCloudSyncing.value = false
                }
            }
        }
    }

    private suspend fun syncCurrentAccountToCloud(studentId: String) {
        if (Firebase.auth.currentUser == null) return
        val session = repository.sessionFlow.first()
        val acc = repository.getAccountByStudentId(studentId)
        val savedIds = repository.getSavedLibraryBookIds()
        firestoreSync.upsertUserAccount(
            fullName = session.fullName.ifBlank { acc?.fullName.orEmpty() },
            studentId = session.studentId.ifBlank { studentId },
            program = session.program,
            level = session.level,
            phoneNumber = session.phoneNumber.ifBlank { acc?.phoneNumber.orEmpty() },
            email = session.email.ifBlank { acc?.email.orEmpty() },
            pinSalt = acc?.passwordSalt.orEmpty(),
            pinHash = acc?.passwordHash.orEmpty(),
            walletBalanceGhs = session.walletBalanceGhs,
            feesPaidGhs = session.feesPaidGhs,
            totalFeesGhs = session.totalFeesGhs,
            savedBookIds = savedIds
        )
        val customTimetable = repository.timetableClassesFlow.first()
        firestoreSync.syncCustomTimetableList(customTimetable)
    }

    fun openLecturerSignIn() {
        lecturerAuthState.update { it.copy(errorMessage = null) }
        showLecturerSignInView.value = true
    }

    fun closeLecturerSignIn() {
        lecturerAuthState.update { it.copy(errorMessage = null, isLoading = false) }
        showLecturerSignInView.value = false
    }

    fun updateLecturerStaffId(value: String) {
        lecturerAuthState.update { it.copy(staffId = value.uppercase(), errorMessage = null) }
    }

    fun lecturerSignInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            lecturerAuthState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val outcome = GoogleAuthHelper.signInWithGoogleInteractive(activity)) {
                is GoogleSignInOutcome.Success -> {
                    val isAdmin = firestoreSync.checkIsAdmin()
                    val lec = firestoreSync.checkCurrentLecturerProfile()
                    if (isAdmin || lec?.active == true) {
                        val staffId = lecturerAuthState.value.staffId.trim()
                        val displayName = lec?.fullName?.takeIf { it.isNotBlank() }
                            ?: outcome.user.displayName.orEmpty().ifBlank { if (isAdmin) "ATU Admin" else "ATU Lecturer" }
                        val email = lec?.email?.takeIf { it.isNotBlank() }
                            ?: outcome.user.email.orEmpty()
                        val department = lec?.department?.takeIf { it.isNotBlank() }
                            ?: if (isAdmin) "Administration" else "Faculty"
                        repository.signInAsLecturer(
                            fullName = displayName,
                            email = email,
                            staffId = staffId,
                            department = department,
                            cloudUid = outcome.user.uid
                        )
                        adminBundleState.update {
                            it.copy(
                                isAdminUser = isAdmin,
                                isLecturerUser = lec?.active == true,
                                currentLecturerProfile = lec
                            )
                        }
                        showLecturerSignInView.value = false
                        lecturerAuthState.update { it.copy(isLoading = false, errorMessage = null) }
                        refreshSharedContentAndAdminFlag()
                    } else {
                        // Zero-trust: do not leave an unapproved Google account authenticated in staff portal flow
                        GoogleAuthHelper.signOutGoogle(getApplication())
                        adminBundleState.update {
                            it.copy(isAdminUser = false, isLecturerUser = false, currentLecturerProfile = null)
                        }
                        lecturerAuthState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "This Google account is not approved for ATU Admin or Lecturer access."
                            )
                        }
                    }
                }
                is GoogleSignInOutcome.Cancelled -> {
                    lecturerAuthState.update { it.copy(isLoading = false) }
                }
                is GoogleSignInOutcome.Failure -> {
                    lecturerAuthState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            realtimeSyncJob?.cancel()
            realtimeSyncJob = null
            sensitiveSectionUnlocked.value = false
            showWelcomeBackBanner.value = false
            showLecturerSignInView.value = false
            lecturerAuthState.update { it.copy(isLoading = false, errorMessage = null) }
            adminBundleState.value = AdminBundle()
            GoogleAuthHelper.signOutGoogle(getApplication())
            repository.signOut()
            signInState.update {
                it.copy(
                    isSignUpMode = false,
                    password = "",
                    passwordError = null,
                    authError = null,
                    googleLinkedEmail = ""
                )
            }
            forceSignInView.value = true
        }
    }

    private fun startRealtimeCloudListeners() {
        if (Firebase.auth.currentUser == null) return
        if (realtimeSyncJob?.isActive == true) return
        realtimeSyncJob = viewModelScope.launch {
            launch {
                firestoreSync.observePushAlertsFlow().collect { alerts ->
                    adminBundleState.update { it.copy(pushAlerts = alerts) }
                    processIncomingRealtimeAlerts(alerts)
                }
            }
            launch {
                firestoreSync.observeCampusLocationsFlow().collect { locations ->
                    repository.mergeCloudCampusLocations(locations)
                }
            }
            launch {
                firestoreSync.observeAnnouncementsFlow().collect { notices ->
                    repository.mergeCloudAnnouncements(notices)
                }
            }
        }
    }

    private suspend fun processIncomingRealtimeAlerts(alerts: List<CloudPushAlert>) {
        if (alerts.isEmpty()) return
        val session = repository.sessionFlow.first()
        val courseCodes = buildSet {
            repository.coursesFlow.first().forEach { add(it.code) }
            repository.timetableClassesFlow.first().forEach { add(it.courseCode) }
        }
        val seenIds = session.seenPushAlertIds
        val currentUid = Firebase.auth.currentUser?.uid.orEmpty()

        for (alert in alerts.sortedBy { it.createdAt?.seconds ?: 0L }) {
            if (alert.docId.isBlank() || seenIds.contains(alert.docId)) continue
            // Mark as seen first to prevent duplicate notifications
            repository.markPushAlertSeen(alert.docId)
            // Don't re-notify the author about their own alert
            if (currentUid.isNotBlank() && alert.createdBy == currentUid) continue

            val isDeadline = alert.alertType.equals("DEADLINE", ignoreCase = true)
            val matchesAudience = AtuNotificationService.shouldDeliverAlertToStudent(
                audienceScope = alert.audienceScope,
                courseCode = alert.courseCode,
                targetProgram = alert.targetProgram,
                targetLevel = alert.targetLevel,
                studentProgram = session.program,
                studentLevel = session.level,
                studentCourseCodes = courseCodes
            )
            if (!matchesAudience) continue

            val category = when {
                alert.audienceScope.equals("CLASS", ignoreCase = true) && alert.courseCode.isNotBlank() ->
                    "Class • ${alert.courseCode}"
                isDeadline -> "Exams"
                else -> "Campus"
            }
            val loc = if (alert.audienceScope.equals("CLASS", ignoreCase = true)) {
                "Lecturer Alert (${alert.courseCode.ifBlank { "Class" }})"
            } else {
                "ATU Admin Broadcast"
            }
            repository.saveAlertAsAnnouncement(
                id = alert.docId,
                title = alert.title,
                category = category,
                location = loc,
                body = alert.body,
                isUrgent = alert.urgent
            )

            val shouldNotify = if (isDeadline) session.deadlineAlertsEnabled else session.campusNewsAlertsEnabled
            if (shouldNotify) {
                AtuNotificationService.postCampusAlertNotification(
                    context = getApplication(),
                    title = if (alert.courseCode.isNotBlank() && alert.audienceScope.equals("CLASS", ignoreCase = true)) {
                        "[${alert.courseCode}] ${alert.title}"
                    } else {
                        alert.title
                    },
                    body = alert.body,
                    isDeadline = isDeadline,
                    targetRoute = alert.targetRoute
                )
            }
        }
    }

    private suspend fun refreshSharedContentAndAdminFlag() {
        val currentUid = Firebase.auth.currentUser?.uid.orEmpty()
        val isAdmin = firestoreSync.checkIsAdmin()
        val lecturerProfile = firestoreSync.checkCurrentLecturerProfile()
        val isLecturer = lecturerProfile?.active == true
        val sellersList = firestoreSync.fetchAllSellers().getOrNull().orEmpty()
        val mySeller = sellersList.firstOrNull { it.sellerUid == currentUid && it.active }

        adminBundleState.update {
            it.copy(
                isAdminUser = isAdmin,
                isLecturerUser = isLecturer,
                currentLecturerProfile = lecturerProfile,
                isVerifiedSeller = mySeller != null,
                currentSellerBusinessName = mySeller?.businessName.orEmpty(),
                allSellers = sellersList
            )
        }
        firestoreSync.fetchSharedCampusContent().getOrNull()?.let { shared ->
            repository.mergeCloudCampusContent(shared)
        }
        firestoreSync.fetchPushAlerts().getOrNull()?.let { alerts ->
            adminBundleState.update { it.copy(pushAlerts = alerts) }
            val session = repository.sessionFlow.first()
            if (!session.isLecturerSession) {
                processIncomingRealtimeAlerts(alerts)
            }
        }
        firestoreSync.fetchMySupportTickets().getOrNull()?.let { tickets ->
            adminBundleState.update { it.copy(mySupportTickets = tickets) }
        }
        startRealtimeCloudListeners()

        val session = repository.sessionFlow.first()
        FcmTopicManager.fetchAndSyncToken(
            context = getApplication(),
            sessionPreferences = SessionPreferences(getApplication()),
            firestoreSync = firestoreSync,
            campusNewsEnabled = session.campusNewsAlertsEnabled,
            deadlineAlertsEnabled = session.deadlineAlertsEnabled,
            program = session.program,
            level = session.level
        )
    }

    fun refreshMySupportTickets() {
        viewModelScope.launch {
            if (Firebase.auth.currentUser == null) return@launch
            firestoreSync.fetchMySupportTickets()
                .onSuccess { tickets ->
                    adminBundleState.update { it.copy(mySupportTickets = tickets) }
                }
                .onFailure { err ->
                    showStatus(err.message ?: "Could not load support tickets right now.")
                }
        }
    }

    fun submitSupportTicket(
        category: String,
        subject: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val session = repository.sessionFlow.first()
            if (Firebase.auth.currentUser == null) {
                showStatus("Connect Google Cloud Sync first so your ticket reaches the admin desk.")
                return@launch
            }
            adminBundleState.update { it.copy(isSupportSubmitting = true) }
            val result = firestoreSync.submitSupportTicket(
                studentName = session.fullName.ifBlank { Firebase.auth.currentUser?.displayName.orEmpty() },
                studentId = session.studentId,
                email = session.email.ifBlank { Firebase.auth.currentUser?.email.orEmpty() },
                category = category,
                subject = subject,
                message = message
            )
            result.onSuccess { created ->
                adminBundleState.update { state ->
                    state.copy(
                        isSupportSubmitting = false,
                        mySupportTickets = listOf(created) + state.mySupportTickets.filterNot { it.docId == created.docId }
                    )
                }
                showStatus("Support ticket sent — admin will reply shortly")
                onSuccess()
            }.onFailure { err ->
                adminBundleState.update { it.copy(isSupportSubmitting = false) }
                showStatus(err.message ?: "Could not submit ticket. Please try again.")
            }
        }
    }

    fun setSellerActiveStatus(seller: CloudSellerProfile, active: Boolean) {
        if (!adminBundleState.value.isAdminUser) {
            showStatus("Owner access required to review sellers")
            return
        }
        viewModelScope.launch {
            adminBundleState.update { it.copy(isLoading = true) }
            val result = firestoreSync.upsertSeller(
                sellerUid = seller.sellerUid,
                fullName = seller.fullName,
                studentId = seller.studentId,
                businessName = seller.businessName,
                phoneNumber = seller.phoneNumber,
                active = active
            )
            if (result.isSuccess) {
                val updated = firestoreSync.fetchAllSellers().getOrNull().orEmpty()
                adminBundleState.update { it.copy(allSellers = updated, isLoading = false) }
                showStatus(if (active) "Approved ${seller.businessName}" else "Paused ${seller.businessName}")
            } else {
                adminBundleState.update { it.copy(isLoading = false) }
                showStatus("Could not update seller status: ${result.exceptionOrNull()?.message ?: "Try again"}")
            }
        }
    }

    fun removeSellerRecord(seller: CloudSellerProfile) {
        if (!adminBundleState.value.isAdminUser) {
            showStatus("Owner access required to remove sellers")
            return
        }
        viewModelScope.launch {
            adminBundleState.update { it.copy(isLoading = true) }
            val result = firestoreSync.deleteSeller(seller.sellerUid)
            if (result.isSuccess) {
                val updated = firestoreSync.fetchAllSellers().getOrNull().orEmpty()
                adminBundleState.update { it.copy(allSellers = updated, isLoading = false) }
                showStatus("Removed seller ${seller.businessName}")
            } else {
                adminBundleState.update { it.copy(isLoading = false) }
                showStatus("Could not remove seller: ${result.exceptionOrNull()?.message ?: "Try again"}")
            }
        }
    }

    fun refreshLecturerPortalData() {
        viewModelScope.launch {
            adminBundleState.update { it.copy(isLoading = true) }
            refreshSharedContentAndAdminFlag()
            adminBundleState.update { it.copy(isLoading = false) }
            showStatus("Lecturer Portal synced with cloud database")
        }
    }

    fun lecturerSendClassAlert(
        title: String,
        body: String,
        alertType: String,
        courseCode: String,
        targetProgram: String,
        targetLevel: String,
        targetRoute: String,
        urgent: Boolean
    ) {
        val cleanCourse = courseCode.trim().uppercase()
        if (cleanCourse.length < 2 || title.isBlank() || body.isBlank()) {
            showStatus("Enter course code, headline, and message")
            return
        }
        viewModelScope.launch {
            val isDeadline = alertType.equals("DEADLINE", ignoreCase = true)
            val safeRoute = AtuNotificationService.resolveAllowedRoute(
                targetRoute,
                fallback = if (isDeadline) AtuRoutes.TIMETABLE else AtuRoutes.HOME
            )
            val alertId = "cls_${System.currentTimeMillis()}"
            val safeTopic = if (targetProgram.isNotBlank() && targetLevel.isNotBlank()) {
                FcmTopicManager.buildProgramTopic(targetProgram, targetLevel)
            } else {
                FcmTopicManager.sanitizeTopic("atu_class_${cleanCourse.lowercase()}")
            }
            if (Firebase.auth.currentUser != null) {
                firestoreSync.createPushAlert(
                    alertId = alertId,
                    title = title,
                    body = body,
                    alertType = if (isDeadline) "DEADLINE" else "CAMPUS_NEWS",
                    topic = safeTopic,
                    targetRoute = safeRoute,
                    urgent = urgent,
                    audienceScope = "CLASS",
                    courseCode = cleanCourse,
                    targetProgram = targetProgram,
                    targetLevel = targetLevel,
                    createdByRole = "LECTURER"
                ).onSuccess { created ->
                    adminBundleState.update { state ->
                        state.copy(pushAlerts = listOf(created) + state.pushAlerts.filterNot { it.docId == created.docId })
                    }
                    showStatus("Sent alert to $cleanCourse students")
                }.onFailure { err ->
                    showStatus(err.localizedMessage ?: "Unable to send class alert")
                }
            } else {
                showStatus("Sign in with your approved staff Google account to send alerts")
            }
        }
    }

    fun lecturerDeletePushAlert(alertId: String) {
        viewModelScope.launch {
            adminBundleState.update { state ->
                state.copy(pushAlerts = state.pushAlerts.filterNot { it.docId == alertId })
            }
            if (Firebase.auth.currentUser != null) {
                firestoreSync.deletePushAlert(alertId)
            }
            showStatus("Class alert deleted")
        }
    }

    fun updateProfile(
        fullName: String,
        program: String,
        level: String,
        phoneNumber: String? = null
    ) {
        viewModelScope.launch {
            repository.updateProfile(fullName, program, level, phoneNumber)
            if (Firebase.auth.currentUser != null) {
                val updated = repository.sessionFlow.first()
                firestoreSync.updateCloudProfile(
                    fullName = updated.fullName,
                    program = updated.program,
                    level = updated.level,
                    phoneNumber = updated.phoneNumber
                )
            }
            showStatus("Profile & timetable updated")
        }
    }

    fun payFeeInstallment(amountGhs: Double) {
        if (amountGhs <= 0) return
        viewModelScope.launch {
            if (amountGhs > uiState.value.walletBalanceGhs) {
                showStatus("Insufficient wallet balance — top up first")
                return@launch
            }
            val newBalance = repository.recordFeePayment(amountGhs)
            if (Firebase.auth.currentUser != null) {
                val updated = repository.sessionFlow.first()
                val now = System.currentTimeMillis()
                firestoreSync.updateCloudWalletAndFees(newBalance, updated.feesPaidGhs)
                firestoreSync.recordCloudTransaction(
                    txId = "tx_fee_$now",
                    title = "Tuition Fee Installment",
                    subtitle = "Student Portal SIP • Today",
                    amountGhs = amountGhs,
                    credit = false,
                    createdAtMillis = now
                )
            }
            showStatus("Fee payment of GHS ${String.format("%.2f", amountGhs)} recorded!")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
            showStatus(
                if (enabled) "15-min Live Class & Exam alerts enabled"
                else "Scheduled class & exam alerts paused"
            )
        }
    }

    fun setCampusNewsAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setCampusNewsAlertsEnabled(enabled)
            val session = repository.sessionFlow.first()
            FcmTopicManager.syncTopicSubscriptions(
                campusNewsEnabled = enabled,
                deadlineAlertsEnabled = session.deadlineAlertsEnabled,
                program = session.program,
                level = session.level
            )
            showStatus(
                if (enabled) "Subscribed to ATU Campus News push alerts"
                else "Unsubscribed from Campus News push alerts"
            )
        }
    }

    fun setDeadlineAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDeadlineAlertsEnabled(enabled)
            val session = repository.sessionFlow.first()
            FcmTopicManager.syncTopicSubscriptions(
                campusNewsEnabled = session.campusNewsAlertsEnabled,
                deadlineAlertsEnabled = enabled,
                program = session.program,
                level = session.level
            )
            showStatus(
                if (enabled) "Subscribed to ATU Deadline push alerts"
                else "Unsubscribed from Deadline push alerts"
            )
        }
    }

    fun refreshFcmToken() {
        viewModelScope.launch {
            val session = repository.sessionFlow.first()
            val token = FcmTopicManager.fetchAndSyncToken(
                context = getApplication(),
                sessionPreferences = SessionPreferences(getApplication()),
                firestoreSync = firestoreSync,
                campusNewsEnabled = session.campusNewsAlertsEnabled,
                deadlineAlertsEnabled = session.deadlineAlertsEnabled,
                program = session.program,
                level = session.level
            )
            if (!token.isNullOrBlank()) {
                showStatus("FCM device token refreshed & synced")
            } else {
                showStatus("FCM registration pending — check Google Play Services & Firebase setup")
            }
        }
    }

    fun toggleLiveClassAlert(item: LiveClassScheduleItem) {
        viewModelScope.launch {
            val enabled = repository.toggleLiveClassAlert(item.id)
            if (enabled) {
                AtuNotificationService.scheduleLiveClass15MinAlert(getApplication(), item)
                showStatus("15-min alert set for ${item.courseCode} Live Class")
            } else {
                AtuNotificationService.cancelLiveClassAlert(getApplication(), item.id)
                showStatus("15-min alert muted for ${item.courseCode}")
            }
        }
    }

    fun scheduleCustomLiveClassAlert(
        roomName: String,
        courseCode: String,
        topic: String,
        level: String,
        startDelayMinutes: Int
    ) {
        if (startDelayMinutes <= 0) return
        val startMillis = System.currentTimeMillis() + startDelayMinutes * 60_000L
        val item = LiveClassScheduleItem(
            id = "live_custom_${roomName.lowercase()}",
            courseCode = courseCode.trim().uppercase().ifBlank { "ATU" },
            courseTitle = topic.trim().ifBlank { "Live Lecture" },
            timeLabel = "Starts in $startDelayMinutes mins",
            lecturer = uiState.value.session.fullName.ifBlank { "Lecturer" },
            level = level,
            roomName = roomName,
            status = LiveClassStatus.UPCOMING,
            statusLabel = "Starts in $startDelayMinutes mins",
            participantsCount = 1
        )
        AtuNotificationService.scheduleLiveClass15MinAlert(
            context = getApplication(),
            item = item,
            customStartTimestampMillis = startMillis
        )
        showStatus("15-min alert scheduled for ${item.courseCode} ($roomName)")
    }

    fun sendTestNotificationAlert(isLiveClass: Boolean) {
        AtuNotificationService.sendImmediateTestAlert(
            context = getApplication(),
            isLiveClass = isLiveClass,
            courseCode = if (isLiveClass) "INF101" else "INF 101",
            title = if (isLiveClass) "Introduction to Computing Live Class" else "Intro to Applied Informatics Exam"
        )
        showStatus(
            if (isLiveClass) "Sent 15-min Live Class alert notification"
            else "Sent 15-min Exam reminder notification"
        )
    }

    fun handleNotificationRoute(route: String?) {
        if (!route.isNullOrBlank()) {
            pendingNotificationRoute.value = route
        }
    }

    fun consumeNotificationRoute() {
        pendingNotificationRoute.value = null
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

    fun markWhatsNewV1Seen() {
        viewModelScope.launch {
            repository.markWhatsNewV1Seen()
        }
    }

    fun updateProfilePhoto(uriString: String) {
        viewModelScope.launch {
            val savedPath = repository.updateProfilePhoto(uriString)
            if (savedPath.isNotBlank()) {
                showStatus("Profile picture updated!")
            } else {
                showStatus("Could not load selected image")
            }
        }
    }

    fun clearProfilePhoto() {
        viewModelScope.launch {
            repository.clearProfilePhoto()
            showStatus("Restored default student avatar")
        }
    }

    fun notifyMeForNextUpdate(featureName: String) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(true)
            showStatus("Notifications on! You'll be alerted when $featureName launches in v1.1.")
        }
    }

    fun unlockSensitiveSections() {
        sensitiveSectionUnlocked.value = true
    }

    fun lockSensitiveSections(showFeedback: Boolean = false) {
        sensitiveSectionUnlocked.value = false
        if (showFeedback) {
            showStatus("Wallet & Profile locked")
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricLockEnabled(enabled)
            if (enabled) {
                sensitiveSectionUnlocked.value = true
                showStatus("Biometric lock enabled for Wallet & Profile")
            } else {
                showStatus("Biometric lock turned off for Wallet & Profile")
            }
        }
    }

    fun verifyPasswordToUnlockSensitiveSections(
        password: String,
        onResult: (AuthAttemptResult) -> Unit
    ) {
        val currentId = uiState.value.session.studentId
        viewModelScope.launch {
            val result = repository.verifyPasswordForStudent(currentId, password)
            if (result is AuthAttemptResult.Success) {
                sensitiveSectionUnlocked.value = true
                showStatus("Wallet & Profile unlocked")
            }
            onResult(result)
        }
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
            val inserted = repository.addTimetableClass(
                dayOfWeek = dayOfWeek,
                courseCode = courseCode.ifBlank { "INF 100" },
                courseTitle = courseTitle,
                timeSlot = timeSlot.ifBlank { "10:00 AM - 12:00 PM" },
                lecturer = lecturer,
                room = room
            )
            if (Firebase.auth.currentUser != null) {
                firestoreSync.upsertCloudTimetableEntry(inserted)
            }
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
            if (Firebase.auth.currentUser != null) {
                uiState.value.timetableClasses.find { it.id == eventId }?.let { entity ->
                    firestoreSync.upsertCloudTimetableEntry(entity)
                }
            }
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
            if (Firebase.auth.currentUser != null) {
                firestoreSync.upsertCloudTimetableEntry(item.copy(reminderEnabled = nextEnabled))
            }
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
        val existing = uiState.value.timetableClasses.find { it.id == id }
        viewModelScope.launch {
            SemesterReminderScheduler.cancelReminder(getApplication(), id)
            repository.deleteTimetableClass(id)
            if (existing != null && Firebase.auth.currentUser != null) {
                firestoreSync.deleteCloudTimetableEntry(existing)
            }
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

    fun topUpWallet(amountGhs: Double, provider: String, momoNumber: String) {
        if (amountGhs <= 0) {
            showStatus("Enter a valid amount")
            return
        }
        viewModelScope.launch {
            val (newBalance, tx) = repository.topUpWallet(
                amountGhs = amountGhs,
                provider = provider,
                momoNumber = momoNumber
            )
            if (Firebase.auth.currentUser != null) {
                val session = repository.sessionFlow.first()
                firestoreSync.updateCloudWalletAndFees(newBalance, session.feesPaidGhs)
                firestoreSync.recordCloudTransaction(
                    txId = "tx_topup_${tx.createdAt}",
                    title = tx.title,
                    subtitle = tx.subtitle,
                    amountGhs = tx.amountGhs,
                    credit = tx.isCredit,
                    createdAtMillis = tx.createdAt
                )
            }
            showStatus("Top-up Successful")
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

    fun focusCampusMap(locationId: String? = null, cibtMode: Boolean = false) {
        if (!locationId.isNullOrBlank()) {
            selectedMapLocationId.value = locationId
        }
        mapCibtRouteMode.value = cibtMode
    }

    fun startOrJoinLiveClass(
        roomName: String,
        courseCode: String,
        courseTitle: String,
        level: String,
        participantName: String,
        participantStudentId: String,
        isLecturerHost: Boolean,
        initialParticipants: Int = 1
    ) {
        val cleanRoom = AtuCatalog.extractJitsiRoomName(roomName)
        if (cleanRoom.isBlank()) {
            showStatus("Enter a valid Live Class room code or Jitsi link")
            return
        }
        val cleanName = participantName.trim().ifBlank { uiState.value.session.fullName.ifBlank { "ATU Student" } }
        val cleanId = participantStudentId.trim().ifBlank { uiState.value.session.studentId.ifBlank { "ATU-ID" } }
        activeLiveRoom.value = ActiveLiveRoom(
            roomName = cleanRoom,
            courseCode = courseCode.trim().uppercase().ifBlank { "ATU" },
            courseTitle = courseTitle.trim().ifBlank { cleanRoom },
            level = level.trim().ifBlank { uiState.value.session.level },
            participantName = cleanName,
            participantStudentId = cleanId,
            isLecturerHost = isLecturerHost,
            initialParticipants = initialParticipants.coerceAtLeast(1)
        )
    }

    fun leaveLiveClass() {
        activeLiveRoom.value = null
    }

    fun toggleBookSaved(book: LibraryBookEntity) {
        viewModelScope.launch {
            repository.toggleLibraryBookSaved(book.id, book.isSaved)
            if (Firebase.auth.currentUser != null) {
                firestoreSync.updateCloudSavedBookIds(repository.getSavedLibraryBookIds())
            }
            showStatus(if (book.isSaved) "Removed \"${book.title}\" from My Saved" else "Saved \"${book.title}\" to My Saved")
        }
    }

    fun downloadLibraryBook(book: LibraryBookEntity) {
        viewModelScope.launch {
            if (book.isDownloaded) {
                repository.removeLibraryBookOffline(book.id)
                showStatus("Removed \"${book.title}\" from offline cache")
            } else {
                repository.downloadLibraryBook(book.id)
                showStatus("Saved \"${book.title}\" to Room offline library")
            }
        }
    }

    fun refreshOfflineCache() {
        viewModelScope.launch {
            repository.refreshOfflineCache()
            showStatus("Offline Room cache synced for Timetable, Books & Past Questions")
        }
    }

    fun uploadLibraryBook(
        title: String,
        courseCode: String,
        level: String,
        category: String,
        description: String,
        pdfUri: String,
        driveLink: String
    ) {
        if (title.isBlank()) {
            showStatus("Enter a book or note title")
            return
        }
        val session = uiState.value.session
        viewModelScope.launch {
            repository.uploadLibraryBook(
                title = title,
                courseCode = courseCode,
                level = level,
                category = category,
                description = description,
                pdfUri = pdfUri,
                driveLink = driveLink,
                uploaderName = session.fullName.ifBlank { "ATU Student" },
                uploaderStudentId = session.studentId.ifBlank { "ATU-STUDENT" }
            )
            if (Firebase.auth.currentUser != null) {
                firestoreSync.updateCloudSavedBookIds(repository.getSavedLibraryBookIds())
            }
            showStatus("Thank you! You earned +50 Points")
        }
    }

    fun saveCampusMapPin(
        id: String?,
        name: String,
        shortLabel: String,
        category: String,
        isCibt: Boolean,
        latitude: Double,
        longitude: Double,
        walkMinutesFromGate: Int,
        distanceLabel: String,
        openHours: String,
        roomsAndServices: String,
        directionsText: String,
        hardToFind: Boolean,
        floorLevel: String,
        landmarkHint: String,
        photoUrl: String = "",
        onSaved: (String) -> Unit
    ) {
        if (name.isBlank()) {
            showStatus("Enter a campus place name")
            return
        }
        val cleanPhotoUrl = photoUrl.trim()
        if (!com.example.utils.CampusLocationUtils.isValidOptionalPhotoUrl(cleanPhotoUrl)) {
            showStatus("Photo URL must start with https:// or http:// (or leave blank)")
            return
        }
        viewModelScope.launch {
            if (!firestoreSync.checkIsAdmin()) {
                showStatus("Only the verified ATU ONE admin account can publish campus pins")
                return@launch
            }
            val gateLat = 5.5526
            val gateLng = -0.2063
            val approxMapX = (((longitude - (-0.2072)) / 0.0038) + 0.5).toFloat().coerceIn(0.1f, 0.9f)
            val approxMapY = (((5.5554 - latitude) / 0.0034) + 0.5).toFloat().coerceIn(0.15f, 0.86f)
            val meters = com.example.utils.CampusLocationUtils.distanceMeters(gateLat, gateLng, latitude, longitude)
            val computedWalk = if (walkMinutesFromGate > 0) walkMinutesFromGate else com.example.utils.CampusLocationUtils.estimateWalkMinutes(meters)
            val computedDist = distanceLabel.trim().ifBlank {
                "${com.example.utils.CampusLocationUtils.formatDistance(meters)} from Tudu Gate"
            }
            val steps = directionsText
                .lines()
                .map { it.trim().removePrefix("-").removePrefix("•").trim() }
                .filter { it.isNotEmpty() }
            val entity = repository.saveAdminCampusLocation(
                id = id,
                name = name,
                shortLabel = shortLabel,
                category = category,
                isCibt = isCibt,
                mapX = approxMapX,
                mapY = approxMapY,
                latitude = latitude,
                longitude = longitude,
                walkMinutesFromGate = computedWalk,
                distanceLabel = computedDist,
                openHours = openHours,
                roomsAndServices = roomsAndServices,
                directionsSummary = steps.firstOrNull().orEmpty().ifBlank { roomsAndServices.ifBlank { directionsText } },
                stepsFromGate = steps,
                hardToFind = hardToFind,
                floorLevel = floorLevel,
                landmarkHint = landmarkHint,
                photoUrl = cleanPhotoUrl
            )
            val cloudResult = firestoreSync.upsertCampusLocation(entity)
            if (cloudResult.isSuccess) {
                showStatus("Saved \"${entity.name}\" live for all students")
                onSaved(entity.id)
            } else {
                showStatus("Saved locally, cloud sync failed: ${cloudResult.exceptionOrNull()?.message ?: "check connection"}")
                onSaved(entity.id)
            }
        }
    }

    fun moveCampusMapPin(location: CampusLocation, newLat: Double, newLng: Double) {
        viewModelScope.launch {
            if (!firestoreSync.checkIsAdmin()) {
                showStatus("Only the verified ATU ONE admin account can move campus pins")
                return@launch
            }
            val gateLat = 5.5526
            val gateLng = -0.2063
            val approxMapX = (((newLng - (-0.2072)) / 0.0038) + 0.5).toFloat().coerceIn(0.1f, 0.9f)
            val approxMapY = (((5.5554 - newLat) / 0.0034) + 0.5).toFloat().coerceIn(0.15f, 0.86f)
            val meters = com.example.utils.CampusLocationUtils.distanceMeters(gateLat, gateLng, newLat, newLng)
            val entity = repository.saveAdminCampusLocation(
                id = location.id,
                name = location.name,
                shortLabel = location.shortLabel,
                category = location.category,
                isCibt = location.isCibt,
                mapX = approxMapX,
                mapY = approxMapY,
                latitude = newLat,
                longitude = newLng,
                walkMinutesFromGate = com.example.utils.CampusLocationUtils.estimateWalkMinutes(meters),
                distanceLabel = "${com.example.utils.CampusLocationUtils.formatDistance(meters)} from Tudu Gate",
                openHours = location.openHours,
                roomsAndServices = location.roomsAndServices,
                directionsSummary = location.directionsSummary,
                stepsFromGate = location.stepsFromGate,
                hardToFind = location.hardToFind,
                floorLevel = location.floorLevel,
                landmarkHint = location.landmarkHint,
                photoUrl = location.photoUrl
            )
            val cloudResult = firestoreSync.upsertCampusLocation(entity)
            if (cloudResult.isSuccess) {
                showStatus("Moved \"${entity.name}\" and saved live")
            } else {
                showStatus("Moved locally — cloud sync pending: ${cloudResult.exceptionOrNull()?.message ?: "offline"}")
            }
        }
    }

    fun deleteCampusMapPin(locationId: String, locationName: String) {
        viewModelScope.launch {
            if (!firestoreSync.checkIsAdmin()) {
                showStatus("Only the verified ATU ONE admin account can remove campus pins")
                return@launch
            }
            val cloudResult = firestoreSync.deleteCampusLocation(locationId)
            if (cloudResult.isSuccess) {
                repository.deleteCampusLocation(locationId)
                showStatus("Removed \"$locationName\" from the live campus map")
            } else {
                showStatus("Could not delete pin: ${cloudResult.exceptionOrNull()?.message ?: "check connection"}")
            }
        }
    }

    fun saveGoogleMapsApiKey(apiKey: String) {
        viewModelScope.launch {
            val cleaned = apiKey.trim()
            repository.setGoogleMapsApiKey(cleaned)
            if (cleaned.isEmpty()) {
                showStatus("Google Maps API Key cleared — using free live street map")
            } else {
                showStatus("Google Maps API Key saved — live Google Map & walking directions enabled")
            }
        }
    }

    fun showStatus(message: String) {
        statusMessage.value = message
    }

    fun clearStatus() {
        statusMessage.value = null
    }

    companion object {
        const val STAFF_PORTAL_SCHEME = "atuone"
        const val STAFF_PORTAL_HOST = "staff-portal"

        fun isStaffPortalDeepLink(scheme: String?, host: String?): Boolean =
            scheme.equals(STAFF_PORTAL_SCHEME, ignoreCase = true) &&
                host.equals(STAFF_PORTAL_HOST, ignoreCase = true)
    }
}
