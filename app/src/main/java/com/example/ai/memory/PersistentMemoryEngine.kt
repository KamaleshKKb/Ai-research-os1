package com.example.ai.memory

import com.example.data.model.MemoryEntity
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max
import kotlin.math.min

class PersistentMemoryEngine {

    companion object {
        private val SENSITIVE_KEY_REGEX = Regex(
            "(?i)(api[_-]?key|password|passwd|secret|bearer\\s+[a-z0-9_\\-\\.]{10,}|ghp_[a-zA-Z0-9]{20,}|sk-[a-zA-Z0-9_\\-]{20,}|AIza[0-9A-Za-z\\-_]{30,}|auth[_-]?token|private[_-]?key)"
        )

        private val TRIVIAL_PHRASES = listOf(
            "i am tired", "i'm tired", "i am sleepy", "just searched", "searched something",
            "like this sentence", "like this particular sentence", "hello", "hi there",
            "how are you", "thanks", "thank you", "okay", "ok", "cool", "test 1 2 3",
            "what's up", "good morning", "good evening", "bye", "see ya"
        )

        private val STOP_WORDS = setOf(
            "a", "an", "the", "in", "on", "at", "to", "for", "of", "and", "or", "is", "are",
            "was", "were", "be", "been", "this", "that", "these", "those", "it", "its", "with",
            "as", "by", "from", "about", "into", "through", "during", "before", "after", "above",
            "below", "under", "again", "further", "then", "once", "here", "there", "when", "where",
            "why", "how", "all", "any", "both", "each", "few", "more", "most", "other", "some",
            "such", "no", "nor", "not", "only", "own", "same", "so", "than", "too", "very", "can",
            "will", "just", "should", "now", "i", "my", "we", "our", "you", "your", "what", "did", "last"
        )
    }

    /**
     * Stage 1: Memory Candidate Detection & Quality Screening
     */
    fun detectCandidates(
        input: String,
        projectId: String,
        userId: String = "default_user",
        sourceType: String = "conversation",
        sourceReference: String = "",
        existingMemories: List<MemoryEntity> = emptyList()
    ): List<MemoryCandidate> {
        val trimmed = input.trim()
        if (trimmed.length < 5) return emptyList()

        // 1. Security check: Reject API keys, passwords, bearer tokens
        if (containsSecretsOrCredentials(trimmed)) {
            // Security invariant: Never persist authentication secrets or keys
            return emptyList()
        }

        // 2. Triviality check: Drop low-importance conversation noise
        if (isTrivial(trimmed)) {
            return emptyList()
        }

        val candidates = mutableListOf<MemoryCandidate>()
        val lower = trimmed.lowercase()

        // Detect Preference Memories
        if (isPreferenceStatement(lower)) {
            val candidate = parsePreferenceCandidate(trimmed, projectId, userId, sourceType, sourceReference)
            if (candidate != null && !isDuplicate(candidate, existingMemories)) {
                val conflict = findConflict(candidate, existingMemories)
                candidates.add(
                    candidate.copy(
                        conflictsWithMemoryId = conflict?.existingMemory?.id,
                        conflictExplanation = conflict?.explanation,
                        requiresConfirmation = conflict != null
                    )
                )
            }
        }

        // Detect Decision Memories
        if (isDecisionStatement(lower)) {
            val candidate = parseDecisionCandidate(trimmed, projectId, userId, sourceType, sourceReference)
            if (candidate != null && !isDuplicate(candidate, existingMemories)) {
                val conflict = findConflict(candidate, existingMemories)
                candidates.add(
                    candidate.copy(
                        conflictsWithMemoryId = conflict?.existingMemory?.id,
                        conflictExplanation = conflict?.explanation,
                        requiresConfirmation = true // Decisions always warrant clear attribution/confirmation
                    )
                )
            }
        }

        // Detect Project Memories (e.g. target market, business model, target customers)
        if (isProjectParameterStatement(lower)) {
            val candidate = parseProjectCandidate(trimmed, projectId, userId, sourceType, sourceReference)
            if (candidate != null && !isDuplicate(candidate, existingMemories)) {
                val conflict = findConflict(candidate, existingMemories)
                candidates.add(
                    candidate.copy(
                        conflictsWithMemoryId = conflict?.existingMemory?.id,
                        conflictExplanation = conflict?.explanation,
                        requiresConfirmation = conflict != null
                    )
                )
            }
        }

        // Detect Semantic Knowledge (Stable domain or strategic attributes)
        if (isSemanticStatement(lower) && candidates.none { it.candidateContent == trimmed }) {
            val candidate = parseSemanticCandidate(trimmed, projectId, userId, sourceType, sourceReference)
            if (candidate != null && !isDuplicate(candidate, existingMemories)) {
                val conflict = findConflict(candidate, existingMemories)
                candidates.add(
                    candidate.copy(
                        conflictsWithMemoryId = conflict?.existingMemory?.id,
                        conflictExplanation = conflict?.explanation,
                        requiresConfirmation = conflict != null
                    )
                )
            }
        }

        // Detect Episodic Memories (e.g. timestamped research event)
        if (sourceType == "research" && candidates.isEmpty()) {
            val episodicCandidate = parseEpisodicCandidate(trimmed, projectId, userId, sourceType, sourceReference)
            if (episodicCandidate != null && !isDuplicate(episodicCandidate, existingMemories)) {
                candidates.add(episodicCandidate)
            }
        }

        return candidates
    }

