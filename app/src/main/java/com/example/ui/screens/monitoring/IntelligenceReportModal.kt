package com.example.ui.screens.monitoring

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ai.monitoring.IntelligenceReportData
import com.example.ui.theme.*

@Composable
fun IntelligenceReportModal(
    report: IntelligenceReportData?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
        ) {
            if (report == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyanAccent)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Chief of Staff Intelligence Digest",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "Surveillance period: ${report.period} • High-signal synthesis",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Divider(color = SlateBorder, modifier = Modifier.padding(vertical = 10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Executive Summary
                        Surface(
                            color = SlateSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.executive_summary),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = CyanAccent)
                                )
                                Text(
                                    text = report.executiveSummary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        // Important Changes
                        if (report.importantChanges.isNotEmpty()) {
                            Text(
                                text = "Meaningful Intelligence Changes (${report.importantChanges.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            report.importantChanges.forEach { change ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(change.summary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text("Impact: ${change.impact.uppercase()} • Significance: ${change.significance.uppercase()}", style = MaterialTheme.typography.labelSmall, color = AmberUncertainty)
                                    }
                                }
                            }
                        }

                        // Affected Decisions
                        if (report.affectedDecisions.isNotEmpty()) {
                            Text(
                                text = "Impacted Strategic Decisions",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            report.affectedDecisions.forEach { dec ->
                                Surface(
                                    color = AmberUncertaintyBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, AmberUncertainty.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(dec.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                        Text("Current Status: ${dec.status.uppercase()}", style = MaterialTheme.typography.labelSmall, color = AmberUncertainty)
                                        Text("Assumptions: ${dec.assumptions}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }

                        // Open Risks
                        if (report.openRisks.isNotEmpty()) {
                            Text(
                                text = "Open Strategic Risks",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = RoseContradicted)
                            )
                            report.openRisks.forEach { risk ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = RoseContradicted, modifier = Modifier.size(16.dp))
                                    Text(risk, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        // Emerging Opportunities
                        if (report.openOpportunities.isNotEmpty()) {
                            Text(
                                text = "Emerging Strategic Opportunities",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldVerified)
                            )
                            report.openOpportunities.forEach { opp ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                                    Text(opp, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        // Suggested Actions
                        if (report.suggestedActions.isNotEmpty()) {
                            Text(
                                text = "Recommended Next Actions",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            report.suggestedActions.forEach { act ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ArrowForward, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Text(act, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        // Suppressed Changes (Transparency Feature)
                        if (report.suppressedChanges.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.VolumeMute, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Suppressed Updates (Noise Filtered to Preserve Silence)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextMuted)
                                        )
                                    }
                                    report.suppressedChanges.forEach { (change, reason) ->
                                        Text("• $change — Reason: $reason", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
