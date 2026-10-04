package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.*
import com.example.services.VoiceInputHelper
import com.example.ui.components.ConfidenceGauge
import com.example.ui.components.MetricCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.NavigationTab

@Composable
fun DashboardScreen(
    activeProject: ProjectEntity?,
    reports: List<ResearchReportEntity>,
    memories: List<MemoryEntity>,
    claims: List<ClaimEntity>,
    monitoring: List<MonitoringItemEntity> = emptyList(),
    decisions: List<DecisionEntity>,
    audits: List<ActionAuditEntity>,
    monitoringTopics: List<MonitoringTopicEntity> = emptyList(),
    changes: List<ChangeEntity> = emptyList(),
    unreadAlertsCount: Int = 0,
    onNavigateTab: (NavigationTab) -> Unit,
    onSelectReport: (ResearchReportEntity) -> Unit,
    onQuickSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickQuery by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val recognizedText = VoiceInputHelper.extractText(result.resultCode, result.data)
        if (!recognizedText.isNullOrBlank()) {
            quickQuery = recognizedText
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        // Tagline & Intelligence Mission Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = CyanAccent.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "INTELLIGENCE OPERATING SYSTEM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = CyanAccent
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "${stringResource(R.string.dashboard_headline)}\n${stringResource(R.string.dashboard_subline)}\n${stringResource(R.string.dashboard_tagline)}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 28.sp
                        )
                    )

                    Text(
                        text = "Memory + Evidence + Research + Decision Support + Monitoring + Safe Action.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Quick Launch Research Query Box
                    OutlinedTextField(
                        value = quickQuery,
                        onValueChange = { quickQuery = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.research_placeholder),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        try {
                                            speechLauncher.launch(VoiceInputHelper.createSpeechIntent())
                                        } catch (_: Exception) {
                                        }
                                    },
                                    modifier = Modifier.testTag("dashboard_voice_btn")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voice Input", tint = CyanAccent)
                                }
                                IconButton(
                                    onClick = {
                                        if (quickQuery.isNotBlank()) {
                                            onQuickSearch(quickQuery)
                                            quickQuery = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("dashboard_research_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.execute_research), tint = CyanAccent)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_research_input")
                    )
                }
            }
        }

        // Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    label = stringResource(R.string.verified_claims),
                    value = "${claims.size}",
                    icon = Icons.Default.VerifiedUser,
                    iconColor = EmeraldVerified,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = stringResource(R.string.codified_memories),
                    value = "${memories.filter { !it.isInvalidated }.size}",
                    icon = Icons.Default.Memory,
                    iconColor = IndigoMemory,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeCount = monitoringTopics.count { it.status == "active" }.coerceAtLeast(monitoring.size)
                MetricCard(
                    label = stringResource(R.string.active_surveillance),
                    value = "$activeCount",
                    icon = Icons.Default.Sensors,
                    iconColor = AmberUncertainty,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = if (unreadAlertsCount > 0) stringResource(R.string.unread_drift_alerts) else "Drifts Detected",
                    value = if (unreadAlertsCount > 0) "$unreadAlertsCount" else "${changes.size}",
                    icon = if (unreadAlertsCount > 0) Icons.Default.Warning else Icons.Default.Timeline,
                    iconColor = if (unreadAlertsCount > 0) RoseContradicted else CyanAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section: Recent Research Briefings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recent_research),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(onClick = { onNavigateTab(NavigationTab.RESEARCH) }) {
                    Text(stringResource(R.string.view_all), color = CyanAccent)
                }
            }
        }

        if (reports.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted)
                        Text("No research reports yet", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Enter a research query above to activate the Research Planner.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            items(reports.take(3)) { report ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectReport(report)
                            onNavigateTab(NavigationTab.RESEARCH)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = CyanAccentMuted.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "SYNTHESIZED REPORT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            ConfidenceGauge(score = report.confidenceScore)
                        }

                        Text(
                            text = report.query,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = report.executiveSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Section: Active Continuous Monitoring Alerts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Continuous Monitoring Feeds",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(onClick = { onNavigateTab(NavigationTab.MONITORING) }) {
                    Text("Manage", color = CyanAccent)
                }
            }
        }

        // Section: Continuous Monitoring & Surveillance
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Continuous Surveillance",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (unreadAlertsCount > 0) {
                        Surface(
                            color = RoseContradictedBg,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "$unreadAlertsCount UNREAD ALERTS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = RoseContradicted),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                TextButton(onClick = { onNavigateTab(NavigationTab.MONITORING) }) {
                    Text("Surveillance Hub", color = CyanAccent)
                }
            }
        }

        if (monitoringTopics.isNotEmpty()) {
            items(monitoringTopics.take(2)) { topic ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateTab(NavigationTab.MONITORING) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AmberUncertainty.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, tint = AmberUncertainty, modifier = Modifier.size(20.dp))
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = topic.topic,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (topic.reason.isNotBlank()) topic.reason else "Autonomous scheduled surveillance",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            color = if (topic.status == "active") EmeraldVerifiedBg else SlateSurfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = topic.frequency.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (topic.status == "active") EmeraldVerified else TextMuted
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        } else if (monitoring.isNotEmpty()) {
            items(monitoring.take(2)) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AmberUncertainty.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, tint = AmberUncertainty, modifier = Modifier.size(20.dp))
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = item.topic,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.lastMeaningfulChange,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            color = if (item.notificationStatus == "NEW_ALERT") RoseContradictedBg else EmeraldVerifiedBg,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (item.notificationStatus == "NEW_ALERT") "ALERT" else "SYNCED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.notificationStatus == "NEW_ALERT") RoseContradicted else EmeraldVerified
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section: Safe Action Audit Log (Levels 0, 1, 2)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Safe Action Audit Trail",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    color = EmeraldVerifiedBg,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "ZERO AUTONOMOUS RISK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = EmeraldVerified
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (audits.isNotEmpty()) {
            items(audits.take(2)) { audit ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = when (audit.actionLevel) {
                                2 -> RoseContradictedBg
                                1 -> AmberUncertaintyBg
                                else -> CyanAccent.copy(alpha = 0.15f)
                            },
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "LVL ${audit.actionLevel}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = when (audit.actionLevel) {
                                        2 -> RoseContradicted
                                        1 -> AmberUncertainty
                                        else -> CyanAccent
                                    }
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = audit.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Sig: #${audit.auditSignature} • ${audit.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