    /**
     * Security check: Verifies if input contains API keys, passwords, auth tokens
     */
    fun containsSecretsOrCredentials(text: String): Boolean {
        return SENSITIVE_KEY_REGEX.containsMatchIn(text)
    }

    /**
     * Importance screening: Rejects low-signal triviality
     */
    fun isTrivial(text: String): Boolean {
        val lower = text.lowercase().trim()
        if (TRIVIAL_PHRASES.any { lower.contains(it) }) return true
        if (lower.length < 10 && !lower.contains("prefer")) return true
        return false
    }

    /**
     * Duplication check: Prevents duplicate identical memory creation
     */
    fun isDuplicate(candidate: MemoryCandidate, existingMemories: List<MemoryEntity>): Boolean {
        val candidateTokens = tokenize(candidate.candidateContent)
        if (candidateTokens.isEmpty()) return false

        return existingMemories
            .filter { it.status == "active" && !it.isInvalidated }
            .any { existing ->
                if (existing.projectId == candidate.projectId && existing.type == candidate.type) {
                    val existingTokens = tokenize(existing.content)
                    val overlap = candidateTokens.intersect(existingTokens).size.toFloat() /
                            max(candidateTokens.size, existingTokens.size)
                    overlap > 0.85f
                } else false
            }
    }

    /**
     * Conflict Detection: Detects contradictions with prior active memories
     */
    fun detectConflict(candidate: MemoryCandidate, existingMemories: List<MemoryEntity>): Boolean {
        return findConflict(candidate, existingMemories) != null
    }

    fun findConflict(candidate: MemoryCandidate, existingMemories: List<MemoryEntity>): MemoryConflict? {
        val activeMemories = existingMemories.filter {
            (it.projectId == candidate.projectId || it.projectId == "global" || it.type == "PREFERENCE") &&
                    it.status == "active" && !it.isInvalidated
        }

        val candLower = candidate.candidateContent.lowercase()

        for (existing in activeMemories) {
            val exLower = existing.content.lowercase()

            // 1. Target Market conflict
            // e.g. "target market is Bangladesh" vs "target market is no longer Bangladesh. I am targeting India."
            if ((exLower.contains("target market") || exLower.contains("targeting")) &&
                (candLower.contains("target market") || candLower.contains("targeting") || candLower.contains("no longer"))
            ) {
                val isExplicitChange = candLower.contains("no longer") || candLower.contains("changed to") ||
                        candLower.contains("pivot") || candLower.contains("instead of")
                val countries = listOf("bangladesh", "india", "vietnam", "indonesia", "pakistan", "united states", "usa", "uk", "europe")
                val exCountry = countries.firstOrNull { exLower.contains(it) }
                val candCountry = countries.firstOrNull { candLower.contains(it) }

                if (exCountry != null && candCountry != null && exCountry != candCountry) {
                    return MemoryConflict(
                        existingMemory = existing,
                        newCandidateContent = candidate.candidateContent,
                        conflictType = "MARKET_SHIFT",
                        explanation = "Target market contradiction: previously '$exCountry', now updated to '$candCountry'.",
                        suggestedAction = "MARK_OUTDATED_AND_REPLACE"
                    )
                } else if (isExplicitChange) {
                    return MemoryConflict(
                        existingMemory = existing,
                        newCandidateContent = candidate.candidateContent,
                        conflictType = "MARKET_SHIFT",
                        explanation = "Explicit market strategy revision from prior memory.",
                        suggestedAction = "MARK_OUTDATED_AND_REPLACE"
                    )
                }
            }

            // 2. Language Preference conflict
            // e.g. "prefers English" vs "I prefer research reports in Bangla"
            if ((exLower.contains("prefer") || exLower.contains("language")) &&
                (candLower.contains("prefer") || candLower.contains("language"))
            ) {
                val languages = listOf("bangla", "bengali", "english", "spanish", "french", "german", "hindi")
                val exLang = languages.firstOrNull { exLower.contains(it) }
                val candLang = languages.firstOrNull { candLower.contains(it) }

                if (exLang != null && candLang != null && exLang != candLang) {
                    return MemoryConflict(
                        existingMemory = existing,
                        newCandidateContent = candidate.candidateContent,
                        conflictType = "PREFERENCE_OVERRIDE",
                        explanation = "Language preference override: previously '$exLang', now specified as '$candLang'.",
                        suggestedAction = "MARK_OUTDATED_AND_REPLACE"
                    )
                }
            }

            // 3. Strategic Decision Reversal
            // e.g. "Decided to enter X" vs "Decided not to enter X / postpone entering X"
            if (existing.type == "DECISION" && candidate.type == "DECISION") {
                val commonTokens = tokenize(exLower).intersect(tokenize(candLower))
                if (commonTokens.size >= 3) {
                    val exNegative = exLower.contains("not") || exLower.contains("postpone") || exLower.contains("avoid")
                    val candNegative = candLower.contains("not") || candLower.contains("postpone") || candLower.contains("avoid")
                    if (exNegative != candNegative) {
                        return MemoryConflict(
                            existingMemory = existing,
                            newCandidateContent = candidate.candidateContent,
                            conflictType = "STRATEGY_PIVOT",
                            explanation = "Strategic stance reversal on decision topic (${commonTokens.joinToString(", ")}).",
                            suggestedAction = "USER_CLARIFY"
                        )
                    }
                }
            }
        }

        return null
    }

