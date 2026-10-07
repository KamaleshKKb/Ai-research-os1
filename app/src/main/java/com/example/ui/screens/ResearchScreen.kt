package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ManageSearch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.research.PipelineProgressState
import com.example.ai.research.PipelineStage
import com.example.data.model.*
import com.example.services.VoiceInputHelper
import com.example.ui.components.ConfidenceGauge
import com.example.ui.theme.*

@Composable
fun ResearchScreen(
    currentReport: ResearchReportEntity?,
    allReports: List<ResearchReportEntity>,
    claims: List<ClaimEntity>,
    sources: List<SourceEntity>,
    isResearching: Boolean,
    researchProgressMessage: String,
    pipelineProgress: PipelineProgressState? = null,
    onStartResearch: (String) -> Unit,
    onSelectReport: (ResearchReportEntity) -> Unit,
    onSelectClaim: (ClaimEntity) -> Unit,
    onRequestSafeAction: (Int, String, String, String) -> Unit,
    onMonitorReport: ((ResearchReportEntity) -> Unit)? = null,
    onExportPdf: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showTraceDetails by remember { mutableStateOf(false) }
    val reportToDisplay = currentReport ?: allReports.firstOrNull()

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val recognizedText = VoiceInputHelper.extractText(result.resultCode, result.data)
        if (!recognizedText.isNullOrBlank()) {
            searchQuery = recognizedText
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        // Query Input Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ManageSearch, contentDescription = null, tint = CyanAccent)
                        Text(
                            text = "AI Research Pipeline Orchestrator",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(
                        text = "10-Stage controlled pipeline: Intent Analysis → Decomposition → Targeted Search → Source Ingestion & Deduplication → Passage & Claim Extraction → Evidence Mapping → Contradiction Detection → Quality Synthesis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(R.string.research_placeholder)) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        try {
                                            speechLauncher.launch(VoiceInputHelper.createSpeechIntent())
                                        } catch (_: Exception) {
                                        }
                                    },
                                    enabled = !isResearching,
                                    modifier = Modifier.testTag("voice_input_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Voice Input",
                                        tint = CyanAccent
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("research_query_input"),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isResearching
                        )
                    }

                    // 5 Guided Preset Queries
                    Text(
                        text = stringResource(R.string.sample_inquiries),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SuggestionChip(
                                onClick = { searchQuery = "Research the AI education market in Bangladesh from 2026 to 2030." },
                                label = { Text("1. AI EdTech (BD)", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            SuggestionChip(
                                onClick = { searchQuery = "Analyze commercial viability and solid-state battery energy density benchmarks for electric vehicles by 2028." },
                                label = { Text("2. Solid-State Batteries", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SuggestionChip(
                                onClick = { searchQuery = "Evaluate global green hydrogen production cost parity (LCOH) against grey hydrogen under EU and US subsidies." },
                                label = { Text("3. Green Hydrogen LCOH", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            SuggestionChip(
                                onClick = { searchQuery = "Assess post-quantum cryptography transition timelines, NIST standards, and enterprise migration risks." },
                                label = { Text("4. Post-Quantum Crypto", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        SuggestionChip(
                            onClick = { searchQuery = "Investigate small modular reactor (SMR) licensing feasibility, levelized cost of electricity, and grid deployment by 2030." },
                            label = { Text("5. Small Modular Reactors (SMRs) & Grid PPAs", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (searchQuery.isNotBlank()) {
                                    onStartResearch(searchQuery)
                                }
                            },
                            enabled = !isResearching && searchQuery.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("start_research_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.execute_research))
                        }
                    }
                }
            }
        }

        // Live Controlled Research Pipeline Banner
        if (isResearching) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CyanAccent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val localizedStageTitle = when (pipelineProgress?.currentStage) {
                                    PipelineStage.INTENT_ANALYSIS,
                                    PipelineStage.RESEARCH_PLAN -> stringResource(R.string.status_analyzing)
                                    PipelineStage.SEARCH_QUERIES,
                                    PipelineStage.WEB_SEARCH -> stringResource(R.string.status_searching)
                                    PipelineStage.SOURCE_COLLECTION,
                                    PipelineStage.SOURCE_DEDUPLICATION,
                                    PipelineStage.PASSAGE_EXTRACTION -> stringResource(R.string.status_reading)
                                    PipelineStage.CLAIM_EXTRACTION,
                                    PipelineStage.EVIDENCE_MAPPING,
                                    PipelineStage.CROSS_CHECKING -> stringResource(R.string.status_verifying)
                                    PipelineStage.FINAL_SYNTHESIS -> stringResource(R.string.status_synthesizing)
                                    null -> stringResource(R.string.status_analyzing)
                                }
                                Text(
                                    text = localizedStageTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyanAccent
                                )
                                Text(
                                    text = pipelineProgress?.stageMessage ?: researchProgressMessage.ifBlank { stringResource(R.string.status_analyzing) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Real-time Pipeline Metrics Strip
                        if (pipelineProgress != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Candidates: ${pipelineProgress.candidateSourcesCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Deduped: ${pipelineProgress.uniqueSourcesCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Claims: ${pipelineProgress.extractedClaimsCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = if (pipelineProgress.contradictoryPointsFound > 0) AmberUncertainty.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Conflicts: ${pipelineProgress.contradictoryPointsFound}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (pipelineProgress.contradictoryPointsFound > 0) AmberUncertainty else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Active Sub-Questions Preview
                            if (pipelineProgress.activeSubQuestions.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Active Sub-Questions:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    pipelineProgress.activeSubQuestions.take(3).forEach { sq ->
                                        Text(
                                            text = "• $sq",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Structured Report View
        if (reportToDisplay != null) {
            // Report Header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = EmeraldVerifiedBg,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.evidence_synthesis),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldVerified
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ConfidenceGauge(score = reportToDisplay.confidenceScore)
                                if (onExportPdf != null) {
                                    OutlinedButton(
                                        onClick = { onExportPdf(reportToDisplay.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("export_pdf_button")
                                    ) {
                                        Text(
                                            text = "📄 " + stringResource(R.string.export_pdf),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = reportToDisplay.query,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )

                        Text(
                            text = "Method: ${reportToDisplay.researchMethod}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (onMonitorReport != null) {
                            OutlinedButton(
                                onClick = { onMonitorReport(reportToDisplay) },
                                modifier = Modifier.fillMaxWidth().testTag("monitor_report_btn")
                            ) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = AmberUncertainty, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.establish_monitoring), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Pipeline Execution Trace & Deduplication Audit Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccentMuted.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.research_pipeline_audit),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent
                                    )
                                )
                            }
                            TextButton(onClick = { showTraceDetails = !showTraceDetails }) {
                                Text(
                                    text = if (showTraceDetails) "Hide Logs" else "Show Audit Logs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                            }
                        }

                        if (reportToDisplay.dedupStats.isNotBlank()) {
                            Text(
                                text = reportToDisplay.dedupStats,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (showTraceDetails && reportToDisplay.pipelineTrace.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = reportToDisplay.pipelineTrace,
                                    style = MaterialTheme.typography.labelSmall,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Executive Summary
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.executive_summary),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = CyanAccent
                            )
                        )
                        Text(
                            text = reportToDisplay.executiveSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            // Key Findings (With Verified Source Citations)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.key_findings),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = EmeraldVerified
                            )
                        )
                        Text(
                            text = reportToDisplay.keyFindings,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            // Interactive Claims & Evidence Layer (With Verification Badges)
            item {
                Text(
                    text = "Extracted Claims (Tap to Inspect Evidence)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            val reportClaims = claims.filter { it.reportId == reportToDisplay.id }.ifEmpty { claims.take(4) }
            items(reportClaims) { claim ->
                val isVerified = claim.verificationStatus == "VERIFIED"
                val isUnsupported = claim.verificationStatus == "UNSUPPORTED"
                val isUncertain = claim.verificationStatus == "UNCERTAIN"
                val isContradicted = claim.verificationStatus == "CONTRADICTED"

                val statusColor = when {
                    isUnsupported -> RoseContradicted
                    isContradicted -> AmberUncertainty
                    isUncertain -> AmberUncertainty
                    else -> EmeraldVerified
                }

                val statusBg = when {
                    isUnsupported -> RoseContradictedBg
                    isContradicted -> AmberUncertainty.copy(alpha = 0.15f)
                    isUncertain -> AmberUncertainty.copy(alpha = 0.15f)
                    else -> EmeraldVerifiedBg
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectClaim(claim) }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = statusBg,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = claim.verificationStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Text(
                                text = "Category: ${claim.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = claim.claimText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )

                        if (claim.verificationReasoning.isNotBlank()) {
                            Text(
                                text = claim.verificationReasoning,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isUnsupported || isUncertain) statusColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "• ${claim.supportingSourcesCount} Supporting Sources",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                            if (claim.contradictingSourcesCount > 0) {
                                Text(
                                    text = "• ${claim.contradictingSourcesCount} Contradicting",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberUncertainty
                                )
                            }
                        }
                    }
                }
            }

            // Conflicting Information & Nuance
            if (reportToDisplay.conflictingInfo.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberUncertainty.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AmberUncertainty, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "CONFLICTING PERSPECTIVES & DIVERGENT DATA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = AmberUncertainty
                                    )
                                )
                            }
                            Text(
                                text = reportToDisplay.conflictingInfo,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // Important Uncertainties & Unsupported Hypotheses
            if (reportToDisplay.uncertainties.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "CRITICAL UNCERTAINTIES & UNCORROBORATED HYPOTHESES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = reportToDisplay.uncertainties,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // Strategic Recommendations
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "STRATEGIC RECOMMENDATIONS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = CyanAccent
                            )
                        )
                        Text(
                            text = reportToDisplay.recommendations,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            // Safe Action Integrations
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PREPARE SAFE ACTIONS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            text = "Generate follow-up materials. Consequential actions (Level 2) will require explicit human approval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onRequestSafeAction(
                                        1,
                                        "EMAIL_DRAFT",
                                        "Drafted Investor Intelligence Briefing on '${reportToDisplay.query}'",
                                        "Executive summary and verified claims ready for distribution."
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Level 1 Draft Memo")
                            }

                            Button(
                                onClick = {
                                    onRequestSafeAction(
                                        2,
                                        "REPORT_EXPORT",
                                        "Export and publish formal PDF intelligence dossier for project",
                                        "Report #${reportToDisplay.id.take(8)} to external team vault."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccentMuted),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Level 2 Export")
                            }
                        }
                    }
                }
            }
        }
    }
}
