# SeaCatz System Architecture

## 1. Overview
SeaCatz is a local-first, privacy-focused ocean-conditions intelligence application for Android. The system strictly adheres to Modern Android Development (MAD) principles, relying on Jetpack Compose, Kotlin Coroutines, Hilt for Dependency Injection, Room for SQLite Persistence, and Ktor for networking. 

## 2. Module Topology
The application leverages a multi-module architecture to enforce strict separation of concerns, deterministic evaluation, and build time optimization:

* **`apps/mobile`**: The primary Android application module. Hosts the Jetpack Compose UI, Material 3 design system, and handles the `MainActivity` lifecycle and Navigation components.
* **`core/domain`**: Pure Kotlin/JVM domain models, abstract repository contracts, and canonical SI unit conversions. Completely decoupled from Android frameworks and the single source of truth for types like `OceanSnapshot` and `BrainReport`.
* **`core/network`**: Responsible for API communication. Utilizes Ktor clients and isolated Data Transfer Object (DTO) adapters to fetch live conditions (e.g., from Open-Meteo).
* **`core/database`**: The offline persistence layer utilizing Room. Contains entities, DAOs, and database configuration to cache local hazards, spots, and checklists.
* **`data`**: The centralized repository layer implementing contracts from `core/domain`. Handles orchestration between `core/network` (live data) and `core/database` (offline cache), as well as pilot data.
* **`brain`**: The pure Kotlin deterministic intelligence engine. Contains `SeaCatzBrain` which evaluates ocean snapshots against versioned `ActivityRuleBook` profiles to generate deterministic safety and outlook reports.
* **`intelligence/*`**: Independent modules mapping to specialized oceanographic analyzers:
    * `wind`: Wind vector analysis (direction, gusts, speed).
    * `wave`: Swell components and offshore/breaking analysis.
    * `tidal`: Tidal phase and next high/low computations.
    * `water`: Sea Surface Temperature (SST) and water quality checks.
    * `marine`: Modeled currents and official warning feeds.
    * `weather`: Ambient weather variables (UV, temp, precipitation).
    * `forecast`: Horizon trend forecasting and reversal detection.

## 3. Data Flow & State Management
SeaCatz employs Unidirectional Data Flow (UDF) via the Model-View-Intent (MVI) pattern:
1. **UI Layer**: Jetpack Compose observes state exposed by Hilt ViewModels.
2. **Intent**: User interactions (e.g., selecting a sport, changing forecast horizons) trigger events processed by the ViewModel.
3. **Data Layer**: Repositories expose Kotlin `Flow`s merging offline cached data and periodic network fetches.
4. **Domain/Brain Layer**: The `SeaCatzBrain` acts as a pure, deterministic function. It takes an `OceanSnapshot` and an `ActivityType` and computes a stateless `BrainReport`.

## 4. Security, Isolation & Privacy
* **Local-First & Anonymous**: No centralized backend for user accounts. The app functions without user registration.
* **Location Privacy**: Foreground location is strictly optional (requested only when a user explicitly taps "Use current location"). Coarse location is sufficient for regional warnings and swell forecasts.
* **Deterministic Rules (No Generative AI)**: All safety assessments are computed using explicit, reviewed, and versioned rules. SeaCatz explicitly avoids Generative AI or LLMs for condition safety evaluations to prevent hallucination of critical marine hazards.
