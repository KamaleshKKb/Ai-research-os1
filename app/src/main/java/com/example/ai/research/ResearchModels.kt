package com.example.ai.research

import com.example.data.model.*

enum class PipelineStage(val title: String, val description: String) {
    INTENT_ANALYSIS("1. Intent Analysis", "Deconstructing objective, domain scope, and temporal boundaries..."),
    RESEARCH_PLAN("2. Research Plan", "Decomposing complex inquiry into structured sub-questions..."),
    SEARCH_QUERIES("3. Search Queries", "Synthesizing targeted Boolean query operators and site filters..."),
    WEB_SEARCH("4. Web Search", "Executing targeted queries across authoritative registries..."),
    SOURCE_COLLECTION("5. Source Collection", "Ingesting source metadata, institutional authors, and publication dates..."),
    SOURCE_DEDUPLICATION("6. Source Deduplication", "Normalizing canonical URLs and merging syndicated references..."),
    PASSAGE_EXTRACTION("7. Passage Extraction", "Isolating high-density empirical passages and quantitative data..."),
    CLAIM_EXTRACTION("8. Claim Extraction", "Formulating testable atomic assertions across categories..."),
    EVIDENCE_MAPPING("9. Evidence Mapping", "Linking claims to primary sources with evidence weights..."),
    CROSS_CHECKING("10. Cross-Checking", "Corroborating claims and detecting contradictory viewpoints..."),
    FINAL_SYNTHESIS("11. Final Synthesis", "Synthesizing executive brief, uncertainties, and evidence score...")
}

data class PipelineProgressState(
    val currentStage: PipelineStage = PipelineStage.INTENT_ANALYSIS,
    val completedStages: Set<PipelineStage> = emptySet(),
    val stageMessage: String = "",
    val activeSubQuestions: List<String> = emptyList(),
    val activeQueries: List<String> = emptyList(),
    val candidateSourcesCount: Int = 0,
    val uniqueSourcesCount: Int = 0,
    val duplicatesFilteredCount: Int = 0,
    val extractedClaimsCount: Int = 0,
    val contradictoryPointsFound: Int = 0,
    val overallConfidence: Float = 0.85f,
    val traceLogs: List<String> = emptyList()
)

data class ResearchIntent(
    val primaryDomain: String,
    val queryCategory: String, // MARKET_SIZE, FEASIBILITY, REGULATION, BENCHMARK, POLICY
    val coreHypothesis: String,
    val timeHorizon: String,
    val requiredSourceTypes: List<String>
)

data class CandidateSource(
    val originalUrl: String,
    val title: String,
    val domain: String,
    val author: String,
    val publicationDate: String,
    val sourceType: String, // GOVERNMENT, ACADEMIC, MARKET_REPORT, OFFICIAL_FILING, INDUSTRY_ANALYSIS
    val extractedText: String,
    val relevanceScore: Float,
    val credibilityScore: Float,
    val isVerified: Boolean = true
)

data class ClaimDraft(
    val claimText: String,
    val category: String,
    val status: String, // VERIFIED, UNCERTAIN, UNSUPPORTED, CONTRADICTED
    val confidenceScore: Float,
    val verificationReasoning: String,
    val supportingSourceIndices: List<Int>,
    val contradictingSourceIndices: List<Int>,
    val excerpts: List<String>
)

data class ResearchEngineResult(
    val report: ResearchReportEntity,
    val planSteps: List<ResearchPlanStepEntity>,
    val sources: List<SourceEntity>,
    val claims: List<ClaimEntity>,
    val crossRefs: List<ClaimEvidenceCrossRef>,
    val dedupStats: String,
    val pipelineTrace: String
)
