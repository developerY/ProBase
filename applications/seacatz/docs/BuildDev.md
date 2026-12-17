# SYSTEM & EXECUTION PROMPT: BUILD SEACATZ ANDROID APPLICATION (CHECKPOINT-GATED)

You are building **SeaCatz**, an ocean-conditions intelligence Android application inside the `ProBase` repository at `applications/seacatz/`.

You MUST follow this specification **literally and sequentially**. Do NOT improvise architecture, skip checkpoints, invent fake data, or mark a checkpoint complete until every required file, test, and Gradle command passes with zero errors.

---

## 0. STRICT OPERATING RULES (NEVER VIOLATE)

1. **One Checkpoint at a Time:** Work ONLY on the current checkpoint (`CP-0` → `CP-11`). After finishing a checkpoint, run its exact **Verification Gate** command(s), print the changed file paths and test results, and STOP for confirmation before starting the next checkpoint.
2. **Gradle Root:** Run ALL `./gradlew` commands from the `ProBase` root directory.
3. **Zero Fabricated Safety Claims:**
   - NEVER label seed/baseline readings as `OBSERVATION` or attribute them to real stations. Seed snapshots MUST set `isSampleData = true`, `DataKind.MODEL_ESTIMATE`, provider `"SeaCatz Sample Baseline"`, and station `"Sample baseline (not a station)"`.
   - NEVER fabricate weather/marine warnings. When no live warning feed is available or a fetch fails, report `warningFeedAvailable = false` and display `"No warning feed supplied"` — NEVER `"All clear"`.
   - NEVER hardcode `"LAT"` as a tidal vertical datum in UI or analyzers; always render the reading's `verticalDatum` (fallback `"datum unknown"`).
   - NEVER pre-check safety checklist items; every item for all 7 sports MUST default to `false`.
   - NEVER allow a favorable Brain score to override an active official warning, and NEVER add a dismiss button to the Hierarchy Level 1 warning banner.
4. **Canonical Internal Units:** Store and compute everything in SI units (`m/s`, `m`, `s`, `°C`, `°`). Convert to display units only at the UI boundary.
5. **No Test Cheating:** Never delete, skip (`[Disabled]`/`[Ignore]`), or weaken assertions to make a build pass. Fix the production code instead.
6. **Unified Test Stack:** Use **JUnit 5** (`useJUnitPlatform()`, JUnit Jupiter API/Engine) + **MockK** across EVERY module (including `data`). Do NOT introduce JUnit 4 (`junit`) for unit tests.

---

## 1. TARGET ARCHITECTURE & TECH STACK

- **Language & Build:** Kotlin `2.4.20` with matching aligned KSP, centralized `gradle/libs.versions.toml`, Jetpack Compose, Material 3, Hilt, Room (`exportSchema = true`), Ktor, `kotlinx-serialization`.
- **Android SDK:** `minSdk = 34`, `targetSdk = 37` (latest phones only).
- **Modules under `applications/seacatz/`:**
  - `core/domain` (`com.seacatz.core.domain`) — Pure Kotlin/JVM models, SI units, direction & Haversine math, repository contracts.
  - `core/network` (`com.seacatz.core.network`) — Ktor client, isolated Open-Meteo Forecast & Marine DTO adapters, real official warning feed fetcher.
  - `core/database` (`com.seacatz.core.database`) — Room entities, DAOs, schema export, explicit migrations.
  - `intelligence/wind` (`com.seacatz.intelligence.wind`) — Wind analyzer (FROM/TOWARD, gusts, consistent age-based staleness).
  - `intelligence/wave` (`com.seacatz.intelligence.wave`) — Wave analyzer (offshore vs breaking caveats, swell components).
  - `intelligence/tidal` (`com.seacatz.intelligence.tidal`) — Tidal analyzer (mandatory vertical datum, true next high/low).
  - `intelligence/water` (`com.seacatz.intelligence.water`) — Water analyzer (SST, strict authoritative water-quality checks).
  - `intelligence/marine` (`com.seacatz.intelligence.marine`) — Marine analyzer (modeled currents, official warnings).
  - `intelligence/weather` (`com.seacatz.intelligence.weather`) — Weather analyzer (temp, UV, precip vs official alerts).
  - `intelligence/forecast` (`com.seacatz.intelligence.forecast`) — Forecast analyzer (24h/3d/7d trends, reversal detection, vertical datum threading).
  - `brain` (`com.seacatz.brain`) — Pure Kotlin deterministic `SeaCatzBrain` engine & versioned `ActivityRuleBook`.
  - `data` (`com.seacatz.data`) — Seed baseline catalog, repository implementations, Room cache + live fetch coordination, Hilt `DataModule`.
  - `apps/mobile` (`com.seacatz.app`) — Compose Material 3 app, Coastal Intelligence Design System, 5 primary screens, Onboarding, Location Picker, Settings, `proguard-rules.pro`.

