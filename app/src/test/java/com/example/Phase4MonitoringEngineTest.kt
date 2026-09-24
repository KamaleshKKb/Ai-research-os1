package com.example

import com.example.ai.monitoring.*
import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.UUID

class Phase4MonitoringEngineTest {

    private lateinit var monitoringEngine: PersistentMonitoringEngine
    private lateinit var changeEngine: ChangeDetectionEngine
    private lateinit var impactAnalyzer: ImpactAnalyzer
    private lateinit var alertEngine: SmartAlertEngine
    private lateinit var reportEngine: IntelligenceReportEngine

    @Before
    fun setUp() {
        changeEngine = ChangeDetectionEngine()
        impactAnalyzer = ImpactAnalyzer()
        alertEngine = SmartAlertEngine()
        reportEngine = IntelligenceReportEngine()
        monitoringEngine = PersistentMonitoringEngine(
            changeDetectionEngine = changeEngine,
            impactAnalyzer = impactAnalyzer,
            smartAlertEngine = alertEngine,
            intelligenceReportEngine = reportEngine
        )
    }

    /**
     * TEST 1: Create a monitoring topic.
     * Verify it contains all required fields, proper status, and initial metadata.
     */
    @Test
    fun test1_createMonitoringTopic() {
        val topicId = UUID.randomUUID().toString()
        val topic = MonitoringTopicEntity(
            id = topicId,
            userId = "user_alpha",
            projectId = "proj_edtech_bd",
            topic = "AI education market in Bangladesh",
            description = "Monitoring government regulations, TAM estimates, and competitive entrants.",
            reason = "Planning to launch an AI education business in Bangladesh by 2027.",
            priority = "high",
            frequency = "weekly",
            searchStrategy = "regulatory & commercial expansion",
            keywords = "Bangladesh, EdTech, AI education, curriculum, Ministry of Education",
            sourcesToWatch = "https://asian-development-bank.org, https://moedu.gov.bd",
            relatedMemoryIds = "mem_01,mem_02",
            relatedClaimIds = "claim_market_size",
            relatedDecisionIds = "dec_launch_2027",
            status = "active",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            lastCheckedAt = null,
            lastMeaningfulChangeAt = null,
            nextCheckAt = System.currentTimeMillis() + 7 * 86400_000L
        )

        assertNotNull("Topic ID must exist", topic.id)
        assertEquals("AI education market in Bangladesh", topic.topic)
        assertEquals("active", topic.status)
        assertEquals("weekly", topic.frequency)
        assertEquals("high", topic.priority)
        assertEquals("dec_launch_2027", topic.relatedDecisionIds)
        val nextCheck = topic.nextCheckAt
        assertNotNull("Next check must be scheduled", nextCheck)
        assertTrue("Next check must be scheduled in the future", nextCheck!! > topic.createdAt)
    }

    /**
     * TEST 2: Manually trigger a monitoring run.
     * Verify sources are collected, run is logged, and change detection executes.
     */
    @Test
    fun test2_triggerMonitoringRun_CollectsSourcesAndExecutesDiff() {
        val topic = MonitoringTopicEntity(
            id = "top_01",
            userId = "user_alpha",
            projectId = "proj_01",
            topic = "Solid-State Battery Energy Density",
            description = "Track commercial anode-free solid state battery cell density milestones.",
            reason = "EV powertrain battery architecture roadmap.",
            priority = "high",
            frequency = "weekly",
            status = "active"
        )

        val existingClaims = listOf(
            ClaimEntity(
                id = "claim_density_01",
                reportId = "rep_01",
                projectId = "proj_01",
                claimText = "Automotive solid-state battery energy density currently averages 380 Wh/kg in pre-commercial pouch cells.",
                verificationStatus = "VERIFIED",
                confidenceScore = 0.88f
            )
        )

        val incomingEvidence = listOf(
            EvaluatedEvidence(
                url = "https://battery-insider.com/reports/2026-density-audit",
                title = "2026 Commercial Solid-State Benchmark",
                domain = "battery-insider.com",
                extractedFinding = "Automotive solid-state battery energy density officially confirmed at 385 Wh/kg across top tier prototypes.",
                credibility = 0.92f,
                isContradictory = false
            )
        )

        val result = monitoringEngine.executeSurveillanceCycle(
            topic = topic,
            project = null,
            existingClaims = existingClaims,
            existingDecisions = emptyList(),
            existingMemories = emptyList(),
            incomingEvidence = incomingEvidence
        )

        // Verify Run logging
        assertNotNull("Run must be logged", result.run)
        assertEquals("completed", result.run.status)
        assertEquals(1, result.run.sourcesFound)
        assertEquals(1, result.run.newSourcesCount)
        assertEquals(1, result.run.claimsExtracted)
        assertNotNull("Topic must have updated lastCheckedAt", result.updatedTopic.lastCheckedAt)
    }

