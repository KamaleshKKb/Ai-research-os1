package com.example.ai.monitoring

import com.example.data.model.*
import java.text.SimpleDateFormat
import java.util.*

class PersistentMonitoringEngine(
    val changeDetectionEngine: ChangeDetectionEngine = ChangeDetectionEngine(),
    val impactAnalyzer: ImpactAnalyzer = ImpactAnalyzer(),
    val smartAlertEngine: SmartAlertEngine = SmartAlertEngine(),
    val intelligenceReportEngine: IntelligenceReportEngine = IntelligenceReportEngine()
) {

    data class MonitoringExecutionResult(
        val run: MonitoringRunEntity,
        val detectedChanges: List<ChangeEntity>,
        val generatedAlerts: List<InAppNotificationEntity>,
        val updatedTopic: MonitoringTopicEntity,
        val decisionUpdates: List<Pair<String, String>>, // Pair of <DecisionId, UpdatedHistoryEntry>
        val claimStatusUpdates: List<Pair<String, String>>, // Pair of <ClaimId, NewStatus>
        val memoryOutdatedIds: List<String>
    )

    /**
     * Executes surveillance diff against stored claims, decisions, and memories.
     * Can receive real newly fetched evidence or simulated evidence items.
     */
    fun executeSurveillanceCycle(
        topic: MonitoringTopicEntity,
        project: ProjectEntity?,
        existingClaims: List<ClaimEntity>,
        existingDecisions: List<DecisionEntity>,
        existingMemories: List<MemoryEntity>,
        incomingEvidence: List<EvaluatedEvidence> = emptyList(),
        knownSourceUrls: Set<String> = emptySet(),
        forceFailureReason: String? = null
    ): MonitoringExecutionResult {
        val startTime = System.currentTimeMillis()
        val runId = UUID.randomUUID().toString()

        // Guard: Topic must be active
        if (topic.status != "active") {
            val skippedRun = MonitoringRunEntity(
                id = runId,
                monitoringTopicId = topic.id,
                startedAt = startTime,
                completedAt = System.currentTimeMillis(),
                status = "skipped",
                sourcesFound = 0,
                newSourcesCount = 0,
                claimsExtracted = 0,
                changesDetected = 0,
                impactLevel = "none",
                summary = "Monitoring skipped: Topic is ${topic.status}.",
                errorMessage = null
            )
            return MonitoringExecutionResult(
                run = skippedRun,
                detectedChanges = emptyList(),
                generatedAlerts = emptyList(),
                updatedTopic = topic,
                decisionUpdates = emptyList(),
                claimStatusUpdates = emptyList(),
                memoryOutdatedIds = emptyList()
            )
        }

        // Guard: Search or network failure
        if (forceFailureReason != null) {
            val failedRun = MonitoringRunEntity(
                id = runId,
                monitoringTopicId = topic.id,
                startedAt = startTime,
                completedAt = System.currentTimeMillis(),
                status = "failed",
                sourcesFound = 0,
                newSourcesCount = 0,
                claimsExtracted = 0,
                changesDetected = 0,
                impactLevel = "none",
                summary = "Surveillance pipeline execution failed.",
                errorMessage = forceFailureReason
            )
            return MonitoringExecutionResult(
                run = failedRun,
                detectedChanges = emptyList(),
                generatedAlerts = emptyList(),
                updatedTopic = topic.copy(lastCheckedAt = startTime),
                decisionUpdates = emptyList(),
                claimStatusUpdates = emptyList(),
                memoryOutdatedIds = emptyList()
            )
        }

        // Deduplicate incoming sources
        val newSources = incomingEvidence.filter { it.url !in knownSourceUrls }

        // If no new sources found or findings are empty -> Silence is a feature!
        if (newSources.isEmpty() && incomingEvidence.isEmpty()) {
            val nextCheck = computeNextCheckTime(topic.frequency, startTime)
            val cleanRun = MonitoringRunEntity(
                id = runId,
                monitoringTopicId = topic.id,
                startedAt = startTime,
                completedAt = System.currentTimeMillis(),
                status = "completed",
                sourcesFound = incomingEvidence.size,
                newSourcesCount = 0,
                claimsExtracted = 0,
                changesDetected = 0,
                impactLevel = "none",
                summary = "Surveillance cycle completed. No new sources or discrepancies detected.",
                errorMessage = null
            )
            val updatedTopic = topic.copy(
                lastCheckedAt = startTime,
                nextCheckAt = nextCheck,
                updatedAt = System.currentTimeMillis()
            )
            return MonitoringExecutionResult(
                run = cleanRun,
                detectedChanges = emptyList(),
                generatedAlerts = emptyList(),
                updatedTopic = updatedTopic,
                decisionUpdates = emptyList(),
                claimStatusUpdates = emptyList(),
                memoryOutdatedIds = emptyList()
            )
        }

        // Evaluate Diff
        val evaluationResults = changeDetectionEngine.evaluateClaimsDiff(
            topicText = topic.topic,
            newFindings = if (newSources.isNotEmpty()) newSources else incomingEvidence,
            existingClaims = existingClaims,
            existingDecisions = existingDecisions,
            existingMemories = existingMemories
        )

        val detectedChanges = mutableListOf<ChangeEntity>()
        val generatedAlerts = mutableListOf<InAppNotificationEntity>()
        val decisionUpdates = mutableListOf<Pair<String, String>>()
        val claimStatusUpdates = mutableListOf<Pair<String, String>>()
        val memoryOutdatedIds = mutableListOf<String>()

        var highestImpact = ImpactLevel.NONE
        var hasSignificantChange = false

        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(startTime))

        for (eval in evaluationResults) {
            if (eval.changeType == ChangeType.NO_CHANGE && eval.significance == Significance.TRIVIAL) {
                continue
            }

            if (eval.impact.ordinal > highestImpact.ordinal) {
                highestImpact = eval.impact
            }
            if (eval.significance.level >= Significance.MODERATE.level) {
                hasSignificantChange = true
            }

            val changeEntity = ChangeEntity(
                id = UUID.randomUUID().toString(),
                monitoringTopicId = topic.id,
                changeType = eval.changeType.id,
                summary = eval.summary,
                oldClaimIds = eval.oldClaimId ?: "",
                newClaimIds = "",
                oldMemoryIds = eval.affectedMemoryIds.joinToString(","),
                newMemoryIds = "",
                affectedDecisionIds = eval.affectedDecisionIds.joinToString(","),
                significance = eval.significance.id,
                impact = eval.impact.id,
                confidence = eval.confidence,
                evidenceSourceIds = eval.evidenceSources.joinToString(",") { it.url },
                detectedAt = startTime,
                notifiedAt = if (eval.requiresAlert) startTime else null
            )
            detectedChanges.add(changeEntity)

            // If alert required: Generate actionable alert and impact link
            if (eval.requiresAlert) {
                val affectedDecision = existingDecisions.firstOrNull { it.id in eval.affectedDecisionIds }
                val alertData = smartAlertEngine.generateAlert(
                    topic = topic,
                    project = project,
                    change = eval,
                    affectedDecision = affectedDecision
                )

                val notification = InAppNotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = topic.userId,
                    monitoringTopicId = topic.id,
                    changeId = changeEntity.id,
                    title = "🔴 ${alertData.priority}: ${topic.topic}",
                    summary = "${eval.summary}\n\nWhy it matters: ${alertData.whyItMatters}\n\nRecommended: ${alertData.recommendedAction}",
                    priority = alertData.priority.lowercase(),
                    createdAt = startTime
                )
                generatedAlerts.add(notification)

                // Decision Integration: Append change to history and update status to needs_review
                if (affectedDecision != null) {
                    val historyEntry = "[$dateStr] Flagged by surveillance change (${eval.changeType.label} - ${eval.significance.label}): \"${eval.summary.take(90)}...\". Review recommended."
                    decisionUpdates.add(affectedDecision.id to historyEntry)
                }

                // Evidence Graph Integration: If contradictory, update claim status
                eval.oldClaimId?.let { claimId ->
                    if (eval.changeType == ChangeType.CONTRADICTS_EXISTING) {
                        claimStatusUpdates.add(claimId to "disputed")
                    } else if (eval.changeType == ChangeType.INVALIDATES_EXISTING) {
                        claimStatusUpdates.add(claimId to "invalidated")
                    } else if (eval.changeType == ChangeType.UPDATES_EXISTING) {
                        claimStatusUpdates.add(claimId to "updated")
                    }
                }

                // Memory Integration: Mark superseded memories as outdated
                memoryOutdatedIds.addAll(eval.affectedMemoryIds)
            }
        }

        val completedTime = System.currentTimeMillis()
        val nextCheck = computeNextCheckTime(topic.frequency, completedTime)

        val run = MonitoringRunEntity(
            id = runId,
            monitoringTopicId = topic.id,
            startedAt = startTime,
            completedAt = completedTime,
            status = "completed",
            sourcesFound = incomingEvidence.size,
            newSourcesCount = newSources.size,
            claimsExtracted = evaluationResults.size,
            changesDetected = detectedChanges.size,
            impactLevel = highestImpact.id,
            summary = if (detectedChanges.isEmpty()) {
                "Surveillance completed. Stored claims remain corroborated with zero drift."
            } else {
                "Identified ${detectedChanges.size} intelligence updates (${generatedAlerts.size} high-signal alerts dispatched)."
            },
            errorMessage = null
        )

        val updatedTopic = topic.copy(
            lastCheckedAt = startTime,
            lastMeaningfulChangeAt = if (hasSignificantChange) startTime else topic.lastMeaningfulChangeAt,
            nextCheckAt = nextCheck,
            updatedAt = completedTime
        )

        return MonitoringExecutionResult(
            run = run,
            detectedChanges = detectedChanges,
            generatedAlerts = generatedAlerts,
            updatedTopic = updatedTopic,
            decisionUpdates = decisionUpdates,
            claimStatusUpdates = claimStatusUpdates,
            memoryOutdatedIds = memoryOutdatedIds
        )
    }

    fun computeNextCheckTime(frequency: String, fromTime: Long = System.currentTimeMillis()): Long {
        val intervalMs = when (frequency.lowercase()) {
            "hourly" -> 3600_000L
            "daily" -> 86400_000L
            "weekly" -> 7 * 86400_000L
            "monthly" -> 30 * 86400_000L
            else -> 7 * 86400_000L
        }
        return fromTime + intervalMs
    }
}
