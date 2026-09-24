# Security Architecture & Policies

## 1. Multi-Tenant Data Isolation
- **User Scoping**: Every database entity (`MonitoringTopicEntity`, `InAppNotificationEntity`, `MemoryEntity`, `DecisionEntity`, `ActionAuditEntity`) enforces strict `userId` segregation.
- **Query Protection**: All repository and DAO query methods filter by the authenticated user's ID. Data, alert notifications, and detected change histories from one operator can never be accessed or viewed by another operator (validated in `Phase4MonitoringEngineTest.test7_multiUserIsolation`).

## 2. API Key & Credential Safety
- **No Hardcoded Keys**: API credentials and runtime secrets must never be committed to source code or git history.
- **BuildConfig Injection**: Secrets are injected via the Google AI Studio Secrets Panel and accessed strictly through `BuildConfig`.
- **Memory & Surveillance Sanitization**: Active regex filters intercept and reject any content containing API keys, private certificates, bearer tokens, or password strings from entering persistent memory, monitoring queries, or logs.

## 3. Safe Action Execution Governance
- **Level 0 (Autonomous/Informational)**: Low-risk analytical and retrieval operations executed automatically without interruption.
- **Level 1 (Read/Cataloging)**: Source ingestion, claim extraction, and candidate logging executed within local sandbox.
- **Level 2 (High-Impact / External Mutation)**: Irreversible actions (e.g., executing decisions, wiping memory collections, dispatching external communications) require explicit human confirmation via the `SafeActionConfirmationDialog`.

## 4. Non-Destructive Update Invariant
- **No Silent Overwrites**:
  - Strategic decisions affected by contradictory surveillance evidence transition to `needs_review` with an immutable audit entry appended to `history`. The user's original reasoning, questions, and recommendations are preserved unaltered.
  - Evidence graph claims contradicted by new findings transition to `disputed`, preserving the original claim node and linking new counter-evidence.
  - Memories superseded by fresh empirical findings are transitioned to `outdated`, maintaining complete historical auditability.
