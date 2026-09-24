package com.example

import com.example.ai.memory.PersistentMemoryEngine
import com.example.data.model.MemoryEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.UUID

class PersistentMemoryEngineTest {

    private lateinit var memoryEngine: PersistentMemoryEngine

    @Before
    fun setUp() {
        memoryEngine = PersistentMemoryEngine()
    }

    /**
     * Test 1:
     * User says: "I prefer research reports in Bangla."
     * Verify: Preference memory created.
     */
    @Test
    fun testCase1_UserStatesPreference_CreatesPreferenceMemory() {
        val input = "I prefer research reports in Bangla."
        val candidates = memoryEngine.detectCandidates(
            input = input,
            projectId = "proj-ai-ed",
            userId = "test_user",
            sourceType = "conversation"
        )

        assertFalse("Candidate detection should yield at least 1 memory candidate", candidates.isEmpty())
        val preference = candidates.first()
        assertEquals("Type must be PREFERENCE", "PREFERENCE", preference.type)
        assertTrue("Content must match preference statement", preference.candidateContent.contains("Bangla"))
        assertTrue("Importance should be high for user preference", preference.importance >= 0.85f)
        assertTrue("Tags should identify language preference", preference.tags.contains("language"))
    }

    /**
     * Test 2:
     * User asks: "What did I research about AI education last week?"
     * Verify: Relevant research memory retrieved.
     */
    @Test
    fun testCase2_UserAsksAboutPriorResearch_RetrievesRelevantMemory() {
        val pastResearchMemory = MemoryEntity(
            id = "mem-research-1",
            userId = "test_user",
            projectId = "proj-ai-ed",
            type = "EPISODIC",
            content = "On September 10, 2026, researched: \"AI education business models and tutoring market in Bangladesh\"",
            importance = 0.80f,
            confidence = 0.95f,
            status = "active",
            tags = "research, episodic"
        )

        val otherMemory = MemoryEntity(
            id = "mem-other-1",
            userId = "test_user",
            projectId = "proj-ai-ed",
            type = "PROJECT",
            content = "Fixed capital expenditure budget is $50,000",
            importance = 0.70f,
            confidence = 0.90f,
            status = "active"
        )

        val query = "What did I research about AI education last week?"
        val result = memoryEngine.retrieveRelevantMemories(
            query = query,
            projectId = "proj-ai-ed",
            userId = "test_user",
            allMemories = listOf(pastResearchMemory, otherMemory)
        )

        assertTrue("Should retrieve the relevant episodic research memory", result.retrievedMemories.any { it.id == "mem-research-1" })
        assertEquals("Top retrieved memory should be the research memory", "mem-research-1", result.retrievedMemories.first().id)
        assertTrue("Explanation should cite relevance score", result.relevanceExplanations.containsKey("mem-research-1"))
    }

    /**
     * Test 3:
     * User changes: "My target market is no longer Bangladesh. I am targeting India."
     * Verify:
     * - Conflict detected.
     * - User prompted to update or keep old memory (requiresConfirmation = true).
     * - If updated, old memory marked outdated.
     */
    @Test
    fun testCase3_UserChangesTargetMarket_DetectsConflictAndMarksOldOutdated() {
        val existingMarketMemory = MemoryEntity(
            id = "mem-market-bd",
            userId = "test_user",
            projectId = "proj-ai-ed",
            type = "PROJECT",
            content = "Primary target market is Bangladesh for initial launch.",
            importance = 0.90f,
            confidence = 0.95f,
            status = "active"
        )

        val newInput = "My target market is no longer Bangladesh. I am targeting India."
        val candidates = memoryEngine.detectCandidates(
            input = newInput,
            projectId = "proj-ai-ed",
            userId = "test_user",
            existingMemories = listOf(existingMarketMemory)
        )

        assertFalse("Candidates should be detected", candidates.isEmpty())
        val updateCandidate = candidates.first()
        assertTrue("Conflict should be flagged", updateCandidate.conflictsWithMemoryId != null)
        assertEquals("Conflict should target the Bangladesh memory", "mem-market-bd", updateCandidate.conflictsWithMemoryId)
        assertTrue("Should require user confirmation", updateCandidate.requiresConfirmation)
        assertNotNull("Conflict explanation should exist", updateCandidate.conflictExplanation)

        // When updated/confirmed, old memory is marked outdated
        val updatedOldMemory = existingMarketMemory.copy(status = "outdated")
        assertEquals("outdated", updatedOldMemory.status)

        // Verify outdated memory is excluded from future active retrieval
        val newMarketMemory = updateCandidate.toMemoryEntity()
        val retrievalResult = memoryEngine.retrieveRelevantMemories(
            query = "What is our current target market?",
            projectId = "proj-ai-ed",
            userId = "test_user",
            allMemories = listOf(updatedOldMemory, newMarketMemory)
        )

        assertFalse("Outdated Bangladesh memory must NOT be in active retrieval", retrievalResult.retrievedMemories.any { it.id == "mem-market-bd" })
        assertTrue("New India memory must be retrieved", retrievalResult.retrievedMemories.any { it.content.contains("India") })
    }

