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
import androidx.compose.ui.unit.sp
import com.example.data.model.DecisionEntity
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecisionsScreen(
    decisions: List<DecisionEntity>,
    onCreateDecision: (String, String, String, String, String, String) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onMonitorDecision: ((DecisionEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newQuestion by remember { mutableStateOf("") }
    var newOptions by remember { mutableStateOf("") }
    var newRec by remember { mutableStateOf("") }
    var newAssumptions by remember { mutableStateOf("") }
    var newUncertainties by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Log Strategic Decision", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Decision Title") },
                        placeholder = { Text("e.g. Choose GTM Model for Bangladesh") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_decision_title_input")
                    )
                    OutlinedTextField(
                        value = newQuestion,
                        onValueChange = { newQuestion = it },
                        label = { Text("Core Strategic Question") },
                        placeholder = { Text("e.g. D2C Mobile App vs Public School Tender?") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newOptions,
                        onValueChange = { newOptions = it },
                        label = { Text("Options Comparison (Potential/Risk/Evidence)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newRec,
                        onValueChange = { newRec = it },
                        label = { Text("Recommendation") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onCreateDecision(
                                newTitle,
                                newQuestion,
                                newOptions.ifBlank { "Option A: Self-serve direct distribution\nOption B: Institutional RFP" },
                                newRec.ifBlank { "Deploy direct distribution first for rapid validation." },
                                newAssumptions.ifBlank { "Demographic growth holds steady." },
                                newUncertainties.ifBlank { "Mobile wallet fee structure." }
                            )
                            newTitle = ""
                            newQuestion = ""
                            newOptions = ""
                            newRec = ""
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("submit_decision_btn")
                ) {
                    Text("Save Decision")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Decision Support System",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Clear boundary between empirical evidence and recommendations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("add_decision_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Decision")
                }
            }
        }

        if (decisions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No decisions registered yet.", color = TextMuted)
                    }
                }
            }
        } else {
            items(decisions) { dec ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = when (dec.status.lowercase()) {
                                    "approved" -> EmeraldVerifiedBg
                                    "executed" -> CyanAccentMuted.copy(alpha = 0.2f)
                                    "needs_review" -> RoseContradictedBg
                                    "revised" -> IndigoMemoryBg
                                    "reversed", "rejected" -> RoseContradictedBg
                                    else -> AmberUncertaintyBg
                                },
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (dec.status == "needs_review") "⚠️ DRIFT: NEEDS REVIEW" else "STATUS: ${dec.status.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = when (dec.status.lowercase()) {
                                            "approved" -> EmeraldVerified
                                            "executed" -> CyanAccent
                                            "needs_review" -> RoseContradicted
                                            "revised" -> IndigoMemory
                                            "reversed", "rejected" -> RoseContradicted
                                            else -> AmberUncertainty
                                        }
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (dec.status == "needs_review") {
                                    Button(
                                        onClick = { onUpdateStatus(dec.id, "revised") },
                                        colors = ButtonDefaults.buttonColors(containerColor = IndigoMemory),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("Mark Revised", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else if (dec.status != "APPROVED") {
                                    FilledTonalButton(
                                        onClick = { onUpdateStatus(dec.id, "APPROVED") },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("Approve", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (dec.status == "APPROVED") {
                                    Button(
                                        onClick = { onUpdateStatus(dec.id, "EXECUTED") },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("Mark Executed", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Text(
                            text = dec.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        Text(
                            text = "Question: ${dec.question}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Option comparison matrix
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "EVIDENCE-BASED OPTIONS COMPARISON",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent
                                    )
                                )
                                Text(
                                    text = dec.optionsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        // Recommendation (clearly labeled)
                        Surface(
                            color = IndigoMemoryBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "AI SYNTHESIZED RECOMMENDATION",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoMemory
                                    )
                                )
                                Text(
                                    text = dec.recommendation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        if (dec.assumptions.isNotBlank()) {
                            Text(
                                text = "Key Assumptions: ${dec.assumptions}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (dec.history.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("SURVEILLANCE & REVISION HISTORY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AmberUncertainty)
                                    Text(dec.history, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }

                        if (onMonitorDecision != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                OutlinedButton(
                                    onClick = { onMonitorDecision(dec) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Watch Assumptions in Surveillance", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
