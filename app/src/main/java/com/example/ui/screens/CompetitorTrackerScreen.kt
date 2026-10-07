package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChangeEntity
import com.example.data.model.InAppNotificationEntity
import com.example.data.model.MonitoringTopicEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompetitorTrackerScreen(
    topics: List<MonitoringTopicEntity>,
    changes: List<ChangeEntity>,
    notifications: List<InAppNotificationEntity>,
    onTrackCompetitor: (
        companyName: String,
        websiteUrl: String?,
        industry: String,
        threatLevel: String,
        frequency: String
    ) -> Unit,
    onViewChangesInMonitoring: (MonitoringTopicEntity) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val competitors = remember(topics) {
        topics.filter { it.category.equals("COMPETITOR", ignoreCase = true) }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCompetitorForChanges by remember { mutableStateOf<MonitoringTopicEntity?>(null) }

    if (showAddDialog) {
        AddCompetitorDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = { companyName, websiteUrl, industry, threatLevel, frequency ->
                onTrackCompetitor(companyName, websiteUrl, industry, threatLevel, frequency)
                showAddDialog = false
            }
        )
    }

    selectedCompetitorForChanges?.let { competitor ->
        val competitorChanges = changes.filter { it.monitoringTopicId == competitor.id }
        val companyDisplayName = competitor.topic.removePrefix("Competitor:").trim().ifBlank { competitor.topic }

        AlertDialog(
            onDismissRequest = { selectedCompetitorForChanges = null },
            title = {
                Text(
                    text = "${stringResource(R.string.view_changes)} — $companyDisplayName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                if (competitorChanges.isEmpty()) {
                    Text(
                        text = "No material changes detected yet for $companyDisplayName. Surveillance is active.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        competitorChanges.forEach { change ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = change.significance.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = CyanAccent
                                        )
                                    )
                                    Text(
                                        text = change.summary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = competitor
                        selectedCompetitorForChanges = null
                        onViewChangesInMonitoring(target)
                    }
                ) {
                    Text("Surveillance Hub")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedCompetitorForChanges = null }) {
                    Text("Close")
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("competitor_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.competitor_tracker),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Powered by Phase 4 Persistent Surveillance Engine",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = CyanAccent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${competitors.size} Tracked",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (competitors.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrackChanges,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_competitors_yet),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("empty_add_competitor_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.add_competitor))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(competitors, key = { it.id }) { competitor ->
                        val unreadAlerts = notifications.count {
                            it.monitoringTopicId == competitor.id && it.readAt == null
                        }
                        CompetitorCard(
                            competitor = competitor,
                            unreadAlertsCount = unreadAlerts,
                            onViewChanges = { selectedCompetitorForChanges = competitor }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = CyanAccent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 4.dp)
                .testTag("add_competitor_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.add_competitor)
            )
        }
    }
}

@Composable
private fun CompetitorCard(
    competitor: MonitoringTopicEntity,
    unreadAlertsCount: Int,
    onViewChanges: () -> Unit
) {
    val companyName = competitor.topic.removePrefix("Competitor:").trim().ifBlank { competitor.topic }
    val industry = competitor.industry?.ifBlank { "Other" } ?: "Other"
    val threatLevel = (competitor.threatLevel ?: "MEDIUM").uppercase()

    val (threatColor, threatBg) = when (threatLevel) {
        "CRITICAL" -> RoseContradicted to RoseContradictedBg
        "HIGH" -> AmberUncertainty to AmberUncertaintyBg
        "LOW" -> EmeraldVerified to EmeraldVerifiedBg
        else -> CyanAccent to CyanAccent.copy(alpha = 0.15f)
    }

    val lastCheckedText = remember(competitor.lastCheckedAt) {
        competitor.lastCheckedAt?.let { ts ->
            SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(ts))
        } ?: "Pending initial check"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("competitor_card_${competitor.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = companyName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stringResource(R.string.industry)}: $industry",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!competitor.competitorWebsite.isNullOrBlank()) {
                        Text(
                            text = competitor.competitorWebsite,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Threat Level Badge
                Surface(
                    color = threatBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, threatColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(threatColor)
                        )
                        Text(
                            text = threatLevel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = threatColor
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = SlateBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Last checked: $lastCheckedText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Unread alerts: $unreadAlertsCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (unreadAlertsCount > 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (unreadAlertsCount > 0) RoseContradicted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                OutlinedButton(
                    onClick = onViewChanges,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("view_changes_btn_${competitor.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.view_changes),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCompetitorDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        companyName: String,
        websiteUrl: String?,
        industry: String,
        threatLevel: String,
        frequency: String
    ) -> Unit
) {
    val industries = listOf("SaaS", "Fintech", "E-commerce", "AI", "Education", "Other")
    val threatLevels = listOf("Low", "Medium", "High", "Critical")
    val frequencies = listOf("Daily", "Weekly", "Monthly")

    var companyName by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("") }
    var selectedIndustry by remember { mutableStateOf(industries[3]) } // AI default
    var industryExpanded by remember { mutableStateOf(false) }

    var selectedThreatLevel by remember { mutableStateOf("Medium") }

    var selectedFrequency by remember { mutableStateOf("Weekly") }
    var frequencyExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.add_competitor),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Company Name (required)
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("${stringResource(R.string.company_name)} *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("competitor_company_name_input")
                )

                // Website URL (optional)
                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("Website URL (optional)") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("competitor_website_input")
                )

                // Industry Dropdown
                ExposedDropdownMenuBox(
                    expanded = industryExpanded,
                    onExpandedChange = { industryExpanded = !industryExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedIndustry,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.industry)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = industryExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("competitor_industry_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = industryExpanded,
                        onDismissRequest = { industryExpanded = false }
                    ) {
                        industries.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    selectedIndustry = item
                                    industryExpanded = false
                                }
                            )
                        }
                    }
                }

                // Threat Level Radio Group
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.threat_level),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Column {
                        threatLevels.forEach { level ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedThreatLevel = level }
                                    .padding(vertical = 2.dp)
                                    .testTag("threat_radio_${level.lowercase()}")
                            ) {
                                RadioButton(
                                    selected = selectedThreatLevel == level,
                                    onClick = { selectedThreatLevel = level }
                                )
                                Text(
                                    text = level,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Monitoring Frequency Dropdown
                ExposedDropdownMenuBox(
                    expanded = frequencyExpanded,
                    onExpandedChange = { frequencyExpanded = !frequencyExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedFrequency,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Monitoring Frequency") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = frequencyExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("competitor_frequency_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = frequencyExpanded,
                        onDismissRequest = { frequencyExpanded = false }
                    ) {
                        frequencies.forEach { freq ->
                            DropdownMenuItem(
                                text = { Text(freq) },
                                onClick = {
                                    selectedFrequency = freq
                                    frequencyExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (companyName.isNotBlank()) {
                        onSubmit(
                            companyName.trim(),
                            websiteUrl.trim().takeIf { it.isNotBlank() },
                            selectedIndustry,
                            selectedThreatLevel.uppercase(),
                            selectedFrequency.lowercase()
                        )
                    }
                },
                enabled = companyName.isNotBlank(),
                modifier = Modifier.testTag("track_competitor_submit_btn")
            ) {
                Text(stringResource(R.string.track_competitor))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
