# AI Research OS: Environment & Execution Context

## Runtime Environment
- **Platform**: Android OS (API 26+ / minSdk 26, targetSdk 34)
- **Language**: Kotlin 1.9.22+
- **UI Framework**: Jetpack Compose with Material Design 3 (M3)
- **Local Persistence**: Room SQLite DB (Multi-table schema with indexed foreign keys and Room Coroutine Flow queries)
- **Asynchronous Execution**: Kotlin Coroutines (`viewModelScope`, `Dispatchers.IO`), `StateFlow` and `SharedFlow` reactive state propagation

## Environment Variables & Security Credentials
- Secrets and API keys are injected via the Google AI Studio Secrets Panel and exposed via `BuildConfig`:
  - `BuildConfig.GEMINI_API_KEY`: Model invocation credential.
  - Runtime checks ensure graceful degradation if secrets are not populated in development mode.
- Hardcoded keys in source code are strictly prohibited and actively screened.

## Background Scheduling & Surveillance Architecture
- **Surveillance Dispatch**:
  - In-app execution triggered automatically upon scheduled intervals (`nextCheckAt`) and safe manual user triggering.
  - Production deployments interface with `androidx.work.WorkManager` (`PeriodicWorkRequestBuilder`) or serverless cron runners to schedule surveillance scans without maintaining foreground execution.
- **Deduplication Cache**:
  - Source URLs and content digests are cached in Room to avoid repetitive network scraping and conserve computational resources.