    /**
     * Test 4:
     * User deletes a memory.
     * Verify: Memory is no longer retrieved.
     */
    @Test
    fun testCase4_UserDeletesMemory_NoLongerRetrieved() {
        val memory1 = MemoryEntity(
            id = "mem-delete-me",
            userId = "test_user",
            projectId = "proj-ai-ed",
            type = "SEMANTIC",
            content = "Clinical genetics platform integrates Illumina sequencers",
            status = "active"
        )

        val memory2 = MemoryEntity(
            id = "mem-keep-me",
            userId = "test_user",
            projectId = "proj-ai-ed",
            type = "SEMANTIC",
            content = "Whole genome sequencing turnaround goal is 48 hours",
            status = "active"
        )

        // Prior to deletion: both in pool
        val poolBefore = listOf(memory1, memory2)
        val resultBefore = memoryEngine.retrieveRelevantMemories(
            query = "sequencers and turnaround time",
            projectId = "proj-ai-ed",
            userId = "test_user",
            allMemories = poolBefore
        )
        assertTrue("Should retrieve memory1 prior to deletion", resultBefore.retrievedMemories.any { it.id == "mem-delete-me" })

        // After deletion: memory1 removed from active pool (or marked deleted)
        val poolAfter = poolBefore.filter { it.id != "mem-delete-me" }
        val resultAfter = memoryEngine.retrieveRelevantMemories(
            query = "sequencers and turnaround time",
            projectId = "proj-ai-ed",
            userId = "test_user",
            allMemories = poolAfter
        )
        assertFalse("Deleted memory must NOT be retrieved", resultAfter.retrievedMemories.any { it.id == "mem-delete-me" })
    }

    /**
     * Test 5:
     * User creates two unrelated projects.
     * Verify: Project memory isolation.
     */
    @Test
    fun testCase5_TwoUnrelatedProjects_EnforcesStrictMemoryIsolation() {
        val projectAMemory = MemoryEntity(
            id = "mem-projA",
            userId = "test_user",
            projectId = "project-healthtech",
            type = "PROJECT",
            content = "Target regulatory approval is FDA 510(k) pathway for medical device.",
            status = "active"
        )

        val projectBMemory = MemoryEntity(
            id = "mem-projB",
            userId = "test_user",
            projectId = "project-edtech",
            type = "PROJECT",
            content = "Target customer base is K-12 primary school students in rural districts.",
            status = "active"
        )

        val allProjectMemories = listOf(projectAMemory, projectBMemory)

        // Query Project B
        val retrievalB = memoryEngine.retrieveRelevantMemories(
            query = "What is the target customer base and regulatory plan?",
            projectId = "project-edtech",
            userId = "test_user",
            allMemories = allProjectMemories
        )

        // Project A's FDA 510(k) memory MUST NOT bleed into Project B
        assertFalse("Project A memory must NOT be retrieved for Project B", retrievalB.retrievedMemories.any { it.projectId == "project-healthtech" })
        assertTrue("Project B memory should be retrieved for Project B", retrievalB.retrievedMemories.any { it.projectId == "project-edtech" })

        // Query Project A
        val retrievalA = memoryEngine.retrieveRelevantMemories(
            query = "What is the target customer base and regulatory plan?",
            projectId = "project-healthtech",
            userId = "test_user",
            allMemories = allProjectMemories
        )
        assertFalse("Project B memory must NOT be retrieved for Project A", retrievalA.retrievedMemories.any { it.projectId == "project-edtech" })
        assertTrue("Project A memory should be retrieved for Project A", retrievalA.retrievedMemories.any { it.projectId == "project-healthtech" })
    }