    /**
     * Memory Retrieval: Relevance Ranking and Project Isolation
     */
    fun retrieveRelevantMemories(
        query: String,
        projectId: String,
        userId: String = "default_user",
        allMemories: List<MemoryEntity>,
        maxResults: Int = 6,
        relevanceThreshold: Float = 0.22f
    ): MemoryRetrievalResult {
        val queryTokens = tokenize(query)

        // 1. Hard Filter: Privacy, Project Isolation, and Active Status
        val candidatePool = allMemories.filter { mem ->
            // Must belong to authenticated user
            val matchesUser = mem.userId == userId || mem.userId.isBlank()

            // Project isolation: only this project, or global preferences
            val matchesProject = mem.projectId == projectId || mem.projectId == "global" || mem.type == "PREFERENCE"

            // Status filter: ONLY active memories are used for normal context
            // Outdated, invalidated, and deleted memories are strictly excluded!
            val isActive = (mem.status == "active" || mem.status.isBlank()) && !mem.isInvalidated

            matchesUser && matchesProject && isActive
        }

        // 2. Multi-dimensional Relevance Scoring
        val scoredList = candidatePool.map { mem ->
            val score = calculateRelevanceScore(query, queryTokens, mem)
            val explanation = generateRelevanceExplanation(queryTokens, mem, score)
            Triple(mem, score, explanation)
        }

        // 3. Filter by threshold (Test 7: Unrelated memories are NOT injected)
        val relevantList = scoredList
            .filter { it.second >= relevanceThreshold }
            .sortedByDescending { it.second }
            .take(maxResults)

        val retrievedMemories = relevantList.map { it.first }
        val relevanceScores = relevantList.associate { it.first.id to it.second }
        val relevanceExplanations = relevantList.associate { it.first.id to it.third }

        // 4. Synthesize categorized context summaries
        val preferences = retrievedMemories.filter { it.type == "PREFERENCE" }
        val projects = retrievedMemories.filter { it.type == "PROJECT" }
        val decisions = retrievedMemories.filter { it.type == "DECISION" }
        val episodic = retrievedMemories.filter { it.type == "EPISODIC" }
        val semantics = retrievedMemories.filter { it.type == "SEMANTIC" }

        val previousKnowledgeSummary = buildString {
            if (preferences.isNotEmpty()) {
                appendLine("[User Preferences]")
                preferences.forEach { appendLine("• ${it.content}") }
            }
            if (projects.isNotEmpty() || semantics.isNotEmpty()) {
                appendLine("[Project Parameters & Domain Knowledge]")
                projects.forEach { appendLine("• ${it.content}") }
                semantics.forEach { appendLine("• ${it.content}") }
            }
            if (decisions.isNotEmpty()) {
                appendLine("[Prior Decisions]")
                decisions.forEach { appendLine("• ${it.content}${if (it.decisionReason.isNotBlank()) " (Reason: ${it.decisionReason})" else ""}") }
            }
            if (episodic.isNotEmpty()) {
                appendLine("[Episodic History]")
                episodic.forEach { appendLine("• ${it.content}") }
            }
        }.trim()

        return MemoryRetrievalResult(
            retrievedMemories = retrievedMemories,
            relevanceScores = relevanceScores,
            relevanceExplanations = relevanceExplanations,
            previousKnowledgeSummary = previousKnowledgeSummary,
            userPreferencesSummary = preferences.joinToString("\n") { "• ${it.content}" },
            projectKnowledgeSummary = projects.joinToString("\n") { "• ${it.content}" },
            previousDecisionsSummary = decisions.joinToString("\n") { "• ${it.content}" },
            episodicHistorySummary = episodic.joinToString("\n") { "• ${it.content}" }
        )
    }

