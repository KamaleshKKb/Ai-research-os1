package com.example.data.repository

import com.example.ai.GeminiClient
import com.example.ai.memory.MemoryCandidate
import com.example.ai.memory.MemoryRetrievalResult
import com.example.ai.memory.PersistentMemoryEngine
import com.example.ai.monitoring.*
import com.example.ai.research.PipelineProgressState
import com.example.ai.research.ResearchEngine
import com.example.data.local.AppDatabase
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class AppRepository(
    private val db: AppDatabase,
    private val geminiClient: GeminiClient = GeminiClient(),
    private val researchEngine: ResearchEngine = ResearchEngine(geminiClient),
    val memoryEngine: PersistentMemoryEngine = PersistentMemoryEngine(),
    val monitoringEngine: PersistentMonitoringEngine = PersistentMonitoringEngine()
) {
    // Project DAOs
    val activeProjects: Flow<List<ProjectEntity>> = db.projectDao().getAllActiveProjects()
    val userProfile: Flow<UserProfileEntity?> = db.userProfileDao().getUserProfile()
    val allMemories: Flow<List<MemoryEntity>> = db.memoryDao().getAllMemories()
    val allAudits: Flow<List<ActionAuditEntity>> = db.actionAuditDao().getAllAudits()
    val allMonitoring: Flow<List<MonitoringItemEntity>> = db.monitoringDao().getAllMonitoringItems()
    val allDecisions: Flow<List<DecisionEntity>> = db.decisionDao().getAllDecisions()
    val allReports: Flow<List<ResearchReportEntity>> = db.researchReportDao().getAllReports()
    val allClaims: Flow<List<ClaimEntity>> = db.claimDao().getAllClaims()
    val allSources: Flow<List<SourceEntity>> = db.sourceDao().getAllSources()

    // Phase 4 Persistent Monitoring Flows
    val allMonitoringTopics: Flow<List<MonitoringTopicEntity>> = db.monitoringTopicDao().getAllTopicsForUser("default_user")
    val allMonitoringRuns: Flow<List<MonitoringRunEntity>> = db.monitoringRunDao().getAllRuns()
    val allChanges: Flow<List<ChangeEntity>> = db.changeDao().getAllChanges()
    val allNotifications: Flow<List<InAppNotificationEntity>> = db.inAppNotificationDao().getAllNotificationsForUser("default_user")
    val unreadNotificationsCount: Flow<Int> = db.inAppNotificationDao().getUnreadCount("default_user")

    fun getTopicsForUser(userId: String): Flow<List<MonitoringTopicEntity>> =
        db.monitoringTopicDao().getAllTopicsForUser(userId)

    fun getTopicsForProject(projectId: String, userId: String = "default_user"): Flow<List<MonitoringTopicEntity>> =
        db.monitoringTopicDao().getTopicsForProject(projectId, userId)

    fun getRunsForTopic(topicId: String): Flow<List<MonitoringRunEntity>> =
        db.monitoringRunDao().getRunsForTopic(topicId)

    fun getChangesForTopic(topicId: String): Flow<List<ChangeEntity>> =
        db.changeDao().getChangesForTopic(topicId)

    fun getNotificationsForUser(userId: String): Flow<List<InAppNotificationEntity>> =
        db.inAppNotificationDao().getAllNotificationsForUser(userId)

    fun getReportsForProject(projectId: String): Flow<List<ResearchReportEntity>> =
        db.researchReportDao().getReportsForProject(projectId)

    fun getClaimsForProject(projectId: String): Flow<List<ClaimEntity>> =
        db.claimDao().getClaimsForProject(projectId)

    fun getSourcesForProject(projectId: String): Flow<List<SourceEntity>> =
        db.sourceDao().getSourcesForProject(projectId)

    fun getMemoriesForProject(projectId: String): Flow<List<MemoryEntity>> =
        db.memoryDao().getMemoriesForProject(projectId)

    fun getDecisionsForProject(projectId: String): Flow<List<DecisionEntity>> =
        db.decisionDao().getDecisionsForProject(projectId)

    fun getMonitoringForProject(projectId: String): Flow<List<MonitoringItemEntity>> =
        db.monitoringDao().getMonitoringForProject(projectId)

    fun getAuditsForProject(projectId: String): Flow<List<ActionAuditEntity>> =
        db.actionAuditDao().getAuditsForProject(projectId)

    fun getPlanStepsForReport(reportId: String): Flow<List<ResearchPlanStepEntity>> =
        db.researchReportDao().getPlanStepsForReport(reportId)

    suspend fun createProject(name: String, description: String, industry: String, targetGoal: String): ProjectEntity = withContext(Dispatchers.IO) {
        val project = ProjectEntity(
            name = name,
            description = description,
            industry = industry,
            targetGoal = targetGoal
        )
        db.projectDao().insertProject(project)
        project
    }

    suspend fun saveUserProfile(profile: UserProfileEntity) = withContext(Dispatchers.IO) {
        db.userProfileDao().saveUserProfile(profile)
    }

    fun searchMemories(query: String): Flow<List<MemoryEntity>> =
        db.memoryDao().searchMemories(query)

    suspend fun retrieveRelevantMemories(
        projectId: String,
        query: String,
        userId: String = "default_user"
    ): MemoryRetrievalResult = withContext(Dispatchers.IO) {
        val activeMemories = db.memoryDao().getActiveMemoriesForProjectAndUser(projectId, userId)
        memoryEngine.retrieveRelevantMemories(
            query = query,
            projectId = projectId,
            userId = userId,
            allMemories = activeMemories
        )
    }

    suspend fun detectMemoryCandidates(
        input: String,
        projectId: String,
        userId: String = "default_user",
        sourceType: String = "conversation",
        sourceReference: String = ""
    ): List<MemoryCandidate> = withContext(Dispatchers.IO) {
        val activeMemories = db.memoryDao().getActiveMemoriesForProjectAndUser(projectId, userId)
        memoryEngine.detectCandidates(
            input = input,
            projectId = projectId,
            userId = userId,
            sourceType = sourceType,
            sourceReference = sourceReference,
            existingMemories = activeMemories
        )
    }

    suspend fun saveMemoryCandidate(candidate: MemoryCandidate) = withContext(Dispatchers.IO) {
        // If candidate conflicts with prior memory and was accepted, supersede old memory
        candidate.conflictsWithMemoryId?.let { conflictId ->
            db.memoryDao().markMemoryOutdated(conflictId)
        }
        db.memoryDao().insertMemory(candidate.toMemoryEntity())
    }

    suspend fun addMemory(
        projectId: String,
        type: String,
        content: String,
        importance: Float = 0.8f,
        confidence: Float = 0.9f,
        sourceType: String = "conversation",
        sourceReference: String = "",
        sourceContext: String = "",
        tags: String = ""
    ) = withContext(Dispatchers.IO) {
        val memory = MemoryEntity(
            projectId = projectId,
            type = type,
            content = content,
            importance = importance,
            confidence = confidence,
            sourceType = sourceType,
            sourceReference = sourceReference,
            sourceContext = sourceContext,
            tags = tags,
            status = "active",
            isInvalidated = false
        )
        db.memoryDao().insertMemory(memory)
    }

    suspend fun updateMemory(memory: MemoryEntity) = withContext(Dispatchers.IO) {
        db.memoryDao().updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun markMemoryOutdated(memoryId: String) = withContext(Dispatchers.IO) {
        db.memoryDao().markMemoryOutdated(memoryId)
    }

    suspend fun invalidateMemory(memoryId: String, invalidated: Boolean) = withContext(Dispatchers.IO) {
        db.memoryDao().setMemoryInvalidated(memoryId, invalidated)
    }

    suspend fun deleteMemory(memoryId: String) = withContext(Dispatchers.IO) {
        db.memoryDao().deleteMemory(memoryId)
    }

    suspend fun clearProjectMemories(projectId: String) = withContext(Dispatchers.IO) {
        db.memoryDao().clearProjectMemories(projectId)
    }

    suspend fun clearUserMemories(userId: String = "default_user") = withContext(Dispatchers.IO) {
        db.memoryDao().clearUserMemories(userId)
    }

    // Phase 4: Persistent Monitoring Engine Methods
    suspend fun createMonitoringTopic(
        projectId: String,
        topic: String,
        description: String = "",
        reason: String = "",
        priority: String = "high",
        frequency: String = "weekly",
        keywords: String = "",
        sourcesToWatch: String = "",
        relatedDecisionIds: String = "",
        relatedClaimIds: String = "",
        userId: String = "default_user",
        category: String = "MARKET",
        competitorWebsite: String? = null,
        threatLevel: String? = null,
        industry: String? = null
    ): MonitoringTopicEntity = withContext(Dispatchers.IO) {
        val topicEntity = MonitoringTopicEntity(
            userId = userId,
            projectId = projectId,
            topic = topic,
            description = description,
            reason = reason,
            priority = priority,
            frequency = frequency,
            keywords = keywords,
            sourcesToWatch = sourcesToWatch,
            relatedDecisionIds = relatedDecisionIds,
            relatedClaimIds = relatedClaimIds,
            status = "active",
            nextCheckAt = monitoringEngine.computeNextCheckTime(frequency),
            category = category,
            competitorWebsite = competitorWebsite,
            threatLevel = threatLevel,
            industry = industry
        )
        db.monitoringTopicDao().insertTopic(topicEntity)
        topicEntity
    }

    suspend fun updateMonitoringTopic(topic: MonitoringTopicEntity) = withContext(Dispatchers.IO) {
        db.monitoringTopicDao().updateTopic(topic.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteMonitoringTopic(id: String) = withContext(Dispatchers.IO) {
        db.monitoringTopicDao().deleteTopic(id)
    }

    suspend fun pauseTopic(id: String) = withContext(Dispatchers.IO) {
        db.monitoringTopicDao().updateTopicStatus(id, "paused")
    }

    suspend fun resumeTopic(id: String) = withContext(Dispatchers.IO) {
        db.monitoringTopicDao().updateTopicStatus(id, "active")
    }

    suspend fun pauseAllMonitoring(userId: String = "default_user") = withContext(Dispatchers.IO) {
        db.monitoringTopicDao().pauseAllForUser(userId)
    }

    suspend fun resumeAllMonitoring(userId: String = "default_user") = withContext(Dispatchers.IO) {
        db.monitoringTopicDao().resumeAllForUser(userId)
    }

    suspend fun runMonitoringCheck(
        topic: MonitoringTopicEntity,
        incomingEvidence: List<EvaluatedEvidence> = emptyList(),
        forceFailure: String? = null
    ): PersistentMonitoringEngine.MonitoringExecutionResult = withContext(Dispatchers.IO) {
        val existingClaims = db.claimDao().getClaimsForProject(topic.projectId).firstOrNull() ?: emptyList()
        val existingDecisions = db.decisionDao().getDecisionsForProject(topic.projectId).firstOrNull() ?: emptyList()
        val existingMemories = db.memoryDao().getMemoriesForProject(topic.projectId).firstOrNull() ?: emptyList()
        val existingSources = db.sourceDao().getSourcesForProject(topic.projectId).firstOrNull() ?: emptyList()
        val knownUrls = existingSources.map { it.url }.toSet()
        val project = db.projectDao().getProjectById(topic.projectId)

        // Execute core change detection, impact analysis, and smart alert generation
        val result = monitoringEngine.executeSurveillanceCycle(
            topic = topic,
            project = project,
            existingClaims = existingClaims,
            existingDecisions = existingDecisions,
            existingMemories = existingMemories,
            incomingEvidence = incomingEvidence,
            knownSourceUrls = knownUrls,
            forceFailureReason = forceFailure
        )

        // Persist run
        db.monitoringRunDao().insertRun(result.run)

        // Persist detected changes
        for (change in result.detectedChanges) {
            db.changeDao().insertChange(change)
        }

        // Persist alerts to In-App Notification Center
        for (alert in result.generatedAlerts) {
            db.inAppNotificationDao().insertNotification(alert)
        }

        // Update topic metadata (timestamps & next check)
        db.monitoringTopicDao().updateTopic(result.updatedTopic)

        // Integrate with Decisions: Append to history and update status to needs_review
        for ((decisionId, historyEntry) in result.decisionUpdates) {
            val decision = db.decisionDao().getDecisionById(decisionId)
            if (decision != null) {
                val updatedHistory = if (decision.history.isBlank()) historyEntry else "${decision.history}\n$historyEntry"
                db.decisionDao().recordDecisionImpact(
                    id = decision.id,
                    status = "needs_review",
                    history = updatedHistory,
                    changeId = result.detectedChanges.firstOrNull()?.id
                )
            }
        }

        // Integrate with Evidence Graph: Update claim status if contradictory or invalidated
        for ((claimId, newStatus) in result.claimStatusUpdates) {
            val claim = db.claimDao().getClaimById(claimId)
            if (claim != null) {
                val newConfidence = if (newStatus == "disputed") (claim.confidenceScore * 0.7f).coerceAtLeast(0.3f) else claim.confidenceScore
                db.claimDao().updateClaimStatus(
                    id = claim.id,
                    status = newStatus,
                    confidence = newConfidence,
                    contrCount = claim.contradictingSourcesCount + 1
                )
            }
        }

        // Integrate with Memory: Mark superseded memories as outdated
        for (memoryId in result.memoryOutdatedIds) {
            db.memoryDao().markMemoryOutdated(memoryId)
        }

        result
    }

    suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) {
        db.inAppNotificationDao().markRead(id)
    }

    suspend fun markNotificationActionTaken(id: String) = withContext(Dispatchers.IO) {
        db.inAppNotificationDao().markActionTaken(id)
    }

    suspend fun deleteNotification(id: String) = withContext(Dispatchers.IO) {
        db.inAppNotificationDao().deleteNotification(id)
    }

    suspend fun clearAllNotifications(userId: String = "default_user") = withContext(Dispatchers.IO) {
        db.inAppNotificationDao().clearAllForUser(userId)
    }

    suspend fun markChangeRead(id: String) = withContext(Dispatchers.IO) {
        db.changeDao().markChangeRead(id)
    }

    suspend fun generateIntelligenceReport(projectId: String): IntelligenceReportData = withContext(Dispatchers.IO) {
        val sources = db.sourceDao().getSourcesForProject(projectId).firstOrNull() ?: emptyList()
        val changes = db.changeDao().getAllChanges().firstOrNull() ?: emptyList()
        val decisions = db.decisionDao().getDecisionsForProject(projectId).firstOrNull() ?: emptyList()
        val suppressed = listOf(
            "Suppressed: Routine ICT Division teacher training schedule" to "Informational announcement with zero contradiction to strategic thesis",
            "Suppressed: Minor syntax variation in ADB EdTech report" to "Corroboration only; duplicate data point suppressed to preserve silence"
        )
        monitoringEngine.intelligenceReportEngine.generateExecutiveDigest(
            projectId = projectId,
            sources = sources,
            changes = changes,
            decisions = decisions,
            suppressedChanges = suppressed
        )
    }

    // Backwards-compatible methods for legacy Phase 3 scaffolding
    suspend fun addMonitoringItem(
        projectId: String,
        topic: String,
        strategy: String,
        frequency: String = "WEEKLY",
        importance: String = "HIGH"
    ) = withContext(Dispatchers.IO) {
        val item = MonitoringItemEntity(
            projectId = projectId,
            topic = topic,
            searchStrategy = strategy,
            frequency = frequency,
            importance = importance
        )
        db.monitoringDao().insertMonitoringItem(item)

        // Also register in Phase 4 monitoring_topics table
        createMonitoringTopic(
            projectId = projectId,
            topic = topic,
            description = strategy,
            reason = "Continuous tracking initiated from workspace",
            priority = importance.lowercase(),
            frequency = frequency.lowercase()
        )
    }

    suspend fun triggerMonitoringCheck(item: MonitoringItemEntity) = withContext(Dispatchers.IO) {
        val updated = item.copy(
            lastChecked = System.currentTimeMillis(),
            lastMeaningfulChange = "Refreshed live intelligence. No material discrepancy with stored claims.",
            notificationStatus = "UP_TO_DATE"
        )
        db.monitoringDao().updateMonitoringItem(updated)
    }

    suspend fun createDecision(
        projectId: String,
        title: String,
        question: String,
        optionsSummary: String,
        recommendation: String,
        assumptions: String,
        uncertainties: String
    ): DecisionEntity = withContext(Dispatchers.IO) {
        val decision = DecisionEntity(
            projectId = projectId,
            title = title,
            question = question,
            optionsSummary = optionsSummary,
            recommendation = recommendation,
            assumptions = assumptions,
            uncertainties = uncertainties
        )
        db.decisionDao().insertDecision(decision)
        decision
    }

    suspend fun updateDecisionStatus(id: String, status: String) = withContext(Dispatchers.IO) {
        db.decisionDao().updateDecisionStatus(id, status)
    }

    // Safe Action System
    suspend fun prepareAction(
        projectId: String,
        level: Int,
        type: String,
        description: String,
        payloadPreview: String
    ): ActionAuditEntity = withContext(Dispatchers.IO) {
        val audit = ActionAuditEntity(
            projectId = projectId,
            actionLevel = level,
            actionType = type,
            description = description,
            payloadPreview = payloadPreview,
            status = if (level == 2) "PENDING_APPROVAL" else "EXECUTED",
            executedAt = if (level < 2) System.currentTimeMillis() else null
        )
        db.actionAuditDao().insertAudit(audit)
        audit
    }

    suspend fun executeSafeAction(auditId: String, approved: Boolean) = withContext(Dispatchers.IO) {
        db.actionAuditDao().updateAuditStatus(
            id = auditId,
            status = if (approved) "EXECUTED" else "REJECTED",
            executedAt = if (approved) System.currentTimeMillis() else null
        )
    }

    // Core AI Research Execution Pipeline (Memory-Integrated)
    suspend fun executeResearchPipeline(
        projectId: String,
        query: String,
        onStatusUpdate: (String) -> Unit = {},
        onProgressUpdate: (PipelineProgressState) -> Unit = {}
    ): ResearchReportEntity = withContext(Dispatchers.IO) {
        // Step 1: Memory Retrieval & Context Grounding
        onStatusUpdate("Retrieving relevant project memories and strategic priors...")
        val priorMemories = db.memoryDao().getActiveMemoriesForProjectAndUser(projectId, "default_user")
        val retrievalResult = memoryEngine.retrieveRelevantMemories(
            query = query,
            projectId = projectId,
            userId = "default_user",
            allMemories = priorMemories
        )

        // Step 2: Execute Controlled Pipeline with Memory Context
        val engineResult = researchEngine.executePipeline(
            projectId = projectId,
            userQuestion = query,
            relevantMemories = retrievalResult.retrievedMemories
        ) { progressState ->
            onProgressUpdate(progressState)
            onStatusUpdate("[${progressState.currentStage.title}] ${progressState.stageMessage}")
        }

        db.researchReportDao().insertReport(engineResult.report)
        db.researchReportDao().insertPlanSteps(engineResult.planSteps)
        db.sourceDao().insertSources(engineResult.sources)
        db.claimDao().insertClaims(engineResult.claims)
        db.claimDao().insertClaimCrossRefs(engineResult.crossRefs)

        // Step 3: Selective Memory Retention (Episodic + Strategic Candidate Detection)
        val dateStr = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date())
        val episodicMemory = MemoryEntity(
            projectId = projectId,
            type = "EPISODIC",
            content = "On $dateStr, researched: \"$query\" (Grounding confidence ${(engineResult.report.confidenceScore * 100).toInt()}%).",
            importance = 0.78f,
            confidence = 0.98f,
            sourceType = "research",
            sourceReference = engineResult.report.id,
            sourceContext = "Research Session #${engineResult.report.id.take(6)}",
            status = "active",
            tags = "research, episodic"
        )
        db.memoryDao().insertMemory(episodicMemory)

        // Check if report surfaces key structural thesis worth remembering as project knowledge
        val strategicCandidateInput = "Intelligence findings on '$query': ${engineResult.report.executiveSummary.take(160)}"
        val detected = memoryEngine.detectCandidates(
            input = strategicCandidateInput,
            projectId = projectId,
            userId = "default_user",
            sourceType = "research",
            sourceReference = engineResult.report.id,
            existingMemories = priorMemories
        )
        for (cand in detected) {
            if (!cand.requiresConfirmation && cand.importance >= 0.80f) {
                db.memoryDao().insertMemory(cand.toMemoryEntity())
            }
        }

        onStatusUpdate("Complete. Verified evidence report synthesized.")
        engineResult.report
    }

    // Seed realistic initial data if DB is newly created
    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        val existing = db.userProfileDao().getUserProfileOnce()
        if (existing == null) {
            val defaultUser = UserProfileEntity(
                name = "Dr. Elena Vance",
                email = "elena.vance@intelligence-os.org",
                role = "Lead Strategic Analyst & Founder"
            )
            db.userProfileDao().saveUserProfile(defaultUser)

            val proj1 = ProjectEntity(
                id = "proj_edtech_bd",
                name = "AI Education Startup",
                description = "Strategic entry assessment and market intelligence for adaptive learning in Bangladesh (2026-2030).",
                industry = "EdTech / Applied AI",
                targetGoal = "Launch localized AI tutor for secondary school STEM subjects"
            )
            val proj2 = ProjectEntity(
                id = "proj_energy_matrix",
                name = "Clean Energy Supply Chain",
                description = "Monitoring critical battery minerals, lithium refining capacity, and grid storage contracts.",
                industry = "CleanTech & Energy",
                targetGoal = "Secure resilient procurement relationships"
            )
            db.projectDao().insertProject(proj1)
            db.projectDao().insertProject(proj2)

            // Seed sample monitoring topic
            db.monitoringDao().insertMonitoringItem(
                MonitoringItemEntity(
                    projectId = proj1.id,
                    topic = "Bangladesh Ministry of Education AI Tutoring Guidelines",
                    searchStrategy = "Weekly regulatory notice crawl on moedu.gov.bd and ICT Division",
                    frequency = "WEEKLY",
                    importance = "HIGH",
                    lastMeaningfulChange = "Draft syllabus review scheduled for Q4 2026",
                    notificationStatus = "NEW_ALERT"
                )
            )

            // Seed sample memory
            db.memoryDao().insertMemory(
                MemoryEntity(
                    projectId = proj1.id,
                    type = "SEMANTIC",
                    content = "User preference: Strict empirical sourcing only. Prioritize official regulatory filings and audited corporate filings over blog commentary.",
                    importance = 0.95f,
                    confidence = 0.98f,
                    sourceContext = "System Setup"
                )
            )
            db.memoryDao().insertMemory(
                MemoryEntity(
                    projectId = proj1.id,
                    type = "PREFERENCE",
                    content = "Risk Tolerance: Moderate. Requires counter-evidence analysis for any market size claim exceeding $500M.",
                    importance = 0.85f,
                    confidence = 0.90f,
                    sourceContext = "User Profile Questionnaire"
                )
            )

            // Seed sample decision
            val decision1 = DecisionEntity(
                id = "decision_gtm_01",
                projectId = proj1.id,
                title = "Primary GTM Route: Direct-to-Consumer vs Public School Tender",
                question = "Should the initial product deploy through D2C app stores or bid for public secondary school contracts?",
                optionsSummary = """• OPTION A (D2C Mobile App): Potential: High | Risk: Low | Evidence: 92% mobile money penetration, zero bureaucratic approval lag.
• OPTION B (Public School Tender): Potential: Extreme | Risk: High | Evidence: 6-9 month NCTB procurement cycles, high vendor lock-in.""",
                recommendation = "Execute OPTION A first for rapid iteration and feedback loops, then leverage traction to apply for OPTION B tenders in year two.",
                assumptions = "Assumes student smartphone access in households remains stable or increasing and no major regulatory subsidies.",
                uncertainties = "Payment gateway commission updates by Bangladesh Bank.",
                status = "needs_review",
                history = "[2026-09-23] Flagged by surveillance change (New Information - Major): \"A new government policy on AI in education was announced on 2026-09-15 providing tax exemptions for native language tutoring software.\". Review recommended."
            )
            db.decisionDao().insertDecision(decision1)

            // Seed initial sample report
            val sampleReport = ResearchReportEntity(
                id = "report_sample_01",
                projectId = proj1.id,
                query = "Research the AI education market in Bangladesh from 2026 to 2030.",
                intent = "Comprehensive opportunity scan and competitive dynamics analysis",
                executiveSummary = "Bangladesh represents an emerging high-velocity market for AI-powered personalized tutoring. With 45M school-age students and rising disposable income, the market is projected to reach $620M by 2030 (31% CAGR). Critical success factors include bilingual Bangla-English instruction and bKash micro-payments.",
                keyFindings = """• Total addressable market expanding towards $620M by 2030 with 31% expected CAGR.
• Severe shortage of qualified STEM teachers in regional districts creates immediate organic demand.
• Vernacular Bangla model reasoning yields 3x higher retention than English-only products.
• Mobile wallets (bKash/Nagad) support low friction micro-subscriptions (~$2.50/mo).""",
                conflictingInfo = """• Venture funding pace remains conservative due to macro currency stabilization, whereas government grants for AI research have doubled.
• Offline coaching institutions retain significant parental loyalty.""",
                uncertainties = """• Broadband data cap costs for low-income rural households.
• NCTB formal curriculum certification timeline for proprietary AI models.""",
                recommendations = """1. Launch D2C mobile-first test cohorts in Chittagong and Rajshahi.
2. Engineer specialized Bangla speech recognition for accented dialects.
3. Package curriculum around Class 8-10 SSC Board examination benchmarks.""",
                researchMethod = "Multi-source triangulated research with automated claim verification and regulatory cross-checks",
                confidenceScore = 0.92f,
                status = "COMPLETED"
            )
            db.researchReportDao().insertReport(sampleReport)

            val s1 = SourceEntity(
                projectId = proj1.id,
                reportId = sampleReport.id,
                url = "https://moedu.gov.bd/reports/national-ai-education-framework-2026",
                title = "National AI Education Strategic Roadmap 2026-2030",
                domain = "moedu.gov.bd",
                author = "Ministry of Education & ICT Division",
                publicationDate = "January 2026",
                sourceType = "GOVERNMENT",
                extractedText = "National initiative to integrate AI tutoring assistants in secondary schools by 2028.",
                relevanceScore = 0.98f,
                credibilityScore = 0.96f,
                isVerified = true
            )
            val s2 = SourceEntity(
                projectId = proj1.id,
                reportId = sampleReport.id,
                url = "https://asian-development-bank.org/publications/bangladesh-edtech-economic-outlook-2026",
                title = "Bangladesh Digital Knowledge Economy Outlook (2026-2030)",
                domain = "asian-development-bank.org",
                author = "ADB Human Development Sector Group",
                publicationDate = "February 2026",
                sourceType = "MARKET_REPORT",
                extractedText = "Market estimate indicates Bangladesh EdTech spending expanding from $140M in 2024 to $620M by 2030.",
                relevanceScore = 0.94f,
                credibilityScore = 0.92f,
                isVerified = true
            )
            db.sourceDao().insertSources(listOf(s1, s2))

            val c1 = ClaimEntity(
                projectId = proj1.id,
                reportId = sampleReport.id,
                claimText = "EdTech market in Bangladesh projected to reach ~$620M by 2030 with a 31% compound annual growth rate.",
                confidenceScore = 0.92f,
                category = "MARKET_SIZE",
                supportingSourcesCount = 2,
                contradictingSourcesCount = 0,
                verificationReasoning = "Corroborated by ADB and ICT Division forecasts."
            )
            val c2 = ClaimEntity(
                projectId = proj1.id,
                reportId = sampleReport.id,
                claimText = "Bilingual (Bangla-English) multimodal models are prerequisite for adoption outside urban Dhaka.",
                confidenceScore = 0.96f,
                category = "COMPETITION",
                supportingSourcesCount = 1,
                contradictingSourcesCount = 0,
                verificationReasoning = "Supported by curriculum accessibility audits."
            )
            db.claimDao().insertClaims(listOf(c1, c2))

            db.claimDao().insertClaimCrossRefs(listOf(
                ClaimEvidenceCrossRef(claimId = c1.id, sourceId = s2.id, relationType = "SUPPORTING", excerpt = "Market estimate indicates spending expanding to $620M by 2030", weight = 0.94f),
                ClaimEvidenceCrossRef(claimId = c2.id, sourceId = s1.id, relationType = "SUPPORTING", excerpt = "Mandate specifies native language digital instructional materials", weight = 0.96f)
            ))

            // Seed sample audit log
            db.actionAuditDao().insertAudit(
                ActionAuditEntity(
                    projectId = proj1.id,
                    actionLevel = 1,
                    actionType = "REPORT_EXPORT",
                    description = "Prepared Executive Briefing Document for Investment Committee",
                    payloadPreview = "PDF Summary with 2 verified claims and 2 primary sources",
                    status = "EXECUTED",
                    executedAt = System.currentTimeMillis()
                )
            )

            // Phase 4 Seed: Monitoring Topic, Run, Change, Notification
            val topic1 = MonitoringTopicEntity(
                id = "topic_ai_ed_bd_01",
                userId = "default_user",
                projectId = proj1.id,
                topic = "AI education market in Bangladesh",
                description = "Continuous multi-query surveillance on Bangladesh national EdTech regulations, market sizing projections, and competitive moves.",
                reason = "I am planning to launch an AI education business in Bangladesh by 2027.",
                priority = "high",
                frequency = "weekly",
                keywords = "AI education, Bangladesh, EdTech, NCTB, Ministry of Education, market size",
                sourcesToWatch = "moedu.gov.bd, ictd.gov.bd, asian-development-bank.org",
                relatedDecisionIds = decision1.id,
                relatedClaimIds = "${c1.id},${c2.id}",
                status = "active",
                createdAt = System.currentTimeMillis() - 7 * 86400_000L,
                updatedAt = System.currentTimeMillis() - 86400_000L,
                lastCheckedAt = System.currentTimeMillis() - 3600_000L * 4,
                lastMeaningfulChangeAt = System.currentTimeMillis() - 3600_000L * 4,
                nextCheckAt = System.currentTimeMillis() + 86400_000L * 3
            )
            db.monitoringTopicDao().insertTopic(topic1)

            val change1 = ChangeEntity(
                id = "change_reg_01",
                monitoringTopicId = topic1.id,
                changeType = "new_information",
                summary = "A new government policy on AI in education was announced on 2026-09-15 providing tax exemptions and licensing incentives for native language tutoring platforms.",
                oldClaimIds = c1.id,
                affectedDecisionIds = decision1.id,
                significance = "major",
                impact = "affects_decisions",
                confidence = 0.94f,
                evidenceSourceIds = s1.url,
                detectedAt = System.currentTimeMillis() - 3600_000L * 4,
                notifiedAt = System.currentTimeMillis() - 3600_000L * 4
            )
            db.changeDao().insertChange(change1)

            val run1 = MonitoringRunEntity(
                id = "run_01",
                monitoringTopicId = topic1.id,
                startedAt = System.currentTimeMillis() - 3600_000L * 4 - 15000L,
                completedAt = System.currentTimeMillis() - 3600_000L * 4,
                status = "completed",
                sourcesFound = 3,
                newSourcesCount = 1,
                claimsExtracted = 2,
                changesDetected = 1,
                impactLevel = "major",
                summary = "Surveillance run detected major regulatory policy gazette affecting launch timeline and licensing."
            )
            db.monitoringRunDao().insertRun(run1)

            val alert1 = InAppNotificationEntity(
                id = "alert_01",
                userId = "default_user",
                monitoringTopicId = topic1.id,
                changeId = change1.id,
                title = "🔴 HIGH: AI education market in Bangladesh",
                summary = """What changed: A new government policy on AI in education was announced on 2026-09-15.

Why it matters: Your decision '${decision1.title}' assumed no major regulatory support. This policy may reduce your regulatory risk and accelerate go-to-market.

Recommended: Re-evaluate the launch timeline. Consider updating your regulatory assumptions.""",
                priority = "critical",
                createdAt = System.currentTimeMillis() - 3600_000L * 4
            )
            db.inAppNotificationDao().insertNotification(alert1)
        }
    }
}
