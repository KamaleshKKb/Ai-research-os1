package com.example.ui.screens.monitoring

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DecisionEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMonitoringTopicDialog(
    initialTopic: String = "",
    initialReason: String = "",
    initialDecisionId: String = "",
    availableDecisions: List<DecisionEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSubmit: (topic: String, description: String, reason: String, priority: String, frequency: String, keywords: String, relatedDecisionId: String) -> Unit
) {
    var topic by remember { mutableStateOf(initialTopic) }
    var description by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf(initialReason) }
    var priority by remember { mutableStateOf("high") }
    var frequency by remember { mutableStateOf("weekly") }
    var keywords by remember { mutableStateOf("") }
    var selectedDecisionId by remember { mutableStateOf(initialDecisionId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Establish Continuous Topic Surveillance", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "The Persistent Monitoring Engine autonomously scans sources on cadence and flags only meaningful anomalies. Silence is maintained for routine updates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic to Monitor *") },
                    placeholder = { Text("e.g. AI education market in Bangladesh") },
                    modifier = Modifier.fillMaxWidth().testTag("monitoring_topic_title_input")
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Strategic Reason *") },
                    placeholder = { Text("e.g. Planning to launch an AI education business by 2027") },
                    modifier = Modifier.fillMaxWidth().testTag("monitoring_topic_reason_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description & Surveillance Strategy") },
                    placeholder = { Text("Continuous multi-query regulatory & competitor diff") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("Keywords / Monitored Entities") },
                    placeholder = { Text("EdTech, Ministry of Education, NCTB, pricing, subsidies") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Priority Level", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("critical", "high", "normal", "low").forEach { prio ->
                        FilterChip(
                            selected = priority == prio,
                            onClick = { priority = prio },
                            label = { Text(prio.uppercase()) }
                        )
                    }
                }

                Text("Surveillance Frequency", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("hourly", "daily", "weekly", "monthly").forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.uppercase()) }
                        )
                    }
                }

                if (availableDecisions.isNotEmpty()) {
                    Text("Link to Strategic Decision", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        availableDecisions.forEach { decision ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = selectedDecisionId == decision.id,
                                    onClick = {
                                        selectedDecisionId = if (selectedDecisionId == decision.id) "" else decision.id
                                    }
                                )
                                Text(
                                    text = decision.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (topic.isNotBlank()) {
                        onSubmit(
                            topic.trim(),
                            description.ifBlank { "Continuous multi-query surveillance on $topic" },
                            reason.ifBlank { "Strategic initiative surveillance" },
                            priority,
                            frequency,
                            keywords,
                            selectedDecisionId
                        )
                    }
                },
                enabled = topic.isNotBlank(),
                modifier = Modifier.testTag("submit_create_monitoring_topic_btn")
            ) {
                Text("Start Monitoring")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
