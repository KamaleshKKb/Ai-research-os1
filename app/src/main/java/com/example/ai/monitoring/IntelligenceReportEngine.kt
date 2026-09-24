package com.example.ai.monitoring

import com.example.data.model.ChangeEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.SourceEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IntelligenceReportEngine(
    private val modelRouter: ModelRouter = ModelRouter()
) {

    fun generateExecutiveDigest(
        projectId: String,
        sources: List<SourceEntity>,
        changes: List<ChangeEntity>,
        decisions: List<DecisionEntity>,
        suppressedChanges: List<Pair<String, String>>
    ): IntelligenceReportData {
        val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)
        val todayStr = dateFormat.format(Date())

        val significantChanges = changes.filter {
            it.significance in listOf("moderate", "major", "critical")
        }

        val affectedDecisionIds = significantChanges.flatMap {
            it.affectedDecisionIds.split(",").map { id -> id.trim() }
        }.toSet()

        val affectedDecisions = decisions.filter { it.id in affectedDecisionIds }

        val openRisks = mutableListOf<String>()
        val openOpportunities = mutableListOf<String>()
        val suggestedActions = mutableListOf<String>()

        for (change in significantChanges) {
            if (change.changeType == "contradicts_existing" || change.significance in listOf("major", "critical")) {
                openRisks.add("Empirical divergence in topic '${change.summary.take(60)}...': increases execution risk.")
            }
            if (change.summary.contains("policy", ignoreCase = true) ||
                change.summary.contains("support", ignoreCase = true) ||
                change.summary.contains("incentive", ignoreCase = true)
            ) {
                openOpportunities.add("Regulatory alignment window detected: potential institutional tailwinds.")
            }
        }

        if (affectedDecisions.isNotEmpty()) {
            suggestedActions.add("Schedule review for ${affectedDecisions.size} impacted strategic decision(s).")
        }
        suggestedActions.add("Audit newly cataloged primary sources against core financial model.")
        if (openRisks.isNotEmpty()) {
            suggestedActions.add("Formulate mitigation contingency for identified contradictory evidence.")
        }

        return IntelligenceReportData(
            period = "Executive Briefing for $todayStr",
            projectId = projectId,
            executiveSummary = "Surveillance digest analyzing ${significantChanges.size} verified shifts across active assumptions and empirical primary sources.",
            newSourcesDiscovered = sources.take(8),
            importantChanges = significantChanges.take(10),
            affectedDecisions = affectedDecisions,
            openRisks = if (openRisks.isEmpty()) listOf("No acute strategic headwinds identified in current surveillance window.") else openRisks.distinct(),
            openOpportunities = if (openOpportunities.isEmpty()) listOf("Baseline market expansion continues at historical rate.") else openOpportunities.distinct(),
            suggestedActions = suggestedActions.distinct(),
            suppressedChanges = suppressedChanges
        )
    }
}
