package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String = "default_user",
    val name: String = "Principal Investigator",
    val email: String = "analyst@researchos.internal",
    val role: String = "Strategic Analyst & Founder",
    val riskTolerance: String = "MODERATE", // LOW, MODERATE, HIGH
    val researchStyle: String = "CONTRARIAN_FIRST", // COMPREHENSIVE, EXECUTIVE_FAST, CONTRARIAN_FIRST
    val preferredLanguage: String = "English",
    val preferredSourceTypes: String = "Academic, Official Regulators, Financial Filings, Industry Primary Data",
    val isGeminiConfigured: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val industry: String = "General Tech",
    val targetGoal: String = "",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "research_reports")
data class ResearchReportEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val query: String,
    val intent: String = "",
    val executiveSummary: String = "",
    val keyFindings: String = "", // Delimited by newline or JSON
    val conflictingInfo: String = "",
    val uncertainties: String = "",
    val recommendations: String = "",
    val researchMethod: String = "Triangulated multi-source web evidence synthesis",
    val confidenceScore: Float = 0.85f,
    val status: String = "COMPLETED", // PLANNING, SEARCHING, EXTRACTING, COMPLETED, FAILED
    val dedupStats: String = "",
    val pipelineTrace: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "research_plan_steps")
data class ResearchPlanStepEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val reportId: String,
    val stepOrder: Int,
    val title: String,
    val subQuestion: String,
    val searchQueries: String,
    val status: String = "COMPLETED", // PENDING, ACTIVE, COMPLETED
    val findingsSummary: String = ""
)

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val reportId: String,
    val url: String,
    val title: String,
    val domain: String,
    val author: String = "Staff Analyst / Agency",
    val publicationDate: String = "2026",
    val retrievalDate: Long = System.currentTimeMillis(),
    val sourceType: String = "INDUSTRY_ANALYSIS", // ACADEMIC, GOVERNMENT, MARKET_REPORT, NEWS, OFFICIAL_FILING, INDUSTRY_ANALYSIS
    val extractedText: String = "",
    val relevanceScore: Float = 0.90f,
    val credibilityScore: Float = 0.88f,
    val isVerified: Boolean = true
)

@Entity(tableName = "claims")
data class ClaimEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val reportId: String,
    val claimText: String,
    val confidenceScore: Float = 0.85f,
    val category: String = "MARKET_OPPORTUNITY", // MARKET_SIZE, COMPETITION, REGULATION, PRICING, RISK
    val supportingSourcesCount: Int = 1,
    val contradictingSourcesCount: Int = 0,
    val verificationReasoning: String = "",
    val verificationStatus: String = "VERIFIED", // VERIFIED, UNCERTAIN, UNSUPPORTED, CONTRADICTED
    val lastVerifiedDate: Long = System.currentTimeMillis()
)

@Entity(tableName = "claim_evidence_cross_refs", primaryKeys = ["claimId", "sourceId"])
data class ClaimEvidenceCrossRef(
    val claimId: String,
    val sourceId: String,
    val relationType: String = "SUPPORTING", // SUPPORTING, CONTRADICTING, RELATED
    val excerpt: String = "",
    val weight: Float = 1.0f
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "default_user",
    val projectId: String,
    val type: String = "SEMANTIC", // SEMANTIC, EPISODIC, DECISION, PREFERENCE, PROJECT
    val content: String,
    val importance: Float = 0.8f,
    val confidence: Float = 0.9f,
    val sourceType: String = "conversation", // conversation, research, decision, user-confirmed, imported-document
    val sourceReference: String = "",
    val sourceContext: String = "",
    val status: String = "active", // active, outdated, invalidated, deleted
    val isInvalidated: Boolean = false,
    val tags: String = "",
    val embeddingReference: String? = null,
    val expiresAt: Long? = null,
    // Structured decision attributes
    val decisionReason: String = "",
    val decisionEvidence: String = "",
    val decisionOutcome: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "decisions")
data class DecisionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val title: String,
    val question: String,
    val optionsSummary: String, // Formatted options comparison
    val recommendation: String,
    val assumptions: String,
    val uncertainties: String,
    val status: String = "PENDING", // PENDING, APPROVED, EXECUTED, REJECTED, needs_review, revised, reversed
    val history: String = "", // Audit trail of changes and review triggers
    val impactedByChangeId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "monitoring_items")
