package com.example.ai.monitoring

import com.example.data.model.*
import java.util.UUID

enum class ChangeType(val id: String, val label: String) {
    NEW_INFORMATION("new_information", "New Information"),
    CONFIRMS_EXISTING("confirms_existing", "Confirms Existing"),
    CONTRADICTS_EXISTING("contradicts_existing", "Contradicts Existing"),
    UPDATES_EXISTING("updates_existing", "Updates Existing"),
    INVALIDATES_EXISTING("invalidates_existing", "Invalidates Existing"),
    NO_CHANGE("no_change", "No Change");

    companion object {
        fun fromId(id: String): ChangeType = values().firstOrNull { it.id == id } ?: NO_CHANGE
    }
}

enum class Significance(val id: String, val label: String, val level: Int) {
    TRIVIAL("trivial", "Trivial", 1),
    MINOR("minor", "Minor", 2),
    MODERATE("moderate", "Moderate", 3),
    MAJOR("major", "Major", 4),
    CRITICAL("critical", "Critical", 5);

    companion object {
        fun fromId(id: String): Significance = values().firstOrNull { it.id == id } ?: TRIVIAL
    }
}

enum class ImpactLevel(val id: String, val label: String) {
    NONE("none", "None"),
    INFORMATIONAL("informational", "Informational"),
    AFFECTS_RESEARCH("affects_research", "Affects Research"),
    AFFECTS_DECISIONS("affects_decisions", "Affects Decisions"),
    AFFECTS_STRATEGY("affects_strategy", "Affects Strategy");

    companion object {
        fun fromId(id: String): ImpactLevel = values().firstOrNull { it.id == id } ?: NONE
    }
}

enum class ModelRole(val modelName: String, val description: String) {
    CHANGE_CLASSIFIER("gemini-3.5-flash", "Fast, high-efficiency model for claim diffing and initial triage"),
    IMPACT_ANALYZER("gemini-3.5-flash", "Strong reasoning model for multidimensional decision impact analysis"),
    ALERT_WRITER("gemini-3.5-flash", "Concise, actionable executive alert authoring"),
    REPORT_WRITER("gemini-3.5-flash", "Strategic intelligence synthesis for Chief of Staff briefings")
}

data class EvaluatedEvidence(
    val url: String,
    val title: String,
    val domain: String,
    val extractedFinding: String,
    val credibility: Float = 0.9f,
    val isContradictory: Boolean = false
)

data class ChangeEvaluationResult(
    val changeType: ChangeType,
    val significance: Significance,
    val impact: ImpactLevel,
    val summary: String,
    val oldClaimId: String? = null,
    val oldClaimText: String? = null,
    val newClaimText: String,
    val evidenceSourceIds: List<String> = emptyList(),
    val evidenceSources: List<EvaluatedEvidence> = emptyList(),
    val affectedDecisionIds: List<String> = emptyList(),
    val affectedMemoryIds: List<String> = emptyList(),
    val confidence: Float = 0.85f,
    val requiresAlert: Boolean = false,
    val suppressionReason: String? = null,
    val impactAnalysis: DecisionImpactEvaluation? = null
)

data class DecisionImpactEvaluation(
    val contradictsExistingClaim: Boolean = false,
    val weakensOldDecision: Boolean = false,
    val strengthensOldDecision: Boolean = false,
    val introducesNewRisk: Boolean = false,
    val introducesNewOpportunity: Boolean = false,
    val invalidatesAssumption: Boolean = false,
    val affectsMonitoredCompetitor: Boolean = false,
    val affectsRegulations: Boolean = false,
    val affectsCostPricingOrMarketSize: Boolean = false,
    val affectedDecisionTitle: String? = null,
    val rationale: String = "",
    val recommendedNextAction: String = ""
)

data class SmartAlertData(
    val id: String = UUID.randomUUID().toString(),
    val monitoringTopicId: String,
    val changeId: String,
    val priority: String, // critical, high, normal, low
    val topicTitle: String,
    val whatChanged: String,
    val evidence: List<String>,
    val whyItMatters: String,
    val affectedProjectName: String,
    val affectedDecisionTitle: String?,
    val recommendedAction: String,
    val confidence: Float
)

data class IntelligenceReportData(
    val id: String = UUID.randomUUID().toString(),
    val generatedAt: Long = System.currentTimeMillis(),
    val period: String = "Weekly Surveillance Digest",
    val projectId: String,
    val executiveSummary: String = "Continuous autonomous monitoring of strategic hypotheses, competitor movements, and regulatory policy shifts.",
    val newSourcesDiscovered: List<SourceEntity> = emptyList(),
    val importantChanges: List<ChangeEntity> = emptyList(),
    val affectedDecisions: List<DecisionEntity> = emptyList(),
    val openRisks: List<String> = emptyList(),
    val openOpportunities: List<String> = emptyList(),
    val suggestedActions: List<String> = emptyList(),
    val suppressedChanges: List<Pair<String, String>> = emptyList(),
    val suppressedChangesWithReason: List<Pair<String, String>> = suppressedChanges
)
