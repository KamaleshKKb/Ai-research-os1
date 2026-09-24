# AI Research OS

AI Research OS is a high-conviction, evidence-grounded research operating system built for Android using Kotlin and Jetpack Compose. It integrates controlled multi-stage research workflows, empirical source verification, and a persistent memory engine to retain context across research sessions.

---

## Phase 3A: Persistent Memory Engine

Phase 3A elevates AI Research OS from a stateless assistant into an explainable, persistent research system with selective long-term memory.

### Core Objectives & Principles

1. **Selective Retention**: Conversations are **never** indiscriminately saved as memories. Memories are extracted only when they represent high-signal strategic choices, persistent user preferences, verified project constraints, or episodic research milestones.
2. **Explainability & Provenance**: Every stored memory records its origin (conversation, research pipeline, strategic decision, or user confirmation), confidence calibration, importance score, and human-readable reasoning.
3. **Editable, Auditable & Removable**: Users maintain total sovereignty over memory:
   - Real-time search across memory text, tags, and source provenance.
   - Categorized tabs for **All Memories**, **Preferences**, **Projects**, **Decisions**, **Research History**, and **Outdated Memories**.
   - Full in-place editing of content, importance, and classification.
   - Status transitions (`active` → `outdated` → `invalidated` → `deleted`).
   - Project-level memory wipe and complete personal memory purge with confirmation dialogs.
4. **Project Isolation & Privacy**: Memories are scoped strictly to the authenticated user and their active workspace. Insights from one project never bleed into unrelated projects.
5. **Security Safeguards**: API keys, passwords, bearer tokens, and authentication secrets are automatically detected and rejected from storage.
6. **Conflict Resolution**: Contradictions between previous memories and fresh assertions (e.g., target market shifts or preference overrides) are explicitly detected and presented via interactive "Remember this?" prompts with options to supersede the older memory.

---

## Memory Classification & Hierarchy

| Type | Description | Retention Horizon | Example |
| :--- | :--- | :--- | :--- |
| **PREFERENCE** | User-specific operational and research preferences | Global (Multi-Project) | *"I prefer research reports in Bangla."* |
| **PROJECT** | Target customers, market scope, constraints, and business models | Project-Scoped | *"Target market is India with localized curricula."* |
| **DECISION** | High-conviction strategic choices with rationale and trade-offs | Project-Scoped | *"Postponed B2C expansion due to elevated CAC."* |
| **SEMANTIC** | Stable domain truths, core capabilities, and verified market structures | Project-Scoped | *"The firm specializes in multi-modal LLM evaluations."* |
| **EPISODIC** | Timestamped logs of research sessions and completed inquiries | Project-Scoped | *"On Sep 16, 2026, researched battery cell degradation."* |

---

## Controlled Research Pipeline Integration

When executing a research investigation:
1. **Memory Retrieval & Prior Grounding**: The system searches active, non-invalidated memories for the project, computes relevance scores (keyword overlap + concept matching + recency + importance), and excludes irrelevant memories.
2. **10-Stage Evidence Investigation**: Sub-question decomposition, targeted search query formulation, primary source collection, deduplication, passage extraction, claim isolation, and cross-checking.
3. **Memory-Aware Synthesis**: When previous memories or prior decisions exist, the synthesized report explicitly contrasts:
   - `PREVIOUS KNOWLEDGE`: Summarizes earlier established context and decisions.
   - `NEW EVIDENCE`: Empirical findings extracted from verified primary sources.
   - `CHANGES`: Evolution and divergence between prior knowledge and new evidence without presuming prior decisions were erroneous.
   - `UPDATED ANALYSIS`: Forward-looking strategic conclusions allowing reassessment.
4. **Selective Memory Candidate Codification**: Creates an episodic memory for the inquiry and presents strategic candidates for confirmation.

---

## Phase 4: Persistent Monitoring Engine

Phase 4 transforms AI Research OS into an autonomous sentinel that continuously monitors strategic topics, primary literature, and regulatory shifts on behalf of the user.

### Core Surveillance Capabilities
1. **Continuous Topic Surveillance**: Schedule automatic background or triggered research sweeps (`monitoring_topics`) with configurable cadences (hourly, daily, weekly, monthly).
2. **Deterministic Change Detection**: Compares incoming evidence claims against stored evidence graphs and persistent memories (`new_information`, `confirms_existing`, `contradicts_existing`, `updates_existing`, `invalidates_existing`, `no_change`).
3. **Multi-Order Impact Analysis**: Determines whether empirical shifts affect project strategy, introduce new risks, weaken assumptions, or necessitate decision re-evaluations.
4. **Actionable Smart Alerts**: High-signal alert notifications (`in_app_notifications`) containing explicit what-changed summaries, primary evidence citations, affected decisions, and recommended next actions.
5. **Silence as a Feature**: Trivial and confirming updates are noise-suppressed to prevent user notification fatigue.
6. **Executive Intelligence Reports**: Periodic Chief of Staff digest views summarizing new sources, significant drifts, impacted decisions, open risks, emerging opportunities, and suppressed noise.
7. **Cross-Subsystem Memory & Decision Integration**: When a contradiction is verified, associated decisions transition to `needs_review` with an immutable audit entry, claims in the evidence graph become `disputed`, and superseded memories are marked `outdated`—without ever silently overwriting user thinking.

---

## Running the Application & Tests

- **Build APK**: `compile_applet` / `gradle assembleDebug`
- **Unit Test Suite**: `gradle :app:testDebugUnitTest`
  - Validates Phase 3A (Memory engine, isolation, conflict resolution) and Phase 4 (Surveillance lifecycle, contradictory alerts, silence preservation, pause/delete handling, tenant isolation, and non-destructive decision updates).
