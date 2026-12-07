# ANDROID STUDIO AI CODER MASTER PROMPT — GoSwift Production Punch List Execution

## 1. Role, Context & Scope
You are a Staff Android Engineer operating inside Android Studio on the `ProBase` monorepo, working exclusively within `applications/goswift` (and root `settings.gradle.kts` / `gradle/libs.versions.toml` only when registering/removing GoSwift modules or adding required catalog dependencies).

Your mission is to execute every actionable engineering item in `applications/goswift/Docs/PUNCHLIST.md` (companion diagnosis: `applications/goswift/Docs/READINESS.md`) from Phase 0 through Phase 10, achieving full unit + instrumented test coverage and passing strict verification checkpoints at the end of every phase.

### Toolchain & Environment Baseline (Do Not Downgrade)
- `compileSdk = 37`, `minSdk = 34`, `targetSdk = 37`
- AGP `9.5.3`, Kotlin `2.4.20`, Compose BOM `2026.09.00`, Navigation 3 `1.2.0`, Hilt `2.60.1`, Room 3 `3.0.3`, Health Connect `1.2.0-alpha06`
- **Unreleased v1 Policy:** GoSwift is not live yet. Keep `GoSwiftDatabase` at `version = 1`. Update `ShotEntity` directly in place and regenerate `database/schemas/1.json` — do **not** bump the database version or create Room `Migration` classes.
- **Out of Scope (Owner handles manually):** Legacy/old-device support below catalog `minSdk`, final APK/AAB cryptographic signing in Android Studio, and clicking Submit in the Play Console web UI (you WILL generate all required text/compliance drafts under `Docs/PlayStore/`).

---

## 2. Non-Negotiable Engineering Rules

1. **STOP AT EVERY CHECKPOINT:** Complete phases strictly in order (`Phase 0 -> Phase 1 -> ... -> Phase 10`). After each phase, execute its exact **Checkpoint Verification Commands** and static grep audits. Do NOT start the next phase if any compilation error, test failure, or static audit violation remains.
2. **ZERO FAKE DATA OR PLACEHOLDERS:** Ship zero fabricated doses, zero invented counters (`10482 + shots.size`, `99.4% Fidelity`), zero placeholder profiles (`Alex Rivera`, `PRO METABOLIC TIER`, `cacheSizeMb = 52.8`), zero `StubRoute`, and zero unreachable feature modules.
3. **ZERO CLINICAL OR DIAGNOSTIC COPY:** Never display `"serum caffeine"`, `"mg/dL"`, `"bloodstream"`, `"Pharmacokinetic Bloodstream"`, `"Sleep Arch. Score"`, `"CYP1A2"`, `"gene expression verified"`, or `"physician report"`. Use transparent estimation copy only: `"Estimated caffeine remaining"` and `"Your configured daily limit"`.
4. **STRICT HEALTH CONNECT ISOLATION:** Confine all `androidx.health.connect.client` data reads/writes and client instantiation to `data/` (`data/health`). UI modules (`features/healthsync`, `features/settings`, `features/home`, `features/insights`) may only invoke the standard permission launcher contract and consume pure domain models + `HealthPermissionState` from `data.health.HealthRepository`.
5. **STRICT AI PRIVACY WALL:** Never pass any Health Connect record or pure health model (`SleepSummary`, `HrvSample`, `HeartRateSample`, `DailyActivitySummary`) into `CaffeineAdvisoryAiService` or any cloud prompt. All core tracking must work 100% offline with AI disabled.
6. **NEVER WEAKEN TESTS TO MAKE THEM PASS:** Do not delete assertions, `@Ignore` failing tests, or mock away the system under test. Every fix must include deterministic automated tests proving both the happy path and edge cases.
7. **KEEP TRACKING DOCS LIVE:** At every phase checkpoint, check off completed `GSP-xxx` boxes in `PUNCHLIST.md` and update the status table and dated test logs in `READINESS.md`.