data class MonitoringItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val topic: String,
    val searchStrategy: String = "Continuous multi-query regulatory & competitor diff",
    val frequency: String = "WEEKLY", // DAILY, WEEKLY, REALTIME
    val lastChecked: Long = System.currentTimeMillis(),
    val lastMeaningfulChange: String = "No high-drift anomaly detected",
    val importance: String = "HIGH", // HIGH, MEDIUM, LOW
    val notificationStatus: String = "UP_TO_DATE", // NEW_ALERT, UP_TO_DATE, CHECKING
    val isActive: Boolean = true
)

@Entity(tableName = "monitoring_topics")
data class MonitoringTopicEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "default_user",
    val projectId: String,
    val topic: String,
    val description: String = "",
    val reason: String = "",
    val priority: String = "high", // critical, high, normal, low
    val frequency: String = "weekly", // hourly, daily, weekly, monthly, custom
    val searchStrategy: String = "Continuous multi-query regulatory & competitor diff",
    val keywords: String = "",
    val sourcesToWatch: String = "",
    val relatedMemoryIds: String = "",
    val relatedClaimIds: String = "",
    val relatedDecisionIds: String = "",
    val status: String = "active", // active, paused, completed, archived
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastCheckedAt: Long? = null,
    val lastMeaningfulChangeAt: Long? = null,
    val nextCheckAt: Long? = null,
    val category: String = "MARKET", // e.g., "COMPETITOR", "MARKET", "REGULATION"
    val competitorWebsite: String? = null,
    val threatLevel: String? = null, // "LOW", "MEDIUM", "HIGH", "CRITICAL"
    val industry: String? = null
)

@Entity(tableName = "monitoring_runs")
data class MonitoringRunEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val monitoringTopicId: String,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val status: String = "running", // running, completed, failed, skipped
    val sourcesFound: Int = 0,
    val newSourcesCount: Int = 0,
    val claimsExtracted: Int = 0,
    val changesDetected: Int = 0,
    val impactLevel: String = "none", // none, minor, moderate, major, critical
    val summary: String = "",
    val errorMessage: String? = null
)

@Entity(tableName = "changes")
data class ChangeEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val monitoringTopicId: String,
    val changeType: String = "no_change", // new_information, confirms_existing, contradicts_existing, updates_existing, invalidates_existing, no_change
    val summary: String,
    val oldClaimIds: String = "",
    val newClaimIds: String = "",
    val oldMemoryIds: String = "",
    val newMemoryIds: String = "",
    val affectedDecisionIds: String = "",
    val significance: String = "trivial", // trivial, minor, moderate, major, critical
    val impact: String = "none", // none, informational, affects_research, affects_decisions, affects_strategy
    val confidence: Float = 0.85f,
    val evidenceSourceIds: String = "",
    val detectedAt: Long = System.currentTimeMillis(),
    val notifiedAt: Long? = null,
    val readAt: Long? = null
)

@Entity(tableName = "in_app_notifications")
data class InAppNotificationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "default_user",
    val monitoringTopicId: String,
    val changeId: String? = null,
    val title: String,
    val summary: String,
    val priority: String = "normal", // critical, high, normal, low
    val createdAt: Long = System.currentTimeMillis(),
    val readAt: Long? = null,
    val actionsTakenAt: Long? = null
)

@Entity(tableName = "action_audits")
data class ActionAuditEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val actionLevel: Int = 1, // 0: Read/Analyze, 1: Prepare Action, 2: Consequential Executable
    val actionType: String, // EMAIL_DRAFT, REPORT_EXPORT, PURGE_MEMORY, SETTINGS_CHANGE
    val description: String,
    val payloadPreview: String,
    val status: String = "PENDING_APPROVAL", // DRAFT, PENDING_APPROVAL, EXECUTED, REJECTED
    val requestedAt: Long = System.currentTimeMillis(),
    val executedAt: Long? = null,
    val auditSignature: String = UUID.randomUUID().toString().substring(0, 8).uppercase()
)
