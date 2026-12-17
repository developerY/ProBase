# SeaCatz Verification & Validation (V&V)

## 1. Testing Strategy
SeaCatz mandates a high degree of test coverage, specifically concerning the `SeaCatzBrain` and the Intelligence Analyzers, as these systems inform users of potentially hazardous ocean conditions.

The testing pyramid focuses heavily on unit testing the deterministic engine, supported by UI instrumentation tests for Compose components.

## 2. Unit Testing (JVM)
Located in `src/test/kotlin` across all modules:
* **Intelligence Analyzers**: Each of the 7 analyzers (`WindIntelligenceAnalyzer`, `WaveIntelligenceAnalyzer`, etc.) is tested against extreme boundary conditions (e.g., hurricane-force winds, negative periods, missing fields).
* **Brain Orchestration**: `SeaCatzBrainTest` verifies that official warnings correctly gate positive condition reports. It asserts that missing `ActivityRuleProfile` configurations result in safe `RULES_NOT_CONFIGURED` outputs.
* **Repositories**: Network responses are mocked using Turbine and Kotlin Coroutines testing utilities to simulate offline modes, slow networks, and corrupted DTOs.

**Execution Command:**
```bash
./gradlew test testDebugUnitTest
```

## 3. UI & Instrumentation Testing
Located in `apps/mobile/src/androidTest/kotlin`:
* **Compose UI Tests**: Verifies that active warning banners (Hierarchy Level 1) are visually rendered and cannot be dismissed.
* Tests validate the 5 primary destinations (Home, Ocean Map, Forecast, Brain, Safety).

## 4. Continuous Integration
All PRs are gated by a successful execution of the test suite and a linting pass. 
Given the strict safety constraints of the application, any modification to `ActivityRuleBook.kt` thresholds requires manual code review by the core maintainers.