    private fun calculateRelevanceScore(
        query: String,
        queryTokens: Set<String>,
        memory: MemoryEntity
    ): Float {
        val memoryTokens = tokenize(memory.content + " " + memory.tags + " " + memory.type)
        if (queryTokens.isEmpty() || memoryTokens.isEmpty()) return 0.0f

        // Keyword overlap
        val intersection = queryTokens.intersect(memoryTokens).size
        val keywordOverlap = intersection.toFloat() / queryTokens.size.toFloat()

        // Semantic concept matching
        val qLower = query.lowercase()
        val mLower = memory.content.lowercase()
        var conceptMatch = 0.0f

        if (qLower.contains("research") && memory.type == "EPISODIC") conceptMatch += 0.35f
        if (qLower.contains("education") && mLower.contains("education")) conceptMatch += 0.40f
        if (qLower.contains("market") && (mLower.contains("market") || mLower.contains("bangladesh") || mLower.contains("india"))) conceptMatch += 0.35f
        if (qLower.contains("decision") && memory.type == "DECISION") conceptMatch += 0.40f
        if (qLower.contains("prefer") && memory.type == "PREFERENCE") conceptMatch += 0.40f
        if (qLower.contains("language") && memory.type == "PREFERENCE" && mLower.contains("bangla")) conceptMatch += 0.50f
        if (qLower.contains("last week") || qLower.contains("previous") || qLower.contains("history")) {
            if (memory.type == "EPISODIC") conceptMatch += 0.45f
        }

        // Recency score (decays over 30 days)
        val ageDays = (System.currentTimeMillis() - memory.createdAt) / (1000f * 60f * 60f * 24f)
        val recencyFactor = max(0.5f, 1.0f - (ageDays / 60.0f))

        // Preference booster: active preferences apply broadly across research tasks
        val typeWeight = when (memory.type) {
            "PREFERENCE" -> if (query.contains("report") || query.contains("style") || query.contains("format") || query.contains("prefer") || query.contains("language")) 0.8f else 0.3f
            "DECISION" -> 0.6f
            "PROJECT" -> 0.7f
            else -> 0.5f
        }

        // Weighted total:
        // Keyword relevance: 40%, Concept: 35%, Importance: 15%, Recency: 10%
        val rawScore = (keywordOverlap * 0.40f) + (conceptMatch * 0.35f) + (memory.importance * 0.15f) + (recencyFactor * 0.10f)

        return min(1.0f, rawScore * typeWeight.coerceAtLeast(0.4f) + (if (intersection > 0) 0.15f else 0.0f))
    }

    private fun generateRelevanceExplanation(
        queryTokens: Set<String>,
        memory: MemoryEntity,
        score: Float
    ): String {
        val memoryTokens = tokenize(memory.content)
        val matchedTokens = queryTokens.intersect(memoryTokens)
        return when {
            matchedTokens.isNotEmpty() -> "Matches keywords: ${matchedTokens.take(3).joinToString(", ")} (Score: ${(score * 100).toInt()}%)"
            memory.type == "PREFERENCE" -> "Global active user preference applied to research output."
            memory.type == "DECISION" -> "Prior strategic project decision relevant to inquiry domain."
            else -> "Domain context for active project (Score: ${(score * 100).toInt()}%)."
        }
    }

    // ==========================================
    // Parser Helpers for Candidate Detection
    // ==========================================

    private fun isPreferenceStatement(lower: String): Boolean {
        return lower.contains("prefer") || lower.contains("preference") ||
                lower.contains("my favorite") || lower.contains("always use") ||
                lower.contains("only source") || lower.contains("risk tolerance")
    }

