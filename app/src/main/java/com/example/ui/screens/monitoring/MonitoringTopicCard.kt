package com.example.ui.screens.monitoring

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import com.example.data.model.MonitoringTopicEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MonitoringTopicCard(
    topic: MonitoringTopicEntity,
    alertsCount: Int = 0,
    onTriggerCheck: (MonitoringTopicEntity, simulateContradiction: Boolean) -> Unit,
    onTogglePause: (MonitoringTopicEntity) -> Unit,
    onViewTimeline: (MonitoringTopicEntity) -> Unit,
    onDeleteTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
    var showScanMenu by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (alertsCount > 0) RoseContradicted.copy(alpha = 0.5f) else SlateBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Priority, Cadence, Status, Alerts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val prioColor = when (topic.priority.lowercase()) {
                        "critical" -> RoseContradicted
                        "high" -> AmberUncertainty
                        "normal" -> CyanAccent
                        else -> TextMuted
                    }
                    Surface(
                        color = prioColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = topic.priority.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = prioColor),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        color = if (topic.status == "active") EmeraldVerifiedBg else SlateBorder,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = topic.status.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = if (topic.status == "active") EmeraldVerified else TextMuted
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (alertsCount > 0) {
                    Surface(
                        color = RoseContradictedBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = RoseContradicted, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$alertsCount Alert(s)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = RoseContradicted)
                            )
                        }
                    }
                }
            }

            // Topic Name
            Text(
                text = topic.topic,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            // Reason
            if (topic.reason.isNotBlank()) {
                Text(
                    text = "Why watching: \"${topic.reason}\"",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }

            // Cadence & Schedule Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cadence: ${topic.frequency.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )

                topic.nextCheckAt?.let { nextCheck ->
                    Text(
                        text = "Next: ${dateFormat.format(Date(nextCheck))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            topic.lastCheckedAt?.let { lastCheck ->
                Text(
                    text = "Last checked: ${dateFormat.format(Date(lastCheck))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onViewTimeline(topic) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("view_timeline_btn_${topic.id.take(6)}")
                    ) {
                        Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Timeline", style = MaterialTheme.typography.labelSmall)
                    }

                    TextButton(
                        onClick = { onTogglePause(topic) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("pause_toggle_btn_${topic.id.take(6)}")
                    ) {
                        Icon(
                            imageVector = if (topic.status == "active") Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (topic.status == "active") "Pause" else "Resume", style = MaterialTheme.typography.labelSmall)
                    }

                    IconButton(
                        onClick = { onDeleteTopic(topic.id) },
                        modifier = Modifier.size(32.dp).testTag("delete_topic_btn_${topic.id.take(6)}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }

                Box {
                    Button(
                        onClick = { showScanMenu = true },
                        enabled = topic.status == "active",
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("scan_now_btn_${topic.id.take(6)}")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan Now", style = MaterialTheme.typography.labelSmall)
                    }

                    DropdownMenu(
                        expanded = showScanMenu,
                        onDismissRequest = { showScanMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Standard Surveillance Scan") },
                            onClick = {
                                showScanMenu = false
                                onTriggerCheck(topic, false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Simulate Contradictory Source (Test 3)") },
                            onClick = {
                                showScanMenu = false
                                onTriggerCheck(topic, true)
                            }
                        )
                    }
                }
            }
        }
    }
}
