# GoSwift Production Punch List

- **Date:** 2026-11-29
- **Companion:** [READINESS.md](READINESS.md) (diagnosis; this file is the work plan)
- **Scope:** everything in `applications/goswift` needed for a production release. Out of scope per owner: old-device support and APK signing (Studio). App is unreleased v1 — no Room DB migrations needed.
- **How to use:** work phases in order; every item has an ID, priority, effort, the files involved, and a done-when. Check items off as they land and update `READINESS.md` at each phase gate.

**Priority:** P0 = blocks production · P1 = expected for a quality v1 · P2 = process/hygiene
**Effort:** S = <1 day · M = 1–3 days · L = >3 days

## Definition of production ready

- [ ] Studio signed-release build installs and runs on a current phone; no red tests
- [ ] Zero fabricated numbers, placeholder profiles, stub routes, or unreachable modules in the shipped app
- [ ] Intake + settings survive process death; one source of truth for caffeine data
- [ ] Health Connect: real flows, correct permissions story, Play declaration approved, Data Safety filed
- [ ] No clinical/diagnostic claims anywhere in UI or store text
- [ ] Store listing complete; versioning coherent across mobile + wear

---

## Phase 0 — Green build and tests (P0)

- [ ] **GSP-001 [P0|S] Rewrite `HomeViewModelTest` against the current ViewModel**
  Files: `apps/mobile/features/home/src/test/.../HomeViewModelTest.kt`, `apps/mobile/features/home/.../HomeViewModel.kt`, `.../HomeUiState.kt`
  Why: the test constructs `HomeViewModel(repository, healthRepository)` and expects `HomeUiState.Loading`; the ViewModel now takes only `CaffeineDecayEngine` and state is a data class. The home test task does not compile, so it is red by definition.
  Done-when: `:applications:goswift:apps:mobile:features:home:testDebugUnitTest` compiles and passes; tests cover initial state, `logIntake` increases remaining, `logWaterIntake` caps at 3000.

- [ ] **GSP-002 [P0|S] Fix the stale steps assertion in `HealthSyncViewModelTest`**
  Files: `apps/mobile/features/healthsync/src/test/.../HealthSyncViewModelTest.kt`, `.../HealthSyncViewModel.kt`
  Why: last run shows 1 failure — the test asserts `requiredPermissions` does *not* contain steps, but the ViewModel (correctly) includes `READ_STEPS`, and the manifest + activity summary need it. The test is wrong, not the code.
  Done-when: assertion updated to expect the real permission set; healthsync tests 3/3 pass.

- [ ] **GSP-003 [P0|S] Fresh full Studio build + full unit-test run, recorded**
  Why: current evidence is Oct 23–24 outputs. Re-run `assembleDebug` for mobile + wear and all `:applications:goswift:*:testDebugUnitTest`, then paste results into `READINESS.md` §6.
  Done-when: all green (after GSP-001/002), results dated and recorded.

- [ ] **GSP-004 [P0|S] Delete the orphan `insights/` feature dir or make it a real module**
  Files: `apps/mobile/features/insights/` (source, no `build.gradle.kts`, absent from `settings.gradle.kts`)
  Why: dead code that looks alive; the Insights tab actually renders `apps/mobile/.../ui/routes/InsightsUiRoute.kt`.
  Done-when: dir deleted (recommended — see GSP-022) or registered with a build file and wired into the app.

## Phase 1 — Single source of truth + persistence (P0)

- [ ] **GSP-010 [P0|M] Home ring reads Room; kill the ViewModel-local record list**
  Files: `apps/mobile/features/home/.../HomeViewModel.kt`, `data/.../ShotRepository.kt`, `data/.../caffeine/CaffeineModels.kt`, `data/.../di/DataModule.kt`
  Why: `HomeViewModel.records` is a private in-memory list — wiped on process death, and Schedule-logged shots never reach the ring. Two sources of truth.
  Done-when: Home collects `ShotRepository.getAllShots()`, maps to `CaffeineIntakeRecord`, evaluates via `CaffeineDecayEngine`; logging from Home writes the repo; ring survives restart; Schedule log → ring updates within the same session (verify on device).

