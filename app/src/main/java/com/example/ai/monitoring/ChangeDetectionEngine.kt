package com.example.ai.monitoring

import com.example.data.model.ClaimEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.MemoryEntity
import java.util.Locale

class ChangeDetectionEngine(
    private val modelRouter: ModelRouter = ModelRouter()
) {

    companion object {
        private val STOP_WORDS = setOf(
            "the", "is", "at", "which", "on", "a", "an", "and", "or", "in", "to", "for",
            "of", "with", "as", "by", "that", "this", "it", "from", "are", "was", "were"
        )

        private val CONTRADICTION_KEYWORDS = listOf(
            "ban", "banned", "prohibit", "cancelled", "repealed", "revoked", "delayed",
            "postponed", "declined", "fell", "dropped", "contraction", "shrink", "reversal",
            "overturned", "vetoed", "opposed", "halted", "downward", "terminated", "invalid"
        )

        private val CONFIRMATION_KEYWORDS = listOf(
            "confirmed", "corroborated", "accelerated", "reaffirmed", "reiterated",
            "validated", "endorsed", "aligned", "consistent", "approved as planned"
        )

        private val REGULATORY_POLICY_KEYWORDS = listOf(
            "policy", "regulation", "ministry", "framework", "mandate", "gazette",
            "accreditation", "compliance", "law", "act", "directive", "guideline"
        )
    }

    /**
     * Evaluates candidate new claims against existing project claims, decisions, and memories.
     */
    fun evaluateClaimsDiff(
        topicText: String,
        newFindings: List<EvaluatedEvidence>,
        existingClaims: List<ClaimEntity>,
        existingDecisions: List<DecisionEntity>,
        existingMemories: List<MemoryEntity>
    ): List<ChangeEvaluationResult> {
        if (newFindings.isEmpty()) {
            return listOf(
                ChangeEvaluationResult(
                    changeType = ChangeType.NO_CHANGE,
                    significance = Significance.TRIVIAL,
                    impact = ImpactLevel.NONE,
                    summary = "Surveillance cycle completed: No new information discovered.",
                    newClaimText = "No drift",
                    requiresAlert = false,
                    suppressionReason = "Zero variance across sources"
                )
            )
        }

        val evaluations = mutableListOf<ChangeEvaluationResult>()

        for (finding in newFindings) {
            val eval = evaluateSingleFinding(
                topicText = topicText,
                finding = finding,
                existingClaims = existingClaims,
                existingDecisions = existingDecisions,
                existingMemories = existingMemories
            )
            evaluations.add(eval)
        }

        return evaluations
    }

    fun evaluateSingleFinding(
        topicText: String,
        finding: EvaluatedEvidence,
        existingClaims: List<ClaimEntity>,
        existingDecisions: List<DecisionEntity>,
        existingMemories: List<MemoryEntity>
    ): ChangeEvaluationResult {
        val findingText = finding.extractedFinding
        val findingWords = tokenize(findingText)

        // Find most closely matching claim based on keyword overlap
        var bestOverlap = 0
        var matchedClaim: ClaimEntity? = null
        for (claim in existingClaims) {
            val claimWords = tokenize(claim.claimText)
            val overlap = findingWords.intersect(claimWords).size
            if (overlap > bestOverlap) {
                bestOverlap = overlap
                matchedClaim = claim
            }
        }

        // Check for explicit contradiction
        val hasContradictionKeyword = CONTRADICTION_KEYWORDS.any { findingText.contains(it, ignoreCase = true) }
        val isExplicitContradiction = finding.isContradictory || hasContradictionKeyword

        // Check for policy / regulation shift
        val isRegulatoryEvent = REGULATORY_POLICY_KEYWORDS.any { findingText.contains(it, ignoreCase = true) }

        // Find related decisions
        val relatedDecisions = existingDecisions.filter { decision ->
            val decWords = tokenize("${decision.title} ${decision.question} ${decision.assumptions}")
            val shared = decWords.intersect(findingWords)
            shared.size >= 2 || (topicText.isNotBlank() && decWords.intersect(tokenize(topicText)).size >= 2)
        }

        val relatedMemories = existingMemories.filter { mem ->
            val memWords = tokenize(mem.content)
            memWords.intersect(findingWords).size >= 3
        }

        // Determine Change Type & Significance
        val changeType: ChangeType
        val significance: Significance
        val impact: ImpactLevel

        if (bestOverlap >= 3 && isExplicitContradiction) {
            changeType = ChangeType.CONTRADICTS_EXISTING
            significance = Significance.MAJOR
            impact = if (relatedDecisions.isNotEmpty()) ImpactLevel.AFFECTS_DECISIONS else ImpactLevel.AFFECTS_RESEARCH
        } else if (bestOverlap >= 4 && !isExplicitContradiction) {
            val hasNumbersDiff = containsNumbers(findingText) && matchedClaim?.claimText?.let { containsNumbers(it) } == true
            if (hasNumbersDiff && findingText != matchedClaim?.claimText) {
                changeType = ChangeType.UPDATES_EXISTING
                significance = Significance.MODERATE
                impact = if (relatedDecisions.isNotEmpty()) ImpactLevel.AFFECTS_DECISIONS else ImpactLevel.INFORMATIONAL
            } else {
                changeType = ChangeType.CONFIRMS_EXISTING
                significance = Significance.MINOR
                impact = ImpactLevel.INFORMATIONAL
            }
        } else if (isRegulatoryEvent) {
            changeType = ChangeType.NEW_INFORMATION
            significance = Significance.MAJOR
            impact = if (relatedDecisions.isNotEmpty()) ImpactLevel.AFFECTS_DECISIONS else ImpactLevel.AFFECTS_STRATEGY
        } else if (bestOverlap == 0 && findingWords.size >= 5) {
            changeType = ChangeType.NEW_INFORMATION
            significance = Significance.MODERATE
            impact = ImpactLevel.AFFECTS_RESEARCH
        } else {
            // Minor or trivial drift
            changeType = ChangeType.NO_CHANGE
            significance = Significance.TRIVIAL
            impact = ImpactLevel.NONE
        }

        // Critical Rule: Notification must happen only when:
        // (1) significance is MODERATE or above (level >= 3), AND
        // (2) impact affects decisions, strategy, or research with decisions linked
        val affectsDecisionOrStrategy = impact == ImpactLevel.AFFECTS_DECISIONS ||
                impact == ImpactLevel.AFFECTS_STRATEGY ||
                (impact == ImpactLevel.AFFECTS_RESEARCH && relatedDecisions.isNotEmpty())

        val requiresAlert = significance.level >= Significance.MODERATE.level && affectsDecisionOrStrategy

        val suppressionReason = if (!requiresAlert) {
            when {
                significance == Significance.TRIVIAL -> "Suppressed: Trivial variance with no operational consequence"
                significance == Significance.MINOR -> "Suppressed: Minor confirmation or corroboration with existing claims"
                !affectsDecisionOrStrategy -> "Suppressed: Moderate finding but does not impact current decisions or strategy"
                else -> "Suppressed: Does not meet high-signal alert threshold"
            }
        } else null

        // Impact Evaluation
        val impactEvaluation = DecisionImpactEvaluation(
            contradictsExistingClaim = changeType == ChangeType.CONTRADICTS_EXISTING,
            weakensOldDecision = isExplicitContradiction && relatedDecisions.isNotEmpty(),
            strengthensOldDecision = changeType == ChangeType.CONFIRMS_EXISTING && relatedDecisions.isNotEmpty(),
            introducesNewRisk = isExplicitContradiction,
            introducesNewOpportunity = !isExplicitContradiction && isRegulatoryEvent,
            invalidatesAssumption = isExplicitContradiction && matchedClaim != null,
            affectsMonitoredCompetitor = findingText.contains("competitor", ignoreCase = true),
            affectsRegulations = isRegulatoryEvent,
            affectsCostPricingOrMarketSize = findingText.contains("price", ignoreCase = true) ||
                    findingText.contains("market", ignoreCase = true) ||
                    findingText.contains("$") || findingText.contains("bdt", ignoreCase = true),
            affectedDecisionTitle = relatedDecisions.firstOrNull()?.title,
            rationale = when {
                changeType == ChangeType.CONTRADICTS_EXISTING -> "Directly conflicts with stored premise '${matchedClaim?.claimText?.take(80)}...'. Weaker evidence basis for existing plan."
                isRegulatoryEvent -> "New formal framework introduces compliance timeline updates or licensing incentives."
                else -> "Incremental market evolution corroborated by recent reporting."
            },
            recommendedNextAction = when {
                changeType == ChangeType.CONTRADICTS_EXISTING -> "Re-evaluate launch timeline and audit core risk factors."
                isRegulatoryEvent -> "Review regulatory assumptions and prepare compliance documentation."
                else -> "Log intelligence in dossier."
            }
        )

        return ChangeEvaluationResult(
            changeType = changeType,
            significance = significance,
            impact = impact,
            summary = findingText,
            oldClaimId = matchedClaim?.id,
            oldClaimText = matchedClaim?.claimText,
            newClaimText = findingText,
            evidenceSources = listOf(finding),
            affectedDecisionIds = relatedDecisions.map { it.id },
            affectedMemoryIds = relatedMemories.map { it.id },
            confidence = finding.credibility,
            requiresAlert = requiresAlert,
            suppressionReason = suppressionReason,
            impactAnalysis = impactEvaluation
        )
    }

    private fun tokenize(text: String): Set<String> {
        return text.lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z0-9]+"))
            .filter { it.length > 2 && it !in STOP_WORDS }
            .toSet()
    }

    private fun containsNumbers(text: String): Boolean {
        return text.any { it.isDigit() }
    }
}