---

## CHECKPOINT 0 (`CP-0`): Module Scaffolding, Version Catalog & Build Config

### Tasks
1. Configure `gradle/libs.versions.toml` and module `build.gradle.kts` files for all 13 modules listed above.
2. Pin Kotlin to `2.4.20` and align `ksp` to the matching release for Kotlin `2.4.20`.
3. Configure `minSdk = 34` and `targetSdk = 37` in `apps/mobile`.
4. Configure JUnit 5 (`useJUnitPlatform()`) + MockK on ALL JVM and Android unit-test targets (including `data`). Remove any unused JUnit 4 `junit` binding.
5. In `apps/mobile/src/main/AndroidManifest.xml`, declare ONLY required permissions (`INTERNET`, `ACCESS_COARSE_LOCATION`). Do **NOT** declare unused `ACCESS_NETWORK_STATE`.

### Verification Gate
```bash
./gradlew :applications:seacatz:apps:mobile:assembleDebug

```

**Pass Criteria:** Clean build with zero Gradle/KSP/Hilt errors.

---

## CHECKPOINT 1 (`CP-1`): `core/domain` — Models, Math & Repository Contracts

### Files to Create/Edit

* `core/domain/src/main/kotlin/com/seacatz/core/domain/model/OceanModels.kt`
* `core/domain/src/main/kotlin/com/seacatz/core/domain/model/UnitsAndDirection.kt`
* `core/domain/src/main/kotlin/com/seacatz/core/domain/repository/Repositories.kt`

### Implementation Requirements

1. In `OceanModels.kt`:
* Define `ActivityType` with all 7 sports: `WING_FOILING`, `SURFING`, `KITESURFING`, `WINDSURFING`, `PARAWING`, `SUP`, `SAILING`.
* Define `DataKind` (including `OBSERVATION`, `MODEL_ESTIMATE`), provenance metadata, `MarineWarning` (`id`, `issuer`, `severity`, `area`, `validityStart`, `validityEnd`, `sourceUrl`), `TidalReading` with explicit `verticalDatum: String?`, `TrendDirection` (`STABLE`, `CHANGING`, `VARIABLE` — documented in KDoc).
* Add `isSampleData: Boolean = false` to `OceanSnapshot` (default `false`).
* Add `onshoreWindFromDegrees: Double? = null` to `CoastalLocation` with KDoc explicitly stating: *"Compass FROM-direction in degrees (0–360) of a straight-onshore wind at this spot; null if shore orientation is unknown."*


2. In `UnitsAndDirection.kt`:
* Add SI unit conversion helpers and cardinal direction formatting (explicitly distinguishing wind `FROM` vs `TOWARD`).
* Add `haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double`.
* Add `enum class ShoreWindSector { ONSHORE, CROSS_SHORE, OFFSHORE, UNKNOWN }` and `classifyWindVsShore(windFromDeg: Double?, onshoreFromDeg: Double?): ShoreWindSector` using `±30°` cones for `ONSHORE` and `OFFSHORE`, everything else `CROSS_SHORE`, and `UNKNOWN` when either input is `null`.


3. In `Repositories.kt`:
* Define `OceanRepository`, `LocationRepository` (including `suspend fun findNearestLocationId(lat: Double, lon: Double): String?`), `SafetyChecklistRepository`, and `SettingsRepository`.



### Required Unit Tests (`core/domain/src/test/...`)

* `UnitsAndDirectionTest`:
1. `haversineKm` returns `0.0` for identical coordinates.
2. `haversineKm` returns ~480 km (±5%) between Tarifa and Nazaré.
3. `haversineKm` handles antimeridian crossing (`+179°` to `-179°`) accurately.
4. `classifyWindVsShore` tests all 4 sectors (`ONSHORE`, `CROSS_SHORE`, `OFFSHORE`, `UNKNOWN`).
5. `classifyWindVsShore` tests `0°`/`360°` wraparound boundaries (e.g., `onshore = 10°`, `wind = 350°` → `ONSHORE`; `wind = 195°` → `OFFSHORE`).



### Verification Gate