- [ ] **GSP-011 [P0|M] Persist settings in DataStore**
  Files: `data/.../ThemeRepositoryImpl.kt` (today an in-memory `MutableStateFlow`), `apps/mobile/features/settings/.../SettingsViewModel.kt` (all state in a `MutableStateFlow`), new `data/.../PreferencesRepository` or DataStore module
  Why: theme, ceiling, quantum, and every toggle reset on restart.
  Done-when: theme mode, `dailyLimitMg`, half-life, `sleepThresholdMg`, and feature toggles survive restart; add a DataStore/proto or preferences module with safe defaults.

- [ ] **GSP-012 [P0|M] Wire PK config through the engine into every screen**
  Files: `HomeViewModel.kt` (`limitMg` hardcoded `400.0`), `ShotsViewModel.kt`, `SettingsViewModel.kt` (ceiling slider), `data/.../caffeine/CaffeineModels.kt`
  Why: the ceiling slider changes nothing outside Settings; Home always assumes 400 mg / 5 h half-life.
  Done-when: changing ceiling/half-life/threshold in Settings changes Home ring ratio, remaining math, and sleep-ready projection; defaults `400 mg / 5 h / 50 mg` match `PharmacokineticConfig`.

- [ ] **GSP-013 [P0|S] Extend the v1 shot record with source metadata (no Room migration)**
  Files: `database/.../ShotEntity.kt`, `model/.../CaffeineShot.kt`, `database/.../GoSwiftDatabase.kt` (keep `version = 1`, refresh `schemas/1.json`)
  Why: entity holds only id/mg/timestamp, so dose descriptions ("AeroPress…", "Sublingual drops") are invented by mg threshold in `ShotsViewModel`. Because the app is unreleased v1, update the v1 entity directly in place with `sourceName` and `isPlanned` instead of bumping the DB version or writing a migration.
  Done-when: logged shots carry real `sourceName` and `isPlanned`; `GoSwiftDatabase` remains at `version = 1`; `database/schemas/1.json` is regenerated; `ShotDaoTest`/`ShotRepositoryTest` passes.

## Phase 2 — Fake data, dead screens, stub routes (P0)

- [ ] **GSP-020 [P0|S] Replace the fabricated Shots empty state with a real one**
  Files: `apps/mobile/features/shots/.../ShotsViewModel.kt` (fake doses 68/67/66), `.../ShotsUiRoute.kt`
  Why: a new user currently sees someone else's day. Ship an honest empty state with a log-a-shot CTA.
  Done-when: fresh install shows zero doses + CTA; no hardcoded dose cards anywhere in the file.

- [ ] **GSP-021 [P0|S] Remove invented counters and inferred health tags**
  Files: `ShotsViewModel.kt` (`10482 + shots.size`, `fidelityPercent`), dose tags ("HRV +4%", "Cleared In-System", "Glycemic Stable")
  Why: numbers presented as telemetry that are constants or mg-bracket guesses.
  Done-when: every displayed number traces to Room, the decay engine, or a permissioned HC read; anything else is deleted (not zeroed with a fake label).

- [ ] **GSP-022 [P0|S-or-L] Decide Insights: build it real or cut the tab**
  Files: `apps/mobile/.../ui/routes/InsightsUiRoute.kt`, `GoSwiftDestination.kt`, `goSwiftNavEntryProvider.kt`, `GoSwiftMainScreen.kt`
  Why: 100% hardcoded ("18d streak", "91% sleep score", "72 mg", "gene expression verified"). Minimum real version: engine-derived daily totals + 24 h decay curve + sleep/HR correlation *only* from permissioned HC data with empty states otherwise. If that is too much for v1, delete the destination and nav item.
  Done-when: either every Insights number is computed from real data with sourced empty states, or the tab does not exist.

