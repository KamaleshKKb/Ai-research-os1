package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.credentials.CredentialManager
import com.example.services.AnalyticsTracker
import com.example.services.CompetitorCheckWorker
import com.example.services.GoogleAuthHelper
import com.example.services.NotificationHelper
import com.example.services.PaymentRepository
import com.example.services.authStateFlow
import com.google.firebase.auth.FirebaseAuth
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.screens.monitoring.IntelligenceReportModal
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SlateBorder
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.NavigationTab
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Safe Firebase initialization
        try {
            com.google.firebase.FirebaseApp.initializeApp(this)
            android.util.Log.i("MainActivity", "Firebase initialized")
        } catch (e: Throwable) {
            android.util.Log.e("MainActivity", "Firebase init failed - running in offline mode", e)
        }
        try {
            AnalyticsTracker.init(this)
            AnalyticsTracker.logAppOpen()
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "Analytics init failed", t)
        }
        try {
            NotificationHelper.createNotificationChannel(this)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "Notification channel creation failed", t)
        }
        try {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "competitor_daily_check",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<CompetitorCheckWorker>(1, TimeUnit.DAYS).build()
            )
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "WorkManager init failed", t)
        }
        try {
            handleNotificationIntent(intent)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "Handle notification intent failed", t)
        }
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { }
            )
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasPermission) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
            MyApplicationTheme {
                AiResearchOsApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_SCREEN) == NotificationHelper.SCREEN_COMPETITORS) {
            viewModel.switchTab(NavigationTab.COMPETITORS)
        }
    }
}

