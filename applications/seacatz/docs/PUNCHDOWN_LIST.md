# SeaCatz Alpha — Punchdown List (Build Plan)

Companion to [PRODUCTION_READINESS_ALPHA.md](PRODUCTION_READINESS_ALPHA.md). Every item below is a concrete build task with files, steps, and acceptance criteria. Work the phases in order: **Phase 0 (P0)** gates closed alpha, **Phase 1 (P1)** gates open alpha, **Phase 2 (P2)** gates 1.0.

- Sizes: S = < 1h, M = half day, L = 1–2 days.
- Run all Gradle commands from the `ProBase` root.
- Definition of done for every item: code changed, relevant tests added/updated and passing, cold-install smoke check on a latest Pixel (or emulator API 37).

## Phase 0 — Blockers for closed alpha (do first)

### P0-1. Stop presenting seed data as live observations (M)

**Problem:** [CoastalBaselineCatalog.kt](../data/src/main/kotlin/com/seacatz/data/seed/CoastalBaselineCatalog.kt) fabricates readings labeled `OBSERVATION` from `"Puertos del Estado / Station"` / `"AEMET / Station"`, and the app never auto-refreshes, so fake "observations" persist indefinitely.

- [ ] 0.1.1 Add a snapshot-level sample flag: `isSampleData: Boolean = false` on `OceanSnapshot` in [OceanModels.kt](../core/domain/src/main/kotlin/com/seacatz/core/domain/model/OceanModels.kt). Keep the default `false` so live snapshots are unaffected.
- [ ] 0.1.2 In `baselineSnapshotFor()`, set `isSampleData = true`, change seed wind/weather `DataKind` from `OBSERVATION` to `MODEL_ESTIMATE`, and rename seed providers to `"SeaCatz Sample Baseline"` (station label → `"Sample baseline (not a station)"`).
- [ ] 0.1.3 In [SeaCatzViewModel.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/state/SeaCatzViewModel.kt), add `refreshActiveLocation()` auto-trigger: refresh once on first `LOADING → CONTENT` transition when `snapshot.isSampleData` is true (guard with a `hasAutoRefreshed` flag so it fires once per process).
- [ ] 0.1.4 Add a dismissible "Sample data — refreshing…" banner on Home above the Brain card while `snapshot.isSampleData` is true; banner clears automatically once a live snapshot lands. Reuse `Surface` + `ProvenancePill(label = "SAMPLE")` styling from [HomeDashboardScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/HomeDashboardScreen.kt).
- [ ] 0.1.5 Update the header status logic in [AppShellComponents.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/components/AppShellComponents.kt) so sample snapshots show `SAMPLE` instead of `MODEL + FCST`.

**Acceptance:** fresh install shows SAMPLE banner + badge, then live data (or honest cached/offline state) within seconds on network; airplane-mode install shows SAMPLE banner with an offline notice, never `OBS` badges on seed data.

### P0-2. Remove the fabricated AEMET warning (S)

**Problem:** `regionalWarningsFor()` locally invents an official Yellow advisory every day.

- [ ] 0.2.1 Replace the fabricated advisory with an explicit feed seam: add `OfficialWarningFeed` interface in `data` (`suspend fun warningsFor(location, now): Pair<Boolean, List<MarineWarning>>`) plus a `NoopWarningFeed` returning `(false, emptyList())`.
- [ ] 0.2.2 Wire `OceanRepositoryImpl.refreshSnapshot()` in [RepositoryImpls.kt](../data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt) to the feed instead of `CoastalBaselineCatalog.regionalWarningsFor()`; delete the fabrication function.
- [ ] 0.2.3 Bind `NoopWarningFeed` in [DataModule.kt](../data/src/main/kotlin/com/seacatz/data/di/DataModule.kt) with a `// TODO(P1): real CAP/RSS feed` marker naming the follow-up item (§ P1-9 below).
- [ ] 0.2.4 Verify every warnings-empty surface still renders its honest state: Home (no banner), Brain (no gate banner), Forecast (no banner), Safety ("No warning feed supplied").