- [ ] **GSP-023 [P0|M] Resolve Nutrition / Input / Log reachability**
  Files: `apps/mobile/features/{nutrition,input}/...`, `goSwiftNavEntryProvider.kt` (`StubRoute("Log")`), `apps/mobile/build.gradle.kts` (input not a dependency)
  Why: `NutritionUiRoute` and `InputUiRoute` (Caffeine/Water/Calories tabs) have no call sites; `Log` is a literal stub. Either add nav entries (Input tab host is the natural Log destination) or delete the modules, destinations, and dangling deps.
  Done-when: every `GoSwiftDestination` renders a real screen; every feature module under `apps/mobile/features/` is reachable or deleted; no `StubRoute` remains.

- [ ] **GSP-024 [P0|S] Wire or delete dead mobile components**
  Files: `apps/mobile/features/shots/.../AddShotUiRoute.kt`, `AddShotViewModel.kt`, `components/CaffeineClock.kt`, `components/ShotItem.kt`
  Why: zero call sites outside their own files. The add-shot flow is the obvious Log-screen content — otherwise delete.
  Done-when: each file is referenced by a shipped route or removed from the tree.

- [ ] **GSP-025 [P0|S] De-placeholder Settings identity + debug actions**
  Files: `apps/mobile/features/settings/.../SettingsUiRoute.kt` ("Alex Rivera", "PRO METABOLIC TIER", "99.4% Adherence"), `SettingsViewModel.kt` (`generateDebugData()` writes random shots to the real repo, `cacheSizeMb = 52.8`)
  Why: fake identity and fake stats in a shipped screen; debug seeding callable in production.
  Done-when: profile block removed or backed by real account/data; debug seeding is `BuildConfig.DEBUG`-gated (or moved to debug source set); cache size real or gone; export/calibrate either work or are removed.

- [ ] **GSP-026 [P0|M] Make Home's static copy real or remove it**
  Files: `apps/mobile/features/home/.../HomeUiRoute.kt` ("Next Window: in 38m", "Metabolic Sync … 0m ago / 99.4% Fidelity", corridor/half-life labels, ML insight paragraph)
  Why: the ring number is live but everything around it is fixed text.
  Done-when: "next window" is computed from the decay engine + config or the card is gone; sync pill reflects actual HC permission/sync state; corridor labels come from `PharmacokineticConfig`.

## Phase 3 — Health Connect, done right (P0/P1)

- [ ] **GSP-030 [P0|M] Collapse the duplicate `HealthRepository` contracts**
  Files: `data/.../HealthRepository.kt` (raw HC records) vs `data/.../health/HealthModels.kt` (pure models + `HealthDataResult`), `data/.../HealthRepositoryImpl.kt`, `data/.../di/HealthModule.kt` (empty comment file)
  Why: two contracts, one empty DI module, neither fully implemented. Pick the pure-model contract (it matches the privacy design) and delete the other; bind the implementation in Hilt.
  Done-when: one `HealthRepository`, implemented, injected, and used; no empty module files.

- [ ] **GSP-031 [P1|M] Move Health Connect access into the data layer**
  Files: `apps/mobile/features/healthsync/.../HealthSyncViewModel.kt`, `apps/mobile/features/settings/.../SettingsUiRoute.kt` (both import `androidx.health.connect.client` directly)
  Why: violates the plan's isolation rule and duplicates the permission flow in two places (they can disagree). Keep the standard permission-launcher call at the UI edge; move reads/state into `data/health`.
  Done-when: `androidx.health.connect.client` imports exist only under `data/` (plus the permission contract in UI); one shared permission-state flow feeds Home pill, HealthSync, and Settings.

- [ ] **GSP-032 [P0|S] Settle history/background permissions**
  Why: the manifest requests neither `READ_HEALTH_DATA_HISTORY` nor background read, so any >30-day or background-sync UI would be dead. Either request + implement the 30-day clamp (`isClampedTo30Days`) or explicitly scope v1 to 30-day foreground.
  Done-when: decision recorded in `READINESS.md`; code and UI match the decision; no unhandled `SecurityException` path.