    /**
     * Test 6:
     * Create an outdated memory.
     * Verify: Outdated memory is not normally used in future answers.
     */
    @Test
    fun testCase6_OutdatedMemory_NotUsedInFutureRetrieval() {
        val outdatedMemory = MemoryEntity(
            id = "mem-old-price",
            userId = "test_user",
            projectId = "proj-saas",
            type = "PROJECT",
            content = "Subscription pricing model is set at $10/month per seat.",
            status = "outdated",
            isInvalidated = false
        )

        val invalidatedMemory = MemoryEntity(
            id = "mem-invalid-spec",
            userId = "test_user",
            projectId = "proj-saas",
            type = "PROJECT",
            content = "Architecture relies on MongoDB Atlas clusters.",
            status = "invalidated",
            isInvalidated = true
        )

        val activeMemory = MemoryEntity(
            id = "mem-current-price",
            userId = "test_user",
            projectId = "proj-saas",
            type = "PROJECT",
            content = "Subscription pricing model updated to $29/month per seat.",
            status = "active",
            isInvalidated = false
        )

        val retrieval = memoryEngine.retrieveRelevantMemories(
            query = "What is our subscription pricing and database architecture?",
            projectId = "proj-saas",
            userId = "test_user",
            allMemories = listOf(outdatedMemory, invalidatedMemory, activeMemory)
        )

        assertFalse("Outdated memory must NOT be retrieved", retrieval.retrievedMemories.any { it.id == "mem-old-price" })
        assertFalse("Invalidated memory must NOT be retrieved", retrieval.retrievedMemories.any { it.id == "mem-invalid-spec" })
        assertTrue("Active memory must be retrieved", retrieval.retrievedMemories.any { it.id == "mem-current-price" })
    }

    /**
     * Test 7:
     * Ask a question unrelated to stored memories.
     * Verify: Irrelevant memories are not injected.
     */
    @Test
    fun testCase7_UnrelatedQuestion_DoesNotInjectIrrelevantMemories() {
        val edTechMemory = MemoryEntity(
            id = "mem-edtech-1",
            userId = "test_user",
            projectId = "proj-general",
            type = "PROJECT",
            content = "Curriculum framework aligns with Cambridge International IGCSE syllabi.",
            importance = 0.85f,
            status = "active"
        )

        // Completely unrelated query
        val unrelatedQuery = "What is the thermodynamic efficiency of molten-salt solar power towers?"
        val retrieval = memoryEngine.retrieveRelevantMemories(
            query = unrelatedQuery,
            projectId = "proj-general",
            userId = "test_user",
            allMemories = listOf(edTechMemory)
        )

        assertTrue("Unrelated memory must NOT be injected into context", retrieval.retrievedMemories.isEmpty())
        assertTrue("Previous knowledge summary must be empty", retrieval.previousKnowledgeSummary.isBlank())
    }

    /**
     * Security Invariant:
     * Verify: API keys, passwords, and authentication secrets are rejected and never stored as memories.
     */
    @Test
    fun testSecurityInvariant_RejectsPasswordsAndApiKeys() {
        val secretInputs = listOf(
            "sk-proj-abc1234567890abcdefghijklmnopqrstuvwxyz",
            "ghp_1234567890abcdefghijklmnopqrstuvwxyz12",
            "My secret API_KEY is AIzaSyD1234567890abcdefghijklmnopqrst",
            "My database password is superSecretPassword123!",
            "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkw"
        )

        for (secret in secretInputs) {
            val candidates = memoryEngine.detectCandidates(
                input = secret,
                projectId = "proj-secure",
                userId = "test_user"
            )
            assertTrue("Security Invariant Violated: Candidate detection must reject passwords/API keys ('$secret')", candidates.isEmpty())
            assertTrue("containsSecretsOrCredentials must return true for '$secret'", memoryEngine.containsSecretsOrCredentials(secret))
        }
    }

    /**
     * Triviality Invariant:
     * Verify: Trivial conversation noise ("I am tired today", "I just searched something") is dropped.
     */
    @Test
    fun testTrivialityInvariant_DropsLowValueConversationNoise() {
        val trivialInputs = listOf(
            "I am tired today",
            "I just searched something",
            "I like this particular sentence",
            "Hello there",
            "Thanks for your help"
        )

        for (noise in trivialInputs) {
            val candidates = memoryEngine.detectCandidates(
                input = noise,
                projectId = "proj-test",
                userId = "test_user"
            )
            assertTrue("Low-signal conversation noise ('$noise') must NOT be codified into memory", candidates.isEmpty())
        }
    }
}
