package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AtuCatalog
import com.example.ui.AtuUiState
import com.example.ui.AtuViewModel
import com.example.ui.AuthFlowStage
import com.example.ui.navigation.AtuRoutes
import com.example.ui.theme.AtuTheme
import kotlinx.coroutines.launch

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    BottomNavTab(AtuRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(AtuRoutes.TIMETABLE, "Timetable", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_timetable"),
    BottomNavTab(AtuRoutes.QUESTIONS, "Questions", Icons.Filled.Description, Icons.Outlined.Description, "nav_questions"),
    BottomNavTab(AtuRoutes.HOSTEL, "Hostel", Icons.Filled.Apartment, Icons.Outlined.Apartment, "nav_hostel"),
    BottomNavTab(AtuRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun AtuOneApp(
    viewModel: AtuViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = uiState.authStage,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "auth_stage_transition"
    ) { stage ->
        when (stage) {
            AuthFlowStage.SPLASH -> SplashScreen()
            AuthFlowStage.ONBOARDING -> OnboardingScreen(
                isDarkTheme = uiState.session.isDarkTheme,
                onToggleTheme = viewModel::toggleTheme,
                onGetStarted = viewModel::onGetStartedFromOnboarding,
                onLogin = viewModel::onLoginFromOnboarding
            )
            AuthFlowStage.SIGN_IN -> SignInScreen(
                state = uiState.signInState,
                isDarkTheme = uiState.session.isDarkTheme,
                onToggleTheme = viewModel::toggleTheme,
                onAuthModeChange = viewModel::setAuthMode,
                onFullNameChange = viewModel::updateFullName,
                onEmailChange = viewModel::updateEmail,
                onPhoneChange = viewModel::updatePhoneNumber,
                onStudentIdChange = viewModel::updateStudentId,
                onProgramChange = viewModel::updateProgram,
                onLevelChange = viewModel::updateLevel,
                onPasswordChange = viewModel::updatePassword,
                onRememberMeChange = viewModel::updateRememberMe,
                onSubmit = viewModel::submitSignIn,
                onGoogleSignIn = viewModel::signInWithGoogle,
                onBack = viewModel::onBackToOnboarding
            )
            AuthFlowStage.LECTURER_SIGN_IN -> LecturerSignInScreen(
                state = uiState.lecturerAuthState,
                isDarkTheme = uiState.session.isDarkTheme,
                onToggleTheme = viewModel::toggleTheme,
                onStaffIdChange = viewModel::updateLecturerStaffId,
                onLecturerGoogleSignIn = viewModel::lecturerSignInWithGoogle,
                onBackToStudentLogin = viewModel::closeLecturerSignIn
            )
            AuthFlowStage.LECTURER_PORTAL -> LecturerPortalScreen(
                uiState = uiState,
                onToggleTheme = viewModel::toggleTheme,
                onRefreshCloud = viewModel::refreshLecturerPortalData,
                onSendClassAlert = viewModel::lecturerSendClassAlert,
                onDeleteAlert = viewModel::lecturerDeletePushAlert,
                onSetSellerActive = viewModel::setSellerActiveStatus,
                onRemoveSeller = viewModel::removeSellerRecord,
                onReviewPin = { pinId ->
                    val pin = uiState.campusLocations.find { it.id == pinId }
                    viewModel.showStatus(
                        if (pin != null) "${pin.name}: ${pin.latitude}, ${pin.longitude}"
                        else "Pin selected ($pinId)"
                    )
                },
                onClearStatus = viewModel::clearStatus,
                onSignOut = viewModel::signOut
            )
            AuthFlowStage.MAIN -> MainShell(
                uiState = uiState,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun MainShell(
    uiState: AtuUiState,
    viewModel: AtuViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val homeListState = rememberLazyListState()
    val timetableListState = rememberLazyListState()
    val questionsListState = rememberLazyListState()
    val hostelListState = rememberLazyListState()
    val profileListState = rememberLazyListState()

    var homeScrollTick by remember { mutableIntStateOf(0) }
    var timetableScrollTick by remember { mutableIntStateOf(0) }
    var questionsScrollTick by remember { mutableIntStateOf(0) }
    var hostelScrollTick by remember { mutableIntStateOf(0) }
    var profileScrollTick by remember { mutableIntStateOf(0) }
    var isBiometricPromptShowing by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, uiState.session.biometricLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && uiState.session.biometricLockEnabled && !isBiometricPromptShowing) {
                viewModel.lockSensitiveSections(showFeedback = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    val scrollTabToTop: (String) -> Unit = { route ->
        when (route) {
            AtuRoutes.HOME -> {
                homeScrollTick++
                coroutineScope.launch { homeListState.animateScrollToItem(0) }
            }
            AtuRoutes.TIMETABLE -> {
                timetableScrollTick++
                coroutineScope.launch { timetableListState.animateScrollToItem(0) }
            }
            AtuRoutes.QUESTIONS -> {
                questionsScrollTick++
                coroutineScope.launch { questionsListState.animateScrollToItem(0) }
            }
            AtuRoutes.HOSTEL -> {
                hostelScrollTick++
                coroutineScope.launch { hostelListState.animateScrollToItem(0) }
            }
            AtuRoutes.PROFILE -> {
                profileScrollTick++
                coroutineScope.launch { profileListState.animateScrollToItem(0) }
            }
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        val alreadyOnTab = currentDestination?.hierarchy?.any { it.route == route } == true
        scrollTabToTop(route)
        if (!alreadyOnTab) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(uiState.pendingNotificationRoute) {
        val route = uiState.pendingNotificationRoute
        if (!route.isNullOrBlank()) {
            when (route) {
                AtuRoutes.LIVE_CLASS,
                AtuRoutes.E_LIBRARY,
                AtuRoutes.CAMPUS_MAP,
                AtuRoutes.CGPA_CALCULATOR,
                AtuRoutes.STUDENT_PORTAL,
                AtuRoutes.MARKETPLACE -> navController.navigate(route) {
                    launchSingleTop = true
                }
                AtuRoutes.HOME,
                AtuRoutes.TIMETABLE,
                AtuRoutes.QUESTIONS,
                AtuRoutes.HOSTEL,
                AtuRoutes.PROFILE -> navigateToTab(route)
            }
            viewModel.consumeNotificationRoute()
        }
    }

    val navSelectedColor = if (AtuTheme.colors.isDark) AtuTheme.colors.goldAccent else AtuTheme.colors.blue

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = AtuTheme.colors.backgroundDeep,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = AtuTheme.colors.card,
                        contentColor = AtuTheme.colors.goldAccent
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = AtuTheme.colors.surface,
                        tonalElevation = if (AtuTheme.colors.isDark) 0.dp else 4.dp
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = navSelectedColor,
                                    selectedTextColor = navSelectedColor,
                                    indicatorColor = AtuTheme.colors.blueContainer,
                                    unselectedIconColor = AtuTheme.colors.textSecondary,
                                    unselectedTextColor = AtuTheme.colors.textSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = AtuTheme.colors.surface,
                        modifier = Modifier.safeDrawingPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        primaryTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = navSelectedColor,
                                    selectedTextColor = navSelectedColor,
                                    indicatorColor = AtuTheme.colors.blueContainer,
                                    unselectedIconColor = AtuTheme.colors.textSecondary,
                                    unselectedTextColor = AtuTheme.colors.textSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AtuRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AtuRoutes.HOME) {
                        HomeScreen(
                            uiState = uiState,
                            listState = homeListState,
                            scrollResetTick = homeScrollTick,
                            onToggleTheme = viewModel::toggleTheme,
                            onOpenTimetable = { navigateToTab(AtuRoutes.TIMETABLE) },
                            onOpenTimetableForDay = { day ->
                                viewModel.selectTimetableDay(day)
                                navigateToTab(AtuRoutes.TIMETABLE)
                            },
                            onAddPlannerEvent = viewModel::addPlannerEvent,
                            onTogglePlannerReminder = viewModel::togglePlannerReminder,
                            onDeletePlannerEvent = viewModel::deleteTimetableClass,
                            onSendTestExamAlert = { viewModel.sendTestNotificationAlert(isLiveClass = false) },
                            onStatusMessage = viewModel::showStatus,
                            onOpenCgpa = { navController.navigate(AtuRoutes.CGPA_CALCULATOR) },
                            onOpenPastQuestions = { navigateToTab(AtuRoutes.QUESTIONS) },
                            onOpenHostels = { navigateToTab(AtuRoutes.HOSTEL) },
                            onOpenStudentPortal = { navController.navigate(AtuRoutes.STUDENT_PORTAL) },
                            onOpenCampusMap = { locId, cibtMode ->
                                viewModel.focusCampusMap(locId, cibtMode)
                                navController.navigate(AtuRoutes.CAMPUS_MAP)
                            },
                            onOpenLiveClass = { navController.navigate(AtuRoutes.LIVE_CLASS) },
                            onOpenELibrary = { navController.navigate(AtuRoutes.E_LIBRARY) },
                            onOpenProfile = { navigateToTab(AtuRoutes.PROFILE) },
                            onNotifyMeNextUpdate = viewModel::notifyMeForNextUpdate,
                            onDismissWhatsNew = viewModel::markWhatsNewV1Seen,
                            onDismissWelcomeBack = viewModel::dismissWelcomeBackBanner
                        )
                    }

                    composable(AtuRoutes.TIMETABLE) {
                        TimetableScreen(
                            uiState = uiState,
                            listState = timetableListState,
                            scrollResetTick = timetableScrollTick,
                            onSelectDay = viewModel::selectTimetableDay,
                            onAddClass = viewModel::addTimetableClass,
                            onToggleReminder = viewModel::togglePlannerReminder,
                            onOpenLocationOnMap = { room ->
                                val match = com.example.utils.CampusLocationUtils.findLocationForRoom(
                                    roomOrQuery = room,
                                    locations = uiState.campusLocations
                                ) ?: AtuCatalog.findCampusLocationForRoom(room)
                                viewModel.focusCampusMap(
                                    locationId = match?.id ?: uiState.campusLocations.firstOrNull()?.id ?: "loc_library",
                                    cibtMode = match?.isCibt == true
                                )
                                navController.navigate(AtuRoutes.CAMPUS_MAP)
                            },
                            onDeleteClass = viewModel::deleteTimetableClass
                        )
                    }

                    composable(AtuRoutes.QUESTIONS) {
                        PastQuestionsScreen(
                            uiState = uiState,
                            listState = questionsListState,
                            scrollResetTick = questionsScrollTick,
                            onToggleDownload = viewModel::togglePaperDownload
                        )
                    }

                    composable(AtuRoutes.HOSTEL) {
                        HostelFinderScreen(
                            uiState = uiState,
                            listState = hostelListState,
                            scrollResetTick = hostelScrollTick,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onStatusMessage = viewModel::showStatus
                        )
                    }

                    composable(AtuRoutes.PROFILE) {
                        ProfileScreen(
                            uiState = uiState,
                            listState = profileListState,
                            scrollResetTick = profileScrollTick,
                            onOpenStudentPortal = { navController.navigate(AtuRoutes.STUDENT_PORTAL) },
                            onOpenLiveClass = { navController.navigate(AtuRoutes.LIVE_CLASS) },
                            onOpenCgpa = { navController.navigate(AtuRoutes.CGPA_CALCULATOR) },
                            onTopUp = viewModel::topUpWallet,
                            onUpdateProfile = viewModel::updateProfile,
                            onPickProfilePhoto = viewModel::updateProfilePhoto,
                            onClearProfilePhoto = viewModel::clearProfilePhoto,
                            onToggleNotifications = viewModel::setNotificationsEnabled,
                            onToggleCampusNewsAlerts = viewModel::setCampusNewsAlertsEnabled,
                            onToggleDeadlineAlerts = viewModel::setDeadlineAlertsEnabled,
                            onRefreshFcmToken = viewModel::refreshFcmToken,
                            onToggleBiometricLock = viewModel::setBiometricLockEnabled,
                            onLockWalletAndProfile = { viewModel.lockSensitiveSections(showFeedback = true) },
                            onUnlockBiometricSuccess = viewModel::unlockSensitiveSections,
                            onVerifyPasswordUnlock = viewModel::verifyPasswordToUnlockSensitiveSections,
                            onBiometricPromptVisibilityChange = { showing -> isBiometricPromptShowing = showing },
                            onStatusMessage = viewModel::showStatus,
                            onRefreshOfflineCache = viewModel::refreshOfflineCache,
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onLinkGoogleAccount = viewModel::signInWithGoogle,
                            onSaveGoogleMapsApiKey = viewModel::saveGoogleMapsApiKey,
                            onRefreshOwnerQueue = viewModel::refreshLecturerPortalData,
                            onSetSellerActive = viewModel::setSellerActiveStatus,
                            onRemoveSeller = viewModel::removeSellerRecord,
                            onOpenCampusMapPin = { pinId ->
                                viewModel.focusCampusMap(pinId, cibtMode = false)
                                navController.navigate(AtuRoutes.CAMPUS_MAP)
                            },
                            onOpenHostels = { navigateToTab(AtuRoutes.HOSTEL) },
                            onOpenELibrary = { navController.navigate(AtuRoutes.E_LIBRARY) },
                            onOpenPastQuestions = { navigateToTab(AtuRoutes.QUESTIONS) },
                            onToggleHostelBookmark = viewModel::toggleBookmark,
                            onToggleSavedBook = viewModel::toggleBookSaved,
                            onToggleOfflinePaper = viewModel::togglePaperDownload,
                            onRefreshSupportTickets = viewModel::refreshMySupportTickets,
                            onSubmitSupportTicket = viewModel::submitSupportTicket,
                            onSignOut = viewModel::signOut
                        )
                    }

                    composable(AtuRoutes.CGPA_CALCULATOR) {
                        CgpaCalculatorScreen(
                            uiState = uiState,
                            onAddCourse = viewModel::addCourse,
                            onDeleteCourse = viewModel::deleteCourse,
                            onClearAll = viewModel::clearAllCourses,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AtuRoutes.STUDENT_PORTAL) {
                        StudentPortalSummaryScreen(
                            uiState = uiState,
                            onPayFeeInstallment = viewModel::payFeeInstallment,
                            onUnlockWalletSuccess = viewModel::unlockSensitiveSections,
                            onVerifyPasswordUnlock = viewModel::verifyPasswordToUnlockSensitiveSections,
                            onBiometricPromptVisibilityChange = { showing -> isBiometricPromptShowing = showing },
                            onStatusMessage = viewModel::showStatus,
                            onOpenLiveSipWebPortal = { navController.navigate(AtuRoutes.SIP_WEB_PORTAL) },
                            onOpenLiveClass = { navController.navigate(AtuRoutes.LIVE_CLASS) },
                            onOpenELibrary = { navController.navigate(AtuRoutes.E_LIBRARY) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AtuRoutes.SIP_WEB_PORTAL) {
                        StudentPortalScreen(
                            uiState = uiState,
                            onSelectPortal = viewModel::selectPortalShortcut,
                            onCopyFeedback = viewModel::showStatus,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AtuRoutes.MARKETPLACE) {
                        MarketplaceScreen(
                            uiState = uiState,
                            onAddItem = viewModel::addMarketplaceItem,
                            onStatusMessage = viewModel::showStatus,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AtuRoutes.CAMPUS_MAP) {
                        CampusMapScreen(
                            uiState = uiState,
                            onStatusMessage = viewModel::showStatus,
                            onBack = { navController.popBackStack() },
                            onSaveCampusPin = viewModel::saveCampusMapPin,
                            onMoveCampusPin = viewModel::moveCampusMapPin,
                            onDeleteCampusPin = viewModel::deleteCampusMapPin
                        )
                    }

                    composable(AtuRoutes.LIVE_CLASS) {
                        LiveClassScreen(
                            uiState = uiState,
                            onStartOrJoinRoom = viewModel::startOrJoinLiveClass,
                            onLeaveClass = viewModel::leaveLiveClass,
                            onToggleGlobalNotifications = viewModel::setNotificationsEnabled,
                            onToggleLiveClassAlert = viewModel::toggleLiveClassAlert,
                            onScheduleLiveClassAlert = viewModel::scheduleCustomLiveClassAlert,
                            onSendTestLiveAlert = { viewModel.sendTestNotificationAlert(isLiveClass = true) },
                            onStatusMessage = viewModel::showStatus,
                            onBack = {
                                viewModel.leaveLiveClass()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(AtuRoutes.E_LIBRARY) {
                        ELibraryScreen(
                            uiState = uiState,
                            onToggleSaveBook = viewModel::toggleBookSaved,
                            onDownloadBook = viewModel::downloadLibraryBook,
                            onUploadBook = viewModel::uploadLibraryBook,
                            onStatusMessage = viewModel::showStatus,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
