# Phase 4: Persistent Monitoring & Continuous Surveillance Engine

## Overview & Core Philosophy
The **Phase 4 Persistent Monitoring Engine** elevates the AI Research OS from an interactive on-demand query engine into an **autonomous proactive intelligence agent**. The engine perpetually tracks designated strategic topics, monitors primary source literature and government gazettes, executes scheduled research cycles, detects empirical drift against persistent memory and evidence graph claims, analyzes multi-order decision impact, and dispatches actionable smart alerts.

### Guiding Axioms
1. **"Silence is a feature."** Autonomous surveillance that floods an executive's notification feed with inconsequential noise degrades trust. Zero drift must produce zero alerts.
2. **"Most changes are NOT important."** Empirical facts update frequently, but only a small fraction undermine foundational project assumptions or necessitate strategic decision re-evaluation.
3. **"Never silently overwrite memory, evidence, or decisions."** When an empirical contradiction is discovered, past decisions are flagged as `needs_review` with an immutable audit log, and claims are updated to `disputed` with contradicting source references. No user reasoning is ever silently mutated or erased.
4. **"Tiered, cost-aware model routing."** Cheap, high-throughput models perform initial claim diffing; expensive reasoning models are invoked solely when high-significance drifts impact user decisions.

---

## 1. Monitoring Lifecycle

The surveillance engine follows a deterministic, closed-loop state machine:

```
[User Topic Setup] ──> [Next Check Scheduled]
                            │
                            ▼
              [Scheduled / Manual Trigger]
                            │
        ┌───────────────────┴───────────────────┐
        ▼                                       ▼
 [Topic Paused?] ──(Yes)──> [Run Skipped]  [Topic Active]
                                                │
                                                ▼
                                    [Evidence Ingestion]
                               (Query web / Deduplicate URLs)
                                                │
                                                ▼
                                    [Claim Extraction]
                                                │
                                                ▼
                                    [Change Detection Diff]
                                  (Compare with stored claims)
                                                │
                                                ▼
                                    [Impact Analysis Tier]
                            (Cross-reference decisions & memories)
                                                │
                                                ▼
                                    [Smart Alert Policy]
                        (Significance >= Moderate & Decision Impact?)
                                       /              \
                                    (Yes)             (No)
                                     /                  \
                        [Dispatch Alert]           [Maintain Silence]
                               \                        /
                                └───────────┬──────────┘
                                            │
                                            ▼
                               [Integrate Memory/Decisions]
                             - Decision status -> needs_review
                             - Claim status -> disputed
                             - Memory status -> outdated
                                            │
                                            ▼
                               [Compute Next Run Interval]
                                            │
                                            ▼
                                 [Log Monitoring Run]
```

### Topic Entity Attributes (`monitoring_topics`)
- `id`: Globally unique UUID.
- `userId`: Tenant isolation identifier.
- `projectId`: Association with active strategic initiative.
- `topic`: Canonical query title (e.g., *"AI education market in Bangladesh"*).
- `description`: Scope and monitoring perimeter.
- `reason`: Executive justification (e.g., *"Planning commercial entry by 2027"*).
- `priority`: `critical`, `high`, `normal`, `low`.
- `frequency`: `hourly`, `daily`, `weekly`, `monthly`, `custom`.
- `searchStrategy`: Specialized focus (e.g., regulatory gazettes, academic benchmarks, competitor hiring).
- `keywords`: Targeted search vectors.
- `sourcesToWatch`: Whitelisted authoritative domains.
- `relatedMemoryIds`: Linked persistent thesis/preference IDs.
- `relatedClaimIds`: Linked evidence graph claim nodes.
- `relatedDecisionIds`: Linked strategic decision IDs.
- `status`: `active`, `paused`, `completed`, `archived`.
- `lastCheckedAt`, `lastMeaningfulChangeAt`, `nextCheckAt`: Scheduling telemetry.

---

## 2. Change Detection Algorithm

When new research or web scrapes are fetched for a topic, the `ChangeDetectionEngine` compares new assertions against existing claims and categorized memories:

### Classification Taxonomy
| Change Type | Definition | Significance Range | Impact Vector |
| :--- | :--- | :--- | :--- |
| `new_information` | Previously uncataloged empirical facts without historical record. | Minor to Moderate | Informational / Affects Research |
| `confirms_existing` | Independent primary source corroborates existing claims. | Minor | None / Corroborative |
| `updates_existing` | Incremental parameter revision (e.g., market size revised from $400M to $410M). | Minor to Moderate | Affects Research |
| `contradicts_existing` | Direct empirical or legal refutation of a stored claim or core thesis. | Major to Critical | Affects Decisions / Strategy |
| `invalidates_existing` | Complete nullification of a foundational assumption (e.g., regulatory ban, company shutdown). | Critical | Affects Decisions / Strategy |
| `no_change` | Source content hash matches or findings are mathematically indistinguishable. | Trivial | None (Silence Maintained) |

