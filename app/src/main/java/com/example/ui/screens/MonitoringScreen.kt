package com.example.ui.screens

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
import com.example.data.model.*
import com.example.ui.screens.monitoring.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitoringScreen(
    topics: List<MonitoringTopicEntity>,
    changes: List<ChangeEntity>,
    notifications: List<InAppNotificationEntity>,
    unreadAlertsCount: Int,
    claims: List<ClaimEntity>,
    decisions: List<DecisionEntity>,
    isCheckRunning: Boolean,
    onTriggerCheck: (MonitoringTopicEntity, simulateContradiction: Boolean) -> Unit,
    onTogglePause: (MonitoringTopicEntity) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onDeleteTopic: (String) -> Unit,
    onCreateTopic: (topic: String, description: String, reason: String, priority: String, frequency: String, keywords: String, relatedDecisionId: String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onNotificationActionTaken: (String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenIntelligenceReport: () -> Unit,
    prefillTitle: String = "",
    prefillReason: String = "",
    prefillDecisionId: String = "",
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showNotificationModal by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("TOPICS") } // TOPICS, TIMELINE
    var selectedTimelineTopicId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefillTitle) {
        if (prefillTitle.isNotBlank()) {
            showCreateDialog = true
        }
    }

    if (showCreateDialog) {
        CreateMonitoringTopicDialog(
            initialTopic = prefillTitle,
            initialReason = prefillReason,
            initialDecisionId = prefillDecisionId,
            availableDecisions = decisions,
            onDismiss = { showCreateDialog = false },
            onSubmit = { top, desc, reas, prio, freq, kw, decId ->
                onCreateTopic(top, desc, reas, prio, freq, kw, decId)
                showCreateDialog = false
            }
        )
    }

    if (showNotificationModal) {
        NotificationCenterModal(
            notifications = notifications,
            onDismiss = { showNotificationModal = false },
            onMarkRead = onMarkNotificationRead,
            onActionTaken = onNotificationActionTaken,
            onDeleteNotification = onDeleteNotification,
            onClearAll = onClearAllNotifications
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Persistent Monitoring",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Continuous automated surveillance. Alerts only on material strategic drift.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Chief of Staff Briefing Button
                OutlinedButton(
                    onClick = onOpenIntelligenceReport,
                    modifier = Modifier.testTag("open_intelligence_report_btn")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Briefing", style = MaterialTheme.typography.labelSmall)
                }

                // Smart Alerts Bell
                Button(
                    onClick = { showNotificationModal = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (unreadAlertsCount > 0) RoseContradicted else SlateSurfaceVariant
                    ),
                    modifier = Modifier.testTag("open_notifications_btn")
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                    if (unreadAlertsCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$unreadAlertsCount", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Action Toolbar & Stats Bar
        Surface(
            color = SlateSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        Text("ACTIVE TOPICS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${topics.count { it.status == "active" }} / ${topics.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("DRIFTS DETECTED", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${changes.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (changes.isNotEmpty()) AmberUncertainty else TextPrimary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val anyActive = topics.any { it.status == "active" }
                    TextButton(
                        onClick = { if (anyActive) onPauseAll() else onResumeAll() },
                        modifier = Modifier.testTag("global_pause_all_btn")
                    ) {
                        Icon(
                            imageVector = if (anyActive) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (anyActive) "Pause All" else "Resume All", style = MaterialTheme.typography.labelSmall)
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("add_topic_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Topic", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // View Tabs: Surveillance Topics vs Change Timeline
        TabRow(
            selectedTabIndex = if (selectedTab == "TOPICS") 0 else 1,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = CyanAccent
        ) {
            Tab(
                selected = selectedTab == "TOPICS",
                onClick = { selectedTab = "TOPICS" },
                text = { Text("Surveillance Topics (${topics.size})") },
                modifier = Modifier.testTag("monitoring_topics_tab")
            )
            Tab(
                selected = selectedTab == "TIMELINE",
                onClick = { selectedTab = "TIMELINE" },
                text = { Text("Change Timeline (${changes.size})") },
                modifier = Modifier.testTag("change_timeline_tab")
            )
        }

        if (isCheckRunning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CyanAccent)
        }

        // Content
        if (selectedTab == "TOPICS") {
            if (topics.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No Monitoring Topics Established", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Set up automated background research to track markets and decisions.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { showCreateDialog = true }) {
                            Text("Create First Topic")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(topics) { topic ->
                        val alertsForTopic = notifications.count { it.monitoringTopicId == topic.id && it.readAt == null }
                        MonitoringTopicCard(
                            topic = topic,
                            alertsCount = alertsForTopic,
                            onTriggerCheck = onTriggerCheck,
                            onTogglePause = onTogglePause,
                            onViewTimeline = {
                                selectedTimelineTopicId = topic.id
                                selectedTab = "TIMELINE"
                            },
                            onDeleteTopic = onDeleteTopic
                        )
                    }
                }
            }
        } else {
            ChangeTimelineView(
                changes = changes,
                topics = topics,
                claims = claims,
                decisions = decisions,
                selectedTopicId = selectedTimelineTopicId,
                onSelectTopic = { selectedTimelineTopicId = it },
                onMarkRead = onMarkNotificationRead,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