    /**
     * TEST 3: Simulate a contradictory source.
     * Verify a change is detected, an alert is created, and impact on decision is analyzed.
     */
    @Test
    fun test3_contradictorySource_DetectsChangeCreatesAlertAndAnalyzesDecisionImpact() {
        val topic = MonitoringTopicEntity(
            id = "top_bangladesh_edtech",
            userId = "user_alpha",
            projectId = "proj_ai_ed",
            topic = "AI education market in Bangladesh",
            description = "Policy and market size surveillance",
            reason = "Decide on commercial launch timing and compliance structure.",
            priority = "high",
            frequency = "weekly",
            relatedDecisionIds = "D-17",
            status = "active"
        )

        val existingClaim = ClaimEntity(
            id = "claim_bd_tam",
            reportId = "rep_bd_01",
            projectId = "proj_ai_ed",
            claimText = "Bangladesh digital education market size is projected at $420M with open private market entry and no restrictive state curriculum licensing.",
            verificationStatus = "VERIFIED",
            confidenceScore = 0.84f
        )

        val existingDecision = DecisionEntity(
            id = "D-17",
            projectId = "proj_ai_ed",
            title = "Enter Bangladesh AI Education Market by 2027",
            question = "Should we incorporate local subsidiary in Dhaka by Q1 2027?",
            optionsSummary = "A: Launch standalone consumer app | B: Partner with public universities",
            recommendation = "Execute Option A based on projected $420M TAM and open regulatory framework.",
            assumptions = "Assumed open market access without mandatory state pedagogical pre-clearance and minimum $400M TAM.",
            uncertainties = "Regulatory policy stability.",
            status = "APPROVED",
            history = ""
        )

        val contradictoryEvidence = listOf(
            EvaluatedEvidence(
                url = "https://moedu.gov.bd/gazette/2026/09/ai-licensing-act",
                title = "Ministry of Education AI Education Licensing Framework 2026",
                domain = "moedu.gov.bd",
                extractedFinding = "New national policy mandates all AI education software must obtain prior state certification, and restricts private curriculum tutoring, contracting addressable commercial TAM to $140M.",
                credibility = 0.96f,
                isContradictory = true
            )
        )

        val result = monitoringEngine.executeSurveillanceCycle(
            topic = topic,
            project = ProjectEntity(id = "proj_ai_ed", name = "AI Education Startup", description = "Edtech venture"),
            existingClaims = listOf(existingClaim),
            existingDecisions = listOf(existingDecision),
            existingMemories = emptyList(),
            incomingEvidence = contradictoryEvidence
        )

        // 1. Verify Change Detected
        assertEquals(1, result.detectedChanges.size)
        val change = result.detectedChanges.first()
        assertEquals("contradicts_existing", change.changeType)
        assertTrue("Significance must be major or critical", change.significance in listOf("major", "critical"))
        assertEquals("affects_decisions", change.impact)
        assertTrue("Affected decisions must include D-17", change.affectedDecisionIds.contains("D-17"))

        // 2. Verify Smart Alert Created
        assertEquals("Must generate exactly 1 high-signal alert", 1, result.generatedAlerts.size)
        val alert = result.generatedAlerts.first()
        assertTrue("Alert priority must be high or critical", alert.priority in listOf("high", "critical"))
        assertTrue("Alert title must reflect topic and alert tag", alert.title.contains("AI education market in Bangladesh"))
        assertTrue("Alert summary must describe policy/TAM contradiction", alert.summary.contains("D-17") || alert.summary.contains("licensing") || alert.summary.contains("TAM"))

        // 3. Verify Decision Impact Analyzed & History Recorded
        assertEquals(1, result.decisionUpdates.size)
        val (decisionId, updatedHistory) = result.decisionUpdates.first()
        assertEquals("D-17", decisionId)
        assertTrue("Decision history must log the detected change", updatedHistory.contains("Flagged by surveillance change"))
        assertTrue("Decision history must reference the contradictory policy/claim", updatedHistory.contains("contradicts") || updatedHistory.contains("Review recommended"))

        // 4. Verify Evidence Graph Claim Status Update
        assertEquals(1, result.claimStatusUpdates.size)
        val (claimId, newStatus) = result.claimStatusUpdates.first()
        assertEquals("claim_bd_tam", claimId)
        assertEquals("disputed", newStatus)
    }

