package com.example.ui.screens.monitoring

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChangeEntity
import com.example.data.model.ClaimEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.MonitoringTopicEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChangeTimelineView(
    changes: List<ChangeEntity>,
    topics: List<MonitoringTopicEntity>,
    claims: List<ClaimEntity>,
    decisions: List<DecisionEntity>,
    selectedTopicId: String? = null,
    onSelectTopic: (String?) -> Unit,
    onMarkRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredChanges = remember(changes, selectedTopicId) {
        if (selectedTopicId != null) changes.filter { it.monitoringTopicId == selectedTopicId } else changes
    }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Filter bar for topics
        if (topics.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTopicId == null,
                    onClick = { onSelectTopic(null) },
                    label = { Text("All Topics (${changes.size})") }
                )
                topics.forEach { t ->
                    FilterChip(
                        selected = selectedTopicId == t.id,
                        onClick = { onSelectTopic(if (selectedTopicId == t.id) null else t.id) },
                        label = { Text(t.topic.take(24)) }
                    )
                }
            }
        }

        if (filteredChanges.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No changes detected yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Silence is maintained until empirical drift exceeds the significance threshold.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredChanges) { change ->
                    var expanded by remember { mutableStateOf(false) }
                    val matchedClaim = claims.firstOrNull { it.id == change.oldClaimIds }
                    val matchedDecision = decisions.firstOrNull { it.id in change.affectedDecisionIds.split(",") }

                    val sigColor = when (change.significance.lowercase()) {
                        "critical" -> RoseContradicted
                        "major" -> RoseContradicted
                        "moderate" -> AmberUncertainty
                        "minor" -> CyanAccent
                        else -> TextMuted
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (change.significance in listOf("major", "critical")) sigColor.copy(alpha = 0.5f) else SlateBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded }
                            .testTag("change_card_${change.id.take(6)}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Header: Badges & Timestamp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(color = sigColor.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = change.significance.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = sigColor),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = change.changeType.replace("_", " ").uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = dateFormat.format(Date(change.detectedAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }

                            // Summary
                            Text(
                                text = change.summary,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )

                            // Confidence & Impact tag
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Impact: ${change.impact.replace("_", " ").uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )

                                Text(
                                    text = "Confidence: ${(change.confidence * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }

                            // Expandable Details
                            AnimatedVisibility(visible = expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Divider(color = SlateBorder)

                                    if (matchedClaim != null) {
                                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("PREVIOUS STORED CLAIM", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)
                                                Text(matchedClaim.claimText, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }

                                    if (matchedDecision != null) {
                                        Surface(color = AmberUncertaintyBg, shape = RoundedCornerShape(6.dp)) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("AFFECTED STRATEGIC DECISION", style = MaterialTheme.typography.labelSmall, color = AmberUncertainty, fontWeight = FontWeight.Bold)
                                                Text(matchedDecision.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                                Text("Assumed: \"${matchedDecision.assumptions}\"", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                        }
                                    }

                                    if (change.evidenceSourceIds.isNotBlank()) {
                                        Text("Evidence Sources:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text(change.evidenceSourceIds, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                                    }

                                    if (change.readAt == null) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = { onMarkRead(change.id) }) {
                                                Text("Mark as Read")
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
    }
}
