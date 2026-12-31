package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.core.AppLanguage
import com.example.core.NetworkMonitor
import com.example.core.configureAppCheck
import com.example.core.tr
import com.example.data.local.EduServeOfflineDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.EduServeAiService
import com.example.data.remote.EduServeRepository
import com.example.ui.EduServeViewModel
import com.example.ui.PortalMode
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OwnerAdminScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentHubScreen
import com.example.ui.screens.TeacherPortalScreen
import com.example.ui.theme.EduServeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Required: configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            EduServeAppRoot()
        }
    }
}

@Composable
private fun EduServeAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val context = LocalContext.current
    val prefs = remember { PreferencesRepository(context) }
    val darkOverride by prefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
    val darkTheme = darkOverride ?: isSystemInDarkTheme()

    EduServeTheme(darkTheme = darkTheme) {
        if (currentUser == null) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            val uid = currentUser!!.uid
            key(uid) {
                AuthenticatedEduServeShell(uid = uid, darkTheme = darkTheme)
            }
        }
    }
}

@Composable
private fun AuthenticatedEduServeShell(uid: String, darkTheme: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: EduServeViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                EduServeViewModel(
                    uid = uid,
                    repo = EduServeRepository(context),
                    ai = EduServeAiService(),
                    offlineDb = EduServeOfflineDatabase.get(context),
                    prefs = PreferencesRepository(context),
                    networkMonitor = NetworkMonitor(context)
                )
            }
        }
    )

    val lang by vm.language.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val portalMode by vm.portalMode.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val config by vm.publicConfig.collectAsStateWithLifecycle()
    val financeConfig by vm.adminFinanceConfig.collectAsStateWithLifecycle()
    val libraryItems by vm.libraryItems.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val attempts by vm.examAttempts.collectAsStateWithLifecycle()
    val progressList by vm.learningProgress.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val tutorMessages by vm.tutorMessages.collectAsStateWithLifecycle()
    val tutorAiState by vm.tutorAiState.collectAsStateWithLifecycle()
    val missingTopic by vm.lastMissingTopicSuggestion.collectAsStateWithLifecycle()
    val learningPathState by vm.learningPathState.collectAsStateWithLifecycle()
    val offlineResources by vm.offlineResources.collectAsStateWithLifecycle()
    val offlineExams by vm.offlineExams.collectAsStateWithLifecycle()
    val pendingSync by vm.pendingSyncItems.collectAsStateWithLifecycle()
    val myFeedback by vm.myFeedback.collectAsStateWithLifecycle()
    val myPayments by vm.myPayments.collectAsStateWithLifecycle()
    val mySubmissions by vm.mySubmissions.collectAsStateWithLifecycle()
    val topicGaps by vm.topicGaps.collectAsStateWithLifecycle()
    val allSubmissions by vm.allSubmissions.collectAsStateWithLifecycle()
    val allFeedback by vm.allFeedback.collectAsStateWithLifecycle()
    val allPayments by vm.allPayments.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val improvementIdeas by vm.improvementIdeas.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val uchambuziState by vm.uchambuziState.collectAsStateWithLifecycle()
    val innovationPlanState by vm.innovationPlanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var libraryInitialQuery by remember { mutableStateOf("") }
    var hubInitialSection by remember { mutableStateOf("progress") }
    var examsInitialTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val isPremiumUser = profile?.subscriptionTier == "PREMIUM" || vm.isVerifiedOwner
    val downloadedIds = remember(offlineResources) { offlineResources.map { it.id }.toSet() }
    val completedIds = remember(progressList) { progressList.filter { it.completed }.map { it.itemId }.toSet() }
    val unreadNotifs = remember(notifications) { notifications.count { !it.seen } }

    if (portalMode == PortalMode.TEACHER) {
        BackHandler { vm.setPortalMode(PortalMode.STUDENT) }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { inner ->
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().padding(inner)) {
                TeacherPortalScreen(
                    lang = lang,
                    profile = profile,
                    mySubmissions = mySubmissions,
                    isBusy = isBusy,
                    onBackToStudent = { vm.setPortalMode(PortalMode.STUDENT) },
                    onSubmitContent = vm::submitTeacherContent,
                    onSaveTeacherProfile = { qual, spec ->
                        vm.saveProfile(
                            profile?.fullName ?: "",
                            profile?.schoolName ?: "",
                            profile?.formLevel ?: "Form 4",
                            lang,
                            qual,
                            spec
                        )
                    }
                )
            }
        }
        return
    }

    if (portalMode == PortalMode.OWNER && vm.isVerifiedOwner) {
        BackHandler { vm.setPortalMode(PortalMode.STUDENT) }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { inner ->
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().padding(inner)) {
                OwnerAdminScreen(
                    lang = lang,
                    config = config,
                    financeConfig = financeConfig,
                    allUsers = allUsers,
                    libraryItems = libraryItems,
                    allSubmissions = allSubmissions,
                    topicGaps = topicGaps,
                    allFeedback = allFeedback,
                    allPayments = allPayments,
                    improvementIdeas = improvementIdeas,
                    auditLogs = auditLogs,
                    uchambuziState = uchambuziState,
                    innovationPlanState = innovationPlanState,
                    isBusy = isBusy,
                    onBackToStudent = { vm.setPortalMode(PortalMode.STUDENT) },
                    onSeedStarterPack = vm::seedStarterCurriculumPack,
                    onRunAiReview = vm::runAiReviewOnSubmission,
                    onDecideSubmission = vm::decideEntranceDoor,
                    onSetAiSpecialEnabled = vm::setAiSpecialEnabled,
                    onRunAiSpecial = vm::runAiSpecialResearch,
                    onRunUchambuzi = vm::runAiUchambuzi,
                    onSubmitBulkBatch = vm::submitBulkBatch,
                    onSavePricing = vm::saveSubscriptionPricing,
                    onSavePayout = vm::savePayoutConfig,
                    onRunInnovationPlan = vm::runInnovationLabAnalysis,
                    onUpdateIdeaStatus = vm::updateIdeaStatus,
                    onReplyFeedback = vm::replyFeedback,
                    onPublishAnnouncement = vm::publishAnnouncement
                )
            }
        }
        return
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val navItems = listOf(
        Triple(0, tr(lang, "Nyumbani", "Home"), Icons.Rounded.Home),
        Triple(1, "AI Tutor", Icons.Rounded.AutoAwesome),
        Triple(2, tr(lang, "Maktaba", "Library"), Icons.Rounded.MenuBook),
        Triple(3, tr(lang, "Mitihani", "Exams"), Icons.Rounded.Quiz),
        Triple(4, tr(lang, "Zaidi", "Hub"), Icons.Rounded.Dashboard)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { (index, label, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_tab_$index")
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
                    NavigationRail {
                        navItems.forEach { (index, label, icon) ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> StudentDashboardScreen(
                        lang = lang,
                        profile = profile,
                        isOnline = isOnline,
                        libraryItems = libraryItems,
                        progressList = progressList,
                        examAttempts = attempts,
                        announcements = announcements,
                        offlineCount = offlineResources.size,
                        unreadNotifs = unreadNotifs,
                        isVerifiedOwner = vm.isVerifiedOwner,
                        onSearchSubmit = { q ->
                            libraryInitialQuery = q
                            selectedTab = 2
                        },
                        onNavigateTab = { tab -> selectedTab = tab },
                        onOpenHubSection = { sec ->
                            if (sec == "results") {
                                examsInitialTab = 2
                                selectedTab = 3
                            } else if (sec == "ai_tutorial") {
                                selectedTab = 1
                            } else {
                                hubInitialSection = sec
                                selectedTab = 4
                            }
                        },
                        onOpenTeacherPortal = { vm.setPortalMode(PortalMode.TEACHER) },
                        onOpenOwnerPortal = { vm.setPortalMode(PortalMode.OWNER) }
                    )

                    1 -> AiTutorScreen(
                        lang = lang,
                        isOnline = isOnline,
                        formLevel = profile?.formLevel ?: "Form 4",
                        messages = tutorMessages,
                        aiState = tutorAiState,
                        missingTopicSuggestion = missingTopic,
                        onAsk = vm::askAiTutor,
                        onRequestMissingContent = vm::requestMissingContent
                    )

                    2 -> LibraryScreen(
                        lang = lang,
                        initialQuery = libraryInitialQuery,
                        libraryItems = libraryItems,
                        downloadedIds = downloadedIds,
                        completedIds = completedIds,
                        isPremiumUser = isPremiumUser,
                        onDownloadOffline = vm::downloadForOffline,
                        onMarkComplete = vm::markLessonComplete,
                        onOpenSubscription = {
                            hubInitialSection = "subscription"
                            selectedTab = 4
                        },
                        onRequestMissingTopic = vm::requestMissingContent
                    )

                    3 -> ExamsScreen(
                        lang = lang,
                        exams = exams,
                        attempts = attempts,
                        announcements = announcements,
                        isPremiumUser = isPremiumUser,
                        initialTab = examsInitialTab,
                        onCacheOffline = vm::cacheExamOffline,
                        onFinishAttempt = vm::recordExamAttempt,
                        onOpenSubscription = {
                            hubInitialSection = "subscription"
                            selectedTab = 4
                        }
                    )

                    4 -> StudentHubScreen(
                        lang = lang,
                        initialSection = hubInitialSection,
                        isOnline = isOnline,
                        profile = profile,
                        config = config,
                        progressList = progressList,
                        examAttempts = attempts,
                        learningPathState = learningPathState,
                        offlineResources = offlineResources,
                        offlineExams = offlineExams,
                        pendingSync = pendingSync,
                        notifications = notifications,
                        myFeedback = myFeedback,
                        myPayments = myPayments,
                        darkModeEnabled = darkTheme,
                        isVerifiedOwner = vm.isVerifiedOwner,
                        onGenerateLearningPath = vm::generateLearningPath,
                        onDeleteOffline = vm::removeOfflineResource,
                        onSyncPending = vm::syncPendingQueue,
                        onCreatePaymentRef = vm::createSandboxPayment,
                        onMarkNotifRead = vm::markNotificationRead,
                        onUpdateNotifPrefs = vm::updateNotificationPrefs,
                        onSubmitFeedback = vm::submitFeedback,
                        onSaveProfile = { n, s, f, l -> vm.saveProfile(n, s, f, l) },
                        onToggleLanguage = vm::toggleLanguage,
                        onToggleDarkMode = vm::setDarkMode,
                        onOpenTeacherPortal = { vm.setPortalMode(PortalMode.TEACHER) },
                        onOpenOwnerPortal = { vm.setPortalMode(PortalMode.OWNER) },
                        onSignOut = { signOutUser(credentialManager, scope) {} }
                    )
                }
            }
        }
    }
}
