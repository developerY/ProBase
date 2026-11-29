# GoSwift Release Readiness

- **Date:** 2026-11-29
- **Scope:** `applications/goswift` (mobile + wear, data, database, model, features)
- **Out of scope per owner:** old-device support (latest phones only, latest libs) and APK signing (done in Android Studio, works).
- **Method:** static inspection of all non-`build/` sources, Gradle configs, manifests, prior Studio build outputs (`build/outputs`, `build/test-results`) still present in the checkout. A fresh CLI build/test run was attempted but the sandbox blocks the Gradle daemon (socket/lock denied), so "last known" results below come from the checked-in Studio outputs dated Oct 23–24, 2026, not from a fresh run.

## Verdict: not ready for production, usable as an internal debug build

| Area | Status | Comment |
|---|---|---|
| Mobile debug build | Pass (last known) | `mobile-debug.apk` built Oct 24; ~153 MB, investigate size |
| Wear debug build | Pass (last known) | `wear-debug.apk` present |
| Release build (signed, minified) | Not attempted | No release APK/AAB in outputs; `isMinifyEnabled = false` |
| Unit tests | Failing | 1 stale failure (healthsync) + home tests don't compile |
| Core caffeine math | Ready | Deterministic engine matches spec, tested |
| Persistence (shots) | Partial | Room works for Schedule; Home ring is in-memory only |
| Settings persistence | Missing | All settings reset on process death |
| Health Connect | Functional with gaps | Real reads work; architecture diverges from plan; alpha SDK |
| AI advisory | Not wired | Contract + fallback exist, zero call sites, no UI |
| Insights destination | Mock | 100% hardcoded numbers |
| Nutrition / Input / Log destinations | Dead or stub | Implemented UI unreachable, or stub route |
| Design system | Partial | Colors right; brand fonts not bundled |
| Demo/placeholder data in UI | Present | Must remove or debug-gate before any external release |
| Store readiness | Not started | v1 versioning, Data Safety form, Health-permissions declaration missing |

## 1. Build and configuration

### 1.1 SDK and toolchain (aligned with "latest only")

From `gradle/libs.versions.toml`: `compileSdk = 37`, `minSdk = 34`, `targetSdk = 37`, AGP `9.5.3`, Kotlin `2.4.20`, Compose BOM `2026.09.00`, Navigation3 `1.2.0`, Hilt `2.60.1`, Room3 `3.0.3`. This matches the stated strategy.

Two exceptions:

- **Wear hardcodes `minSdk = 35`** (`apps/wear/build.gradle.kts`) while the catalog says 34. Either align Wear to the catalog or record 35 as deliberate (it excludes Wear OS 4 / API 34 devices).
- **Health Connect client is `1.2.0-alpha06`** — latest, but alpha. Acceptable for latest-only, but track it; HC API/behavior can shift under you.

### 1.2 Module wiring issues

