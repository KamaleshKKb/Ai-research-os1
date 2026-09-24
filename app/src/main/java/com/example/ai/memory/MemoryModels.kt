package com.example.ai.memory

import com.example.data.model.MemoryEntity
import java.util.UUID

enum class MemoryType(val label: String) {
    SEMANTIC("Semantic"),
    EPISODIC("Episodic"),
    DECISION("Decision"),
    PREFERENCE("Preference"),
    PROJECT("Project")
}

enum class MemoryStatus(val value: String) {
    ACTIVE("active"),
    OUTDATED("outdated"),
    INVALIDATED("invalidated"),
    DELETED("deleted")
}

enum class MemorySourceType(val value: String) {
    CONVERSATION("conversation"),
    RESEARCH("research"),
    DECISION("decision"),
    USER_CONFIRMED("user-confirmed"),
    IMPORTED_DOCUMENT("imported-document")
}

data class MemoryCandidate(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "default_user",
    val projectId: String,
    val type: String, // SEMANTIC, EPISODIC, DECISION, PREFERENCE, PROJECT
    val candidateContent: String,
    val reasonForRemembering: String,
    val importance: Float, // 0.0 - 1.0
    val confidence: Float, // 0.0 - 1.0
    val sourceType: String, // conversation, research, decision, user-confirmed, imported-document
    val sourceReference: String,
    val requiresConfirmation: Boolean = false,
    val conflictsWithMemoryId: String? = null,
    val conflictExplanation: String? = null,
    val isSensitive: Boolean = false,
    val tags: String = "",
    val decisionReason: String = "",
    val decisionEvidence: String = "",
    val decisionOutcome: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toMemoryEntity(): MemoryEntity {
        return MemoryEntity(
            id = id,
            userId = userId,
            projectId = projectId,
            type = type,
            content = candidateContent,
            importance = importance,
            confidence = confidence,
            sourceType = sourceType,
            sourceReference = sourceReference,
            sourceContext = reasonForRemembering,
            status = "active",
            isInvalidated = false,
            tags = tags,
            decisionReason = decisionReason,
            decisionEvidence = decisionEvidence,
            decisionOutcome = decisionOutcome,
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis()
        )
    }
}

data class MemoryConflict(
    val existingMemory: MemoryEntity,
    val newCandidateContent: String,
    val conflictType: String, // MARKET_SHIFT, PREFERENCE_OVERRIDE, STRATEGY_PIVOT, FACT_CONTRADICTION
    val explanation: String,
    val suggestedAction: String // MARK_OUTDATED_AND_REPLACE, ASK_USER, INVALIDATE_OLD
)

data class MemoryRetrievalResult(
    val retrievedMemories: List<MemoryEntity>,
    val relevanceScores: Map<String, Float> = emptyMap(),
    val relevanceExplanations: Map<String, String> = emptyMap(),
    val previousKnowledgeSummary: String = "",
    val userPreferencesSummary: String = "",
    val projectKnowledgeSummary: String = "",
    val previousDecisionsSummary: String = "",
    val episodicHistorySummary: String = ""
)