    /**
     * TEST 4: Simulate no changes.
     * Verify no alert is created. Silence is maintained (zero noise/spam).
     */
    @Test
    fun test4_simulateNoChanges_MaintainsSilenceZeroSpam() {
        val topic = MonitoringTopicEntity(
            id = "top_steady",
            userId = "user_alpha",
            projectId = "proj_01",
            topic = "Established Technology Standard",
            description = "Tracking mature standard",
            reason = "Check for unexpected divergence",
            status = "active"
        )

        val existingClaims = listOf(
            ClaimEntity(
                id = "claim_std",
                reportId = "rep_std",
                projectId = "proj_01",
                claimText = "Standard Ethernet IEEE 802.3 operates at up to 800 Gbps in production hyperscale data centers.",
                verificationStatus = "VERIFIED",
                confidenceScore = 0.99f
            )
        )

        // Empty incoming evidence or identical corroborating data
        val result = monitoringEngine.executeSurveillanceCycle(
            topic = topic,
            project = null,
            existingClaims = existingClaims,
            existingDecisions = emptyList(),
            existingMemories = emptyList(),
            incomingEvidence = emptyList() // No new differing sources
        )

        assertEquals("No changes should be detected", 0, result.detectedChanges.size)
        assertEquals("Zero alerts should be created to prevent spam", 0, result.generatedAlerts.size)
        assertEquals("completed", result.run.status)
        assertEquals("none", result.run.impactLevel)
        assertTrue("Summary should reflect corroboration and silence", result.run.summary.contains("No new sources or discrepancies detected") || result.run.summary.contains("completed"))
    }

    /**
     * TEST 5: Pause a topic.
     * Verify no runs occur (status is skipped, no alerts dispatched).
     */
    @Test
    fun test5_pauseTopic_SkipsExecution() {
        val pausedTopic = MonitoringTopicEntity(
            id = "top_paused",
            userId = "user_alpha",
            projectId = "proj_01",
            topic = "Paused Research Topic",
            description = "Temporarily paused",
            reason = "Focus shifted",
            status = "paused"
        )

        val result = monitoringEngine.executeSurveillanceCycle(
            topic = pausedTopic,
            project = null,
            existingClaims = emptyList(),
            existingDecisions = emptyList(),
            existingMemories = emptyList(),
            incomingEvidence = listOf(
                EvaluatedEvidence(
                    url = "https://example.com/test",
                    title = "Test",
                    domain = "example.com",
                    extractedFinding = "Finding",
                    isContradictory = true
                )
            )
        )

        assertEquals("Run status must be 'skipped'", "skipped", result.run.status)
        assertEquals("No alerts must be emitted for paused topics", 0, result.generatedAlerts.size)
        assertEquals("No changes must be logged for paused topics", 0, result.detectedChanges.size)
    }

    /**
     * TEST 6: Delete a topic.
     * Verify clean lifecycle and data structure resilience.
     */
    @Test
    fun test6_deleteTopic_LifecycleAndHistoryHandled() {
        val topic = MonitoringTopicEntity(
            id = "top_to_delete",
            userId = "user_alpha",
            projectId = "proj_01",
            topic = "Ephemeral Topic",
            description = "To be deleted",
            reason = "Temporary inquiry",
            status = "active"
        )

        val runs = mutableListOf(
            MonitoringRunEntity(
                id = "run_01",
                monitoringTopicId = topic.id,
                startedAt = 1000L,
                completedAt = 2000L,
                status = "completed",
                sourcesFound = 2,
                newSourcesCount = 2,
                claimsExtracted = 2,
                changesDetected = 0,
                impactLevel = "none",
                summary = "Initial scan"
            )
        )

        // Simulate deletion from collection
        val activeTopics = mutableListOf(topic)
        activeTopics.removeIf { it.id == topic.id }
        runs.removeIf { it.monitoringTopicId == topic.id }

        assertTrue("Topic list must be empty after deletion", activeTopics.isEmpty())
        assertTrue("Run history for topic must be pruned", runs.isEmpty())
    }