```bash
./gradlew :applications:seacatz:core:domain:test

```

**Pass Criteria:** 100% of domain tests pass.

---

## CHECKPOINT 2 (`CP-2`): `core/network` — Open-Meteo Adapters & Official Warning Feed

### Files to Create/Edit

* `core/network/src/main/kotlin/com/seacatz/core/network/...` (Ktor client config, Open-Meteo Forecast & Marine DTOs + mappers, `OfficialWarningFeed` fetcher for Strait pilot).

### Implementation Requirements

1. Build an isolated Ktor HTTP client with explicit connect/socket/request timeouts and retry policy.
2. Implement Open-Meteo Forecast adapter and Open-Meteo Marine adapter (requesting `sea_level_height_msl` and mapping tidal `verticalDatum = "MSL (Modeled)"`).
3. Support partial snapshots gracefully: if Marine fails while Forecast succeeds (or vice versa), preserve the successful section and mark the failed section missing/unavailable rather than crashing.
4. Implement malformed-timestamp protection (discard or flag invalid timestamps cleanly without throwing uncaught parse exceptions).
5. Implement a real Strait-pilot official warning feed fetcher (AEMET CAP XML or MeteoAlarm RSS) using the same timeout/retry posture as Open-Meteo:
* Implements `OfficialWarningFeed` (`suspend fun warningsFor(location: CoastalLocation, now: Instant): Pair<Boolean, List<MarineWarning>>`).
* Maps real entries into `MarineWarning` (`id`, `issuer`, `severity`, `area`, `validity`, `sourceUrl`).
* Returns `(true, emptyList())` ONLY if the feed genuinely covers the location's bbox and succeeds with zero active warnings; returns `(false, emptyList())` outside coverage or on any network/parse error. NEVER synthesize advisories.



### Required Unit Tests (`core/network/src/test/...` using Ktor `MockEngine`)

1. Happy-path Forecast + Marine fetch maps all fields and sets `verticalDatum = "MSL (Modeled)"`.
2. Marine-fails-only partial snapshot test (Forecast data preserved, Marine marked unavailable).
3. Forecast-fails-only partial snapshot test (Marine data preserved, Forecast marked unavailable).
4. Malformed-timestamp payload test (handled safely without crash).
5. Warning feed tests: valid active advisory XML/RSS, valid empty feed inside pilot bbox, out-of-coverage bbox returns `(false, emptyList())`, malformed XML returns `(false, emptyList())`, timeout returns `(false, emptyList())`.

### Verification Gate

```bash
./gradlew :applications:seacatz:core:network:test

```

**Pass Criteria:** All Ktor mock tests pass.

---

## CHECKPOINT 3 (`CP-3`): `core/database` — Room Schema Export, DAOs & Migrations

### Files to Create/Edit

* `core/database/src/main/kotlin/com/seacatz/core/database/SeaCatzDatabase.kt`
* Entities & DAOs for: `CachedSnapshotEntity`, `LocationEntity` (with `onshoreWindFromDegrees: Double?`), `ChecklistItemEntity`, `CachedWarningFeedEntity` (storing last good fetch + `warningFeedAvailable` + fetch timestamp), `UserSettingsEntity`.

### Implementation Requirements

1. Set `exportSchema = true` in `@Database(...)` on `SeaCatzDatabase`, configure the Room schema export directory in `build.gradle.kts`, and commit the generated v1 schema JSON.
2. Do **NOT** use `fallbackToDestructiveMigration()`. Register explicit `Migration` objects for every schema version bump from v1 onward.
3. Add a code comment / doc note in `SeaCatzDatabase.kt`: any `@Entity` change requires a new `Migration` + committed schema diff.

### Required Unit/Instrumented Tests (`core/database/src/test/...` or `androidTest`)

1. CRUD tests for snapshots, locations, checklists, warning cache, and settings.
2. Room schema verification / migration test validating v1 schema load (and migration path if version > 1).

### Verification Gate

```bash
./gradlew :applications:seacatz:core:database:testDebugUnitTest

```

**Pass Criteria:** Schema JSON generated and committed; all DB tests pass.

---

## CHECKPOINT 4 (`CP-4`): `intelligence/*` — All 7 Domain Analyzers

### Modules to Implement

