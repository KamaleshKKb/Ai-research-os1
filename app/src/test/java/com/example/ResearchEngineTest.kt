package com.example

import com.example.ai.research.PipelineProgressState
import com.example.ai.research.PipelineStage
import com.example.ai.research.ResearchEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.net.URI

class ResearchEngineTest {

    private lateinit var engine: ResearchEngine

    @Before
    fun setUp() {
        engine = ResearchEngine()
    }

    @Test
    fun testFiveDistinctResearchQueriesPipeline() = runBlocking {
        val testQueries = listOf(
            "What are the latest developments in solid-state battery technology?",
            "How will quantum computing impact RSA and AES cryptography standards?",
            "Are autonomous electric vertical take-off and landing (eVTOL) aircraft economically viable for urban air mobility?",
            "What are the proven environmental impacts and carbon abatement costs of direct air capture (DAC)?",
            "What are the efficacy rates and clinical trade-offs of GLP-1 receptor agonists for metabolic health?"
        )

        val completedReports = mutableListOf<String>()

        for ((index, query) in testQueries.withIndex()) {
            val progressUpdates = mutableListOf<PipelineProgressState>()
            val stagesObserved = mutableSetOf<PipelineStage>()

            val result = engine.executePipeline(
                projectId = "test-project-$index",
                userQuestion = query,
                onProgress = { state ->
                    progressUpdates.add(state)
                    stagesObserved.add(state.currentStage)
                }
            )

            // 1. Verify Pipeline Execution & Stage Flow
            assertTrue("Progress updates must be emitted throughout pipeline execution", progressUpdates.isNotEmpty())
            assertTrue("Intent analysis stage must be observed", stagesObserved.contains(PipelineStage.INTENT_ANALYSIS))
            assertTrue("Final synthesis stage must be observed", stagesObserved.contains(PipelineStage.FINAL_SYNTHESIS))

            // 2. Verify Final Report Output
            val report = result.report
            assertNotNull("Generated report must not be null", report)
            assertEquals("Query must match", query, report.query)
            assertTrue("Executive summary must not be blank", report.executiveSummary.isNotBlank())
            assertTrue("Key findings must not be blank", report.keyFindings.isNotBlank())
            assertTrue("Confidence score must be valid between 0.0 and 1.0", report.confidenceScore in 0.0f..1.0f)
            assertTrue("Recommendations must not be blank", report.recommendations.isNotBlank())

            // 3. Verify Source Metadata and URL Validity (Never invent citations, valid URLs)
            assertTrue("Must collect sources for query", result.sources.isNotEmpty())
            for (source in result.sources) {
                assertNotNull("Source URL must not be null", source.url)
                assertTrue("Source URL must start with http", source.url.startsWith("http://") || source.url.startsWith("https://"))
                assertTrue("Source title must not be blank", source.title.isNotBlank())
                assertTrue("Source domain must not be blank", source.domain.isNotBlank())
                assertTrue("Credibility score must be between 0.0 and 1.0", source.credibilityScore in 0.0f..1.0f)

                // Validate URI syntax
                val uri = URI(source.url)
                assertNotNull("URI host must not be null", uri.host)
            }

            // 4. Verify Source Deduplication
            val sourceUrls = result.sources.map { it.url.lowercase().trim() }
            val uniqueUrls = sourceUrls.toSet()
            assertEquals("All sources in final collection must be deduplicated", uniqueUrls.size, sourceUrls.size)

            // 5. Verify Extracted Claims & Verification Statuses
            assertTrue("Must extract factual claims for synthesis", result.claims.isNotEmpty())
            for (claim in result.claims) {
                assertTrue("Claim text must not be blank", claim.claimText.isNotBlank())
                assertTrue("Category must be defined", claim.category.isNotBlank())
                assertTrue(
                    "Verification status must be one of VERIFIED, UNCERTAIN, UNSUPPORTED, CONTRADICTED",
                    listOf("VERIFIED", "UNCERTAIN", "UNSUPPORTED", "CONTRADICTED").contains(claim.verificationStatus)
                )
                // When status is VERIFIED, supporting source count should be >= 1
                if (claim.verificationStatus == "VERIFIED") {
                    assertTrue("Verified claims must have at least 1 supporting source", claim.supportingSourcesCount >= 1)
                }
            }

            // 6. Verify Cross References & Evidence Mapping
            assertTrue("Evidence linkages must be generated", result.crossRefs.isNotEmpty())
            val sourceIdSet = result.sources.map { it.id }.toSet()
            val claimIdSet = result.claims.map { it.id }.toSet()

            for (crossRef in result.crossRefs) {
                assertTrue("Evidence link must point to a real source collected in the pipeline", sourceIdSet.contains(crossRef.sourceId))
                assertTrue("Evidence link must point to an extracted claim in the pipeline", claimIdSet.contains(crossRef.claimId))
                assertTrue("Evidence excerpt must not be blank", crossRef.excerpt.isNotBlank())
            }

            // 7. Verify Pipeline Trace Logs
            assertTrue("Trace logs must capture pipeline operations", report.pipelineTrace.isNotBlank())

            completedReports.add(report.id)
        }

        assertEquals("All 5 distinct queries must successfully complete", 5, completedReports.size)
    }
}