- [ ] **GSP-033 [P0|M] Verify hydration/nutrition round-trip on device**
  Files: `data/.../HydrationRepositoryImpl.kt`, `data/.../NutritionRepositoryImpl.kt`, `HomeViewModel.kt` (`hydrationMl` disconnected from the repo)
  Why: write paths (`insertHydrationRecord`, `insertNutritionRecord`) and the Home water counter have never been shown working end to end.
  Done-when: log water/food in-app → readable back from Health Connect on a real device; Home hydration reflects the repo, not a local double.

- [ ] **GSP-034 [P1|S] Track the Health Connect alpha SDK**
  Why: `connect-client 1.2.0-alpha06` can shift API/behavior. File a recurring check (or TODO with owner + date) to move to stable when available and re-run GSP-092.
  Done-when: tracked task exists; `READINESS.md` notes the alpha risk as accepted.

## Phase 4 — AI advisory: ship or cut (P1)

- [ ] **GSP-040 [P1|M] Decide the AI story and make the UI honest**
  Files: `data/.../caffeine/CaffeineAdvisoryAiService.kt` (zero call sites), `data/.../di/DataModule.kt` (provides it to nobody), "AI Active" pills in Home/Settings
  Why: contract + deterministic fallback exist but nothing calls them; the UI claims AI is active. Either surface an advisory card (feature flag + explicit cloud-consent gate + offline fallback status, per plan §4.3) or delete the service and the pills.
  Done-when: advisory text on screen is produced by the wired service (AI or labeled deterministic fallback), or no AI claims remain in UI.

## Phase 5 — Safety copy + design system (P0/P1)

- [ ] **GSP-050 [P0|S] Scrub clinical/diagnostic claims**
  Files: `ShotsUiRoute.kt` ("Pharmacokinetic Bloodstream"), Insights route ("Sleep Arch. Score", "CYP1A2 … gene expression verified", physician-report export), any store text
  Why: the plan bans exactly this language; some of it also disappears with GSP-022, but verify every string.
  Done-when: full-string review done; only estimation language remains ("Estimated caffeine remaining", "Your configured daily limit"); no gene, diagnosis, serum, or bloodstream claims.

- [ ] **GSP-051 [P0|M] Disclaimer + privacy policy**
  Why: health-adjacent app with Health Connect access needs an in-app disclaimer and a hosted privacy policy URL (also required for the Data Safety form + HC declaration).
  Done-when: disclaimer shown on first run (or HealthSync entry); policy URL live and referenced from app + store listing.

- [ ] **GSP-052 [P1|S] Bundle the brand fonts or close the gap**
  Files: `apps/mobile/.../ui/theme/Type.kt` ("Replace with Space Grotesk…"), `res/font/` (missing)
  Why: spec requires Space Grotesk / Manrope / JetBrains Mono with `tnum`; code uses system fonts.
  Done-when: `res/font` ships the three families and `Type.kt` references them, or the decision for system fonts is recorded.

- [ ] **GSP-053 [P1|M] Large-text + large-screen pass**
  Why: plan requires 200% font scaling without clipping; `NavigationSuiteScaffold` should adapt to rail on tablets/foldables — unverified.
  Done-when: 200% scale smoke on Home/Schedule/Settings; tablet or foldable emulator shows rail layout; issues fixed.

## Phase 6 — Release engineering (P0)

- [ ] **GSP-060 [P0|M] Resolve the ~153 MB debug APK**
  Files: `apps/mobile/build.gradle.kts` (`assetPacks += :features:ai:model_pack`), last output `apps/mobile/build/outputs/apk/debug/mobile-debug.apk`
  Why: almost certainly the AI model asset pack; unacceptable for a caffeine tracker unless the AI story (GSP-040) needs it.
  Done-when: you can state what the megabytes are; model stripped, delivered on demand, or justified; release artifact size recorded in `READINESS.md`.

- [ ] **GSP-061 [P0|S] First signed release build + install + smoke**
  Why: no release output has ever been produced. Build signed release in Studio, install on a current phone, run the GSP-092 smoke script.
  Done-when: release artifact installs and passes smoke; version recorded.

