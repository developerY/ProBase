# SeaCatz Alpha — Production Readiness Evaluation

- **Date:** 2026-12-15
- **App version evaluated:** 0.3.0 (versionCode 3), Brain engine v0.2.0
- **Scope:** code only (signing via Android Studio is out of scope and reported working)
- **Targets:** latest phones only, current libs and architecture (minSdk 34, targetSdk 37, Kotlin 2.4.20, AGP 9.5.3, Compose BOM 2026.09.00, Room 3.0.3, Hilt 2.60.1)
- **Method:** full source review of all 31 Kotlin sources (~7,500 lines incl. tests), Gradle/manifest/res config review, and static test review. The Gradle test suite could **not** be executed from this review session (sandbox blocks the sockets Gradle needs for file locking), so tests were reviewed but not run. Exact verification commands are in the [Verification appendix](#7-verification-appendix).

## 1. Verdict

**Not production-ready. Ready for internal/closed alpha only after the 5 P0 fixes in §2.**

The codebase is well-architected and the safety *discipline* in the code is genuinely good (deterministic Brain, full provenance, "never an all-clear", offline-first, no unsafe nulls found). But three P0 items share one root cause that is disqualifying for a safety-adjacent product: **the app currently presents locally fabricated demo data as live observations and official warnings.** A fourth P0 breaks release builds, and the fifth pre-checks safety checklist items. All five are small, localized fixes.

| Gate | Status |
|---|---|
| Closed alpha (internal testers, Tarifa) | Pass after P0 fixes |
| Open alpha / public listing | Fail, needs P0 + P1 |
| Production (1.0) | Fail, needs P0 + P1 + P2 |

## 2. Must fix before any external release (P0)

### P0-1. Seed data masquerades as live station observations

[CoastalBaselineCatalog.kt](../data/src/main/kotlin/com/seacatz/data/seed/CoastalBaselineCatalog.kt) fabricates wind and weather readings and labels them `DataKind.OBSERVATION` from `"Puertos del Estado / Station"` and `"AEMET / Station"`. The Home dashboard renders these with `OBS` badges indistinguishable from real stations. Worse, nothing ever auto-refreshes: [SeaCatzViewModel.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/state/SeaCatzViewModel.kt) only fetches live data when the user taps refresh, and [MainActivity.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/MainActivity.kt) never triggers a refresh on launch. So a first-run user sees fabricated "observations" indefinitely, including on the [map spot card](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/OceanMapScreen.kt), which builds non-active-spot cards from the same seed.

Fix (either is acceptable, both is best):

1. Label seed honestly: decode seed snapshots with a distinct kind (e.g. a `SAMPLE`/`DEMO` badge) plus a one-line "Sample data — pull to refresh" banner until the first successful live fetch.
2. Auto-refresh the active location on first launch and on foreground when the cache is older than ~30 minutes.

### P0-2. Hardcoded fake "AEMET Coastal Advisory" presented as an official warning

`regionalWarningsFor()` in [CoastalBaselineCatalog.kt](../data/src/main/kotlin/com/seacatz/data/seed/CoastalBaselineCatalog.kt) locally generates an AEMET Yellow advisory valid until 21:00 every day for the whole Strait bbox. It flows through the warning gate into the Hierarchy-Level-1 banner, the Brain screen, Forecast, and Safety screens with an official-source link. Fabricating official safety warnings is the single most dangerous item in this review: users act on warnings, and a fake warning destroys trust (or a missing real one is masked by routine fake ones).

Fix: delete the fabricated advisory and return "no warning feed supplied" (the UI already handles that state correctly everywhere), or gate it behind an explicit `DEMO_WARNINGS` build flag that renders a `DEMO` badge. Then integrate a real feed (AEMET CAP/RSS, MeteoAlarm) before open alpha.

### P0-3. "Use current location" does not use the location

[MainActivity.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/MainActivity.kt) requests `ACCESS_COARSE_LOCATION` with a good rationale dialog, but on grant it just selects `los-lances-norte` and toasts *"Centered on nearest coastal spot."* No location API (Fused Location Provider) is ever called, so the claim is false for anyone outside Tarifa.

Fix: implement nearest-spot selection from the actual fix, or change the copy/behavior to not claim it (e.g. open the location picker). Keep the current coarse-only, no-background-tracking posture — it is correct.

### P0-4. Release builds reference a `proguard-rules.pro` that does not exist

The shared convention ([AndroidApplicationConventionPlugin.kt](../../../build-logic/convention/src/main/kotlin/com/zoewave/probase/convention/AndroidApplicationConventionPlugin.kt)) sets `isMinifyEnabled = true` and `isShrinkResources = true` for release and adds `proguard-rules.pro`, but [apps/mobile](../apps/mobile) contains no such file. Debug builds (minify off) work, which matches the "signing works perfect" report, but any release/minified build will fail or, worse, ship with R8 stripping kotlinx-serialization/Room/Hilt keep rules untested.

Fix: add `apps/mobile/proguard-rules.pro` (serialization, Room, Hilt, OkHttp rules), run `assembleRelease`, and smoke-test a minified build on a real device before any external release.

### P0-5. Safety checklist ships pre-checked

[SafetyRepositoryImpl.kt](../data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt) defaults the first two Wing Foiling prep items to checked "to mirror the Stitch safety design". A safety checklist that starts done trains users to skip it.

Fix: default every item to unchecked.

## 3. Should fix for open alpha (P1)

### P1-1. Brain rules ignore wind direction (biggest functional gap per activity)

[SeaCatzBrain.kt](../brain/src/main/kotlin/com/seacatz/brain/SeaCatzBrain.kt) and [ActivityRuleBook.kt](../brain/src/main/kotlin/com/seacatz/brain/ActivityRuleBook.kt) evaluate wind **speed** only. Offshore vs onshore vs cross-shore direction is not evaluated for any sport, yet offshore wind is the primary danger signal for SUP, Wing Foiling, and Kitesurfing, and onshore chop matters for Surfing. The data is already there (`directionDegrees`, spot coordinates); what is missing is a per-spot shore-normal / sector table plus direction rules per sport.

Also in the same area: forecast steps ignore gusts and tide gates (only wind speed, wave height, period are evaluated in `evaluateForecastPoint`), while the current-conditions path does check gust spread. Apply the same gust/tide logic to timeline steps or drop per-step states to "wind + wave only" labeling.

### P1-2. Map is a static Tarifa sketch with hardcoded pins

[OceanMapScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/OceanMapScreen.kt) draws a fixed canvas and hardcodes pin positions for Los Lances, Valdevaqueros, and one user pin. Nazaré, Hood River, and additional pins get no pin at all, and the inspected-spot card shows seed data for any non-active spot (see P0-1). The accessible directory list does cover all spots, which keeps this at P1 rather than P0.

Fix for alpha: derive pin positions from lat/lon relative to the viewport bbox so every spot renders, and label the viewport "Schematic — not a navigation chart". A real map SDK (Maps/Geo) is the 1.0 answer.

### P1-3. Test depth does not match the V&V doc's claims

[VERIFICATION_AND_VALIDATION.md](QA/VERIFICATION_AND_VALIDATION.md) claims boundary testing per analyzer and Compose UI tests under `src/androidTest`, but `src/androidTest` does not exist, and five of seven analyzer test files are a single ~25-line happy-path test. The Brain (191 lines), ViewModel (187 lines), network adapter, and repository tests are meaningful — extend that standard: invalid/stale/missing-path tests per analyzer (the analyzers already implement those paths; they are just untested), plus a handful of Compose tests for the non-dismissible warning banner and the warning-gate behavior.

### P1-4. Tide card shows next High even when next Low comes first

[HomeDashboardScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/HomeDashboardScreen.kt) (`nextExtremeStr`) renders only `nextHigh`. When the next event is a low, the card shows a farther High time with a misleading label. Pick `min(nextHigh, nextLow)` like [TidalIntelligenceAnalyzer.kt](../intelligence/tidal/src/main/kotlin/com/seacatz/intelligence/tidal/TidalIntelligenceAnalyzer.kt) already does.

### P1-5. "Best window" spans non-contiguous favorable periods

`computeBestWindow()` in [SeaCatzBrain.kt](../brain/src/main/kotlin/com/seacatz/brain/SeaCatzBrain.kt) joins the first and last `FAVORABLE` steps, so `09:00–21:00` can hide an unfavorable midday. Report only the longest contiguous favorable run (and its length).

### P1-6. Forecast trend label is almost always "Variable"

`evaluateSeriesTrend()` in [ForecastIntelligenceAnalyzer.kt](../intelligence/forecast/src/main/kotlin/com/seacatz/intelligence/forecast/ForecastIntelligenceAnalyzer.kt) returns `VARIABLE` for any net directional change (the final `else` catches every non-flat monotonic move). The per-system description text is still correct ("Wind easing…", "Swell building…"), so only the pill/label is wrong. Return directional trends honestly or relabel the pill to describe spread rather than trend.

### P1-7. Tidal datum is inconsistent between live data and UI strings

The live Open-Meteo path reports `"MSL (Modeled)"` ([OpenMeteoProviderAdapter.kt](../core/network/src/main/kotlin/com/seacatz/core/network/adapter/OpenMeteoProviderAdapter.kt)) while the seed uses `"LAT"` and Forecast strings hardcode `LAT` ([ForecastScreen.kt](../apps/mobile/src/main/kotlin/com/seacatz/app/ui/screens/ForecastScreen.kt) chart title, [ForecastIntelligenceAnalyzer.kt](../intelligence/forecast/src/main/kotlin/com/seacatz/intelligence/forecast/ForecastIntelligenceAnalyzer.kt) tide text). Render the datum from the reading instead of hardcoding it.

### P1-8. Stale docs: SDK levels and V&V claims

[SOFTWARE_REQUIREMENTS.md](Requirements/SOFTWARE_REQUIREMENTS.md) says minSdk 26 / targetSdk 34, but the catalog ships minSdk 34 / targetSdk 37 (correct for "latest phones only"). Update the SRS, and reconcile [VERIFICATION_AND_VALIDATION.md](QA/VERIFICATION_AND_VALIDATION.md) with reality per P1-3.

## 4. Polish before 1.0 (P2)

1. **Corrupt-cache deadlock:** if a cached snapshot fails JSON decode, `observeSnapshot()` in [RepositoryImpls.kt](../data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt) returns null forever (stuck on `LOADING`). Fall back to re-seeding on decode failure.
2. **Room migrations:** `exportSchema = false` + `fallbackToDestructiveMigration()` ([DataModule.kt](../data/src/main/kotlin/com/seacatz/data/di/DataModule.kt)) is fine pre-release, but the first public release must enable schema export and real migrations or users lose pins, checklists, and trip plans on upgrade.
3. **KSP/Kotlin alignment:** catalog pins KSP 2.3.9 against Kotlin 2.4.20. It evidently built once (generated sources exist), but align KSP to the Kotlin version to avoid a surprise breakage on the next clean build.
4. **Unify test frameworks:** the `data` module uses JUnit4 + MockK while everything else uses JUnit5. Standardize on JUnit5 (`data` is the only module without `useJUnitPlatform()`).
5. **Live-API smoke test:** `sea_level_height_msl` is requested as a `current` variable from the Marine API. If Open-Meteo ever rejects an unknown `current` field, the whole marine call fails and wave/tide/current/SST all drop to missing at once (partial-failure isolation handles it gracefully, but verify with one live call per release).
6. **Launcher icon:** plain vector drawable, no adaptive-icon XML and no monochrome themed icon, so latest launchers cannot theme it. Add `mipmap-anydpi-v26` adaptive XML + monochrome layer.
7. **Unused permission:** `ACCESS_NETWORK_STATE` is declared but never read. Remove it or use it for a pre-refresh connectivity check.
8. **Crash reporting:** no crash/telemetry SDK. Even lightweight Crashlytics is strongly recommended for any external alpha so field crashes are visible.
9. **Wind staleness asymmetry:** age-based staleness applies only to `OBSERVATION` wind but to all data kinds in the other analyzers. Harmless today; make it consistent when touching the analyzers.

## 5. Does the user get everything they need per activity?

Yes for current conditions, mostly yes for planning, no for directional suitability. Coverage by sport (after P0/P1 fixes):

| Sport | Covered today | Gaps |
|---|---|---|
| Wing Foiling | Wind, gusts, swell, chop, depth cues, current drift, outlook, hazards, checklist | Wind direction vs shore (P1-1), gust in forecast steps |
| Surfing | Swell H/P/dir, wind, tide + datum + next extremes, hazards | Swell direction vs break orientation (P1-1) |
| Kitesurfing | Wind range, gusts, corridor notes, current, hazards | Offshore-wind flag (P1-1); launch-corridor data is text-only |
| Windsurfing | Wind range, gust spread, chop, current | Same directional gap (P1-1) |
| Parawing | Conditions display only | No rule profile — explicit `RULES_NOT_CONFIGURED`, honest but unusable for assessment |
| SUP | Low-wind thresholds, gust spread, drift, water quality | Offshore-wind flag is safety-critical here (P1-1) |
| Sailing | Wind, sea state, tide, current, visibility note, outlook | Tide-gate timing is display-only, not rule-evaluated |

Cross-cutting strengths: every reading carries provider, model/station, data kind, timestamps, and quality; warnings gate every screen and are never overridden by favorable scores; water quality is never inferred; offline cache + "Offline ready" hazards work without network; per-sport prep checklists and a local-only trip plan with share sheet are persisted.

## 6. What works well (keep doing this)

- **Architecture:** pure-JVM `domain` / `brain` / `intelligence/*` modules with zero Android dependencies; network DTOs isolated in `core/network`; UI depends only on domain models. Exactly right for testability.
- **Deterministic Brain:** versioned `ActivityRuleBook`, no generative AI in the safety path, explicit `INSUFFICIENT_DATA` and `RULES_NOT_CONFIGURED` states, warning gate applied before sport scoring.
- **Honesty patterns (where applied):** "No warning feed supplied" instead of "All clear", water-quality never inferred, offshore-vs-breaking caveat, modeled-current disclaimers, per-card provenance sheets. P0-1/P0-2 are violations of the codebase's *own* standard — which is why they stand out.
- **Robustness:** no unsafe `!!` without a preceding null guard found; `ZoneId`, ISO-time parsing, share/warning intents, and coordinate input are all guarded; Open-Meteo partial failure (forecast XOR marine) still yields a usable partial snapshot; all hourly merges use bounds-checked access.
- **Privacy:** coarse-only location with rationale, no background tracking, coordinates sent to Open-Meteo only on explicit refresh, local-only trip plans. Consistent with the privacy docs.
- **Accessibility & outdoor UX:** content descriptions, textual chart summaries with semantics, an accessible directory-list alternative to the canvas map, 48dp touch targets, light-first theme with dark/system modes, edge-to-edge with proper insets.
- **Hygiene:** no secrets, no TODO/FIXME, no debug logging, HTTPS-only endpoints, timeouts + retries on the HTTP client, per-location timezones, canonical SI internally with Nautical/Metric/Imperial display.

## 7. Verification appendix

### Reviewed

- All Kotlin sources outside `build/` (31 files): `apps/mobile`, `core/*`, `intelligence/*`, `brain`, `data`, plus all unit tests.
- `AndroidManifest.xml`, all `build.gradle.kts` files, version catalog, shared convention plugins, launcher icon, strings/themes, and the existing docs under [docs/](.).

### Not executed (sandbox limitation)

Gradle cannot run in this review session: the sandbox denies the socket creation Gradle needs for file locking (`Could not create service of type FileLockContentionHandler … Operation not permitted`), and the wrapper distribution cannot be re-downloaded offline. Run these from the `ProBase` root on a dev machine before release:

```bash
# Unit tests (JVM + app), then a minified release build on-device
./gradlew :applications:seacatz:brain:test \
  :applications:seacatz:core:network:test \
  :applications:seacatz:intelligence:wind:test \
  :applications:seacatz:intelligence:wave:test \
  :applications:seacatz:intelligence:tidal:test \
  :applications:seacatz:intelligence:water:test \
  :applications:seacatz:intelligence:marine:test \
  :applications:seacatz:intelligence:weather:test \
  :applications:seacatz:intelligence:forecast:test \
  :applications:seacatz:data:testDebugUnitTest \
  :applications:seacatz:apps:mobile:testDebugUnitTest

./gradlew :applications:seacatz:apps:mobile:assembleRelease
```

### Suggested pre-release checklist

1. Apply P0-1…P0-5, then cold-install on a latest Pixel: confirm sample-data banner (or live data) on first launch, no fake AEMET warning, real location behavior, empty checklist.
2. Run the full test command above; add the P1-3 analyzer/UI tests and re-run.
3. Install the `assembleRelease` APK and verify: R8 build launches, all 5 destinations render, refresh succeeds, offline mode shows cached state.
4. Exercise each sport end-to-end (P1-1 direction rules if added): Home → Brain → Forecast → Safety, plus map search, pin create/delete, trip-plan share, unit/theme switching.

