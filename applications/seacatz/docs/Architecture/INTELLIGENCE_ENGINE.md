# SeaCatz Intelligence Engine (SeaCatzBrain)

## 1. Core Philosophy
The `SeaCatzBrain` is the orchestration and evaluation layer responsible for producing the `BrainReport`. 
Its most critical design tenet is **Deterministic Safety**: under no circumstances does the engine rely on Generative AI or non-deterministic LLMs to output safety guidance, warnings, or sport feasibility. All evaluations run through hard-coded, versioned, reviewed rules written in pure Kotlin.

## 2. Intelligence Systems
Before an activity is assessed, the raw `OceanSnapshot` data is routed through 7 distinct subsystem analyzers:

1. **Wind Intelligence**: Computes freshness, sustained speeds, and gust spreads.
2. **Wave Intelligence**: Analyzes significant wave height, dominant period, and identifies offshore vs. breaking caveats.
3. **Tidal Intelligence**: Determines the current tide phase and the temporal distance to the next high/low tide bounds.
4. **Water Intelligence**: Processes Sea Surface Temperature (SST) and asserts strict presence of authoritative water-quality data.
5. **Marine Intelligence**: Evaluates modeled ocean currents and active official hazard warnings.
6. **Weather Intelligence**: Evaluates ambient conditions including precipitation and UV indices.
7. **Forecast Intelligence**: Examines 24h, 3d, and 7d horizons to evaluate condition trends, confidence degradation, and reversal detection.

## 3. Activity RuleBook & Profiles
After the subsystems output their localized `SystemAssessment`, the Brain evaluates them against a versioned `ActivityRuleBook`.

* **Profiles**: Each sport (e.g., Wing Foiling, Surfing, Kitesurfing, Windsurfing) has an `ActivityRuleProfile`.
* **Metrics**: A profile defines exact thresholds: `preferredWindRangeMs`, `acceptableWindRangeMs`, `maxGustSpreadMs`, `maxAcceptableWaveHeightM`, etc.
* **Tarifa Pilot**: The initial baseline (`ActivityRuleBook.tarifaPilot()`) is calibrated against the Tarifa / Strait of Gibraltar reference location.
* **Fallback Behavior**: If a profile is missing (e.g., Parawing is intentionally left unconfigured), the system explicitly degrades to a `RULES_NOT_CONFIGURED` state, warning the user rather than guessing feasibility.

## 4. Warning Gates
Safety is evaluated as a strict gate. 
* Favorable weather or ocean conditions **never** override an official marine warning.
* If a warning feed is missing or unavailable, the system renders a permanent safety notice: *"Never infer safety from missing warnings."*