1. `intelligence/wind` — Wind direction (`FROM`/`TOWARD`), gust spread, freshness. **Apply the exact same age-based staleness rule to modeled wind as the other analyzers use.**
2. `intelligence/wave` — Significant wave height, period, swell components, offshore-vs-breaking caveats.
3. `intelligence/tidal` — Mandatory `verticalDatum` disclosure (zero `"LAT"` literals), compute true next extreme by choosing `min(nextHigh, nextLow)` by timestamp.
4. `intelligence/water` — Sea surface temperature (SST) + strict authoritative water-quality check (explicitly flag missing authoritative water-quality reading; never imply clean water).
5. `intelligence/marine` — Modeled currents and official warnings surfacing.
6. `intelligence/weather` — Air temp, UV, precipitation, distinct from official weather alerts.
7. `intelligence/forecast` (`ForecastIntelligenceAnalyzer.kt`):
* Evaluate 24h, 3d, and 7d horizons with distinct confidence disclosures.
* `evaluateSeriesTrend()`: return `TrendDirection.STABLE` for flat series (net move < tolerance), `TrendDirection.VARIABLE` ONLY for true mid-window sign reversals, and `TrendDirection.CHANGING` for monotonic one-directional moves `>= tolerance`. Document this scheme in KDoc.
* Thread `reading.verticalDatum` (fallback `"datum unknown"`) into all tidal text/descriptions. Zero `"LAT"` string literals allowed.



### Required Unit Tests (MINIMUM 6 TESTS PER ANALYZER = 42+ TESTS)

For **each** of the 7 modules (`wind`, `wave`, `tidal`, `water`, `marine`, `weather`, `forecast`), write tests covering at least:

1. Happy path (valid fresh data).
2. Invalid value (e.g., negative wave height, NaN, out-of-range degrees).
3. Stale timestamp (including modeled wind age-based staleness in `intelligence/wind`).
4. Missing reading (`null` reading object).
5. Missing metric (partial reading missing a key field).
6. Module-specific domain edge case:
* `tidal`: falling tide picks upcoming Low over farther High; datum rendered from data.
* `water`: absent water-quality reading produces explicit missing-reading finding.
* `forecast`: steady rise (`CHANGING`), steady fall (`CHANGING`), mid-window reversal (`VARIABLE`), flat (`STABLE`), and an MSL-datum snapshot NEVER contains `"LAT"` in any output string.



### Verification Gate

```bash
./gradlew \
  :applications:seacatz:intelligence:wind:test \
  :applications:seacatz:intelligence:wave:test \
  :applications:seacatz:intelligence:tidal:test \
  :applications:seacatz:intelligence:water:test \
  :applications:seacatz:intelligence:marine:test \
  :applications:seacatz:intelligence:weather:test \
  :applications:seacatz:intelligence:forecast:test

```

**Pass Criteria:** All 7 analyzer modules pass with >= 6 tests each.

---

## CHECKPOINT 5 (`CP-5`): `brain` — Deterministic `SeaCatzBrain` & `ActivityRuleBook`

### Files to Create/Edit

* `brain/src/main/kotlin/com/seacatz/brain/ActivityRuleBook.kt`
* `brain/src/main/kotlin/com/seacatz/brain/SeaCatzBrain.kt`

### Implementation Requirements

1. In `ActivityRuleBook.kt`:
* Define versioned `ActivityRuleProfile` rules in `tarifaPilot()` for `WING_FOILING`, `SURFING`, `KITESURFING`, `WINDSURFING`, `SUP`, `SAILING`.
* For `PARAWING`: leave in honest `RULES_NOT_CONFIGURED` state unless explicit domain-sourced thresholds are provided in config; document the version bump requirement.
* Add `offshoreWindRating` policy per sport:
* `SUP`, `WING_FOILING`, `KITESURFING`: offshore wind above their low-wind threshold → `LIMITING`.
* `SURFING`: strong onshore wind → `WATCH`.
* `SAILING`: informational only (not limiting).


* Add `maxGustSpreadMs: Double?` and `minTideHeightM: Double?` (non-null for depth-sensitive sports such as `WING_FOILING` and `PARAWING`; `null` = unevaluated for others).


2. In `SeaCatzBrain.kt`:
* In both `analyze()` AND `evaluateForecastPoint()`:
* Evaluate `classifyWindVsShore(windFromDeg, location.onshoreWindFromDegrees)` against the sport's policy; emit a clear driver (e.g., `"Offshore ESE wind — elevated drift risk for SUP"`) and fold into the wind contribution rating.
* Apply `maxGustSpreadMs` to `windGustMs` (missing gust = skip, not fail); downgrade `FAVORABLE → MIXED` on breach.
* Apply `minTideHeightM` when configured; downgrade shallow forecast steps below threshold.


