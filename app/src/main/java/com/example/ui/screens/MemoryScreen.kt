package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.memory.MemoryCandidate
import com.example.data.model.MemoryEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(
    memories: List<MemoryEntity>,
    pendingCandidates: List<MemoryCandidate> = emptyList(),
    searchQuery: String = "",
    selectedFilterTab: String = "ALL",
    activeProjectName: String = "Active Project",
    onSearchQueryChange: (String) -> Unit = {},
    onFilterTabChange: (String) -> Unit = {},
    onConfirmCandidate: (MemoryCandidate) -> Unit = {},
    onDismissCandidate: (MemoryCandidate) -> Unit = {},
    onAddMemory: (String, String, Float, Float, String) -> Unit = { _, _, _, _, _ -> },
    onUpdateMemory: (MemoryEntity) -> Unit = {},
    onMarkOutdated: (String) -> Unit = {},
    onToggleInvalidate: (MemoryEntity) -> Unit = {},
    onDeleteMemory: (String) -> Unit = {},
    onClearProjectMemories: () -> Unit = {},
    onClearAllPersonalMemories: () -> Unit = {},
    onTestDetectCandidate: (String) -> Unit = {},
    onMonitorMemory: ((MemoryEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearProjectDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var memoryToEdit by remember { mutableStateOf<MemoryEntity?>(null) }
    var memoryToInspect by remember { mutableStateOf<MemoryEntity?>(null) }
    var candidateInputText by remember { mutableStateOf("") }
    var showCandidateTester by remember { mutableStateOf(false) }

    // Dialog state for adding new memory manually
    var newContent by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf("SEMANTIC") }
    var newImportance by remember { mutableFloatStateOf(0.85f) }
    var newTags by remember { mutableStateOf("") }

    val filterTabs = listOf(
        "ALL" to "All Memories",
        "PREFERENCE" to "Preferences",
        "PROJECT" to "Projects",
        "DECISION" to "Decisions",
        "EPISODIC" to "Research History",
        "OUTDATED" to "Outdated Memories"
    )

    // Filter logic
    val filteredMemories = remember(memories, selectedFilterTab, searchQuery) {
        memories.filter { mem ->
            // Search query filter
            val matchesSearch = if (searchQuery.isBlank()) true else {
                mem.content.contains(searchQuery, ignoreCase = true) ||
                        mem.sourceContext.contains(searchQuery, ignoreCase = true) ||
                        mem.tags.contains(searchQuery, ignoreCase = true) ||
                        mem.type.contains(searchQuery, ignoreCase = true)
            }

            // Tab filter
            val matchesTab = when (selectedFilterTab) {
                "ALL" -> mem.status != "deleted"
                "OUTDATED" -> mem.status == "outdated" || mem.isInvalidated
                "EPISODIC" -> mem.type == "EPISODIC" && mem.status == "active" && !mem.isInvalidated
                "PREFERENCE" -> mem.type == "PREFERENCE" && mem.status == "active" && !mem.isInvalidated
                "PROJECT" -> mem.type == "PROJECT" && mem.status == "active" && !mem.isInvalidated
                "DECISION" -> mem.type == "DECISION" && mem.status == "active" && !mem.isInvalidated
                else -> mem.type.equals(selectedFilterTab, ignoreCase = true) && mem.status == "active" && !mem.isInvalidated
            }

            matchesSearch && matchesTab
        }
    }

    // Modal: Add Memory
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Codify Persistent Memory", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Memory is selective, explainable, and injected into future research context.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = newContent,
                        onValueChange = { newContent = it },
                        label = { Text("Memory Content / Fact") },
                        placeholder = { Text("e.g. Target market shifted to India with localized curricula.") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_memory_content_input")
                    )

                    Text("Memory Type", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("PREFERENCE", "PROJECT", "DECISION", "SEMANTIC", "EPISODIC")) { type ->
                            FilterChip(
                                selected = newType == type,
                                onClick = { newType = type },
                                label = { Text(type, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = newTags,
                        onValueChange = { newTags = it },
                        label = { Text("Tags (comma-separated)") },
                        placeholder = { Text("market, strategy, education") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newContent.isNotBlank()) {
                            onAddMemory(newContent, newType, newImportance, 0.90f, newTags)
                            newContent = ""
                            newTags = ""
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("submit_memory_btn")
                ) {
                    Text("Save Memory")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Modal: Edit Memory
    memoryToEdit?.let { memory ->
        var editContent by remember(memory) { mutableStateOf(memory.content) }
        var editType by remember(memory) { mutableStateOf(memory.type) }
        var editTags by remember(memory) { mutableStateOf(memory.tags) }

        AlertDialog(
            onDismissRequest = { memoryToEdit = null },
            title = { Text("Edit Persistent Memory", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editContent,
                        onValueChange = { editContent = it },
                        label = { Text("Content") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("edit_memory_content_input")
                    )

                    Text("Type", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("PREFERENCE", "PROJECT", "DECISION", "SEMANTIC", "EPISODIC")) { type ->
                            FilterChip(
                                selected = editType == type,
                                onClick = { editType = type },
                                label = { Text(type, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = editTags,
                        onValueChange = { editTags = it },
                        label = { Text("Tags") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMemory(
                            memory.copy(
                                content = editContent,
                                type = editType,
                                tags = editTags,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        memoryToEdit = null
                    },
                    modifier = Modifier.testTag("save_edit_memory_btn")
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { memoryToEdit = null }) { Text("Cancel") }
            }
        )
    }

    // Modal: Inspect Memory Details
    memoryToInspect?.let { memory ->
        val dateFormat = remember { SimpleDateFormat("MMMM d, yyyy HH:mm", Locale.US) }
        AlertDialog(
            onDismissRequest = { memoryToInspect = null },
            title = { Text("Memory Details & Provenance", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ID: ${memory.id.take(8)}...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Type: ${memory.type}", fontWeight = FontWeight.SemiBold, color = IndigoMemory)
                    Text("Status: ${memory.status.uppercase()}", fontWeight = FontWeight.Bold, color = if (memory.status == "active") EmeraldVerified else RoseContradicted)
                    Text("Confidence: ${(memory.confidence * 100).toInt()}% | Importance: ${(memory.importance * 100).toInt()}%")
                    HorizontalDivider()
                    Text("Content:", fontWeight = FontWeight.Bold)
                    Text(memory.content, style = MaterialTheme.typography.bodyMedium)
                    if (memory.sourceContext.isNotBlank()) {
                        Text("Reason for Remembering:", fontWeight = FontWeight.Bold)
                        Text(memory.sourceContext, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (memory.sourceReference.isNotBlank()) {
                        Text("Source Reference: ${memory.sourceReference}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    if (memory.decisionReason.isNotBlank()) {
                        Text("Decision Reason: ${memory.decisionReason}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Created: ${dateFormat.format(Date(memory.createdAt))}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            },
            confirmButton = {
                TextButton(onClick = { memoryToInspect = null }) { Text("Close") }
            }
        )
    }

    // Clear Project Confirmation Dialog
    if (showClearProjectDialog) {
        AlertDialog(
            onDismissRequest = { showClearProjectDialog = false },
            title = { Text("Clear Project Memories?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently delete all memories associated with $activeProjectName. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearProjectMemories()
                        showClearProjectDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseContradicted),
                    modifier = Modifier.testTag("confirm_clear_project_memories_btn")
                ) {
                    Text("Clear Project Memories")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearProjectDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Clear All Personal Memories Confirmation Dialog
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear All Personal Memories?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently erase all your stored preferences, decisions, and history across all workspaces.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllPersonalMemories()
                        showClearAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseContradicted),
                    modifier = Modifier.testTag("confirm_clear_all_memories_btn")
                ) {
                    Text("Purge Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp)
    ) {
        // Header Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Persistent Memory Engine",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Selective, explainable memory retained across sessions & workspaces.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoMemory),
                    modifier = Modifier.testTag("add_memory_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search memories by text, source, or tags...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_search_input")
            )
        }

        // Filter Tabs
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filterTabs) { (key, label) ->
                    FilterChip(
                        selected = selectedFilterTab == key,
                        onClick = { onFilterTabChange(key) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("memory_filter_$key")
                    )
                }
            }
        }

        // Memory Candidate Detection Tester (Collapsible / Interactive)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = IndigoMemory, modifier = Modifier.size(18.dp))
                            Text("Candidate Detection Tester", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { showCandidateTester = !showCandidateTester }) {
                            Text(if (showCandidateTester) "Hide" else "Test Input", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (showCandidateTester) {
                        Text(
                            "Type a statement to test candidate detection, triviality screening, or contradiction recognition (e.g. \"I prefer research reports in Bangla\" or \"My target market is no longer Bangladesh. I am targeting India.\"):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = candidateInputText,
                                onValueChange = { candidateInputText = it },
                                placeholder = { Text("Statement to test...") },
                                modifier = Modifier.weight(1f).testTag("candidate_tester_input"),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    if (candidateInputText.isNotBlank()) {
                                        onTestDetectCandidate(candidateInputText)
                                        candidateInputText = ""
                                    }
                                },
                                modifier = Modifier.testTag("detect_candidate_btn")
                            ) {
                                Text("Detect")
                            }
                        }
                    }
                }
            }
        }

        // Section: Pending Candidates ("Remember this?" cards)
        if (pendingCandidates.isNotEmpty()) {
            item {
                Text(
                    text = "Pending Candidates (${pendingCandidates.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = AmberUncertainty)
                )
            }

            items(pendingCandidates) { candidate ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = AmberUncertaintyBg.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberUncertainty),
                    modifier = Modifier.fillMaxWidth().testTag("candidate_card_${candidate.id}")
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
                            Surface(color = AmberUncertainty, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "REMEMBER THIS?",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.Black),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Type: ${candidate.type} | Conf: ${(candidate.confidence * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        Text(
                            text = candidate.candidateContent,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )

                        Text(
                            text = "Reason: ${candidate.reasonForRemembering}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Conflict Warning Card
                        if (candidate.conflictsWithMemoryId != null) {
                            Surface(
                                color = RoseContradictedBg,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = RoseContradicted, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = candidate.conflictExplanation ?: "Contradicts previous knowledge. Saving will mark older memory as outdated.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, color = RoseContradicted)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onDismissCandidate(candidate) },
                                modifier = Modifier.testTag("dismiss_candidate_btn")
                            ) {
                                Text("Don't Save", color = TextMuted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onConfirmCandidate(candidate) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (candidate.conflictsWithMemoryId != null) RoseContradicted else EmeraldVerified),
                                modifier = Modifier.testTag("save_candidate_btn")
                            ) {
                                Text(if (candidate.conflictsWithMemoryId != null) "Update & Supersede" else "Save Memory")
                            }
                        }
                    }
                }
            }
        }

        // Memories List Header & Purge Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stored Memories (${filteredMemories.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showClearProjectDialog = true }) {
                        Text("Clear Project", color = AmberUncertainty, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { showClearAllDialog = true }) {
                        Text("Purge All", color = RoseContradicted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Empty state
        if (filteredMemories.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No memories matching '$searchQuery'" else "No memories in this view",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Only useful, explainable facts and verified preferences are persisted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            items(filteredMemories) { mem ->
                val isOutdated = mem.status == "outdated"
                val isInvalidated = mem.isInvalidated || mem.status == "invalidated"
                val isInactive = isOutdated || isInvalidated

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isOutdated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            isInvalidated -> RoseContradictedBg.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isOutdated -> SlateBorder.copy(alpha = 0.5f)
                            isInvalidated -> RoseContradicted.copy(alpha = 0.5f)
                            else -> SlateBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_item_${mem.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Card Top Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = when (mem.type) {
                                        "DECISION" -> CyanAccentMuted.copy(alpha = 0.2f)
                                        "PREFERENCE" -> AmberUncertaintyBg
                                        "PROJECT" -> EmeraldVerifiedBg
                                        "EPISODIC" -> SlateBorder.copy(alpha = 0.4f)
                                        else -> IndigoMemoryBg
                                    },
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = mem.type,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = when (mem.type) {
                                                "DECISION" -> CyanAccent
                                                "PREFERENCE" -> AmberUncertainty
                                                "PROJECT" -> EmeraldVerified
                                                "EPISODIC" -> TextMuted
                                                else -> IndigoMemory
                                            }
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                if (isOutdated) {
                                    Surface(color = TextMuted.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "OUTDATED / SUPERSEDED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = TextMuted),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else if (isInvalidated) {
                                    Surface(color = RoseContradictedBg, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "INVALIDATED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = RoseContradicted),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Card Actions
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (onMonitorMemory != null) {
                                    IconButton(
                                        onClick = { onMonitorMemory(mem) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Sensors, contentDescription = "Surveillance Monitor", tint = AmberUncertainty, modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { memoryToInspect = mem },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = "View Details", tint = IndigoMemory, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { memoryToEdit = mem },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Memory", tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                                if (!isOutdated) {
                                    IconButton(
                                        onClick = { onMarkOutdated(mem.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.History, contentDescription = "Mark Outdated", tint = AmberUncertainty, modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleInvalidate(mem) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isInvalidated) Icons.Default.Restore else Icons.Default.Block,
                                        contentDescription = if (isInvalidated) "Restore" else "Invalidate",
                                        tint = if (isInvalidated) EmeraldVerified else RoseContradicted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteMemory(mem.id) },
                                    modifier = Modifier.size(30.dp).testTag("delete_memory_btn_${mem.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Memory", tint = RoseContradicted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        // Content
                        Text(
                            text = mem.content,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (isInactive) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isInactive) TextMuted else MaterialTheme.colorScheme.onSurface
                        )

                        // Meta details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Confidence: ${(mem.confidence * 100).toInt()}% • Source: ${mem.sourceType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (mem.tags.isNotBlank()) {
                                Text(
                                    text = mem.tags,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
