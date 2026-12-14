# GoSwift Hazard Analysis & Risk Management Plan

## Overview
GoSwift is classified as a \"General Wellness\" product. It is NOT a medical device. It does not diagnose, treat, or prevent any disease. However, rigorous software risk management is employed to ensure user safety and prevent data mismanagement.

## 1. Safety Hazards

### Hazard 1.1: Inaccurate Clearance Calculation
* **Description**: A software bug in the deterministic math model could cause the app to under-report the remaining caffeine in the bloodstream, leading a user to ingest more caffeine than intended.
* **Mitigation**: 
  * Strict unit testing of the `DeterministicCaffeineDecayEngine` (including edge cases: `0h`, `5h`, overlapping doses, DST boundaries).
  * Use of robust `java.time.Instant` representing absolute UTC timestamps rather than localized device clocks for metabolic math.
* **Residual Risk**: Low.

### Hazard 1.2: Misleading Medical Information via Generative AI
* **Description**: The GenAI model hallucinates and produces clinical/diagnostic claims (e.g., advising a user about heart arrhythmia or blood concentration levels).
* **Mitigation**:
  * **System Prompts**: The LLM prompt enforces strict behavioral boundaries avoiding medical diagnostics.
  * **Deterministic Fallbacks**: Offline UI rules supersede LLM output.
  * **Disclaimer**: Persistent legal and non-medical disclaimers embedded in UI (`PrivacyPolicy` and settings).
* **Residual Risk**: Low.

## 2. Privacy & Security Hazards

### Hazard 2.1: Leakage of Protected Health Information (PHI)
* **Description**: Third-party logging, crash reporting, or Cloud AI models maliciously or inadvertently ingest the user's Health Connect data (e.g., HRV or Sleep Sessions).
* **Mitigation**: 
  * Strict domain segregation (Health Connect API accesses are sandboxed into `data/health`). 
  * **Privacy Wall Payload**: `SanitizedCaffeineTrendPayload` strictly enforces via regression testing that no `health` models map into the cloud endpoint API.
  * Manifest configurations enforce `android:allowBackup="false"`.
* **Residual Risk**: Low.