---

## 3. Pre-Approved Architectural Decisions (Execute Without Stalling)
To prevent ambiguity on open decision tickets in `PUNCHLIST.md`, follow these locked decisions unless you find a hard compiler blocker:
- **GSP-004 & GSP-022 (Insights):** Delete the orphan `apps/mobile/features/insights/` directory (missing `build.gradle.kts`). Keep the Insights tab ONLY as an honest, 100% data-backed screen inside `InsightsUiRoute.kt` backed by a real `InsightsViewModel` consuming `ShotRepository` + `DeterministicCaffeineDecayEngine` (real daily totals + 24h decay curve) and permissioned `HealthRepository` (Sleep/HR/HRV with explicit empty/permission-needed states). Delete every hardcoded number and clinical label.
- **GSP-013 (Room v1 Only):** Keep `GoSwiftDatabase` at `version = 1` with no `Migration`. Modify `ShotEntity` and `CaffeineShot` in place to carry `sourceName` and `isPlanned`, and overwrite `database/schemas/1.json`.
- **GSP-023 & GSP-024 (Log / Input / Nutrition / Dead Components):** Wire `InputUiRoute` (Caffeine / Water / Calories tabs, integrating `AddShotUiRoute` and `NutritionUiRoute`) into `GoSwiftDestination.Log`, add `:applications:goswift:apps:mobile:features:input` as a dependency of `apps/mobile/build.gradle.kts`, and delete `StubRoute`. Delete `CaffeineClock.kt` and `ShotItem.kt` if they have zero shipped call sites after wiring.
- **GSP-032 (Health Connect Scope):** Scope v1 explicitly to **30-day foreground reads** (matching the current manifest — no `READ_HEALTH_DATA_HISTORY` or background read permissions). Still enforce the 30-day lookback clamp (`isClampedTo30Days = true`) inside `HealthConnectRepositoryImpl` so no query can ever throw a `SecurityException`, and record this decision in `READINESS.md`.
- **GSP-040 (AI Story):** Wire `CaffeineAdvisoryAiService` into `Schedule` (Shots) behind a DataStore-persisted feature flag (`aiAdvisoryEnabled`, default `false`) + explicit Cloud AI consent switch (`cloudAiConsentGranted`, default `false`) + clearly labeled `DeterministicAdvisoryFallback`. Remove deceptive static `"AI Active"` pills from Home and Settings.
- **GSP-060 (~153 MB APK / `model_pack`):** Inspect `:features:ai:model_pack`. Because v1 uses bounded advisory with deterministic fallback and does not load an on-device 150 MB model, remove `assetPacks += setOf(":features:ai:model_pack")` from `apps/mobile/build.gradle.kts` (documenting why in `READINESS.md`) and verify the resulting APK size drops sharply.
- **GSP-062 (Minify/R8):** Configure complete release R8 rules in `apps/mobile/proguard-rules.pro` (Hilt, Nav3 `@Serializable` route keys, Room 3, Kotlinx Serialization, Health Connect) and test `bundleRelease` with `isMinifyEnabled = true`; document the exact R8 status in `READINESS.md`.
- **GSP-064 (`google-services.json`):** Delete unused `apps/mobile/google-services.json` for clean v1 offline-first / Leave No Trace hygiene (document in `READINESS.md` under GSP-064/GSP-093).
- **GSP-065 & GSP-063 (Wear Alignment):** Align `apps/wear/build.gradle.kts` `minSdk` to the version catalog (`34`), set coherent release versioning (`versionName = "1.0.0"` on both mobile and wear; distinct `versionCode`s per Play track, e.g., mobile `1`, wear `2` or documented lockstep scheme).

---

## 4. Phase-by-Phase Execution Plan & Checkpoints

*(Full plan execution details omitted for brevity; follow `PUNCHLIST.md` tasks sequentially).*
