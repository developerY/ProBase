# GoSwift Architecture & UI Redesign - Review & Feedback Log

This document consolidates the architectural reviews, safety analysis, and refinement notes for the GoSwift caffeine tracker revamp.

## Summary of Refinements

1. **Regulatory & Domain Safety (`features/home`)**:
   - Replaced "Serum Caffeine in mg/dL" claim with "Estimated caffeine remaining (mg)".
   - Renamed hero ring component from "Metabolic Fuel Ring" to `CaffeineRemainingRing`.
   - Used "Your configured daily limit" instead of misleading "Safe Ceiling" phrasing.

2. **Deterministic Decay Engine**:
   - First-order exponential decay: $C(t) = \sum D_i \cdot (0.5)^{\frac{t - t_i}{t_{1/2}}}$.
   - Timestamps stored strictly as UTC `java.time.Instant` in Room to eliminate Daylight Saving Time and timezone shifts.
   - `ZoneId` used exclusively for local calendar-day boundary aggregation.

3. **Bounded AI Architecture**:
   - Gemini AI is strictly advisory and optional behind `CaffeineAdvisoryAiService` and a user-configurable feature flag.
   - Enforced privacy wall: zero Health Connect records are serialized into AI prompts.
   - Deterministic offline fallback (`DeterministicAdvisoryFallback`) ensures 100% core functionality without AI.

4. **Adaptive Navigation 3 & Scaffold**:
   - Used `NavigationSuiteScaffold` with adaptive layouts.
   - Enforced Nav3 decorator order: `rememberSaveableStateHolderNavEntryDecorator()` strictly before `rememberViewModelStoreNavEntryDecorator()`.

5. **Google Health Connect Isolation**:
   - `data/health` encapsulates `androidx.health.connect.client`.
   - `getFeatureStatus()` checks optional history (>30 days) and background read permissions before requesting.
   - Query start times automatically clamp to 30 days prior if historical permission is ungranted (`isClampedTo30Days = true`).