### Significance Matrix
- **Trivial**: Formatting changes, styling updates, editorial rephrasing.
- **Minor**: Metric variations < 5%, routine minor executive hiring.
- **Moderate**: New market entrant, secondary regulatory comment period opened.
- **Major**: Enacted legislation, breakthrough patent invalidated, TAM contraction > 25%.
- **Critical**: Outright sector ban, core supplier bankruptcy, foundational technical impossibility proven.

---

## 3. Impact Analysis Tier

Rather than treating every change in isolation, the `ImpactAnalyzer` projects changes onto the user's active **Decisions**, **Memory**, and **Evidence Graph**:

1. **Decision Assumption Audit**: Does the detected change contradict assumptions documented in approved decisions (e.g., Decision `D-17` assumed unregulated market entry)?
2. **Risk & Opportunity Detection**: Does the change introduce severe operational, financial, or compliance risks, or unlock unforeseen strategic tailwinds?
3. **Regulatory & Competitor Mapping**: Does the shift alter statutory obligations or competitor market share?
4. **Actionable Formulation**: Generates a concrete next step (e.g., *"Audit current launch schedule and initiate state accreditation filings"*).

---

## 4. Smart Alert Policy & Notification Engine

### The Strict Alert Gate
An in-app smart alert is dispatched **ONLY** if:
$$\text{Significance} \ge \text{Moderate} \quad \text{AND} \quad \text{Impact} \in \{\text{affects\_decisions}, \text{affects\_strategy}\}$$

All trivial or confirming updates are **suppressed** from alerts and redirected to the periodic **Intelligence Report** digest.

### Anatomy of an Alert
- **Headline**: High-visibility priority badge (`CRITICAL`, `HIGH`, `NORMAL`).
- **What Changed**: Concise summary of empirical shift.
- **Evidence Sources**: Transparent primary citations with domain origin and credibility ratings.
- **Why It Matters**: Explicit explanation linking the drift to a user project or decision.
- **Impacted Assets**: Linked Project ID and Decision ID.
- **Recommended Action**: Clear executive directive.
- **Confidence Rating**: Algorithmic certainty score.

---

## 5. Intelligence Reports & Chief of Staff Briefings

The `IntelligenceReportEngine` compiles weekly/monthly executive briefings accessible via the Monitoring dashboard:
- **Discovered Primary Sources**: Authoritative new literature cataloged during surveillance runs.
- **Meaningful Intelligence Changes**: High-signal developments aggregated across topics.
- **Impacted Decisions**: Decisions requiring executive review.
- **Open Strategic Risks & Emerging Opportunities**: Forward-looking situational awareness.
- **Recommended Next Actions**: Prioritized roadmap adjustments.
- **Noise Suppression Transparency**: Comprehensive log of suppressed trivial updates explaining *why* they were filtered, maintaining transparency without clutter.

---

## 6. Cost Control & Deduplication Architecture

1. **Strict User Governance**: Surveillance only runs on explicitly registered user topics.
2. **Frequency Throttling**: Hourly monitoring is capped and restricted; defaults to weekly/daily cadence.
3. **URL & Content Hash Deduplication**: Avoids re-processing existing web pages or identical text fragments.
4. **Hierarchical Model Tiering**:
   - `gemini-3.5-flash` (`CHANGE_CLASSIFIER`): Cheap triage and diff classification.
   - `gemini-3.5-flash` (`IMPACT_ANALYZER`): Reasoning invoked strictly when diff indicates potential decision impact.
   - `ALERT_WRITER` & `REPORT_WRITER`: Specialized concise synthesis models.
5. **Circuit Breakers**: If a web retrieval fails or returns HTTP errors, the run is logged as `failed` with diagnostic root cause. No false changes are ever inferred on failed fetches.

---

## 7. Known Limitations & Next Steps
- **External Webhooks**: Push notifications are presently in-app; future milestones will support signed webhook delivery (Slack, Discord, Email).
- **Physical Device Cron Limits**: In mobile environments, background wakeups rely on standard Android WorkManager or foreground triggering. A centralized cloud worker architecture is outlined in `ARCHITECTURE.md`.