- [ ] **GSP-062 [P0|S/M] Decide minify for release**
  Files: `apps/mobile/build.gradle.kts` (`isMinifyEnabled = false`), `proguard-rules.pro` (one keep rule), empty `consumer-rules.pro` files
  Why: shipping unminified is a defensible choice, but it must be deliberate; enabling R8 needs rules for Hilt/Nav3/Room/serialization + a tested release.
  Done-when: decision recorded; if enabled, release tested with R8 on and no missing-keep crashes.

- [ ] **GSP-063 [P0|S] Coherent versioning**
  Files: `apps/mobile/build.gradle.kts` (`1` / `"1.0"`), `apps/wear/build.gradle.kts` (`1` / `"0.0.1"`); shared `applicationId` (correct for companions)
  Why: Wear `0.0.1` is not a release version; codes must move in lockstep (distinct codes per track if required by Play) for companion shipping.
  Done-when: release `versionCode`/`versionName` set for both; lockstep policy noted.

- [ ] **GSP-064 [P0|S/M] `google-services.json`: adopt or delete**
  Files: `apps/mobile/google-services.json` (present), `apps/mobile/build.gradle.kts` (no Google Services plugin), zero Firebase usage
  Why: implies an integration that doesn't exist. Adopting Firebase means Crashlytics at minimum (see GSP-093).
  Done-when: Firebase wired and initializing, or the file is deleted.

- [ ] **GSP-065 [P0|S] Align Wear `minSdk`**
  Files: `apps/wear/build.gradle.kts` (`minSdk = 35`) vs catalog `34`
  Why: one-line inconsistency that silently drops Wear OS 4 devices.
  Done-when: Wear uses the catalog value or 35 is recorded as deliberate.

## Phase 7 — Store + compliance (P0)

- [ ] **GSP-070 [P0|M] Play Console Health Connect declaration + approval**
  Why: HC permissions are gated by declaration review, not just code. Requires the privacy policy (GSP-051), justification text, and often a demo video. Start early — elapsed time dominates.
  Done-when: declaration approved for every `android.permission.health.*` permission in the manifests.

- [ ] **GSP-071 [P0|M] Data Safety form**
  Why: required for release; must match reality (HC data read/written, Room-local data, any Firebase/AI networking after GSP-040/064).
  Done-when: form answers drafted, reviewed against actual data flows, and filed.

- [ ] **GSP-072 [P0|M] Store listing content**
  Files: `Docs/PlayStore/` (graphics/icons exist; no text)
  Why: title, short/full description, screenshots, feature graphic, category, contact email still needed; copy must respect GSP-050 (no clinical claims).
  Done-when: listing text + screenshots prepared and reviewed; assets in `Docs/PlayStore/`.

- [ ] **GSP-073 [P0|S] Play policy sweep (target API, 16 KB pages)**
  Why: with `targetSdk 37` / AGP 9.x you are likely fine, but confirm the 16 KB page-alignment bundle flag and current target-API requirements before upload.
  Done-when: checked against current Play requirements; any required flags set; noted in `READINESS.md`.

## Phase 8 — Wear to v1 parity (P1)

- [ ] **GSP-080 [P1|S] Clean up Wear package/directory mismatch**
  Files: `apps/wear/features/input/.../AddShotViewModel.kt` declares `package ...wear.shots.ui`, `HydrationViewModel.kt` declares `...wear.hydration.ui` — both live under `input/`
  Why: compiles, but guarantees the next reader (or refactor) breaks it.
  Done-when: packages match directories (move files or fix declarations).

- [ ] **GSP-081 [P1|M] Wear ViewModel tests**
  Files: `apps/wear/features/{home,input}/...` (zero tests today)
  Why: logging + hydration/nutrition event handling is exactly the logic that breaks silently.
  Done-when: unit tests for wear home/input ViewModels pass in CI/Studio runs.

