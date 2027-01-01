# GoSwift Software Requirements Specification (SRS)

- **Last Updated:** 2026-12-23
- **Version:** `0.1.0-alpha01` (Open Testing)

## 1. Product Perspective
GoSwift is a non-medical mobile and Wear OS companion application designed for general wellness lifestyle tracking. It helps users log caffeine, hydration, and meal calories while providing deterministic mathematical estimates of remaining caffeine and sleep-threshold clearance times.

## 2. Functional Requirements

### 2.1 Caffeine, Hydration & Nutrition Logging
* **REQ-1.1**: The system shall allow users to log caffeine intakes in milligrams (`1–600 mg`) with beverage/source labels and timestamps, as well as schedule future planned doses.
* **REQ-1.2**: The system shall support deleting individual logged or planned doses and wiping all local caffeine, water, and meal logs via an explicit confirmation dialog in Settings.
* **REQ-1.3**: The system shall provide one-tap quick-log actions for caffeine, water, and meal calories across both Mobile (`Home` and `Log` tabs) and Wear OS (`Quick Log`).
* **REQ-1.6**: Recent phone logs, log deletions, and the daily limit, half-life, sleep threshold, water goal, units, and vibration setting shall reach the paired watch. The body profile and Health Connect data shall not be sent.
* **REQ-1.7**: Water amounts shall be shown and entered in the units chosen in Settings (mL or fl oz) on both Mobile and Wear OS.
* **REQ-1.8**: When the haptics setting is on, logging caffeine, water, or a meal shall give a short vibration.
* **REQ-1.9**: When the Evening Curfew setting is on, the caffeine form and the Schedule (today and yesterday) shall mark drinks estimated to keep caffeine above the sleep threshold at 10 PM, except drinks adding under 5 mg when earlier drinks already exceed it.
* **REQ-1.5**: Caffeine, water, and meals logged on Wear OS shall reach the paired phone, including logs made while the phone is out of range, without duplicates.
* **REQ-1.4**: All Wear OS quick-log writes shall execute inside `NonCancellable` persistence blocks before popping navigation so swipe/back transitions never drop user entries.

### 2.2 Pharmacokinetic Decay & Reference Limit Calculator
* **REQ-2.1**: The system shall deterministically calculate estimated remaining caffeine at any `java.time.Instant` using first-order exponential decay (`DeterministicCaffeineDecayEngine`) across Mobile and Wear OS.
* **REQ-2.2**: The system shall support user-configurable parameters persisted in Jetpack DataStore: Daily Limit (`50–600 mg`, default `400 mg`), Elimination Half-Life (`2.0–10.0 h`, default `5.0 h`), Sleep Readiness Threshold (`15–100 mg`, default `50 mg`), Hydration Goal (`1500–4000 mL`), and Quick Microdose Preset (`10 / 15 / 20 / 25 mg`).
* **REQ-2.3**: The system shall project the closed-form sleep-readiness `Instant` and render a 24-hour clearance timeline separating confirmed past logs from future planned doses.
* **REQ-2.4**: The system shall handle timezone travel and Daylight Saving Time transitions without skewing decay math by anchoring timestamps in UTC and using `ZoneId` strictly for local calendar-day boundaries.
* **REQ-2.5**: The system shall provide an optional local-only **Reference Limit Calculator** (`ReferenceLimitCalculator`) supporting Metric and Imperial units, applying a `100 mg` cap (`2.5 mg/kg`) for ages `16–17` and a `400 mg` cap (`5.7 mg/kg`) for ages `18+`, and rejecting ages under `16`.

### 2.3 Android Health Connect Integration
* **REQ-3.1**: The system shall request only the 8 declared foreground Health Connect permissions via Android's `PermissionController` contract and handle partial grants, revocation, and SDK unavailability gracefully.
* **REQ-3.2**: When authorized, the system shall dual-write logged caffeine doses (`NutritionRecord` caffeine mass), meal calories (`NutritionRecord` energy), and water (`HydrationRecord`) to Health Connect using the device's local timezone offset.
* **REQ-3.3**: Zero-calorie caffeine `NutritionRecord` entries shall be filtered out of meal calorie lists so beverage logs do not pollute meal logs.
* **REQ-3.4**: All Health Connect reads (Sleep duration & Deep/REM stages, Heart Rate, HRV RMSSD, Daily Steps) shall be automatically clamped to a 30-day lookback window (`resolveSafeWindow`).

### 2.4 Bounded Trend Advisory & User Disclosures
* **REQ-4.1**: The system shall provide an opt-in 7-day caffeine pacing summary (`CaffeineAdvisoryAiService`) powered on-device by `DeterministicAdvisoryFallback`.
* **REQ-4.2**: `SanitizedCaffeineTrendPayload` shall exclude all Health Connect records and `UserCalculatorProfile` fields.
* **REQ-4.3**: The UI shall prominently display a dismissible first-launch General Wellness Non-Medical Disclaimer, label decay metrics as `"Estimated caffeine remaining"`, provide JSON data export, and link directly to the hosted Privacy Policy.

## 3. Non-Functional Requirements
* **NFR-1 (Offline-First)**: 100% of logging, pharmacokinetic decay math, reference limit calculation, and deterministic trend summaries shall function offline with zero network dependency.
* **NFR-2 (Privacy & Backup Hardening)**: Both Mobile and Wear OS apps shall enforce `android:allowBackup="false"` and exclude Room databases, SharedPreferences, and DataStore files from cloud backups and device transfers.
* **NFR-3 (Adaptive Multi-Form-Factor UI)**: Mobile UI shall adapt across compact phones, tablets, and foldables via `NavigationSuiteScaffold` with full Light/Dark/System Material 3 theming and `tnum` tabular numerals; Wear OS UI shall support round displays via `ScalingLazyColumn` and `AppScaffold`.
* **NFR-4 (Release Hardening)**: Release bundles (`bundleRelease`) shall compile cleanly under R8 minification and resource shrinking, pass `lintRelease` with zero errors, stay well under `< 30 MB`, and maintain 16 KB ELF page alignment compatibility.