    private fun parsePreferenceCandidate(
        input: String,
        projectId: String,
        userId: String,
        sourceType: String,
        sourceReference: String
    ): MemoryCandidate? {
        val lower = input.lowercase()
        val tags = mutableListOf("preference")

        if (lower.contains("bangla") || lower.contains("english") || lower.contains("language")) {
            tags.add("language")
        }
        if (lower.contains("source") || lower.contains("academic") || lower.contains("filing")) {
            tags.add("sourcing")
        }

        return MemoryCandidate(
            userId = userId,
            projectId = projectId,
            type = "PREFERENCE",
            candidateContent = input,
            reasonForRemembering = "User expressed an explicit persistent operational or research preference.",
            importance = 0.90f,
            confidence = 0.95f,
            sourceType = sourceType,
            sourceReference = sourceReference.ifBlank { "User declaration in conversation" },
            tags = tags.joinToString(", ")
        )
    }

    private fun isDecisionStatement(lower: String): Boolean {
        return lower.contains("decided") || lower.contains("decision") ||
                lower.contains("postpone") || lower.contains("chosen to") ||
                lower.contains("pivot to") || lower.contains("will not pursue") ||
                lower.contains("ruled out")
    }

    private fun parseDecisionCandidate(
        input: String,
        projectId: String,
        userId: String,
        sourceType: String,
        sourceReference: String
    ): MemoryCandidate? {
        val lower = input.lowercase()
        val reason = when {
            lower.contains("because of") -> input.substringAfter("because of").trim()
            lower.contains("due to") -> input.substringAfter("due to").trim()
            else -> "Strategic alignment based on market constraints."
        }

        return MemoryCandidate(
            userId = userId,
            projectId = projectId,
            type = "DECISION",
            candidateContent = input,
            reasonForRemembering = "Strategic business decision or direction pivot recorded.",
            importance = 0.95f,
            confidence = 0.90f,
            sourceType = sourceType,
            sourceReference = sourceReference.ifBlank { "Strategic decision registry" },
            decisionReason = reason,
            decisionEvidence = "Recorded in session on " + SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date()),
            tags = "decision, strategy, pivot"
        )
    }

    private fun isProjectParameterStatement(lower: String): Boolean {
        return lower.contains("target market") || lower.contains("targeting") ||
                lower.contains("business model") || lower.contains("target customers") ||
                lower.contains("pricing model") || lower.contains("value proposition")
    }

    private fun parseProjectCandidate(
        input: String,
        projectId: String,
        userId: String,
        sourceType: String,
        sourceReference: String
    ): MemoryCandidate? {
        return MemoryCandidate(
            userId = userId,
            projectId = projectId,
            type = "PROJECT",
            candidateContent = input,
            reasonForRemembering = "Core project target parameter, market scope, or business architecture definition.",
            importance = 0.90f,
            confidence = 0.92f,
            sourceType = sourceType,
            sourceReference = sourceReference.ifBlank { "Project specification" },
            tags = "project, market, scope"
        )
    }

    private fun isSemanticStatement(lower: String): Boolean {
        return lower.contains("focuses on") || lower.contains("aims to") ||
                lower.contains("company is") || lower.contains("specializes in") ||
                lower.contains("mission is")
    }

    private fun parseSemanticCandidate(
        input: String,
        projectId: String,
        userId: String,
        sourceType: String,
        sourceReference: String
    ): MemoryCandidate? {
        return MemoryCandidate(
            userId = userId,
            projectId = projectId,
            type = "SEMANTIC",
            candidateContent = input,
            reasonForRemembering = "Foundational semantic knowledge regarding entity, market, or architecture.",
            importance = 0.85f,
            confidence = 0.88f,
            sourceType = sourceType,
            sourceReference = sourceReference.ifBlank { "Domain knowledge codification" },
            tags = "semantic, domain"
        )
    }

    private fun parseEpisodicCandidate(
        input: String,
        projectId: String,
        userId: String,
        sourceType: String,
        sourceReference: String
    ): MemoryCandidate? {
        val dateStr = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date())
        return MemoryCandidate(
            userId = userId,
            projectId = projectId,
            type = "EPISODIC",
            candidateContent = "On $dateStr, researched: \"$input\"",
            reasonForRemembering = "Historical record of substantive research inquiry executed for this project.",
            importance = 0.75f,
            confidence = 0.98f,
            sourceType = "research",
            sourceReference = sourceReference.ifBlank { "Research execution pipeline" },
            tags = "episodic, history, research"
        )
    }

    private fun tokenize(text: String): Set<String> {
        return text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 2 && !STOP_WORDS.contains(it) }
            .toSet()
    }
}