**Acceptance:** cold start in the Strait bbox shows zero warnings and Safety shows "No warning feed supplied"; no string in the codebase still claims an AEMET advisory without a live fetch.

### P0-3. Make "Use current location" real (M)

**Problem:** [MainActivity.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/MainActivity.kt) claims "Centered on nearest coastal spot" but hardcodes Los Lances Norte.

- [ ] 0.3.1 Add `haversineKm(lat1, lon1, lat2, lon2)` to [UnitsAndDirection.kt](../core/domain/src/main/kotlin/com/seacatz/core/domain/model/UnitsAndDirection.kt) with JVM unit tests (zero distance, known Tarifa↔Nazaré distance ≈ 480 km ±5%, antimeridian sanity).
- [ ] 0.3.2 Add `findNearestLocationId(lat, lon)` to `LocationRepository`/`LocationRepositoryImpl` in [Repositories.kt](../core/domain/src/main/kotlin/com/seacatz/core/domain/repository/Repositories.kt) and [RepositoryImpls.kt](../data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt), using the haversine helper over cached locations.
- [ ] 0.3.3 Implement a one-shot coarse fix in `MainActivity` via framework `LocationManager` (no new dependency): `getLastKnownLocation` first, else `requestSingleUpdate` with a 10s timeout, all wrapped in try/catch with fallback to the manual picker message. No background tracking, coarse only — permission story unchanged.
- [ ] 0.3.4 On fix: `selectLocation(nearestId)` + snackbar `"Nearest coastal spot: <name> (<x> km away)."` On failure/timeout: snackbar `"Couldn't get a fix — pick a spot manually."` and open the location picker.
- [ ] 0.3.5 Add a `LocationManager`-free unit test for the nearest-selection logic via a fake repository in the app `SeaCatzViewModelTest`.

**Acceptance:** granting permission near Nazaré selects Nazaré with the distance snackbar; denying keeps full manual search; airplane mode degrades to the picker message with no crash.

### P0-4. Add release ProGuard rules and prove a minified build (S)

**Problem:** the shared convention enables R8 + resource shrinking for release and references `apps/mobile/proguard-rules.pro`, which does not exist.

- [ ] 0.4.1 Create `apps/mobile/proguard-rules.pro` with keep rules for kotlinx-serialization (`@Serializable` companions/serializers), Room (`@Entity`, `@Dao`, `RoomDatabase` impls), Hilt/Dagger generated classes, and OkHttp/okio (keep the standard `okhttp3.**` / `okio.**` rules).
- [ ] 0.4.2 Run `./gradlew :applications:seacatz:apps:mobile:assembleRelease` from `ProBase` root; fix any R8 warnings-as-errors until green.
- [ ] 0.4.3 Install the release APK on a latest Pixel and smoke test: cold start → onboarding → all 5 destinations → refresh → airplane-mode offline state → unit/theme switch → pin create/delete → trip-plan share. Log the device + build fingerprint in the release notes.

**Acceptance:** `assembleRelease` is green and the minified APK passes the full smoke script with zero crashes.

### P0-5. Ship the safety checklist unchecked (S)

**Problem:** [RepositoryImpls.kt](../data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt) pre-checks two Wing Foiling items.

- [ ] 0.5.1 Change `defaultChecked` to always `false` and remove the "mirror the Stitch safety design" comment.
- [ ] 0.5.2 Add a repository test asserting a fresh activity checklist is all-`false` for every `ActivityType`.

**Acceptance:** fresh install shows every checklist item unchecked for all 7 sports.

### Phase 0 exit gate

