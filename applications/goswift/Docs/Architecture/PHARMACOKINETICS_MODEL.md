# GoSwift Pharmacokinetics & Reference Limit Model

- **Last Updated:** 2026-12-23
- **Module:** `:applications:goswift:data` (`com.zoewave.probase.goswift.data.caffeine` & `com.zoewave.probase.goswift.data.health`)
- **Regulatory Scope:** Non-medical General Wellness mathematical estimation (not physiological measurement)

---

## 1. Deterministic Caffeine Decay Engine (`data/caffeine`)

By anchoring all intake timestamps to UTC `java.time.Instant` and restricting `ZoneId` strictly to calendar-day aggregation ("Today's Total Intake"), the engine remains immune to Daylight Saving Time transitions and timezone travel.

### Mathematical Model

For any evaluation timestamp $t$ and a set of logged intake events $(t_i, D_i)$ where $t_i \le t$, the estimated remaining caffeine $C(t)$ follows first-order exponential elimination:

$$C(t) = \sum_{i : t_i \le t} D_i \cdot \left(\frac{1}{2}\right)^{\frac{t - t_i}{t_{1/2}}}$$

Individual contributions past $10$ half-lives ($< 0.1\%$ remaining) are truncated to $0.0\text{ mg}$, and aggregate totals below `negligibleCutoffMg` (default $1.0\text{ mg}$) clamp cleanly to $0.0\text{ mg}$.

Because every active dose decays with the same half-life $t_{1/2}$, the superimposed total $C(t)$ also decays at rate $t_{1/2}$ for all times after the latest logged dose. This yields an exact closed-form equation for the **Estimated Sleep-Ready Time** $t_{\text{sleep}}$ (the `Instant` when estimated remaining caffeine drops to the user's configured sleep threshold $C_{\text{sleep}}$, default $50.0\text{ mg}$):

$$\Delta t_{\text{sleep}} = t_{1/2} \cdot \log_2\left(\frac{C(t)}{C_{\text{sleep}}}\right), \quad t_{\text{sleep}} = t + \Delta t_{\text{sleep}}$$

### Planned vs. Logged Timeline Continuity
- **Past & Present ($t' \le t_{\text{eval}}$):** Unconfirmed planned intakes (`isPlanned = true`) are strictly excluded from `estimatedRemainingMg`, `dailyConsumedMg`, and all historical/present `timelineSeries` points (`includesPlanned = false`), guaranteeing zero discontinuity at $t_{\text{eval}}$.
- **Future Projections ($t' > t_{\text{eval}}$):** Future `timelineSeries` points include scheduled planned doses (`includesPlanned = true`) so users can preview upcoming clearance curves on the Schedule sparkline.

### Configurable Parameters (`PharmacokineticConfig`)

| Parameter | Default | User Slider Range | Storage Bounds | Description |
| :--- | :--- | :--- | :--- | :--- |
| `halfLife` | `5.0 h` | `2.0 – 10.0 h` | `1.0 – 15.0 h` | First-order elimination half-life |
| `dailyLimitMg` | `400.0 mg` | `50 – 600 mg` | `50 – 1000 mg` | User's daily caffeine target ceiling |
| `sleepThresholdMg` | `50.0 mg` | `15 – 100 mg` | `10 – 200 mg` | Target remaining estimate for sleep readiness |
| `negligibleCutoffMg` | `1.0 mg` | Fixed `1.0 mg` | `>= 0.0 mg` | Floor below which remaining estimate clamps to `0.0 mg` |

---

## 2. Optional Reference Limit Calculator (`ReferenceLimitCalculator`)

Users may optionally enter local-only profile attributes (`UserCalculatorProfile`: `ageYears`, `weightKg`, `heightCm`) in **Settings → Reference Limit Calculator** to compute a general wellness reference ceiling:

- **Adolescent Bracket (Ages 16–17):**
  - Without weight: `100 mg / day` general adolescent reference cap.
  - With weight: $\min(100\text{ mg},\; \max(50\text{ mg},\; 2.5\text{ mg/kg} \times W_{\text{kg}}))$, rounded to the nearest $5\text{ mg}$.
- **Adult Bracket (Ages 18+ or unset):**
  - Without weight: `400 mg / day` standard adult reference default.
  - With weight: $\min(400\text{ mg},\; \max(100\text{ mg},\; 5.7\text{ mg/kg} \times W_{\text{kg}}))$, rounded to the nearest $5\text{ mg}$.
- **Hydration Reference (when weight is provided):**
  - $\text{clamp}(\text{round}_{50}(30\text{ mL/kg} \times W_{\text{kg}}),\; 1500\text{ mL},\; 4000\text{ mL})$.
- **Canonical Storage & Unit Conversion (`BodyMeasurementConverter`):**
  - Measurements are stored canonically in Metric (`kg`, `cm`, `mL`) in Jetpack DataStore and converted losslessly for display when `MeasurementUnitSystem.IMPERIAL` (`lb`, `ft`/`in`, `fl oz`) is active.
  - Ages below `16` or above `120` are rejected by validation (`MIN_AGE_YEARS = 16`, `MAX_AGE_YEARS = 120`).
  - **Privacy Wall:** `UserCalculatorProfile` never leaves the device and is never included in `SanitizedCaffeineTrendPayload`.

---

## 3. Health Connect Isolation & 30-Day Window Clamping (`data/health`)

All AndroidX Health Connect SDK interactions are isolated inside `:applications:goswift:data` (`HealthConnectRepositoryImpl`, `HydrationRepositoryImpl`, `NutritionRepositoryImpl`). Feature UI modules never invoke `HealthConnectClient` read/write APIs directly.

### Declared Foreground Permissions (8 Total)
1. `android.permission.health.READ_SLEEP` (`SleepSessionRecord` + `stagesSummary` mapping for `DEEP`, `REM`, `LIGHT`, `AWAKE`)
2. `android.permission.health.READ_HEART_RATE` (`HeartRateRecord`)
3. `android.permission.health.READ_HEART_RATE_VARIABILITY` (`HeartRateVariabilityRmssdRecord`)
4. `android.permission.health.READ_STEPS` (`StepsRecord`)
5. `android.permission.health.READ_NUTRITION` (`NutritionRecord`)
6. `android.permission.health.WRITE_NUTRITION` (`NutritionRecord` — meals and dual-written caffeine entries)
7. `android.permission.health.READ_HYDRATION` (`HydrationRecord`)
8. `android.permission.health.WRITE_HYDRATION` (`HydrationRecord`)

### Automatic 30-Day Foreground Lookback Guard
GoSwift v0.1.0-alpha01 operates strictly in foreground 30-day mode (`READ_HEALTH_DATA_HISTORY` and `READ_HEALTH_DATA_IN_BACKGROUND` are omitted from `AndroidManifest.xml`). Inside `HealthConnectRepositoryImpl.resolveSafeWindow`, any query whose `startTime` precedes `clock.instant().minus(Duration.ofDays(29).plusHours(23))` is automatically clamped to the safe window and flagged with `HealthDataResult.Success(data, isClampedTo30Days = true)`, preventing `SecurityException` failures while preserving deterministic testability via an injected `java.time.Clock`.
