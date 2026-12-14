# GoSwift System Architecture (SDS)

## 1. Overview
GoSwift is a local-first, privacy-focused caffeine and energy tracking application. The system consists of an Android mobile application and a Wear OS companion application. It strictly adheres to Modern Android Development (MAD) principles, relying on Jetpack Compose, Kotlin Coroutines, Hilt (Dependency Injection), and Room (SQLite Persistence).

## 2. Module Topology
The application leverages a multi-module architecture to enforce separation of concerns and build time optimization:

* **`apps/mobile`**: The primary smartphone application host. Wires the `GoSwiftMainScreen`, adaptive navigation suite (`NavigationSuiteScaffold`), and application theme.
* **`apps/wear`**: The Wear OS companion host. Utilizes `androidx.wear.compose` to deliver glanceable caffeine tracking and quick-logging on the wrist.
* **`data`**: The centralized repository layer. Handles data orchestration between the local database, AndroidX Health Connect, and DataStore preferences. Contains the core deterministic `CaffeineDecayEngine`.
* **`database`**: The Room persistence implementation. Contains entities (`ShotEntity`), DAOs, and database migrations.
* **`model`**: Pure Kotlin domain models (e.g., `CaffeineShot`) completely decoupled from Android frameworks.
* **`features/*`**: Independent UI modules mapping to specific user journeys:
    * `home`: The Live Fuel Dashboard and Caffeine Remaining Ring.
    * `shots`: Daily schedule timeline, past log history, and Bounded AI advisory integration.
    * `settings`: Pharmacokinetic configuration (half-life, limits), theme selection, and AI opt-in consent.
    * `healthsync`: Health Connect permission onboarding and data bridging.

## 3. Data Flow & State Management
GoSwift employs Unidirectional Data Flow (UDF) via the Model-View-Intent (MVI) pattern:
1. **UI Layer**: Jetpack Compose observes `StateFlow<UiState>` exposed by Hilt ViewModels.
2. **Intent**: User actions trigger `UiEvent` objects processed by the ViewModel.
3. **Data Layer**: Repositories (`ShotRepository`, `PreferencesRepository`) return Kotlin `Flow`s representing the single source of truth.
4. **Domain Layer**: The `DeterministicCaffeineDecayEngine` acts as a pure function, computing instantaneous caffeine levels across timestamps.

## 4. Bounded AI Architecture
To ensure deterministic execution and prevent hallucination of clinical data, AI is strictly bounded:
* **Privacy Wall**: Health Connect data (heart rate, sleep, steps) is strictly isolated to `data/health`. The `SanitizedCaffeineTrendPayload` explicitly guarantees no bio-telemetry crosses into the AI service.
* **Deterministic Fallback**: If the user revokes cloud consent, goes offline, or disables AI, the `CaffeineAdvisoryAiService` automatically falls back to a safe, offline `DeterministicAdvisoryFallback`.

## 5. Security & Isolation
* **Local-First**: No centralized backend. Data never leaves the user's device unless explicitly exported or processed via a consented, ephemeral AI proxy.
* **Backup Exclusion**: `allowBackup="false"` and explicit `data_extraction_rules.xml` ensure sensitive user telemetry is not silently synchronized to cloud accounts.
