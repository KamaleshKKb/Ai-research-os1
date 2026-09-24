# AI Research OS Architecture: Persistent Memory Engine (Phase 3A)

## High-Level Architecture

```
                                  [ User Inquiry / Chat / Action ]
                                                 │
                                                 ▼
                                     [ Project Context Resolver ]
                                                 │
                                                 ▼
                                    [ Memory Retrieval & Ranking ]
                                  (Multi-dimensional Relevance Scoring)
                                    ├── Keyword & Token Overlap (40%)
                                    ├── Semantic Concept Match (35%)
                                    ├── Importance & Stability (15%)
                                    └── Recency Factor (10%)
                                                 │
                                                 ▼
                                     [ Research Engine (10 Stages) ]
                                    ├── Stage 1: Intent Analysis (Grounded)
                                    ├── Stage 2: Sub-question Decomposition
                                    ├── Stage 3-5: Targeted Web Search & Dedup
                                    ├── Stage 6-8: Passage & Claim Isolation
                                    ├── Stage 9-10: Cross-Check & Confidence
                                    └── Stage 11: Final Report Synthesis
                                           (PREVIOUS KNOWLEDGE, NEW EVIDENCE,
                                            CHANGES, UPDATED ANALYSIS)
                                                 │
                                                 ▼
                                   [ Candidate Detection Pipeline ]
                                    ├── 1. Security & Secrets Screening (Reject Auth Keys)
                                    ├── 2. Triviality Screening (Drop Conversation Noise)
                                    ├── 3. Classification (Preference, Project, Decision...)
                                    ├── 4. Duplication Check (Semantic Overlap > 85%)
                                    └── 5. Conflict Recognition (Market / Strategy Pivots)
                                                 │
                                                 ▼
                                    [ Memory Storage & Lifecycle ]
                                    ├── Auto-Storage (High-confidence, Non-conflicting)
                                    └── "Remember this?" Confirmation Prompt
```

---

## Component Breakdown

### 1. Data Layer (`com.example.data`)

- **`MemoryEntity`** (`Entities.kt`):
  - `id`: UUID primary key.
  - `userId`: Scopes memory to authenticated operator (default `"default_user"`).
  - `projectId`: Isolates memory to target workspace (or `"global"` for universal preferences).
  - `type`: `SEMANTIC`, `EPISODIC`, `DECISION`, `PREFERENCE`, `PROJECT`.
  - `content`: Grounded knowledge representation.
  - `importance`: Float calibrated from `0.0` to `1.0`.
  - `confidence`: Calibrated evidence confidence (`0.0` to `1.0`).
  - `sourceType`: `conversation`, `research`, `decision`, `user-confirmed`, `imported-document`.
  - `sourceReference`: Link back to report ID, audit ID, or message origin.
  - `sourceContext`: Human-readable reason for remembering.
  - `status`: `active`, `outdated`, `invalidated`, `deleted`.
  - `isInvalidated`: Boolean flag synced with status.
  - `tags`: Indexed keyword labels for multi-axis search.
  - `decisionReason`, `decisionEvidence`, `decisionOutcome`: Structured fields for decisions.
  - `createdAt`, `updatedAt`: Ephemeral timestamps for recency decay.

- **`MemoryDao`** (`AppDao.kt`):
  - Room DAO providing reactive `Flow<List<MemoryEntity>>` and suspend operations for search, user filtering, project filtering, status updates, soft deletion, and scoped purge.

### 2. Engine Layer (`com.example.ai.memory`)

- **`PersistentMemoryEngine`**:
  - Implements zero-hallucination candidate extraction rules.
  - Rejects secrets using regex matching for API keys, bearer tokens, and passwords.
  - Enforces minimum threshold filtering on conversational noise.
  - Resolves target market shifts, language overrides, and strategic stance reversals.
  - Implements multi-dimensional retrieval scoring with strict project isolation.

### 3. Repository Layer (`com.example.data.repository.AppRepository`)

- Orchestrates the interplay between the `AppDatabase`, `PersistentMemoryEngine`, and `ResearchEngine`.
- Injects relevant active memories before research pipeline initiation.
- Extracts episodic session records and candidate hypotheses upon research completion.

### 4. UI Layer (`com.example.ui`)

- **`MainViewModel`**:
  - Exposes reactive UI states for memory search, filter tabs, pending candidate queues, and editing dialogs.
- **`MemoryScreen`**:
  - Search input with instantaneous filtering.
  - Categorized tabs (`All`, `Preferences`, `Projects`, `Decisions`, `Research History`, `Outdated`).
  - Interactive "Remember this?" candidate review cards with conflict alerts.
  - Comprehensive memory cards with status indicators, confidence gauges, and action controls (`Inspect`, `Edit`, `Mark Outdated`, `Invalidate`, `Delete`).
  - Safety-confirmed workspace and global purge actions.

---

## Phase 4: Persistent Monitoring & Continuous Surveillance Architecture

```
                  [ Monitoring Topic Entity ]
                               │
                               ▼
               [ Persistent Monitoring Engine ]
                               │
               ┌───────────────┴───────────────┐
               ▼                               ▼
    [ ChangeDetectionEngine ]         [ ImpactAnalyzer ]
    (Fast model / Claim diff)       (Reasoning model / Multi-order)
               │                               │
               └───────────────┬───────────────┘
                               │
                               ▼
                      [ SmartAlertEngine ]
                  (Filtered by Significance & Impact)
                               │
        ┌──────────────────────┴──────────────────────┐
        ▼                                             ▼
 [ In-App Smart Alert ]                      [ Suppressed Noise ]
(Dispatched to Notifications)            (Recorded in Intelligence Report)
        │
        ▼
 [ Cross-Subsystem Updates ]
 ├── DecisionEntity: status -> 'needs_review' + audit history entry
 ├── ClaimEntity: status -> 'disputed' / 'invalidated'
 └── MemoryEntity: status -> 'outdated'
```

### 1. Monitoring Data Model (`Entities.kt`)
- `MonitoringTopicEntity`: User-defined surveillance scope, cadence, priority, and links to projects, decisions, and memories.
- `MonitoringRunEntity`: Comprehensive execution telemetry capturing sources found, claims extracted, drift changes, impact rating, and execution status (`running`, `completed`, `failed`, `skipped`).
- `ChangeEntity`: Categorized claim divergence records detailing old vs new claim nodes, significance, impact vectors, and confidence.
- `InAppNotificationEntity`: High-priority actionable alert records with action tracking.

### 2. Model Router (`ModelRouter.kt`)
Enforces tiered cost control:
- `CHANGE_CLASSIFIER`: High-throughput flash model for semantic diffing.
- `IMPACT_ANALYZER`: Strong reasoning model for decision assumption evaluation.
- `ALERT_WRITER`: Specialized executive alert formatting.
- `REPORT_WRITER`: Comprehensive Chief of Staff intelligence synthesis.