* Enforce warning gate: active official warnings are NEVER overridden by favorable scores; filter out expired warnings before gating.
* Handle storm-flag → `UNFAVORABLE`, missing wind/wave → `INSUFFICIENT_DATA`, empty rulebook → safe fallback.
* Implement `computeBestWindow()`:
* Find ONLY the **longest contiguous** `FAVORABLE` run (3h steps: run length × 3h). Never join separated blocks across an `UNFAVORABLE` or `MIXED` gap.
* Format e.g. `"Best window: 14:00–17:00 CET (3h)"`.
* When no `FAVORABLE` steps exist, return `"None in this horizon"`.





### Required Unit Tests (`brain/src/test/kotlin/com/seacatz/brain/SeaCatzBrainTest.kt`)

1. 8-point wind-rose sweep verifying policy matrix: offshore + SUP produces `UNFAVORABLE`/limiting driver; same wind + Sailing is NOT limiting; `null` shore orientation yields `UNKNOWN` with no driver and no crash.
2. Forecast step gust-breach test: in-range wind + 12 kt gust spread → `MIXED` (not `FAVORABLE`); missing gust is skipped.
3. Forecast step tide-gate test: depth-sensitive sport downgrades steps below `minTideHeightM`; non-gated sport ignores it.
4. Storm-flag produces `UNFAVORABLE`.
5. Expired warnings are filtered out; active warnings trigger warning gate and cannot be overridden by ideal wind/wave.
6. Empty rulebook and missing wind/wave → `INSUFFICIENT_DATA`.
7. `computeBestWindow()`:
* Split `FAVORABLE–UNFAVORABLE–FAVORABLE` returns ONLY the longest contiguous block (never spanning the gap).
* Single favorable step formats single-step window cleanly.
* Zero favorable steps returns `"None in this horizon"`.


8. Parawing returns honest `RULES_NOT_CONFIGURED` (or verified profile tests if thresholds were provided).

### Verification Gate

```bash
./gradlew :applications:seacatz:brain:test

```

**Pass Criteria:** All Brain tests pass.

---

## CHECKPOINT 6 (`CP-6`): `data` — Seed Baseline, Repositories, Cache Recovery & Hilt DI

### Files to Create/Edit

* `data/src/main/kotlin/com/seacatz/data/seed/CoastalBaselineCatalog.kt`
* `data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt`
* `data/src/main/kotlin/com/seacatz/data/di/DataModule.kt`
* `data/src/main/kotlin/com/seacatz/data/warning/OfficialWarningFeed.kt` (interface + `NoopWarningFeed` fallback for tests)

### Implementation Requirements

1. In `CoastalBaselineCatalog.kt`:
* Populate `onshoreWindFromDegrees` for all 5 seed spots:
* Los Lances Norte: `225.0`
* Valdevaqueros: `180.0`
* Punta Paloma: `225.0`
* Nazaré: `270.0`
* Hood River: `270.0`
* (Custom user pins remain `null`.)


* In `baselineSnapshotFor()`:
* Set `isSampleData = true`.
* Set wind and weather `DataKind` to `DataKind.MODEL_ESTIMATE` (NEVER `OBSERVATION`).
* Set providers to `"SeaCatz Sample Baseline"` and station label to `"Sample baseline (not a station)"`.


* Do **NOT** create any `regionalWarningsFor()` fabrication function.


2. In `RepositoryImpls.kt`:
* `OceanRepositoryImpl.refreshSnapshot()` calls `OfficialWarningFeed.warningsFor(location, now)`:
* On success, caches warnings in Room with timestamp and `warningFeedAvailable`.
* On failure, retains last good cache (if any) with `warningFeedAvailable = false` + stale timestamp; never fabricates warnings.


* `OceanRepositoryImpl.observeSnapshot()` catches JSON deserialization errors on corrupt `CachedSnapshotEntity` rows and falls back to re-seeding a sample snapshot (`isSampleData = true`) instead of emitting `null` forever.
* `LocationRepositoryImpl.findNearestLocationId(lat, lon)` computes nearest cached location via `haversineKm`.
* Safety checklist initialization sets `defaultChecked = false` for ALL items across ALL 7 `ActivityType` values.


3. In `DataModule.kt`:
* Bind repositories and the live Strait-pilot `OfficialWarningFeed` implementation (with `NoopWarningFeed` available for unit tests).



### Required Unit Tests (`data/src/test/...` — JUnit 5 + MockK)