- `apps/mobile/features/insights/` **has source but no `build.gradle.kts`** and is not in `settings.gradle.kts`. It is dead code; the Insights tab renders a separate static copy at `apps/mobile/.../ui/routes/InsightsUiRoute.kt`. Delete one.
- `apps/mobile/features/input/` (Caffeine/Water/Calories tab screen, `InputUiRoute`) **is registered in settings but not a dependency of the app** and is referenced nowhere. Same for `NutritionUiRoute` (module is a dependency, route is unreachable). Either wire them into `goSwiftNavEntryProvider.kt` or remove them.
- `GoSwiftDestination.Log` renders `StubRoute("Log")`. Remove the destination or implement it.
- Mobile app declares `assetPacks += setOf(":features:ai:model_pack")`. The last debug APK is **~153 MB** — almost certainly this asset pack. Confirm what ships inside it before any store upload; a caffeine tracker should not need a 150 MB download.
- `google-services.json` is present in `apps/mobile/` but the **Google Services plugin is not applied** and nothing in goswift uses Firebase. Either wire Crashlytics/Analytics or delete the file (it currently implies an integration that doesn't exist).
- Release block sets `isMinifyEnabled = false` and there is **no release output anywhere** (`find … -name "*release*.apk"` returns nothing). Even if you ship unminified, do one Studio signed-release build before calling this ready — R8-off release still changes behavior (debuggable, logging, `BuildConfig`).

### 1.3 Versioning

- Mobile: `versionCode = 1`, `versionName = "1.0"`. Wear: `versionCode = 1`, `versionName = "0.0.1"`.
- Both apps share `applicationId = "com.zoewave.probase.goswift"`, which is the standard phone+wear companion pattern — fine, just keep `versionCode` in lockstep when shipping both.

## 2. Feature-by-feature (mobile)

### Home ("Live Fuel") — works, but state evaporates

- `HomeUiRoute` + `HomeViewModel` render a live caffeine ring driven by `DeterministicCaffeineDecayEngine`. Good.
- **Records live in a `private val records` list in the ViewModel.** Process death wipes them, and shots logged on the Schedule screen (Room-backed) never reach the ring. There are currently **two independent sources of truth** for intake. The ring must read `ShotRepository` (mapped to `CaffeineIntakeRecord`) instead.
- Most surrounding content is static: "Next Window: in 38m", corridor/half-life labels, ML insight copy, "Metabolic Sync … 0m ago / 99.4% Fidelity". The ring number is real; nearly everything around it is not.
- Hydration counter is in-memory (`hydrationMl` in `HomeUiState`, capped at 3000) and disconnected from `HydrationRepository`/Health Connect.

### Schedule (Shots) — best module, still ships fake data

- `ShotsViewModel` is Room-backed (`ShotRepository` → `ShotDao` → `GoSwiftDatabase`), with real log/delete. Schema export exists under `database/schemas/`. Good.
- **Empty state fabricates three doses** (IDs 68/67/66 with fixed times) instead of showing an empty list. A new user sees someone else's day.
- `totalDoses = 10482 + shots.size` and `fidelityPercent` are invented; dose descriptions/tags ("HRV +4%", "Cleared In-System") are assigned by mg threshold, not measured. Either compute from real data or drop.
- The plan's schedule (telemetry timeline pager, planned intakes, AI advisory card) was not built; Schedule is a dose log. Fine as scope, but update the plan doc so it stops describing a different screen.

### Insights — static mock, do not ship as-is

- `apps/mobile/.../ui/routes/InsightsUiRoute.kt` is hardcoded end to end: "Zero-Crash Streak 18d", "Sleep Arch. Score 91%", "Avg Daily Dose 72 mg", weekly bars, "CYP1A2 Fast", "Fast CYP1A2 gene expression verified", export button shows a Toast.
- The "gene expression verified" and sleep-architecture claims are the exact kind of clinical/diagnostic language the plan forbids (see §5). Until Insights is real, remove the tab or replace it with an honest empty state.

### HealthSync — real Health Connect reads, bypasses the data layer

- `HealthSyncViewModel` talks to `HealthConnectClient` directly (SDK status, granted perms, sleep/HR/HRV/steps/calories reads) and `SettingsUiRoute` duplicates the permission flow. It works, but it violates the plan's "HC imports confined to `data/health`" rule and leaves the designed `data.health.HealthRepository` contract (permission state, 30-day clamping, `HealthDataResult`) **implemented by nobody**. There are now two `HealthRepository` interfaces (`data.HealthRepository` returning raw HC records, `data.health.HealthRepository` returning pure models); `di/HealthModule.kt` is an empty comment. Pick one contract and delete the other.
- Manifest side is correct: `READ_STEPS/SLEEP/HEART_RATE/HRV/NUTRITION/HYDRATION`, `WRITE_NUTRITION/HYDRATION`, HealthData package query, rationale + `VIEW_PERMISSION_USAGE` intents. No history/background permissions requested, so the 30-day clamp path is currently moot — but so is any >30-day view.
- Note the **Play Console Health Connect declaration + Data Safety form** are still ahead of you (see §6).

### Settings — functional UI, nothing persists

- Theme (System/Light/Dark), microdose quantum, caffeine ceiling slider, curfew/AI/HRV/haptic toggles all render and update state — but state lives in `SettingsViewModel`'s `MutableStateFlow` and `ThemeRepositoryImpl` is itself an in-memory `MutableStateFlow`. **Every setting resets on restart.** Persist theme + PK config (`dailyLimitMg`, half-life, sleep threshold) in DataStore; that is also what the plan specifies.
- Profile header is hardcoded ("Alex Rivera, MD-PhD Candidate", "PRO METABOLIC TIER", "99.4% Adherence", cache "52.8 MB"). Export/calibrate buttons show Toasts. `generateDebugData()` writes random shots into the real repository — keep it debug-only.

### Nutrition — implemented, unreachable

- `NutritionUiRoute`/`NutritionViewModel` + `NutritionRepositoryImpl` (HC-backed) exist and its 2 unit tests pass, but no nav entry references the route. Wire it (or the Input tab host) or cut it.

## 3. Wear

- App + `wear:features:home` + `wear:features:input` are wired; nav provider routes Home/Log with a Home fallback; last debug APK built. Manifest declares watch feature, wake lock, HC read/write hydration/nutrition, sleep/exercise reads, rationale intents. Reasonable shape for a companion.
- Gaps: `minSdk = 35` vs mobile 34 (§1.1); `versionName = "0.0.1"`; **zero tests**; no tiles/complications despite Horologist + tiles deps in the catalog (fine if out of scope — say so).

## 4. Data layer and determinism

- `DeterministicCaffeineDecayEngine` implements the spec exactly (superposition, half-life cutoff at 10 half-lives, closed-form clearance projection, UTC instants, zone-aware daily totals). Keep it.
- `CaffeineAdvisoryAiService` + `SanitizedCaffeineTrendPayload` (caffeine-only, no health models — privacy wall holds) + `DeterministicAdvisoryFallback` exist and are DI-provided — but have **zero call sites**. No screen, toggle, or consent gate references them. Either surface the advisory card in Schedule/Insights or remove the code; an "AI Active" pill in Home/Settings that connects to nothing will read as deceptive in review.
- `ShotEntity`/`ShotDao`/mappers are minimal and correct (id, mg, epoch millis). If planned intakes or dose metadata (source name) matter, the entity needs columns — `CaffeineShot` currently drops `sourceName`, so Home-mapped records would all read "Quick Log"-style defaults.

## 5. Safety and copy

The plan bans clinical claims ("serum caffeine", "blood concentration"). Current status:

- Home hero correctly says "ESTIMATED CAFFEINE REMAINING". Good.
- Violations present: Shots screen "Pharmacokinetic Bloodstream / Remaining in bloodstream"; Insights "Sleep Arch. Score", "CYP1A2 … gene expression verified", "physician report" export framing. Reword to estimation language or remove before any external build.

## 6. Tests

Last Studio run (Oct 2026), from `build/test-results`:

| Module | Tests | Result |
|---|---|---|
| `data` (`DeterministicCaffeineDecayEngineTest`) | 2 | Pass |
| `nutrition` | 2 | Pass |
| `shots` | 1 | Pass |
| `healthsync` | 3 | **1 failure** — `requiredPermissions does not include StepsRecord` asserts steps are absent, but the ViewModel includes them (and the manifest + activity summary need them). The test is stale, not the code. Update the assertion. |
| `home` | — | **Does not compile** — `HomeViewModelTest` constructs `HomeViewModel(repository, healthRepository)` and expects `HomeUiState.Loading`; the ViewModel now takes only `CaffeineDecayEngine` and the state is a data class. This breaks the home test task outright. |

No `androidTest/` anywhere, no tests for wear, database/DAO, repositories, advisory fallback, DST/timezone math, or permission-denied paths. The plan's Phase 6 list (decay at 0/2.5/5/10h, DST transitions, 30-day clamp, sanitized-payload check) is mostly unimplemented — the current decay test only covers 0/5/10h + superposition.

## 7. Design system

- Dark palette in `Color.kt`/`GoSwiftTheme.kt` matches the "Warm Biometric Telemetry" spec; edge-to-edge + `NavigationSuiteScaffold` + Nav3 entry decorators are wired correctly in `GoSwiftMainScreen`.
- **Brand fonts are not bundled.** `Type.kt` uses `FontFamily.SansSerif`/`Monospace` with "replace with Space Grotesk/Manrope/JetBrains Mono" comments, and `tnum` is applied. Ship the `res/font` files or accept system fonts deliberately.
- No baseline profile, no screenshot tests, no 200%-font-scale pass (the plan requires the last one).

## 8. Punch list

### Must fix before any external release

1. **Fix the two broken tests**: rewrite `HomeViewModelTest` against the current ViewModel; fix the stale steps assertion in `HealthSyncViewModelTest`.
2. **Unify intake state**: Home ring reads Room via `ShotRepository`; remove the ViewModel-local record list. Decide where logging lives (Home quick-log and Schedule both write the repo).
3. **Remove or debug-gate every fabricated number**: shots empty-state doses, `10482 +` counter, Insights screen, "Alex Rivera" profile, fidelity/adherence pills, static recommendation copy.
4. **Resolve dead destinations**: wire or delete Nutrition, Input tab host, Log stub, and the orphan `insights/` source dir (no build file).
5. **Persist settings**: theme + daily limit + half-life + sleep threshold in DataStore, not `MutableStateFlow`.
6. **Scrub clinical copy**: "bloodstream", "gene expression verified", "Sleep Arch. Score", physician-report framing → estimation language.
7. **Decide the AI story**: wire the advisory card with consent UI, or remove the service and the "AI Active" pills.
8. **Health Connect store paperwork**: Play Console Health permissions declaration, Data Safety answers, promo/privacy-policy text. HC access is gated by declaration approval, not just code.
9. **One signed release build in Studio** (even unminified) + fresh full unit-test run; record results here.
10. **APK size**: confirm `model_pack` contents justify ~153 MB; strip or deliver on demand if not.

### Should fix soon after

- Align Wear `minSdk` with the catalog (or document 35); lockstep `versionCode`; bump Wear `versionName` out of `0.0.1`.
- Collapse the duplicate `HealthRepository` contracts; implement or delete `data.health` + `HealthModule`.
- Expand decay-engine tests (2.5h, >10 half-lives, DST, timezone shift) and add advisory-fallback + repo tests.
- Bundle brand fonts or close the gap explicitly.
- Delete `google-services.json` or adopt Firebase (Crashlytics at minimum).
- Add at least one `androidTest` smoke pass (launch, log a shot, ring updates).

### Nice to have

- R8/minify evaluation for release, baseline profile, screenshot tests, tiles/complications decision for Wear, release notes + store listing text under `Docs/PlayStore/`.

## Appendix: module inventory

| Module | Purpose | State |
|---|---|---|
| `apps/mobile` | Phone app, nav, theme | Builds (debug); nav has stub + unreachable destinations |
| `apps/mobile/features/home` | Dashboard + ring | Live ring, in-memory data, tests broken |
| `apps/mobile/features/shots` | Dose log (Schedule tab) | Room-backed, ships demo fallback data |
| `apps/mobile/features/settings` | Settings | Full UI, nothing persists |
| `apps/mobile/features/nutrition` | Nutrition UI | Implemented + tested, unreachable |
| `apps/mobile/features/input` | Caffeine/Water/Calories tabs | Implemented, unwired to app |
| `apps/mobile/features/healthsync` | HC dashboard | Real reads, 1 stale test |
| `apps/mobile/features/insights/` | — | Orphan dir, no build file, dead |
| `apps/wear` + `wear:features/{home,input}` | Wear companion | Builds (debug), no tests |
| `data` | Repos, decay engine, advisory | Engine solid; advisory unused; dual health contracts |
| `database` | Room DB + DAO | Minimal, correct, schema exported |
| `model` | `CaffeineShot` | Minimal; drops source metadata |
| `features/main` | `GoSwiftDestination` keys | Fine |
| `Docs/PlayStore/Graphics` | Icons | Present; no listing text |
