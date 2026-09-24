package com.example.ai.monitoring

import com.example.data.model.DecisionEntity
import com.example.data.model.MonitoringTopicEntity
import com.example.data.model.ProjectEntity

class SmartAlertEngine(
    private val modelRouter: ModelRouter = ModelRouter()
) {

    fun generateAlert(
        topic: MonitoringTopicEntity,
        project: ProjectEntity?,
        change: ChangeEvaluationResult,
        affectedDecision: DecisionEntity?
    ): SmartAlertData {
        val priorityTag = when (change.significance) {
            Significance.CRITICAL -> "CRITICAL"
            Significance.MAJOR -> "HIGH"
            Significance.MODERATE -> "NORMAL"
            else -> "LOW"
        }

        val title = when (change.significance) {
            Significance.CRITICAL -> "CRITICAL REGULATORY/MARKET ANOMALY"
            Significance.MAJOR -> "MAJOR DRIFT DETECTED"
            else -> "SIGNIFICANT INTELLIGENCE UPDATE"
        }

        val whatChanged = change.summary

        val evidenceList = change.evidenceSources.map { ev ->
            "${ev.title} (${ev.domain}) - \"${ev.extractedFinding.take(120)}...\""
        }

        val whyItMatters = if (affectedDecision != null) {
            "Your decision '${affectedDecision.title}' assumed: \"${affectedDecision.assumptions.ifBlank { "Baseline market continuity" }}\". " +
                    (change.impactAnalysis?.rationale ?: "This change impacts strategic feasibility and timeline.")
        } else {
            "This empirical finding introduces divergence with prior project claims and strategic assumptions."
        }

        val recommendedAction = change.impactAnalysis?.recommendedNextAction
            ?: "Review evidence diff in detail and consider adjusting core project roadmap."

        return SmartAlertData(
            monitoringTopicId = topic.id,
            changeId = "",
            priority = priorityTag,
            topicTitle = topic.topic,
            whatChanged = whatChanged,
            evidence = evidenceList,
            whyItMatters = whyItMatters,
            affectedProjectName = project?.name ?: "Current Workspace",
            affectedDecisionTitle = affectedDecision?.title,
            recommendedAction = recommendedAction,
            confidence = change.confidence
        )
    }
}