1. Fresh activity checklist is all-`false` for every single `ActivityType` (all 7 sports).
2. `baselineSnapshotFor()` sets `isSampleData = true`, contains zero `DataKind.OBSERVATION` readings, and contains zero fabricated warnings.
3. Corrupt `CachedSnapshotEntity` JSON in `observeSnapshot()` emits a re-seeded sample snapshot, NOT `null`.
4. Warning feed failure sets `warningFeedAvailable = false` and surfaces honest no-feed state.
5. `findNearestLocationId(lat, lon)` near Nazaré returns Nazaré's ID.

### Verification Gate

```bash
./gradlew :applications:seacatz:data:testDebugUnitTest

```

**Pass Criteria:** All JUnit 5 `data` module tests pass.

---

## CHECKPOINT 7 (`CP-7`): `apps/mobile` — State, ViewModel, Shell & Real Coarse Location

### Files to Create/Edit

* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/state/SeaCatzViewModel.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/MainActivity.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/components/AppShellComponents.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/format/TideFormatting.kt` (pure formatting helper for next tide extreme)

### Implementation Requirements

1. In `SeaCatzViewModel.kt`:
* Add one-time auto-refresh: on the first `LOADING → CONTENT` transition where `snapshot.isSampleData == true`, automatically call `refreshActiveLocation()`, guarded by a `hasAutoRefreshed` boolean so it fires at most once per process.
* Expose nearest-location selection method that resolves `findNearestLocationId(lat, lon)`, computes `haversineKm`, selects that spot, and emits snackbar text `"Nearest coastal spot: <name> (<x> km away)."`.


2. In `MainActivity.kt`:
* Implement real one-shot coarse location using Android framework `LocationManager` (no Play Services location dependency, no background tracking):
* Check `getLastKnownLocation` first; if null/stale, call `requestSingleUpdate` with a 10-second timeout.
* Wrap all location calls in `try/catch`.
* On fix: invoke ViewModel nearest-spot selection + distance snackbar.
* On failure/timeout: show snackbar `"Couldn't get a fix — pick a spot manually."` and open the location picker.




3. In `AppShellComponents.kt`:
* Header provenance badge displays `SAMPLE` whenever `snapshot.isSampleData == true` (instead of `MODEL + FCST`).


4. In `TideFormatting.kt`:
* Pure function picking `min(nextHigh, nextLow)` by timestamp and formatting `"High HH:mm"` or `"Low HH:mm"`.



### Required Unit Tests (`apps/mobile/src/test/...` — JUnit 5)

* `SeaCatzViewModelTest`:
1. Auto-refresh triggers exactly once when initial snapshot has `isSampleData = true` and does NOT re-trigger on subsequent emissions.
2. `LocationManager`-free nearest-selection test using a fake `LocationRepository` verifying Nazaré selection + formatted distance snackbar.


* `TideFormattingTest`:
3. Falling tide (nextLow earlier than nextHigh) renders `"Low HH:mm"`, not the farther High.
4. Rising tide (nextHigh earlier than nextLow) renders `"High HH:mm"`.

### Verification Gate

```bash
./gradlew :applications:seacatz:apps:mobile:testDebugUnitTest

```

**Pass Criteria:** All mobile JVM unit tests pass.

---

## CHECKPOINT 8 (`CP-8`): `apps/mobile` — All 5 Primary Screens & Supporting Flows

### Files to Create/Edit

* Coastal Intelligence Design System theme & shared components (`ProvenancePill`, banners, provenance bottom sheets).
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/HomeDashboardScreen.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/OceanMapScreen.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/ForecastScreen.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/BrainScreen.kt`
* `apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/SafetyScreen.kt`
* Onboarding, Location Picker + Custom Pin creation, Settings & Data Sources screens.

### Exact Screen Requirements

1. **Home (`HomeDashboardScreen.kt`):**
* Hierarchy Level 1 active warning banner (no dismiss action; hidden when warnings empty).
* Dismissible `"Sample data — refreshing…"` banner using `Surface` + `ProvenancePill(label = "SAMPLE")` above the Brain card while `snapshot.isSampleData == true`; clears automatically once a live snapshot lands.
* 7-sport selector chips.
* SeaCatz Brain summary card.
* 6 tappable current-condition cards + Source & Provenance bottom sheets:
* Wind card subtitle shows direction + shore sector (e.g., `"ESE · Offshore"`; if `onshoreWindFromDegrees == null`, show `"Shore orientation unknown"`). Include sector in wind provenance sheet findings.
* Tide card displays true next extreme via `TideFormatting` (`"High 17:42"` or `"Low 23:54"`).


