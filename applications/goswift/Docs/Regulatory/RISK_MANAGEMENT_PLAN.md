# GoSwift Hazard Analysis & Risk Management Plan

- **Last Updated:** 2026-12-23
- **Product Version:** `0.1.0-alpha01` (Open Testing)

## Overview
GoSwift is classified as a **General Wellness** product and is **not** a medical device. It does not diagnose, treat, mitigate, or prevent any disease. Nevertheless, ISO 14971-inspired software hazard analysis is maintained to protect users from misleading estimates and protect sensitive wellness data.

## 1. Functional & UX Safety Hazards

### Hazard 1.1: Inaccurate Remaining Caffeine or Clearance Projection
* **Description**: A defect in decay math, planned-vs-logged filtering, or timezone/DST handling could under-report estimated remaining caffeine, leading a user to consume additional caffeine late in the day.
* **Mitigations**:
  * Single shared `DeterministicCaffeineDecayEngine` used across both Mobile and Wear OS (eliminating duplicate hand-rolled decay formulas).
  * UTC `java.time.Instant` arithmetic for all decay and clearance projections, isolating `ZoneId` strictly to local midnight calendar aggregation.
  * Planned future intakes (`isPlanned = true`) excluded from current remaining caffeine and historical timeline points.
  * Automated JUnit verification (`DeterministicCaffeineDecayEngineTest`) covering `0h`, `2.5h`, `5h`, `10h`, `>10` half-lives, multi-dose superposition, closed-form sleep clearance, and DST spring-forward/fall-back transitions.
* **Residual Risk**: Low.

### Hazard 1.2: Age / Low-Body-Weight Over-Consumption Reference Target
* **Description**: Applying a standard `400 mg/day` adult ceiling to an adolescent (`16–17`) or lighter-weight user could suggest an overly high reference target.
* **Mitigations**:
  * `ReferenceLimitCalculator` caps ages `16–17` at `min(100 mg, 2.5 mg/kg)` and scales adult reference limits by `min(400 mg, 5.7 mg/kg)`, while rejecting inputs below age `16`.
  * Reference suggestions require an explicit user tap (`"Apply suggested limit"`) and carry a non-medical informational disclaimer.
  * Verified by `ReferenceLimitCalculatorTest` and `CalculatorProfileSectionTest`.
* **Residual Risk**: Low.

### Hazard 1.3: Misleading Clinical Claims or AI Hallucinations
* **Description**: Generative AI output or UI copy could imply clinical precision or diagnostic health advice.
* **Mitigations**:
  * In `v0.1.0-alpha01`, `CaffeineAdvisoryAiService` is fulfilled on-device by `DeterministicAdvisoryFallback`, eliminating open-ended generative hallucinations.
  * Automated copy scrub (`scripts/test_goswift_e2e.sh` GSP-050) fails builds if clinical/diagnostic terms appear anywhere in production code or Play Store docs.
  * Prominent General Wellness disclaimers on `Home` (first-launch banner) and `Settings`.
* **Residual Risk**: Low.

## 2. Privacy & Data Security Hazards

### Hazard 2.1: Unintended Egress of Health Connect or Body Profile Data
* **Description**: Health Connect metrics (Sleep, HR, HRV, Steps) or local calculator profile attributes (age, weight, height) could leak into external endpoints or cloud backups.
* **Mitigations**:
  * Health Connect SDK access is confined to `:applications:goswift:data` (`data/health`) with automatic 30-day lookback clamping (`resolveSafeWindow`).
  * `SanitizedCaffeineTrendPayload` is statically verified via reflection (`CaffeineAdvisoryAiServiceTest`) and CI grep (`GSP-040`) to exclude all Health Connect and calculator profile fields.
  * Both Mobile and Wear OS manifests enforce `android:allowBackup="false"`, `data_extraction_rules.xml`, and `backup_rules.xml` covering `database`, `sharedpref`, and `datastore/`.
* **Residual Risk**: Low.
