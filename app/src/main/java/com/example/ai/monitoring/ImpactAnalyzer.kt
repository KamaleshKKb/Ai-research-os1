package com.example.ai.monitoring

import com.example.data.model.ClaimEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.MemoryEntity

class ImpactAnalyzer(
    private val modelRouter: ModelRouter = ModelRouter()
) {

    fun analyzeImpactOnDecisions(
        change: ChangeEvaluationResult,
        decisions: List<DecisionEntity>,
        memories: List<MemoryEntity>,
        claims: List<ClaimEntity>
    ): List<DecisionImpactEvaluation> {
        val affectedDecisions = decisions.filter { it.id in change.affectedDecisionIds }
        if (affectedDecisions.isEmpty()) {
            return emptyList()
        }

        return affectedDecisions.map { decision ->
            val isContradictory = change.changeType == ChangeType.CONTRADICTS_EXISTING
            val isRegulatory = change.summary.contains("policy", ignoreCase = true) ||
                    change.summary.contains("regulation", ignoreCase = true) ||
                    change.summary.contains("government", ignoreCase = true)

            DecisionImpactEvaluation(
                contradictsExistingClaim = isContradictory,
                weakensOldDecision = isContradictory,
                strengthensOldDecision = change.changeType == ChangeType.CONFIRMS_EXISTING,
                introducesNewRisk = isContradictory,
                introducesNewOpportunity = !isContradictory && isRegulatory,
                invalidatesAssumption = decision.assumptions.isNotBlank() && isContradictory,
                affectsMonitoredCompetitor = change.summary.contains("competitor", ignoreCase = true),
                affectsRegulations = isRegulatory,
                affectsCostPricingOrMarketSize = change.summary.contains("market", ignoreCase = true) ||
                        change.summary.contains("price", ignoreCase = true) ||
                        change.summary.contains("$"),
                affectedDecisionTitle = decision.title,
                rationale = "Your decision '${decision.title}' assumed: '${decision.assumptions.take(90)}'. This update directly shifts risk calculus and feasibility.",
                recommendedNextAction = "Flagged for strategic review. Re-evaluate options and verify new primary sources before capital allocation."
            )
        }
    }
}
