# Changelog

All notable changes to **AI Research OS** are documented in this file.

## [Phase 4] - Persistent Monitoring Engine

### Added
- **`PersistentMonitoringEngine` (`com.example.ai.monitoring`)**:
  - Continuous surveillance lifecycle execution matching scheduled research cadences against stored memory, evidence graphs, and decisions.
  - `ChangeDetectionEngine`: Deterministic claim diffing classifying shifts as `new_information`, `confirms_existing`, `contradicts_existing`, `updates_existing`, `invalidates_existing`, or `no_change`.
  - `ImpactAnalyzer`: Multi-order projection analyzing assumption invalidation, new risks, strategic opportunities, and affected decisions.
  - `SmartAlertEngine`: Actionable alert generator governed by strict alert policy (alert only on $\ge$ Moderate significance + decision impact) ensuring silence on trivial updates.
  - `IntelligenceReportEngine`: Executive briefing synthesis with sections for newly discovered sources, important shifts, impacted decisions, open risks, emerging opportunities, suggested actions, and transparently suppressed updates.
  - `ModelRouter`: Cost-aware hierarchical model routing isolating cheap flash models for diffing from deep reasoning models for strategic impact analysis.
- **Database Layer (`com.example.data.model`, `com.example.data.local`)**:
  - Database schema upgraded to Version 3.
  - Added `MonitoringTopicEntity`, `MonitoringRunEntity`, `ChangeEntity`, and `InAppNotificationEntity`.
  - Added DAOs for monitoring CRUD, run history, change timelines, and smart alert notifications.
- **User Interface (`com.example.ui.screens.monitoring`)**:
  - Dedicated **Monitoring Screen** with summary cards, pause/resume/delete operations, and manual surveillance scan triggers with simulated drift options.
  - **Create Monitoring Topic Modal**: Full configuration supporting search strategy, frequency, keywords, priorities, and linked decisions/projects.
  - **Change Timeline View**: Expandable chronological audit cards displaying old claim vs new claim diffs, impact analysis, and affected decisions.
  - **In-App Notification Center**: Smart alert hub with actionable directives, priority badges, and read/action tracking.
  - **Executive Intelligence Report Modal**: Chief of Staff briefing modal with noise suppression audit.
  - Direct surveillance establishment shortcuts from Research Reports, Decisions, and Memories.
- **Decision & Memory Integration**:
  - Non-destructive updates: affected decisions transition to `needs_review` with an immutable history audit entry while preserving original user reasoning.
  - Evidence graph integration: contradicted claims transition to `disputed` with linked primary source references.
  - Memory integration: superseded memories transition to `outdated`.
- **Validation Suite (`com.example.Phase4MonitoringEngineTest`)**:
  - Implemented comprehensive automated test coverage for Tests 1 through 8 (Topic creation, run triggering, contradictory drift & alert generation, silence preservation on zero drift, topic pause execution skip, deletion cleanup, strict tenant isolation, and non-destructive decision history updates).

## [Phase 3A] - Persistent Memory Engine

### Added
- **`PersistentMemoryEngine` (`com.example.ai.memory`)**:
  - Controlled candidate detection pipeline for `PREFERENCE`, `PROJECT`, `DECISION`, `SEMANTIC`, and `EPISODIC` memory types.
  - Multi-dimensional retrieval ranking algorithm evaluating keyword overlap, concept matching, confidence/importance, and recency decay.
  - Conflict detection engine identifying market pivots, language overrides, and strategy changes with explanation generation.
  - Security invariant filter rejecting API keys, passwords, authentication secrets, and bearer tokens.
  - Triviality screening dropping transient conversation noise ("I am tired", "Hello there").
- **Database & Model Enhancements (`com.example.data.model`, `com.example.data.local`)**:
  - Upgraded Room Database to Version 2.
  - Expanded `MemoryEntity` with `sourceType`, `sourceReference`, `status` (`active`, `outdated`, `invalidated`, `deleted`), `tags`, `embeddingReference`, and structured decision attributes (`decisionReason`, `decisionEvidence`, `decisionOutcome`).
  - Added DAO queries for multi-parameter search, project/user scoped retrieval, status transitions, soft deletes, and scoped purging.
- **Research Engine Grounding (`com.example.ai.research`)**:
  - Connected memory retrieval to the multi-stage research pipeline.
  - Enhanced report synthesis with memory grounding sections:
    - **Previous Knowledge**
    - **New Evidence**
    - **Changes**
    - **Updated Analysis**
- **User Interface (`com.example.ui.screens`, `com.example.ui.viewmodel`)**:
  - Complete **Memory Dashboard** featuring real-time search and filter tabs: `All`, `Preferences`, `Projects`, `Decisions`, `Research History`, and `Outdated Memories`.
  - Interactive **"Remember this?" Candidate Cards** displaying reasoning, confidence scores, and conflict warnings with supersede actions.
  - Full **Edit & Inspect Dialogs** for provenance auditing and metadata editing.
  - Status management (Active, Outdated, Invalidated) and individual/project/global memory deletion controls.
  - Interactive **Candidate Detection Tester** allowing testing of conversational inputs.
- **Automated Validation Suite (`com.example.PersistentMemoryEngineTest`)**:
  - Test Case 1: Preference memory creation on user declaration.
  - Test Case 2: Research history retrieval on episodic questions.
  - Test Case 3: Target market conflict detection, confirmation, and outdated memory superseding.
  - Test Case 4: Complete exclusion of deleted memories from retrieval.
  - Test Case 5: Strict multi-project memory isolation preventing cross-project data leakage.
  - Test Case 6: Proper handling and exclusion of outdated memories from future queries.
  - Test Case 7: Rejection and omission of irrelevant memories on unrelated topics.
  - Security Invariant: Comprehensive rejection of API keys, bearer tokens, and passwords.
  - Triviality Invariant: Dropping of low-signal conversation noise.