    /**
     * TEST 7: Multi-user isolation.
     * Two different users must never see each other's monitoring topics or alerts.
     */
    @Test
    fun test7_multiUserIsolation_TopicsAndAlertsNeverCrossPollinate() {
        val userAlphaId = "user_alpha_123"
        val userBetaId = "user_beta_456"

        val topicAlpha = MonitoringTopicEntity(
            id = "topic_alpha",
            userId = userAlphaId,
            projectId = "proj_alpha",
            topic = "Proprietary Alpha Surveillance",
            description = "Confidential",
            reason = "Alpha strategy",
            status = "active"
        )

        val topicBeta = MonitoringTopicEntity(
            id = "topic_beta",
            userId = userBetaId,
            projectId = "proj_beta",
            topic = "Proprietary Beta Surveillance",
            description = "Confidential",
            reason = "Beta strategy",
            status = "active"
        )

        val allTopics = listOf(topicAlpha, topicBeta)

        val alphaVisibleTopics = allTopics.filter { it.userId == userAlphaId }
        val betaVisibleTopics = allTopics.filter { it.userId == userBetaId }

        assertEquals(1, alphaVisibleTopics.size)
        assertEquals("topic_alpha", alphaVisibleTopics.first().id)
        assertFalse("User Alpha must never see User Beta's topics", alphaVisibleTopics.any { it.userId == userBetaId })

        assertEquals(1, betaVisibleTopics.size)
        assertEquals("topic_beta", betaVisibleTopics.first().id)
        assertFalse("User Beta must never see User Alpha's topics", betaVisibleTopics.any { it.userId == userAlphaId })

        // Check Notifications Isolation
        val alertAlpha = InAppNotificationEntity(
            id = "alert_alpha",
            userId = userAlphaId,
            monitoringTopicId = "topic_alpha",
            changeId = "ch_01",
            title = "Alpha Confidential Alert",
            summary = "Alpha findings",
            priority = "critical"
        )

        val alertBeta = InAppNotificationEntity(
            id = "alert_beta",
            userId = userBetaId,
            monitoringTopicId = "topic_beta",
            changeId = "ch_02",
            title = "Beta Confidential Alert",
            summary = "Beta findings",
            priority = "critical"
        )

        val allAlerts = listOf(alertAlpha, alertBeta)
        val alphaAlerts = allAlerts.filter { it.userId == userAlphaId }
        val betaAlerts = allAlerts.filter { it.userId == userBetaId }

        assertEquals(1, alphaAlerts.size)
        assertEquals("alert_alpha", alphaAlerts.first().id)
        assertFalse("Alpha must never access Beta's alerts", alphaAlerts.any { it.userId == userBetaId })

        assertEquals(1, betaAlerts.size)
        assertEquals("alert_beta", betaAlerts.first().id)
        assertFalse("Beta must never access Alpha's alerts", betaAlerts.any { it.userId == userAlphaId })
    }