* Forecast Intelligence summary card.


2. **Ocean Map (`OceanMapScreen.kt`):**
* Search by coast/spot/coordinates, explicit one-time foreground location rationale dialog, filter chips (`Verified spots`, active warning overlay, drop custom pin).
* Dynamic pin rendering: compute viewport bounding box from `filteredLocations` (10% padding, minimum span floor to avoid division by zero) and position EVERY pin from normalized lat/lon inside a loop over `filteredLocations` (ZERO hardcoded pin offsets; cap label length; maintain >= 48dp touch targets; keep verified vs custom-pin styling).
* Add `"Schematic map — not a navigation chart"` caption below viewport and `contentDescription` on the Canvas naming the pin count.
* Non-active inspected-spot card: show cached snapshot ONLY if fresh (`< 3h`), otherwise display location facts + hazards + `"Select spot to load live conditions"` button (never show fabricated seed readings).
* Accessible directory list below/alongside map.


3. **Forecast (`ForecastScreen.kt`):**
* 24h / 3d / 7d horizon selector with confidence disclosures.
* Forecast Intelligence & sport outlook card displaying trend pill (`Stable` / `Changing` / `Variable`) and contiguous best-window label (`"Best window: ..."` or `"None in this horizon"`).
* Wind & Tide dual Canvas chart + mandatory textual summary.
* Render tidal datum strictly from `reading.verticalDatum` (fallback `"datum unknown"`). ZERO `"LAT"` string literals anywhere in `ForecastScreen.kt`.
* Combined 4-column timeline rows.


4. **Brain (`BrainScreen.kt`):**
* Non-dismissible warning gate banner (hidden if no active warnings).
* Assessment hero card + explicit safety notice.
* Positive drivers and limiting/missing drivers (including shore wind sector findings).
* All 7 per-system contribution rows + deterministic provenance disclosure.


5. **Safety (`SafetyScreen.kt`):**
* Official warnings with issuer, severity, validity, source link — OR explicit `"No warning feed supplied"` state when `warningFeedAvailable == false` (never `"All clear"`).
* Explicit water-quality missing-reading banner when authoritative water quality is absent.
* Offline-ready local hazards, Room-persisted sport-specific prep checklists (100% unchecked on fresh install), trip-plan share / local check-in reminder.


6. **Supporting Flows:**
* First-run Onboarding completable with zero account and zero location permission.
* Location Picker + Custom User Pin creation/deletion.
* Settings & Data Sources (units, light/dark/system theme, provider attribution, cache clearing, safety disclaimer).



### Verification Gate

```bash
./gradlew :applications:seacatz:apps:mobile:testDebugUnitTest :applications:seacatz:apps:mobile:assembleDebug

```

**Pass Criteria:** Compiles cleanly and all unit tests pass.

---

## CHECKPOINT 9 (`CP-9`): Instrumented Compose UI Tests (`apps/mobile/src/androidTest`)

### Files to Create

* `apps/mobile/src/androidTest/kotlin/com/seacatz/app/SeaCatzUiTest.kt`

### Required Instrumented Compose Tests

1. Active warning banner renders on **Home**, **Brain**, **Forecast**, and **Safety**, and asserts there is NO dismiss button/action on the banner.
2. First-run onboarding completes cleanly without granting location permissions or signing in.
3. Switching sport chips on Home updates the SeaCatz Brain headline to reflect the selected sport.
4. Sample banner (`"Sample data — refreshing…"`) is displayed on a sample snapshot and disappears once a live snapshot is emitted.

### Verification Gate (run with API-37 Emulator or Pixel connected)

```bash
./gradlew :applications:seacatz:apps:mobile:connectedDebugAndroidTest

```

**Pass Criteria:** All Compose instrumented tests pass on API-37 emulator/device.

---

## CHECKPOINT 10 (`CP-10`): Release Hardening, ProGuard/R8, Icons, Crash Reporting & Docs

### Tasks

1. **ProGuard / R8 (`apps/mobile/proguard-rules.pro`):**
* Create `apps/mobile/proguard-rules.pro` with keep rules for:
* `kotlinx-serialization` (`@Serializable` companions & generated serializers)
* Room (`@Entity`, `@Dao`, `RoomDatabase` implementations)
* Hilt / Dagger generated classes
* OkHttp / okio (`okhttp3.**`, `okio.**`)