- [ ] **GSP-082 [P1|S-or-L] Tiles / complications: decide**
  Why: Horologist + tiles artifacts are in the catalog but unused. A caffeine ring tile is a natural v1.1 — but decide explicitly.
  Done-when: decision recorded; if yes, scoped as follow-up work, not blocking v1.

## Phase 9 — Quality hardening (P1)

- [ ] **GSP-090 [P1|M] Expand decay-engine tests to the plan's Phase 6 list**
  Files: `data/src/test/.../DeterministicCaffeineDecayEngineTest.kt` (today: 0/5/10 h + superposition only)
  Why: the money math deserves the full matrix: 2.5 h, >10 half-lives cutoff, multi-dose superposition edge cases, `estimatedSleepReadyInstant`, DST spring-forward/fall-back (`America/Los_Angeles`), timezone shift (UTC → `Asia/Tokyo`), planned-intake filtering, `negligibleCutoffMg` behavior.
  Done-when: all cases above covered and passing.

- [ ] **GSP-091 [P1|M] Repository + fallback + permission-denied tests**
  Why: zero coverage for `ShotRepository`, advisory fallback (`DisabledByUser`, offline/exception → `FallbackDeterministic`), sanitized-payload purity (no `data/health` references), HC `SdkUnavailable`/`PermissionDenied`, 30-day clamp flag.
  Done-when: tests exist and pass for each; payload-purity check guards the privacy wall.

- [ ] **GSP-092 [P1|M] Instrumented smoke test**
  Why: no `androidTest/` anywhere. Minimum script: launch → log a shot → ring updates → shot persists across restart → HC permission flow (grant + deny) → theme toggle survives restart (after GSP-011).
  Done-when: smoke runs green on a current-phone emulator image.

- [ ] **GSP-093 [P1|M] Crash reporting (+ minimal analytics)**
  Why: flying blind in production is how P0s hide. Needs GSP-064 if Firebase is the answer.
  Done-when: crashes symbolicated and visible; release wired to report; no PII/health data in events.

- [ ] **GSP-094 [P1|S] Performance sanity**
  Why: `evaluateSnapshot` builds ~49 timeline points per evaluation; fine in theory, unverified in practice. Also confirm no blur shaders on scrolling lists (per plan) and cold-start time on a mid device.
  Done-when: measured and noted; no jank on Home/Schedule scroll; optional baseline profile recorded as follow-up.

- [ ] **GSP-095 [P1|M] Accessibility pass**
  Why: 48 dp targets, content descriptions on icon buttons, TalkBack traversal of ring values and sliders — none verified.
  Done-when: pass completed on Home/Schedule/Settings; issues fixed.

## Phase 10 — Docs + sign-off (P2)

- [ ] **GSP-100 [P2|S] Reconcile plan docs with shipped scope**
  Files: `Docs/Dev/IMPLEMENTATION_PLAN.md`, `Docs/AGENT_BUILD_SPEC.md`, `Docs/Dev/REVIEW_FEEDBACK_LOG.md`
  Why: the plans describe a telemetry-timeline Schedule, `CaffeineRemainingRing`, `SparklineWaveform`, AI advisory card — several were never built. Either build them (new items) or correct the docs so the next agent doesn't "finish" phantom scope.
  Done-when: docs describe the shipped app; unbuilt scope is explicitly cut or re-planned.

- [ ] **GSP-101 [P2|S] Phase-gate the readiness doc + final sign-off**
  Files: `Docs/READINESS.md`, this file
  Why: readiness rots. After each phase, update the status table and re-date it; at the end, all "Definition of production ready" boxes are checked with evidence (build IDs, test runs, approval screenshots).
  Done-when: `READINESS.md` verdict flips to ready with dated evidence links.

---

## Suggested order of attack

1. Phase 0 (green board) → 2. GSP-010–013 (state) + GSP-020–026 (honest UI) → 3. GSP-030–033 (HC core) → 4. GSP-050/051 (copy+safety) + GSP-060–065 (release eng) → 5. GSP-070–073 (store; start GSP-070 early, it waits on Google) → 6. Phases 4, 8, 9, 10 interleaved.