@Composable
fun AiResearchOsApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeProjects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val allReports by viewModel.allReports.collectAsStateWithLifecycle()
    val allClaims by viewModel.allClaims.collectAsStateWithLifecycle()
    val allSources by viewModel.allSources.collectAsStateWithLifecycle()
    val allMemories by viewModel.allMemories.collectAsStateWithLifecycle()
    val allDecisions by viewModel.allDecisions.collectAsStateWithLifecycle()
    val allMonitoring by viewModel.allMonitoring.collectAsStateWithLifecycle()
    val allMonitoringTopics by viewModel.allMonitoringTopics.collectAsStateWithLifecycle()
    val allChanges by viewModel.allChanges.collectAsStateWithLifecycle()
    val allNotifications by viewModel.allNotifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val allAudits by viewModel.allAudits.collectAsStateWithLifecycle()

    var prefillTopicTitle by remember { mutableStateOf("") }
    var prefillTopicReason by remember { mutableStateOf("") }
    var prefillTopicDecisionId by remember { mutableStateOf("") }

    val activeProject = activeProjects.firstOrNull { it.id == uiState.selectedProjectId }
        ?: activeProjects.firstOrNull()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val auth = remember {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance()
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }
    val currentUser by remember(auth) {
        auth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsState(initial = try { auth?.currentUser } catch (_: Throwable) { null })
    var isAdmin by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val credentialManager = CredentialManager.create(context)
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            val repo = PaymentRepository(context)
            val initRes = repo.ensureUserDocument()
            isAdmin = initRes.getOrDefault(false)
            try {
                repo.observeUserDocument(context).collect { adminFlag ->
                    isAdmin = adminFlag
                }
            } catch (_: Exception) {
            }
        } else {
            isAdmin = false
        }
    }

    // Show toast messages
    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { msg ->
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Long,
                    withDismissAction = true
                )
                viewModel.clearToast()
            }
        }
    }

    // Modal dialogs
    uiState.pendingSafeAction?.let { audit ->
        SafeActionConfirmationDialog(
            audit = audit,
            onConfirm = { viewModel.confirmSafeAction(true) },
            onDismiss = { viewModel.confirmSafeAction(false) }
        )
    }

    uiState.selectedClaim?.let { claim ->
        ClaimInspectionDialog(
            claim = claim,
            sources = allSources,
            onDismiss = { viewModel.selectClaim(null) }
        )
    }

    if (uiState.showIntelligenceReportDialog) {
        IntelligenceReportModal(
            report = uiState.intelligenceReport,
            onDismiss = { viewModel.closeIntelligenceReport() }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                activeProject = activeProject,
                allProjects = activeProjects,
                onSelectProject = { viewModel.selectProject(it) },
                onOpenSettings = { viewModel.switchTab(NavigationTab.SETTINGS) },
                onOpenCompetitors = { viewModel.switchTab(NavigationTab.COMPETITORS) },
                onOpenPremium = { viewModel.switchTab(NavigationTab.PREMIUM) }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("main_navigation_bar")
            ) {
                NavigationBarItem(
                    selected = uiState.currentTab == NavigationTab.DASHBOARD,
                    onClick = { viewModel.switchTab(NavigationTab.DASHBOARD) },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = stringResource(R.string.nav_overview)) },
                    label = { Text(stringResource(R.string.nav_overview), fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == NavigationTab.RESEARCH,
                    onClick = { viewModel.switchTab(NavigationTab.RESEARCH) },
                    icon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.nav_research)) },
                    label = { Text(stringResource(R.string.nav_research), fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_research")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == NavigationTab.EVIDENCE,
                    onClick = { viewModel.switchTab(NavigationTab.EVIDENCE) },
                    icon = { Icon(Icons.Default.VerifiedUser, contentDescription = stringResource(R.string.nav_evidence)) },
                    label = { Text(stringResource(R.string.nav_evidence), fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_evidence")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == NavigationTab.MEMORY,
                    onClick = { viewModel.switchTab(NavigationTab.MEMORY) },
                    icon = { Icon(Icons.Default.Memory, contentDescription = stringResource(R.string.nav_memory)) },
                    label = { Text(stringResource(R.string.nav_memory), fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_memory")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == NavigationTab.MONITORING,
                    onClick = { viewModel.switchTab(NavigationTab.MONITORING) },
                    icon = { Icon(Icons.Default.Sensors, contentDescription = stringResource(R.string.nav_monitor)) },
                    label = { Text(stringResource(R.string.nav_monitor), fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_monitoring")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == NavigationTab.DECISIONS,
                    onClick = { viewModel.switchTab(NavigationTab.DECISIONS) },
                    icon = { Icon(Icons.Default.Balance, contentDescription = stringResource(R.string.nav_decisions)) },
                    label = { Text(stringResource(R.string.nav_decisions), fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_decisions")
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState.currentTab) {
                NavigationTab.DASHBOARD -> DashboardScreen(
                    activeProject = activeProject,
                    reports = allReports,
                    memories = allMemories,
                    claims = allClaims,
                    monitoring = allMonitoring,
                    decisions = allDecisions,
                    audits = allAudits,
                    monitoringTopics = allMonitoringTopics,
                    changes = allChanges,
                    unreadAlertsCount = unreadNotificationsCount,
                    onNavigateTab = { viewModel.switchTab(it) },
                    onSelectReport = { viewModel.selectReport(it) },
                    onQuickSearch = { viewModel.startResearch(it) }
                )
                NavigationTab.RESEARCH -> ResearchScreen(
                    currentReport = uiState.selectedReport,
                    allReports = allReports,
                    claims = allClaims,
                    sources = allSources,
                    isResearching = uiState.isResearching,
                    researchProgressMessage = uiState.researchProgressMessage,
                    pipelineProgress = uiState.pipelineProgress,
                    onStartResearch = { viewModel.startResearch(it) },
                    onSelectReport = { viewModel.selectReport(it) },
                    onSelectClaim = { viewModel.selectClaim(it) },
                    onRequestSafeAction = { lvl, type, desc, payload ->
                        viewModel.requestSafeAction(lvl, type, desc, payload)
                    },
                    onMonitorReport = { report ->
                        prefillTopicTitle = report.query
                        prefillTopicReason = "Surveillance triggered from research: ${report.executiveSummary.take(120)}"
                        prefillTopicDecisionId = ""
                        viewModel.switchTab(NavigationTab.MONITORING)
                    },
                    onExportPdf = { reportId ->
                        viewModel.exportReportToPdf(context, reportId)
                    }
                )
                NavigationTab.PROJECTS -> ProjectsScreen(
                    activeProjectId = activeProject?.id,
                    projects = activeProjects,
                    onSelectProject = { viewModel.selectProject(it) },
                    onCreateProject = { name, desc, ind, goal ->
                        viewModel.createProject(name, desc, ind, goal)
                    }
                )
                NavigationTab.MEMORY -> MemoryScreen(
                    memories = allMemories,
                    pendingCandidates = uiState.pendingMemoryCandidates,
                    searchQuery = uiState.memorySearchQuery,
                    selectedFilterTab = uiState.memoryFilterTab,
                    activeProjectName = activeProject?.name ?: "Active Project",
                    onSearchQueryChange = { viewModel.setMemorySearchQuery(it) },
                    onFilterTabChange = { viewModel.setMemoryFilterTab(it) },
                    onConfirmCandidate = { viewModel.confirmMemoryCandidate(it) },
                    onDismissCandidate = { viewModel.dismissMemoryCandidate(it.id) },
                    onAddMemory = { content, type, imp, conf, tags ->
                        viewModel.addMemory(content, type, imp, conf, tags)
                    },
                    onUpdateMemory = { viewModel.updateMemory(it) },
                    onMarkOutdated = { viewModel.markMemoryOutdated(it) },
                    onToggleInvalidate = { viewModel.toggleMemoryInvalidated(it) },
                    onDeleteMemory = { viewModel.deleteMemory(it) },
                    onClearProjectMemories = {
                        activeProject?.let { viewModel.clearProjectMemories(it.id) }
                    },
                    onClearAllPersonalMemories = { viewModel.clearAllUserMemories() },
                    onTestDetectCandidate = { viewModel.detectCandidatesFromText(it) },
                    onMonitorMemory = { mem ->
                        prefillTopicTitle = mem.content.take(80)
                        prefillTopicReason = "Surveillance to watch memory assumption validity"
                        prefillTopicDecisionId = ""
                        viewModel.switchTab(NavigationTab.MONITORING)
                    }
                )
                NavigationTab.EVIDENCE -> EvidenceScreen(
                    claims = allClaims,
                    sources = allSources,
                    onSelectClaim = { viewModel.selectClaim(it) }
                )
                NavigationTab.MONITORING -> MonitoringScreen(
                    topics = allMonitoringTopics,
                    changes = allChanges,
                    notifications = allNotifications,
                    unreadAlertsCount = unreadNotificationsCount,
                    claims = allClaims,
                    decisions = allDecisions,
                    isCheckRunning = uiState.isMonitoringCheckRunning,
                    onTriggerCheck = { topic, simContradiction ->
                        viewModel.triggerSurveillanceCheck(topic, simContradiction)
                    },
                    onTogglePause = { viewModel.toggleTopicPause(it) },
                    onPauseAll = { viewModel.pauseAllMonitoring() },
                    onResumeAll = { viewModel.resumeAllMonitoring() },
                    onDeleteTopic = { viewModel.deleteMonitoringTopic(it) },
                    onCreateTopic = { top, desc, reas, prio, freq, kw, decId ->
                        viewModel.createMonitoringTopic(top, desc, reas, prio, freq, kw, decId)
                        prefillTopicTitle = ""
                        prefillTopicReason = ""
                        prefillTopicDecisionId = ""
                    },
                    onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                    onNotificationActionTaken = { viewModel.markNotificationActionTaken(it) },
                    onDeleteNotification = { viewModel.deleteNotification(it) },
                    onClearAllNotifications = { viewModel.clearAllNotifications() },
                    onOpenIntelligenceReport = { viewModel.openIntelligenceReport() },
                    prefillTitle = prefillTopicTitle,
                    prefillReason = prefillTopicReason,
                    prefillDecisionId = prefillTopicDecisionId
                )
                NavigationTab.DECISIONS -> DecisionsScreen(
                    decisions = allDecisions,
                    onCreateDecision = { title, q, opt, rec, ass, unc ->
                        viewModel.createDecision(title, q, opt, rec, ass, unc)
                    },
                    onUpdateStatus = { id, status ->
                        viewModel.updateDecisionStatus(id, status)
                    },
                    onMonitorDecision = { dec ->
                        prefillTopicTitle = dec.title
                        prefillTopicReason = "Autonomous surveillance on assumptions: ${dec.assumptions}"
                        prefillTopicDecisionId = dec.id
                        viewModel.switchTab(NavigationTab.MONITORING)
                    }
                )
                NavigationTab.SETTINGS -> SettingsScreen(
                    profile = userProfile,
                    onUpdateProfile = { viewModel.updateUserProfile(it) },
                    onClearMemories = {
                        activeProject?.let { viewModel.clearProjectMemories(it.id) }
                    },
                    isAdmin = isAdmin,
                    onOpenAdmin = { viewModel.switchTab(NavigationTab.ADMIN) }
                )
                NavigationTab.ADMIN -> AdminPaymentScreen(
                    isAdmin = isAdmin,
                    onBack = { viewModel.switchTab(NavigationTab.SETTINGS) },
                    onShowMessage = { msg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = msg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                )
                NavigationTab.COMPETITORS -> CompetitorTrackerScreen(
                    topics = allMonitoringTopics,
                    changes = allChanges,
                    notifications = allNotifications,
                    onTrackCompetitor = { companyName, websiteUrl, industry, threatLevel, frequency ->
                        val priority = when (threatLevel.uppercase()) {
                            "CRITICAL" -> "critical"
                            "HIGH" -> "high"
                            "LOW" -> "low"
                            else -> "normal"
                        }
                        viewModel.createMonitoringTopic(
                            topic = "Competitor: $companyName",
                            description = "Competitor surveillance in $industry sector" +
                                (websiteUrl?.let { " ($it)" } ?: ""),
                            reason = "Competitive threat monitoring ($threatLevel threat level)",
                            priority = priority,
                            frequency = frequency,
                            keywords = "$companyName, $industry, competitor, pricing, product launch",
                            relatedDecisionId = "",
                            category = "COMPETITOR",
                            competitorWebsite = websiteUrl,
                            threatLevel = threatLevel,
                            industry = industry
                        )
                    },
                    onViewChangesInMonitoring = {
                        viewModel.switchTab(NavigationTab.MONITORING)
                    },
                    onBack = {
                        viewModel.switchTab(NavigationTab.DASHBOARD)
                    }
                )
                NavigationTab.PREMIUM -> PremiumScreen(
                    onBack = {
                        viewModel.switchTab(NavigationTab.DASHBOARD)
                    },
                    onContactToPay = { method ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.premium_contact),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MyApplicationTheme { Greeting("Android") }
}