- [ ] All P0 boxes checked, full unit-test command green (see [verification appendix](PRODUCTION_READINESS_ALPHA.md#7-verification-appendix)), release APK smoke passed, no `OBS`/warning/location claim the code cannot back up.

## Phase 1 — Open alpha

### P1-1. Evaluate wind direction vs shore per sport (L — biggest functional item)

**Problem:** [SeaCatzBrain.kt](../brain/src/main/kotlin/com/seacatz/brain/SeaCatzBrain.kt) scores wind speed only; offshore/onshore/cross-shore is never evaluated, though it is the primary danger signal for SUP, Wing, and Kite.

- [ ] 1.1.1 Add `onshoreWindFromDegrees: Double?` to `CoastalLocation` in [OceanModels.kt](../core/domain/src/main/kotlin/com/seacatz/core/domain/model/OceanModels.kt): the compass FROM-direction of a straight-onshore wind at that spot (null = unknown). Document the convention in a KDoc comment.
- [ ] 1.1.2 Populate the field for the 5 seed spots in [CoastalBaselineCatalog.kt](../data/src/main/kotlin/com/seacatz/data/seed/CoastalBaselineCatalog.kt) from chart knowledge (Los Lances ≈ 225°, Valdevaqueros ≈ 180°, Punta Paloma ≈ 225°, Nazaré ≈ 270°, Hood River = river-west ≈ 270°); leave custom pins null with UI copy "Shore orientation unknown".
- [ ] 1.1.3 Add `classifyWindVsShore(windFromDeg, onshoreFromDeg): ShoreWindSector` (`ONSHORE`, `CROSS_SHORE`, `OFFSHORE`, `UNKNOWN`) to [UnitsAndDirection.kt](../core/domain/src/main/kotlin/com/seacatz/core/domain/model/UnitsAndDirection.kt) with ±30° onshore/offshore cones; unit-test all four sectors + wraparound at 0°/360°.
- [ ] 1.1.4 Extend `ActivityRuleProfile` in [ActivityRuleBook.kt](../brain/src/main/kotlin/com/seacatz/brain/ActivityRuleBook.kt) with `offshoreWindRating: ContributionRating`-style policy per sport (SUP/Wing/Kite: offshore above their low-wind threshold = `LIMITING`; Surf: strong onshore = `WATCH`; Sailing: informational only). Bump affected rule-set versions.
- [ ] 1.1.5 Evaluate the sector in `SeaCatzBrain.analyze()` and in `evaluateForecastPoint()`; surface as a finding/limiting driver ("Offshore ESE wind — elevated drift risk for SUP") and fold into the wind contribution rating.
- [ ] 1.1.6 Show the sector on the Home wind card subtitle ("ESE · Offshore") and in the wind provenance sheet findings.
- [ ] 1.1.7 Add Brain tests: offshore + SUP = UNFAVORABLE driver present; same wind + Sailing = not limiting; null shore orientation = UNKNOWN with no driver and no crash.

**Acceptance:** each sport's Brain report reacts to an 8-point wind-rose sweep exactly per the new policy matrix; UI shows the sector everywhere wind speed appears.

### P1-2. Evaluate gusts and tide gates in forecast steps (M)

**Problem:** `evaluateForecastPoint()` checks only wind speed, wave height, and period, while the current-conditions path also checks gust spread.

- [ ] 1.2.1 Apply `maxGustSpreadMs` to each step's `windGustMs` (missing gust = skip, not fail) and downgrade FAVORABLE→MIXED on breach.
- [ ] 1.2.2 Add an optional `minTideHeightM: Double?` to `ActivityRuleProfile` (null = unevaluated) and downgrade steps below it for depth-sensitive sports (Wing, ParaWing); keep display-only for others.
- [ ] 1.2.3 Extend `SeaCatzBrainTest` with gust-breach and tide-gate step cases.

**Acceptance:** a step with in-range wind but 12 kt gust spread is MIXED, not FAVORABLE; tide-gated sports downgrade shallow steps.

### P1-3. Render map pins from coordinates, label the map schematic (M)

**Problem:** [OceanMapScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/OceanMapScreen.kt) hardcodes 3 pin positions; Nazaré/Hood River/extra pins never render.

- [ ] 1.3.1 Compute a viewport bbox from the filtered locations (pad 10%, min span to avoid div-by-zero) and position every location's pin by normalized lat/lon instead of hardcoded `offset()` values.
- [ ] 1.3.2 Replace the hardcoded `MapSpotPin` blocks with a loop over `filteredLocations` (cap label length, keep 48dp targets, verified vs pin styling unchanged).
- [ ] 1.3.3 Add a "Schematic map — not a navigation chart" caption under the viewport and a `contentDescription` on the canvas naming the pin count.
- [ ] 1.3.4 Change the inspected-spot card for non-active locations: show cached snapshot if fresh (< 3h), else show location facts + hazards with a "Select spot to load live conditions" button instead of fabricated seed readings.

**Acceptance:** all 5 seed spots + any custom pin render; resizing/filtering the list re-lays-out pins; non-active cards never show seed numbers as live.

### P1-4. Raise test depth to the V&V standard (L)

**Problem:** no `src/androidTest`; five analyzer suites are single happy-path tests.

- [ ] 1.4.1 Per analyzer (wind, wave, tidal, water, marine, weather, forecast): add invalid-value, stale, missing-reading, and missing-metric cases. The analyzer paths already exist — pin them. Target ≥ 6 tests per analyzer.
- [ ] 1.4.2 Brain: add storm-flag UNFAVORABLE, expired-warning filtering, empty-rulebook, and missing-wind/wave INSUFFICIENT_DATA cases.
- [ ] 1.4.3 Network: add marine-fails-only and forecast-fails-only partial-snapshot cases plus a malformed-timestamp case via the Ktor mock engine.
- [ ] 1.4.4 Create `apps/mobile/src/androidTest` with Compose tests: warning banner renders on Home/Brain/Forecast/Safety and has no dismiss action; onboarding completes without permissions; sport switch updates the Brain headline.
- [ ] 1.4.5 Update [VERIFICATION_AND_VALIDATION.md](QA/VERIFICATION_AND_VALIDATION.md) with the real suite inventory and the connected-test command.

**Acceptance:** `./gradlew …test…` green across modules; `connectedDebugAndroidTest` green on an API-37 emulator; V&V doc matches reality.

### P1-5. Show the true next tide extreme on the Home card (S)

**Problem:** `nextExtremeStr` in [HomeDashboardScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/HomeDashboardScreen.kt) renders only `nextHigh`.

- [ ] 1.5.1 Pick `min(nextHigh, nextLow)` by time and label accordingly ("High 17:42" / "Low 23:54"), mirroring the analyzer logic.
- [ ] 1.5.2 Cover with a JVM test on the formatting helper (extract to a pure function if needed).

**Acceptance:** at a falling tide the card shows the upcoming Low, not a farther High.

### P1-6. Report only contiguous favorable windows (S)

**Problem:** `computeBestWindow()` joins first→last FAVORABLE steps, hiding midday deterioration.

- [ ] 1.6.1 Rewrite to find the longest contiguous FAVORABLE run (3h steps: run length × 3h); return `"None in this horizon"` when empty instead of null-vs-label ambiguity.
- [ ] 1.6.2 Include run length in the label, e.g. `"Best window: 14:00–17:00 CET (3h)"`.
- [ ] 1.6.3 Add tests: split favorable blocks return the longest; single step returns one timestamp; none returns the empty label.

**Acceptance:** an FAVORABLE–UNFAVORABLE–FAVORABLE day never renders as one spanning window.

### P1-7. Fix the forecast trend label (S)

**Problem:** `evaluateSeriesTrend()` returns `VARIABLE` for every directional move, so the pill is nearly always "Variable".

- [ ] 1.7.1 Distinguish one-directional moves from true reversals: keep `VARIABLE` for mid-window sign reversals and `STABLE` for flat series, and map monotonic net moves ≥ tolerance to a new neutral label — either a new `TrendDirection.CHANGING` enum value or a UI-level mapping of that case to "Changing". Document the chosen scheme in the analyzer KDoc and update the existing trend tests.
- [ ] 1.7.2 Add tests: steady rise, steady fall, reversal, flat.

**Acceptance:** a steadily easing wind day shows "Changing" (or equivalent), a flat day "Stable", a reversal "Variable".

### P1-8. Render tidal datum from data, not literals (S)

**Problem:** `"LAT"` is hardcoded in [ForecastScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/ForecastScreen.kt) and [ForecastIntelligenceAnalyzer.kt](../intelligence/forecast/src/main/kotlin/com/seacatz/intelligence/forecast/ForecastIntelligenceAnalyzer.kt) while live data reports `"MSL (Modeled)"`.

- [ ] 1.8.1 Thread the reading's `verticalDatum` (fallback `"datum unknown"`) into the forecast chart title, tide text, and analyzer description; drop the `LAT` literals.
- [ ] 1.8.2 Add a test asserting an MSL-datum snapshot never renders "LAT" in forecast output.

**Acceptance:** live-data forecast screens show MSL; seed-data screens show LAT; no hardcoded datum strings remain in UI/analyzer code.

### P1-9. Integrate a real warning feed (L)

**Problem:** P0-2 leaves a `NoopWarningFeed`; open alpha needs real advisories for at least the pilot region.

- [ ] 1.9.1 Pick one source for the Strait pilot (AEMET CAP feed or MeteoAlarm RSS), add a `data`-layer fetcher with the same timeout/retry posture as the Open-Meteo adapter, and map entries to `MarineWarning` (id, issuer, severity, area, validity, source URL).
- [ ] 1.9.2 Cache the last good fetch in Room with `warningFeedAvailable=false` + stale timestamp on failure; never synthesize advisories.
- [ ] 1.9.3 Add fetcher tests (valid feed, empty feed, malformed XML, timeout) and a repository test proving failure → honest "No warning feed supplied".
- [ ] 1.9.4 Outside the pilot bbox, keep `(true, emptyList())` only if the feed genuinely covers the area; otherwise `(false, emptyList())`.

**Acceptance:** with network, a real active advisory appears end-to-end (banner → Safety detail → source link); with the feed down, all screens show the no-feed state.

### P1-10. Refresh stale docs (S)

- [ ] 1.10.1 Update [SOFTWARE_REQUIREMENTS.md](Requirements/SOFTWARE_REQUIREMENTS.md) platform line to minSdk 34 / targetSdk 37 and note "latest phones only".
- [ ] 1.10.2 Reconcile [VERIFICATION_AND_VALIDATION.md](QA/VERIFICATION_AND_VALIDATION.md) per P1-4 (real suite inventory, real commands).
- [ ] 1.10.3 Bump README status notes if any behavior changed (auto-refresh, real location, schematic map).

**Acceptance:** no doc contradicts the shipped code or catalog versions.

### Phase 1 exit gate

- [ ] All P1 boxes checked, unit + connected tests green, P1-9 live-feed verified against a real advisory (or documented as feed-down honest state), docs reconciled.

## Phase 2 — Polish for 1.0

### P2-1. Fix corrupt-cache deadlock (S)

- [ ] 2.1.1 In `observeSnapshot()` ([RepositoryImpls.kt](../data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt)), fall back to re-seeding (marked sample, per P0-1) when the cached JSON fails to decode, instead of emitting null forever.
- [ ] 2.1.2 Add a test with a corrupt `CachedSnapshotEntity` asserting a sample snapshot is emitted, not null.

### P2-2. Enable Room schema export + migrations (M)

- [ ] 2.2.1 Set `exportSchema = true` in [SeaCatzDatabase.kt](../core/database/src/main/kotlin/com/seacatz/core/database/SeaCatzDatabase.kt), configure the schema dir, and commit the v1 schema.
- [ ] 2.2.2 Replace `fallbackToDestructiveMigration()` with explicit `Migration` objects from v1 onward; add a migration test.
- [ ] 2.2.3 Document the rule: any `@Entity` change requires a migration + schema diff in the PR.

### P2-3. Align KSP with Kotlin (S)

- [ ] 2.3.1 Bump catalog `ksp` to the release matching Kotlin 2.4.20, run a full clean build (`./gradlew clean …assembleDebug`), and confirm Hilt/KSP codegen output is unchanged in behavior.

### P2-4. Unify test frameworks on JUnit5 (S)

- [ ] 2.4.1 Migrate `data` module tests from JUnit4 to JUnit5 (`useJUnitPlatform()`, jupiter api/engine, MockK stays), matching every other module.
- [ ] 2.4.2 Remove the JUnit4 `libs.junit` binding if nothing else uses it.

### P2-5. Per-release live-API smoke test (S, recurring)

- [ ] 2.5.1 Add a manual (non-CI) runbook step: one live call each to the Forecast and Marine `current` endpoints; confirm `sea_level_height_msl` and all requested fields still resolve.
- [ ] 2.5.2 Optional: add an opt-in instrumented/live test source set excluded from CI that performs the same check.

### P2-6. Adaptive + themed launcher icon (S)

- [ ] 2.6.1 Add `mipmap-anydpi-v26` adaptive-icon XML (background + foreground layers derived from `ic_launcher_seacatz`) plus a monochrome layer for themed icons; point the manifest at the mipmap.
- [ ] 2.6.2 Verify on a latest Pixel launcher in default and themed-icon modes.

### P2-7. Drop or use ACCESS_NETWORK_STATE (S)

- [ ] 2.7.1 Either delete the unused permission from `AndroidManifest.xml` or use `ConnectivityManager` for a pre-refresh check with an immediate offline message. Prefer deletion (failure path already handles offline).

### P2-8. Add crash reporting (M)

- [ ] 2.8.1 Integrate Crashlytics (or equivalent) via the existing `build-logic` Firebase convention, confirm mapping-file upload works with the P0-4 R8 setup, and verify a test crash from a release build appears in the console.
- [ ] 2.8.2 Disclose crash collection in [PRIVACY_POLICY.md](Legal/PRIVACY_POLICY.md).

### P2-9. Consistent wind staleness (S)

- [ ] 2.9.1 Apply the same age-based staleness rule to modeled wind as the other analyzers use (or document why wind differs); update wind analyzer tests.

### P2-10. Parawing rule profile (M, needs domain input)

- [ ] 2.10.1 Convene the coastal panel (or cite the source thresholds), add the Parawing `ActivityRuleProfile` to `tarifaPilot()`, bump versions, and add Brain tests. Until then the honest `RULES_NOT_CONFIGURED` state stays.

### Phase 2 exit gate

- [ ] All P2 boxes checked, clean-build + full tests + connected tests green, release APK re-smoked, privacy policy accurate, schema + migration committed.

## Suggested build order (dependency-aware)

1. P0-1, P0-2, P0-5 (independent, honesty-critical) → P0-4 (release proof) → P0-3 (location).
2. P1-1 (direction rules) → P1-2 (step parity) → P1-6 (window copy depends on step semantics).
3. P1-5, P1-7, P1-8 in parallel (small, independent).
4. P1-3 (map) after P0-1 (needs the sample-data semantics).
5. P1-9 (real feed) replaces the P0-2 stub; P1-4 (tests) runs alongside everything; P1-10 last.
6. Phase 2 in numeric order; P2-2 must land before the first public release cut, P2-8 before any external distribution.

