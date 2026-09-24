package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.model.UserProfileEntity
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
    profile: UserProfileEntity?,
    onUpdateProfile: (UserProfileEntity) -> Unit,
    onClearMemories: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(profile) { mutableStateOf(profile?.name ?: "Principal Investigator") }
    var role by remember(profile) { mutableStateOf(profile?.role ?: "Strategic Analyst & Founder") }
    var riskTolerance by remember(profile) { mutableStateOf(profile?.riskTolerance ?: "MODERATE") }
    var researchStyle by remember(profile) { mutableStateOf(profile?.researchStyle ?: "CONTRARIAN_FIRST") }
    var showConfirmPurge by remember { mutableStateOf(false) }

    if (showConfirmPurge) {
        AlertDialog(
            onDismissRequest = { showConfirmPurge = false },
            title = { Text("Confirm Memory Purge", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to purge all codified memories for this workspace? This operation is irreversible.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearMemories()
                        showConfirmPurge = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseContradicted)
                ) {
                    Text("Purge Memories")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPurge = false }) { Text("Cancel") }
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
            Column {
                Text(
                    text = "System Settings & Research Persona",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Configure analytical style, risk parameters, and safe action execution policies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Profile Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "RESEARCHER PROFILE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = CyanAccent)
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Investigator Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Professional Title / Perspective") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val updated = (profile ?: UserProfileEntity()).copy(
                                name = name,
                                role = role,
                                riskTolerance = riskTolerance,
                                researchStyle = researchStyle
                            )
                            onUpdateProfile(updated)
                        },
                        modifier = Modifier.testTag("save_profile_btn")
                    ) {
                        Text("Update Profile")
                    }
                }
            }
        }

        // Research Persona & Analytical Preferences
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "RESEARCH DECOMPOSITION STYLE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CONTRARIAN_FIRST", "COMPREHENSIVE", "EXECUTIVE_FAST").forEach { style ->
                            FilterChip(
                                selected = researchStyle == style,
                                onClick = {
                                    researchStyle = style
                                    val updated = (profile ?: UserProfileEntity()).copy(researchStyle = style)
                                    onUpdateProfile(updated)
                                },
                                label = { Text(style.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = "RISK TOLERANCE THRESHOLD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("LOW", "MODERATE", "HIGH").forEach { risk ->
                            FilterChip(
                                selected = riskTolerance == risk,
                                onClick = {
                                    riskTolerance = risk
                                    val updated = (profile ?: UserProfileEntity()).copy(riskTolerance = risk)
                                    onUpdateProfile(updated)
                                },
                                label = { Text(risk, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Safe Action Policy Explainer
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SAFE ACTION SYSTEM TIERS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldVerified)
                    )

                    Text(
                        text = "• Level 0 (Read-Only): Search, summarize, extract, analyze without state modification.\n• Level 1 (Draft Action): Prepare draft memos, email templates, research briefs (stored as drafts).\n• Level 2 (Consequential): Exports, publishing, or data purging. Strictly requires explicit in-UI approval dialog.",
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Privacy & Data Governance
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, RoseContradicted.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PRIVACY & MEMORY PURGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = RoseContradicted)
                    )
                    Text(
                        text = "You can inspect, invalidate, or purge stored memories at any time. Memory is maintained securely in local Room database storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = { showConfirmPurge = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseContradicted),
                        modifier = Modifier.testTag("purge_memories_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Purge Workspace Memories")
                    }
                }
            }
        }
    }
}
