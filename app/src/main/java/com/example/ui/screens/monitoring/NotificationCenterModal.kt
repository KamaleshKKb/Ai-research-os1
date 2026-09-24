package com.example.ui.screens.monitoring

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.InAppNotificationEntity
import com.example.ui.theme.*

@Composable
fun NotificationCenterModal(
    notifications: List<InAppNotificationEntity>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onActionTaken: (String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onClearAll: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Smart Alerts Center",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Actionable intelligence drift alerts. Only significant impacts surfaced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                if (notifications.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val unread = notifications.count { it.readAt == null }
                        Text(
                            text = "$unread Unread",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent
                        )

                        TextButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("clear_all_notifications_btn")
                        ) {
                            Text("Clear All", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (notifications.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Zero Alert Backlog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("All active strategic assumptions holding true.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notifications) { alert ->
                            val isCritical = alert.priority in listOf("critical", "high")
                            val prioColor = when (alert.priority.lowercase()) {
                                "critical" -> RoseContradicted
                                "high" -> AmberUncertainty
                                "normal" -> CyanAccent
                                else -> TextMuted
                            }

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (alert.readAt == null) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (alert.readAt == null && isCritical) prioColor else SlateBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notification_card_${alert.id.take(6)}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(color = prioColor.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                                            Text(
                                                text = "${alert.priority.uppercase()} ALERT",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = prioColor),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteNotification(alert.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Dismiss", tint = TextMuted, modifier = Modifier.size(14.dp))
                                        }
                                    }

                                    Text(
                                        text = alert.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )

                                    Text(
                                        text = alert.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // Action buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (alert.actionsTakenAt == null) {
                                            Button(
                                                onClick = { onActionTaken(alert.id) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("action_taken_btn_${alert.id.take(6)}")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Action Taken", style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else {
                                            Text(
                                                text = "✓ Action Recorded",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldVerified,
                                                modifier = Modifier.padding(end = 8.dp)
                                            )
                                        }

                                        if (alert.readAt == null) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            TextButton(
                                                onClick = { onMarkRead(alert.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("Mark Read", style = MaterialTheme.typography.labelSmall)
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