* Verify minified release build compiles with zero R8 warnings-as-errors.


2. **Adaptive + Themed Launcher Icon:**
* Add `apps/mobile/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` (and round icon) with background + foreground layers derived from `ic_launcher_seacatz` plus a `<monochrome>` layer for themed icons. Point `AndroidManifest.xml` to the mipmap.


3. **Crash Reporting & Privacy:**
* Integrate Crashlytics (or project `build-logic` Firebase convention) with R8 mapping-file upload enabled.
* Disclose crash data collection in `Legal/PRIVACY_POLICY.md`.


4. **Documentation Reconciliation:**
* Update `Requirements/SOFTWARE_REQUIREMENTS.md` to `minSdk 34 / targetSdk 37` ("latest phones only").
* Update `QA/VERIFICATION_AND_VALIDATION.md` with the exact implemented test suite inventory and real Gradle commands (unit + `connectedDebugAndroidTest`).
* Update `README.md` status notes to match auto-refresh, real location, schematic map, and live warning feed behavior.


5. **Opt-in Live-API Smoke Check Runbook/Test:**
* Add a non-CI opt-in live test (or documented manual runbook step) calling Open-Meteo Forecast and Marine `current` endpoints once to verify `sea_level_height_msl` and all requested fields resolve.



### Verification Gate

```bash
./gradlew clean :applications:seacatz:apps:mobile:assembleRelease

```

**Pass Criteria:** Clean minified Release APK builds with zero errors or R8 warnings.

---

## CHECKPOINT 11 (`CP-11`): Final Full-Suite Verification & Device Smoke Checklist

Run the complete automated verification suite from `ProBase` root:

```bash
# 1. All JVM & Android unit tests across all SeaCatz modules
./gradlew \
  :applications:seacatz:core:domain:test \
  :applications:seacatz:core:network:test \
  :applications:seacatz:core:database:testDebugUnitTest \
  :applications:seacatz:intelligence:wind:test \
  :applications:seacatz:intelligence:wave:test \
  :applications:seacatz:intelligence:tidal:test \
  :applications:seacatz:intelligence:water:test \
  :applications:seacatz:intelligence:marine:test \
  :applications:seacatz:intelligence:weather:test \
  :applications:seacatz:intelligence:forecast:test \
  :applications:seacatz:brain:test \
  :applications:seacatz:data:testDebugUnitTest \
  :applications:seacatz:apps:mobile:testDebugUnitTest

# 2. Connected Compose UI tests (API-37 emulator or latest Pixel)
./gradlew :applications:seacatz:apps:mobile:connectedDebugAndroidTest

# 3. Clean minified release APK
./gradlew clean :applications:seacatz:apps:mobile:assembleRelease

```

### Mandatory Manual Smoke Check on Release APK (Latest Pixel / Emulator API 37)

Verify every box and record device model + build fingerprint in release notes:

* [ ] Cold install → completes onboarding without account or location permission.
* [ ] Initial Home screen shows `SAMPLE` header badge + `"Sample data — refreshing…"` banner (zero `OBS` badges), then transitions to live data automatically.
* [ ] Airplane-mode cold install shows `SAMPLE` + honest offline notice; Safety shows `"No warning feed supplied"` (zero fabricated AEMET warnings).
* [ ] Location button near Nazaré selects Nazaré with `"Nearest coastal spot: Nazaré (<x> km away)."` snackbar; denying permission or airplane mode falls back cleanly to manual picker without crashing.
* [ ] All 5 primary screens render with zero crashes; Ocean Map displays all 5 seed spots + custom pin with `"Schematic map — not a navigation chart"` caption.
* [ ] Wind displays shore sector (`Onshore`/`Cross-shore`/`Offshore`); Forecast displays `MSL (Modeled)` on live data (never `LAT`), monotonic trend (`Changing`), and contiguous best window.
* [ ] Safety checklist starts 100% unchecked for all 7 sports; checkmarks persist across app restarts.
* [ ] Unit switch, Light/Dark/System theme switch, custom pin create/delete, and trip-plan share all work cleanly.
* [ ] Launcher icon renders properly in both default and themed-icon modes.
* [ ] Release crash mapping verified with a test crash event.

```

If you want this prompt customized further with exact class signatures, Gradle convention plugin IDs, or requirements from other files in the repository (such as `PRODUCTION_READINESS_ALPHA.md`, `SOFTWARE_REQUIREMENTS.md`, or `libs.versions.toml`), you can paste that content here and I'll fold it directly into the checkpoints.

```