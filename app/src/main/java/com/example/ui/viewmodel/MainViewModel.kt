package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.memory.MemoryCandidate
import com.example.ai.monitoring.*
import com.example.ai.research.PipelineProgressState
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.repository.AppRepository
import com.example.services.AnalyticsTracker
import com.example.services.LlmService
import com.example.services.PremiumManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class NavigationTab(val label: String) {
    DASHBOARD("Dashboard"),
    RESEARCH("Research"),
    PROJECTS("Projects"),
    MEMORY("Memory"),
    EVIDENCE("Evidence"),
    MONITORING("Monitoring"),
    DECISIONS("Decisions"),
    SETTINGS("Settings"),
    COMPETITORS("Competitors"),
    PREMIUM("Premium"),
    ADMIN("Admin")
}

data class MainUiState(
    val currentTab: NavigationTab = NavigationTab.DASHBOARD,
    val selectedProjectId: String? = null,
    val isResearching: Boolean = false,
    val researchProgressMessage: String = "",
    val pipelineProgress: PipelineProgressState? = null,
    val selectedReport: ResearchReportEntity? = null,
    val selectedClaim: ClaimEntity? = null,
    val pendingSafeAction: ActionAuditEntity? = null,
    val toastMessage: String? = null,
    val memorySearchQuery: String = "",
    val memoryFilterTab: String = "ALL", // ALL, PREFERENCE, PROJECT, DECISION, EPISODIC, OUTDATED
    val pendingMemoryCandidates: List<MemoryCandidate> = emptyList(),
    val selectedMemoryForDetail: MemoryEntity? = null,
    val editingMemory: MemoryEntity? = null,
    // Phase 4 Persistent Monitoring UI State
    val selectedMonitoringTopic: MonitoringTopicEntity? = null,
    val isMonitoringCheckRunning: Boolean = false,
    val showCreateTopicDialog: Boolean = false,
    val createTopicPrefillTitle: String = "",
    val createTopicPrefillReason: String = "",
    val createTopicPrefillDecisionId: String = "",
    val showIntelligenceReportDialog: Boolean = false,
    val showNotificationCenterDialog: Boolean = false,
    val selectedChangeForDetail: ChangeEntity? = null,
    val intelligenceReport: IntelligenceReportData? = null,
    val monitoringFilterTab: String = "ALL" // ALL, ACTIVE, PAUSED, ALERTS
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = AppRepository(db)
        viewModelScope.launch {
            try {
                repository.seedInitialDataIfEmpty()
            } catch (t: Throwable) {
                android.util.Log.e("MainViewModel", "Failed to seed initial data", t)
            }
        }
    }

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val userProfile: StateFlow<UserProfileEntity?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeProjects: StateFlow<List<ProjectEntity>> = repository.activeProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReports: StateFlow<List<ResearchReportEntity>> = repository.allReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allClaims: StateFlow<List<ClaimEntity>> = repository.allClaims
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSources: StateFlow<List<SourceEntity>> = repository.allSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMemories: StateFlow<List<MemoryEntity>> = repository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDecisions: StateFlow<List<DecisionEntity>> = repository.allDecisions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMonitoring: StateFlow<List<MonitoringItemEntity>> = repository.allMonitoring
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAudits: StateFlow<List<ActionAuditEntity>> = repository.allAudits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMonitoringTopics: StateFlow<List<MonitoringTopicEntity>> = repository.allMonitoringTopics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMonitoringRuns: StateFlow<List<MonitoringRunEntity>> = repository.allMonitoringRuns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChanges: StateFlow<List<ChangeEntity>> = repository.allChanges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<InAppNotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = repository.unreadNotificationsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        // Auto-select first project once loaded if none is selected
        viewModelScope.launch {
            activeProjects.collect { projects ->
                if (_uiState.value.selectedProjectId == null && projects.isNotEmpty()) {
                    _uiState.update { it.copy(selectedProjectId = projects.first().id) }
                }
            }
        }
    }

    fun switchTab(tab: NavigationTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectProject(projectId: String) {
        _uiState.update { it.copy(selectedProjectId = projectId) }
    }

    fun selectReport(report: ResearchReportEntity?) {
        _uiState.update { it.copy(selectedReport = report) }
    }

    fun selectClaim(claim: ClaimEntity?) {
        _uiState.update { it.copy(selectedClaim = claim) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    suspend fun generateLlmResponse(prompt: String): String {
        return LlmService.callLlm(prompt)
    }

    fun createProject(name: String, description: String, industry: String, targetGoal: String) {
        viewModelScope.launch {
            val newProj = repository.createProject(name, description, industry, targetGoal)
            _uiState.update {
                it.copy(
                    selectedProjectId = newProj.id,
                    toastMessage = "Workspace '${newProj.name}' established."
                )
            }
        }
    }

    fun startResearch(query: String) {
        // Check premium / daily limit
        if (!PremiumManager.canRunResearch(getApplication())) {
            _uiState.update { 
                it.copy(
                    toastMessage = "Daily free limit reached. Upgrade to Premium for unlimited research."
                )
            }
            return
        }

        // ─── Intent Check (greeting, meta, smalltalk, followup হ্যান্ডেল) ───
        val intentResult = com.example.services.IntentClassifier.classify(query)
        when (intentResult.intent) {
            com.example.services.IntentType.GREETING,
            com.example.services.IntentType.META,
            com.example.services.IntentType.SMALLTALK,
            com.example.services.IntentType.FOLLOWUP -> {
                _uiState.update { it.copy(toastMessage = com.example.services.GreetingResponses.replyFor(intentResult.intent, getApplication<Application>())) }
                return
            }
            else -> { /* স্বাভাবিক রিসার্চ চলবে */ }
        }
        // ─── End Intent Check ───

        val currentProjectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id
        if (currentProjectId == null) {
            _uiState.update { it.copy(toastMessage = "Please select or create a project first.") }
            return
        }

        PremiumManager.incrementResearchCount(getApplication())
        AnalyticsTracker.logResearchStarted(query)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResearching = true,
                    researchProgressMessage = "Initializing research orchestrator...",
                    pipelineProgress = null,
                    currentTab = NavigationTab.RESEARCH
                )
            }
            try {
                val report = repository.executeResearchPipeline(
                    projectId = currentProjectId,
                    query = query,
                    onStatusUpdate = { msg ->
                        _uiState.update { it.copy(researchProgressMessage = msg) }
                    },
                    onProgressUpdate = { progress ->
                        _uiState.update {
                            it.copy(
                                pipelineProgress = progress,
                                researchProgressMessage = progress.stageMessage
                            )
                        }
                    }
                )
                AnalyticsTracker.logResearchCompleted()
                _uiState.update {
                    it.copy(
                        isResearching = false,
                        selectedReport = report,
                        toastMessage = "Research completed. Evidence extracted & synthesized."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isResearching = false,
                        toastMessage = "Research error: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun setMemorySearchQuery(query: String) {
        _uiState.update { it.copy(memorySearchQuery = query) }
    }

    fun setMemoryFilterTab(tab: String) {
        _uiState.update { it.copy(memoryFilterTab = tab) }
    }

    fun selectMemoryForDetail(memory: MemoryEntity?) {
        _uiState.update { it.copy(selectedMemoryForDetail = memory) }
    }

    fun setEditingMemory(memory: MemoryEntity?) {
        _uiState.update { it.copy(editingMemory = memory) }
    }

    fun detectCandidatesFromText(text: String) {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: "global"
        viewModelScope.launch {
            val candidates = repository.detectMemoryCandidates(
                input = text,
                projectId = projectId,
                sourceType = "conversation"
            )
            if (candidates.isNotEmpty()) {
                _uiState.update { current ->
                    val existingIds = current.pendingMemoryCandidates.map { it.id }.toSet()
                    val newOnes = candidates.filter { it.id !in existingIds }
                    current.copy(pendingMemoryCandidates = current.pendingMemoryCandidates + newOnes)
                }
            }
        }
    }

    fun confirmMemoryCandidate(candidate: MemoryCandidate) {
        viewModelScope.launch {
            repository.saveMemoryCandidate(candidate)
            _uiState.update { current ->
                current.copy(
                    pendingMemoryCandidates = current.pendingMemoryCandidates.filter { it.id != candidate.id },
                    toastMessage = "Memory saved to persistent storage."
                )
            }
        }
    }

    fun dismissMemoryCandidate(candidateId: String) {
        _uiState.update { current ->
            current.copy(
                pendingMemoryCandidates = current.pendingMemoryCandidates.filter { it.id != candidateId },
                toastMessage = "Candidate discarded."
            )
        }
    }

    fun addMemory(
        content: String,
        type: String = "SEMANTIC",
        importance: Float = 0.85f,
        confidence: Float = 0.90f,
        tags: String = ""
    ) {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            repository.addMemory(
                projectId = projectId,
                type = type,
                content = content,
                importance = importance,
                confidence = confidence,
                sourceType = "conversation",
                sourceContext = "Direct user codification",
                tags = tags
            )
            _uiState.update { it.copy(toastMessage = "Persistent memory codified.") }
        }
    }

    fun updateMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.updateMemory(memory)
            _uiState.update { it.copy(editingMemory = null, toastMessage = "Memory updated.") }
        }
    }

    fun markMemoryOutdated(memoryId: String) {
        viewModelScope.launch {
            repository.markMemoryOutdated(memoryId)
            _uiState.update { it.copy(toastMessage = "Memory marked as outdated.") }
        }
    }

    fun toggleMemoryInvalidated(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.invalidateMemory(memory.id, !memory.isInvalidated)
            _uiState.update {
                it.copy(toastMessage = if (!memory.isInvalidated) "Memory invalidated." else "Memory restored.")
            }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
            _uiState.update { it.copy(selectedMemoryForDetail = null, toastMessage = "Memory permanently deleted.") }
        }
    }

    fun clearProjectMemories(projectId: String) {
        viewModelScope.launch {
            repository.clearProjectMemories(projectId)
            _uiState.update { it.copy(toastMessage = "All project memories cleared.") }
        }
    }

    fun clearAllUserMemories() {
        viewModelScope.launch {
            repository.clearUserMemories("default_user")
            _uiState.update { it.copy(toastMessage = "All personal memories purged.") }
        }
    }

    fun createDecision(
        title: String,
        question: String,
        optionsSummary: String,
        recommendation: String,
        assumptions: String,
        uncertainties: String
    ) {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            repository.createDecision(
                projectId, title, question, optionsSummary, recommendation, assumptions, uncertainties
            )
            _uiState.update { it.copy(toastMessage = "Decision registered with evidence basis.") }
        }
    }

    fun updateDecisionStatus(decisionId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateDecisionStatus(decisionId, newStatus)
            _uiState.update { it.copy(toastMessage = "Decision status updated to $newStatus.") }
        }
    }

    fun addMonitoringItem(topic: String, strategy: String, frequency: String, importance: String) {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            repository.addMonitoringItem(projectId, topic, strategy, frequency, importance)
            _uiState.update { it.copy(toastMessage = "Continuous topic monitoring initiated.") }
        }
    }

    fun triggerMonitoringCheck(item: MonitoringItemEntity) {
        viewModelScope.launch {
            repository.triggerMonitoringCheck(item)
            _uiState.update { it.copy(toastMessage = "Monitoring scan completed for '${item.topic}'.") }
        }
    }

    // Phase 4 Persistent Monitoring Engine Handlers
    fun selectMonitoringTopic(topic: MonitoringTopicEntity?) {
        _uiState.update { it.copy(selectedMonitoringTopic = topic) }
    }

    fun setMonitoringFilterTab(tab: String) {
        _uiState.update { it.copy(monitoringFilterTab = tab) }
    }

    fun openCreateTopicDialog(prefillTitle: String = "", prefillReason: String = "", prefillDecisionId: String = "") {
        _uiState.update {
            it.copy(
                showCreateTopicDialog = true,
                createTopicPrefillTitle = prefillTitle,
                createTopicPrefillReason = prefillReason,
                createTopicPrefillDecisionId = prefillDecisionId
            )
        }
    }

    fun closeCreateTopicDialog() {
        _uiState.update {
            it.copy(
                showCreateTopicDialog = false,
                createTopicPrefillTitle = "",
                createTopicPrefillReason = "",
                createTopicPrefillDecisionId = ""
            )
        }
    }

    fun createMonitoringTopic(
        topic: String,
        description: String,
        reason: String,
        priority: String,
        frequency: String,
        keywords: String,
        relatedDecisionId: String,
        category: String = "MARKET",
        competitorWebsite: String? = null,
        threatLevel: String? = null,
        industry: String? = null
    ) {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            repository.createMonitoringTopic(
                projectId = projectId,
                topic = topic,
                description = description,
                reason = reason,
                priority = priority,
                frequency = frequency,
                keywords = keywords,
                sourcesToWatch = competitorWebsite ?: "",
                relatedDecisionIds = relatedDecisionId,
                category = category,
                competitorWebsite = competitorWebsite,
                threatLevel = threatLevel,
                industry = industry
            )
            closeCreateTopicDialog()
            _uiState.update { it.copy(toastMessage = "Surveillance initiated on '$topic'.") }
        }
    }

    fun toggleTopicPause(topic: MonitoringTopicEntity) {
        viewModelScope.launch {
            if (topic.status == "active") {
                repository.pauseTopic(topic.id)
                _uiState.update { it.copy(toastMessage = "Surveillance suspended for '${topic.topic}'.") }
            } else {
                repository.resumeTopic(topic.id)
                _uiState.update { it.copy(toastMessage = "Surveillance resumed for '${topic.topic}'.") }
            }
        }
    }

    fun pauseAllMonitoring() {
        viewModelScope.launch {
            repository.pauseAllMonitoring()
            _uiState.update { it.copy(toastMessage = "All active surveillance topics suspended.") }
        }
    }

    fun resumeAllMonitoring() {
        viewModelScope.launch {
            repository.resumeAllMonitoring()
            _uiState.update { it.copy(toastMessage = "All surveillance topics resumed.") }
        }
    }

    fun deleteMonitoringTopic(topicId: String) {
        viewModelScope.launch {
            repository.deleteMonitoringTopic(topicId)
            if (_uiState.value.selectedMonitoringTopic?.id == topicId) {
                _uiState.update { it.copy(selectedMonitoringTopic = null) }
            }
            _uiState.update { it.copy(toastMessage = "Surveillance topic and history pruned.") }
        }
    }

    fun triggerSurveillanceCheck(topic: MonitoringTopicEntity, simulateContradiction: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMonitoringCheckRunning = true) }
            val simulatedEvidence = if (simulateContradiction) {
                listOf(
                    EvaluatedEvidence(
                        url = "https://asian-development-bank.org/reports/update-2026",
                        title = "ADB Bangladesh EdTech Sector Reassessment 2026",
                        domain = "asian-development-bank.org",
                        extractedFinding = "Due to curriculum redesign, total addressable digital tutoring market contracted down to $140M, and private apps face new mandatory state licensing ban.",
                        credibility = 0.95f,
                        isContradictory = true
                    )
                )
            } else emptyList()

            val result = repository.runMonitoringCheck(topic, simulatedEvidence)
            _uiState.update {
                it.copy(
                    isMonitoringCheckRunning = false,
                    selectedMonitoringTopic = result.updatedTopic,
                    toastMessage = if (result.generatedAlerts.isNotEmpty()) {
                        "⚠️ High-impact drift detected! Dispatched ${result.generatedAlerts.size} smart alert(s)."
                    } else {
                        "Surveillance scan complete. Silence maintained (zero drift)."
                    }
                )
            }
        }
    }

    fun selectChangeDetail(change: ChangeEntity?) {
        _uiState.update { it.copy(selectedChangeForDetail = change) }
    }

    fun openNotificationCenter() {
        _uiState.update { it.copy(showNotificationCenterDialog = true) }
    }

    fun closeNotificationCenter() {
        _uiState.update { it.copy(showNotificationCenterDialog = false) }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markNotificationActionTaken(id: String) {
        viewModelScope.launch {
            repository.markNotificationActionTaken(id)
            _uiState.update { it.copy(toastMessage = "Action recorded for alert.") }
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
            _uiState.update { it.copy(toastMessage = "All notifications cleared.") }
        }
    }

    fun markChangeRead(id: String) {
        viewModelScope.launch {
            repository.markChangeRead(id)
        }
    }

    fun openIntelligenceReport() {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            val report = repository.generateIntelligenceReport(projectId)
            _uiState.update {
                it.copy(
                    intelligenceReport = report,
                    showIntelligenceReportDialog = true
                )
            }
        }
    }

    fun closeIntelligenceReport() {
        _uiState.update { it.copy(showIntelligenceReportDialog = false) }
    }

    // Quick Action shortcuts from Report, Decision, and Memory
    fun createMonitoringTopicFromReport(report: ResearchReportEntity) {
        openCreateTopicDialog(
            prefillTitle = "Surveillance: ${report.query.take(60)}",
            prefillReason = "Monitor ongoing regulatory, competitor, and market sizing developments from this research briefing."
        )
        switchTab(NavigationTab.MONITORING)
    }

    fun createMonitoringTopicFromDecision(decision: DecisionEntity) {
        openCreateTopicDialog(
            prefillTitle = "Assumptions for '${decision.title.take(45)}'",
            prefillReason = "Continuous watch on core premise: ${decision.assumptions.take(90)}",
            prefillDecisionId = decision.id
        )
        switchTab(NavigationTab.MONITORING)
    }

    fun createMonitoringTopicFromMemory(memory: MemoryEntity) {
        openCreateTopicDialog(
            prefillTitle = "Watch thesis: ${memory.content.take(50)}",
            prefillReason = "Detect emerging signals confirming or invalidating this persistent memory."
        )
        switchTab(NavigationTab.MONITORING)
    }

    fun requestSafeAction(level: Int, type: String, description: String, payloadPreview: String) {
        val projectId = _uiState.value.selectedProjectId ?: activeProjects.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            val audit = repository.prepareAction(projectId, level, type, description, payloadPreview)
            if (level == 2) {
                // High impact: prompt user confirmation modal
                _uiState.update { it.copy(pendingSafeAction = audit) }
            } else {
                _uiState.update { it.copy(toastMessage = "Action prepared (Level $level).") }
            }
        }
    }

    fun confirmSafeAction(approved: Boolean) {
        val pending = _uiState.value.pendingSafeAction ?: return
        viewModelScope.launch {
            repository.executeSafeAction(pending.id, approved)
            _uiState.update {
                it.copy(
                    pendingSafeAction = null,
                    toastMessage = if (approved) "Level 2 action approved and executed with audit record." else "Level 2 action rejected."
                )
            }
        }
    }

    fun dismissSafeActionDialog() {
        _uiState.update { it.copy(pendingSafeAction = null) }
    }

    fun updateUserProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
            _uiState.update { it.copy(toastMessage = "Profile and research preferences updated.") }
        }
    }

    fun exportReportToPdf(context: android.content.Context, reportId: String) {
        viewModelScope.launch {
            val report = allReports.value.firstOrNull { it.id == reportId }
                ?: _uiState.value.selectedReport?.takeIf { it.id == reportId }
            if (report == null) {
                _uiState.update {
                    it.copy(toastMessage = context.getString(com.example.R.string.pdf_failed))
                }
                return@launch
            }

            val reportSources = allSources.value
                .filter { it.reportId == report.id }
                .ifEmpty { allSources.value.take(5) }
                .map { "${it.title} (${it.url})" }

            val contentBuilder = StringBuilder().apply {
                if (report.executiveSummary.isNotBlank()) {
                    appendLine("Executive Summary:")
                    appendLine(report.executiveSummary)
                    appendLine()
                }
                if (report.keyFindings.isNotBlank()) {
                    appendLine("Key Findings:")
                    appendLine(report.keyFindings)
                    appendLine()
                }
                if (report.conflictingInfo.isNotBlank()) {
                    appendLine("Conflicting Perspectives:")
                    appendLine(report.conflictingInfo)
                    appendLine()
                }
                if (report.uncertainties.isNotBlank()) {
                    appendLine("Critical Uncertainties:")
                    appendLine(report.uncertainties)
                    appendLine()
                }
                if (report.recommendations.isNotBlank()) {
                    appendLine("Strategic Recommendations:")
                    appendLine(report.recommendations)
                }
            }.toString()

            val pdfFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.services.PdfExporter.exportResearchToPdf(
                    context = context,
                    reportTitle = report.query,
                    reportContent = contentBuilder,
                    sources = reportSources
                )
            }

            if (pdfFile != null && pdfFile.exists()) {
                _uiState.update {
                    it.copy(toastMessage = context.getString(com.example.R.string.pdf_saved))
                }
                try {
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        pdfFile
                    )
                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        putExtra(android.content.Intent.EXTRA_SUBJECT, report.query)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooserIntent = android.content.Intent.createChooser(
                        shareIntent,
                        context.getString(com.example.R.string.share_pdf)
                    ).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooserIntent)
                } catch (_: Exception) {
                }
            } else {
                _uiState.update {
                    it.copy(toastMessage = context.getString(com.example.R.string.pdf_failed))
                }
            }
        }
    }
}