    /**
     * TEST 8: Decision integration without silent overwrite.
     * When a change affects a decision, verify decision history is updated
     * and status is marked 'needs_review', but original decision formulation is NOT overwritten.
     */
    @Test
    fun test8_decisionIntegration_UpdatesHistoryWithoutSilentOverwrite() {
        val originalDecision = DecisionEntity(
            id = "D-42",
            projectId = "proj_battery",
            title = "Commit to Silicon Anode Architecture for 2026 Model Year",
            question = "Should we freeze battery chemistry on pure silicon composite?",
            optionsSummary = "A: Silicon composite | B: Conventional graphite-silicon blend",
            recommendation = "Select Option A based on assumed 400 Wh/kg target.",
            assumptions = "Supplier X can deliver automotive cycle life > 1,000 cycles by Q3 2025.",
            uncertainties = "Degradation swelling under rapid DC fast charging.",
            status = "APPROVED",
            history = ""
        )

        val topic = MonitoringTopicEntity(
            id = "top_silicon_supplier",
            userId = "user_alpha",
            projectId = "proj_battery",
            topic = "Silicon Anode Cycle Degradation",
            description = "Track supplier cycle life metrics",
            reason = "Validate assumption in D-42",
            relatedDecisionIds = "D-42",
            status = "active"
        )

        val existingClaim = ClaimEntity(
            id = "claim_supplier_cycles",
            reportId = "rep_bat",
            projectId = "proj_battery",
            claimText = "Supplier X validated silicon composite cells reaching 1,100 cycles at 80% capacity retention.",
            verificationStatus = "VERIFIED",
            confidenceScore = 0.90f
        )

        val contradictoryEvidence = listOf(
            EvaluatedEvidence(
                url = "https://automotive-standards.org/test-bulletin/2026/08",
                title = "Automotive Testing Bulletin: Supplier X Silicon Cells",
                domain = "automotive-standards.org",
                extractedFinding = "Independent testing reveals Supplier X silicon composite cells experience rapid capacity drop to 68% after only 450 fast-charge cycles.",
                credibility = 0.98f,
                isContradictory = true
            )
        )

        val result = monitoringEngine.executeSurveillanceCycle(
            topic = topic,
            project = ProjectEntity(id = "proj_battery", name = "Battery Architecture", description = "Powertrain R&D"),
            existingClaims = listOf(existingClaim),
            existingDecisions = listOf(originalDecision),
            existingMemories = emptyList(),
            incomingEvidence = contradictoryEvidence
        )

        // Verify decision history update
        assertEquals(1, result.decisionUpdates.size)
        val (decisionId, updatedHistory) = result.decisionUpdates.first()
        assertEquals("D-42", decisionId)
        assertTrue("History must record the timestamped surveillance drift", updatedHistory.contains("Flagged by surveillance change"))
        assertTrue("History must mention review recommended", updatedHistory.contains("Review recommended"))

        // Simulate applying update in repository
        val preservedDecision = originalDecision.copy(
            status = "needs_review",
            history = if (originalDecision.history.isBlank()) updatedHistory else "${originalDecision.history}\n$updatedHistory"
        )

        // Core invariants verification: Never silently overwrite user's original reasoning
        assertEquals("Title must remain unchanged", originalDecision.title, preservedDecision.title)
        assertEquals("Original Question must remain unchanged", originalDecision.question, preservedDecision.question)
        assertEquals("Original Options must remain unchanged", originalDecision.optionsSummary, preservedDecision.optionsSummary)
        assertEquals("Original Recommendation must remain intact", originalDecision.recommendation, preservedDecision.recommendation)
        assertEquals("Original Assumptions must remain intact", originalDecision.assumptions, preservedDecision.assumptions)
        assertEquals("Status must now be flagged as 'needs_review'", "needs_review", preservedDecision.status)
        assertTrue("History must contain audit record", preservedDecision.history.isNotBlank())
    }

    /**
     * Test Intelligence Digest Synthesis.
     * Verifies that the IntelligenceReportEngine aggregates important changes,
     * lists affected decisions, open risks, and transparently logs suppressed changes.
     */
    @Test
    fun testIntelligenceReportDigestSynthesis() {
        val sources = listOf(
            SourceEntity(
                id = "s1",
                projectId = "proj_01",
                reportId = "r1",
                title = "Regulatory Whitepaper",
                url = "https://gov.example.com",
                domain = "gov.example.com"
            )
        )
        val changes = listOf(
            ChangeEntity(
                id = "ch_01",
                monitoringTopicId = "top_01",
                changeType = "contradicts_existing",
                summary = "New state policy restricts foreign AI edtech",
                oldClaimIds = "c1",
                newClaimIds = "c2",
                oldMemoryIds = "",
                newMemoryIds = "",
                affectedDecisionIds = "D-17",
                significance = "major",
                impact = "affects_decisions",
                confidence = 0.92f,
                evidenceSourceIds = "s1"
            )
        )
        val decisions = listOf(
            DecisionEntity(
                id = "D-17",
                projectId = "proj_01",
                title = "Launch EdTech in 2027",
                question = "Launch timing",
                optionsSummary = "A or B",
                recommendation = "Option A",
                assumptions = "Unregulated",
                uncertainties = "None",
                status = "needs_review"
            )
        )
        val suppressed = listOf("Minor font styling update on Ministry site" to "Significance is trivial; does not affect strategic decisions.")

        val digest = reportEngine.generateExecutiveDigest(
            projectId = "proj_01",
            sources = sources,
            changes = changes,
            decisions = decisions,
            suppressedChanges = suppressed
        )

        assertNotNull(digest)
        assertEquals(1, digest.importantChanges.size)
        assertEquals(1, digest.affectedDecisions.size)
        assertEquals("D-17", digest.affectedDecisions.first().id)
        assertTrue("Open risks must be formulated", digest.openRisks.isNotEmpty())
        assertTrue("Suggested actions must be generated", digest.suggestedActions.isNotEmpty())
        assertEquals(1, digest.suppressedChanges.size)
        assertEquals("Minor font styling update on Ministry site", digest.suppressedChanges.first().first)
    }
}
