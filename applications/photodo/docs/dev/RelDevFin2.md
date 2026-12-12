# STRICT ENGINEERING RUNBOOK: PhotoDo Alpha Round 2 + Full E2E Gate

You are executing **Round 2** of the PhotoDo alpha punch list (`applications/photodo`).
Round 1 ended at **65 PASS / 0 FAIL** with **22 passing unit tests across 11 suites**.
You MUST end Round 2 at **0 FAIL** with **strictly MORE than 22 unit tests** (target: **>= 34 tests**, 0 failures, 0 skipped).

---

## 0. NON-NEGOTIABLE GUARDRAILS (VIOLATION = IMMEDIATE REJECTION)

1. **ONE TASK AT A TIME.** Complete Task `R2-N` (Read → Edit → Compile → Test → Print Checkpoint Proof) before touching files for Task `R2-(N+1)`.
2. **HARD SCOPE FENCE:**
   - **ALLOWED:** Application source/test/resource files under `applications/photodo/**` (and ONLY a new sign-off file `applications/photodo/docs/dev/AlphaSignOffRound2.md`).
   - **STRICTLY FORBIDDEN (DO NOT MODIFY):**
     - `applications/photodo/docs/dev/AlphaPunchList.md` or `RelDev.md`
     - Any `build.gradle.kts`, `settings.gradle.kts`, `gradle/**`, `build-logic/**`
     - Any shared module: `:core/*`, `:features/*`, `core/**`, `features/**`
     - Room migrations/schemas, backup XMLs, `google-services.json`, `lint-baseline.xml`
     - Sibling apps (`ashbike`, `kocolor`, `seaweed`, `goswift`, `gotmind`).
     - `scripts/test_photodo_e2e.sh` (do NOT modify unless a check breaks genuinely—if you think it needs an edit, STOP and explain why first).
3. **ZERO TEST CHEATING:**
   - NEVER delete, comment out, `@Ignore`, or weaken any existing test.
   - Total executed JUnit tests MUST increase from `22` to `>= 34` with `0 failures, 0 errors, 0 skipped`.
4. **ZERO DEBUG LEFTOVERS:**
   - NEVER leave `Log.d`, `println`, `TODO`, or `FIXME` in `applications/photodo/**/src/main/**/*.kt`.
5. **PROOF OR IT DID NOT HAPPEN:**
   - Every checkpoint MUST print exact `git diff --stat`, exact commands run, and verbatim pass/fail lines.
   - NEVER summarize E2E results as "runs gracefully"—paste verbatim terminal output.
6. **STOP-ON-FAILURE RULE:** Max 3 focused attempts per compile/test failure. If still failing, STOP and show the raw error log.

---

## PHASE 0 — BASELINE CHECK (NO EDITS ALLOWED)

1. Run and paste verbatim output:
   ```bash
   git status --porcelain
   git rev-parse --abbrev-ref HEAD && git rev-parse --short HEAD
   ```
2. Locate and verify exact paths for every target file:
   - `PhotoDoDatePicker.kt`, `TaskDetailScreen.kt`, `AddProjectBottomSheet.kt`, `TaskDetailViewModel.kt`
   - `PhotoDoMainScreen.kt`, `PhotoDoMainViewModel.kt`
   - `TasksViewModel.kt`, `SavePhotoViewModel.kt`, `SettingsViewModel.kt`
   - `DataLayerUtils.kt`, `PhotoDoFinancialContextProvider.kt`
   - `apps/mobile/src/main/AndroidManifest.xml`
3. Confirm no existing references to calendar/timebudgeting routes (`R2-12`):
   ```bash
   rg -n "features\.calendar|features\.timebudgeting|TimeLog|TimeTracking" applications/photodo/apps/ --glob '!**/build/**'
   ```

**CHECKPOINT 0:** Paste resolved file paths and confirm whether `calendar`/`timebudgeting` have 0 UI nav entry points.

---

## PHASE 1 — P0 FIXES

### Task R2-1: Fix UTC due-date shift across all date formatters
- **Read first:** `PhotoDoDatePicker.kt`, `TaskDetailScreen.kt`, `AddProjectBottomSheet.kt`, plus search all due-date display sites:
  ```bash
  rg -n "SimpleDateFormat|dueDate|selectedDateMillis" applications/photodo/ --glob '!**/build/**' --glob '*.kt'
  ```
- **Exact requirements:**
  1. Keep stored due-date values as **UTC midnight millis** (do NOT convert to local midnight on save).
  2. Create ONE shared date-formatting helper using `java.time` (`Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()` + `DateTimeFormatter`). Do NOT use `SimpleDateFormat`.
  3. Replace every due-date formatter across `PhotoDoDatePicker.kt`, `TaskDetailScreen.kt`, `AddProjectBottomSheet.kt`, and any `Home`/`TasksList` card that displays due dates.
- **Verify:**
  ```bash
  rg -n "SimpleDateFormat" applications/photodo/ --glob '!**/build/**' --glob '*.kt'
  ./gradlew :applications:photodo:apps:mobile:features:tasks:compileDebugKotlin :applications:photodo:apps:mobile:features:home:compileDebugKotlin
  ```
- **CHECKPOINT R2-1:** Confirm 0 `SimpleDateFormat` calls remain for due dates, show helper path + all updated call sites, confirm Gradle PASSED.

---

### Task R2-2: Document alpha reminder posture in `AndroidManifest.xml`
- **Read first:** `applications/photodo/apps/mobile/src/main/AndroidManifest.xml`.
- **Exact requirements:**
  1. Keep `<receiver android:name="com.zoewave.probase.core.data.repository.alarm.AlarmReceiver" tools:node="remove" />` AND retain `POST_NOTIFICATIONS` (do NOT strip `POST_NOTIFICATIONS`—it breaks `:apps:mobile:lintRelease` due to `:core:data`).
  2. Do NOT build a new alarm scheduler, notification channel, or `SCHEDULE_EXACT_ALARM`.
  3. Add a clear XML comment directly above the `POST_NOTIFICATIONS` and `AlarmReceiver` lines explaining that `AlarmReceiver` is disabled for alpha and `POST_NOTIFICATIONS` is retained solely for transitive `:core:data` Lint compliance until Shared R2-1 decouples alarms.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:processReleaseMainManifest :applications:photodo:apps:mobile:lintRelease
  ```
- **CHECKPOINT R2-2:** Paste the exact manifest comment diff and confirm `lintRelease` PASSED with 0 errors.

---

### Task R2-3: Fix quick-expense validation, blank rows, and negative spend parity
- **Read first:** `TaskDetailScreen.kt` (`QuickExpenseBar` + full expense dialog) and `TaskDetailViewModel.kt` (`OnAddExpenseClicked` + delete expense path).
- **Exact requirements:**
  1. Enforce validation inside `TaskDetailViewModel`:
     - Full Add Expense dialog path: reject `amount <= 0.0` (or `!amount.isFinite()`) or `description.isBlank()`.
     - Quick Expense bar path: pass a localized default description from string resources (never `""`).
     - Quick minus ledger parity:
       - If `currentSpend <= 0.0` and `delta < 0.0`: ignore (no-op, insert no row).
       - If `currentSpend > 0.0` and `currentSpend + delta < 0.0`: clamp the **recorded expense amount** to `-currentSpend` so `sum(expenses)` always equals `project.currentSpend` (`0.0`).
  2. Never save an expense row with a blank description.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:features:tasks:testDebugUnitTest
  ```
- **CHECKPOINT R2-3:** Show the ViewModel validation diff and confirm existing `TaskDetailViewModelTest` still passes.

---

### Task R2-4: Hide bottom bar on full-screen destinations
- **Read first:** `PhotoDoMainScreen.kt` and all route definitions (`PhotoDoRoute` / `NavKey`).
- **Exact requirements:**
  1. Render `Scaffold.bottomBar` ONLY when the current destination is a top-level tab root (`Home`, root `TasksList`, `Settings`).
  2. Ensure Camera, SmartCapture, SavePhoto, TaskDetail, and SmartAdvice render with NO bottom bar.
  3. Verify active tab selection still highlights the right tab on top-level screens.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT R2-4:** List the exact destinations that show vs. hide `bottomBar`, paste `git diff --stat`, confirm Gradle PASSED.

---

### Task R2-5 (includes R2-13): Persist backstack in `SavedStateHandle` + tab-root deduplication
- **Read first:** `PhotoDoMainViewModel.kt`, route definitions (`@Serializable` annotations), and `applications/photodo/apps/mobile/proguard-rules.pro`.
- **Exact requirements:**
  1. Inject `SavedStateHandle` into `PhotoDoMainViewModel` (if not already present).
  2. Serialize the route backstack to a **JSON string** via `kotlinx.serialization.json.Json` and store that `String` in `SavedStateHandle`. **DO NOT** store raw `@Serializable` route objects directly in `SavedStateHandle` (`Bundle` rejects non-`Parcelable` objects at runtime).
  3. Restore safely on init with `runCatching`: if saved JSON is missing, malformed, empty, or ends on a transient camera capture route that cannot survive process death cleanly, fall back gracefully to `listOf(Home)` (or pop transient camera routes back to the prior safe destination).
  4. **Tab-root deduplication (R2-13):** when navigating to a top-level tab root (`Home`, root `TasksList`, `Settings`), pop back to / switch to the existing tab root instead of stacking duplicate tab entries.
  5. Confirm R8 keep rules in `proguard-rules.pro` preserve the route hierarchy for `kotlinx.serialization` (add a keep rule ONLY if missing).
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin :applications:photodo:apps:mobile:bundleRelease
  ```
- **CHECKPOINT R2-5:** Show the JSON save/restore helper and tab-switch logic; confirm `bundleRelease` PASSED.

---

## PHASE 2 — P1 CORRECTNESS & HYGIENE

### Task R2-6: Add synchronous double-submit guards to all save paths
- **Read first:** `TasksViewModel.kt` (`saveDraftToDatabase`), `SavePhotoViewModel.kt` (`saveTask`), and `TaskDetailViewModel.kt` (expense confirm).
- **Exact requirements:**
  1. Check-and-set an `isSaving` guard **synchronously BEFORE `viewModelScope.launch`** (e.g., `if (_isSaving.value) return; _isSaving.value = true` or `AtomicBoolean.compareAndSet(false, true)`).
  2. Wrap the coroutine body in `try { ... } finally { ... }` so `isSaving` is ALWAYS released even when DB/IO throws.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:features:tasks:testDebugUnitTest :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT R2-6:** Confirm all 3 save paths guard synchronously and reset in `finally`; confirm Gradle PASSED.

---

### Task R2-7: Reject negative budgets at both create paths
- **Read first:** `TasksViewModel.kt` (`budgetInput`) and `SavePhotoViewModel.kt` (`inputBudget` + merge-into-existing-project logic).
- **Exact requirements:**
  1. Reject/clamp any negative, `NaN`, or `Infinite` budget (`coerceAtLeast(0.0)` or validation error) in BOTH `TasksViewModel` and `SavePhotoViewModel`.
  2. Specifically verify SavePhoto's merge-into-existing-project path can NEVER subtract from an existing project's budget.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:features:tasks:compileDebugKotlin :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT R2-7:** Paste exact diff for both ViewModels; confirm Gradle PASSED.

---

### Task R2-8: Externalize hardcoded user-visible English strings (keep DB language-neutral)
- **Read first:** `TasksViewModel.kt`, `SavePhotoViewModel.kt`, `SettingsViewModel.kt`, and existing `strings.xml` files under `applications/photodo/`.
- **Search first:**
  ```bash
  rg -n '"Uncategorized"|"New Project"|"Loading\.\.\."|"Unavailable"|"Not applicable"' applications/photodo/ --glob '!**/build/**' --glob '*.kt'
  ```
- **Exact requirements:**
  1. Add string resources in `strings.xml` for user-visible labels (`Uncategorized`, `New Project`, `Loading...`, `Unavailable`, `Not applicable`, plus quick-expense default description from R2-3).
  2. Resolve UI display labels in Compose via `@StringRes` / `UiText` (do NOT inject `Context` into ViewModels just to call `getString`).
  3. **CRITICAL DB INVARIANT:** Do NOT persist localized `"Uncategorized"` text as a lookup key in Room. Keep a stable internal ID/sentinel (or `null`) in storage and map it to `R.string.*` at display time so locale changes never split categories.
- **Verify:**
  ```bash
  rg -n '"Uncategorized"|"New Project"|"Loading\.\.\."|"Unavailable"|"Not applicable"' applications/photodo/ --glob '!**/build/**' --glob '!**/src/test/**' --glob '*.kt'
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT R2-8:** Confirm 0 hardcoded matches in main Kotlin files and confirm Gradle PASSED.

---

### Task R2-9: Delete dead `OnAddRandomTaskClicked` and `insertRandomTask`
- **Verify zero callers first:**
  ```bash
  rg -n "OnAddRandomTaskClicked|insertRandomTask" applications/photodo/ --glob '!**/build/**'
  ```
- **Exact requirements:** Delete the event, handler branch, and stub method cleanly.
- **Verify:**
  ```bash
  rg -n "OnAddRandomTaskClicked|insertRandomTask" applications/photodo/ --glob '!**/build/**'
  ./gradlew :applications:photodo:apps:mobile:features:tasks:testDebugUnitTest
  ```
- **CHECKPOINT R2-9:** Confirm 0 hits across `applications/photodo/` and confirm Gradle PASSED.

---

### Task R2-10: Close Wear `GetFdForAssetResponse` + `InputStream` on `Dispatchers.IO`
- **Read first:** `applications/photodo/data/src/main/java/com/zoewave/probase/photodo/data/util/DataLayerUtils.kt`.
- **Exact requirements:**
  1. Run `loadAssetAsBitmap` decoding on `Dispatchers.IO`.
  2. Wrap `response.inputStream` in `.use { ... }` AND call `response.release()` inside a `finally` block so neither the stream nor the underlying `ParcelFileDescriptor` leaks on normal or error paths.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:data:testDebugUnitTest :applications:photodo:apps:wear:compileDebugKotlin
  ```
- **CHECKPOINT R2-10:** Paste the updated `loadAssetAsBitmap` function and confirm Gradle PASSED.

---

### Task R2-11: Fix `PhotoDoFinancialContextProvider` currency fallback and duplicate project keys
- **Read first:** `applications/photodo/apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/financial/PhotoDoFinancialContextProvider.kt`.
- **Exact requirements:**
  1. Derive currency via `runCatching { Currency.getInstance(locale).currencyCode }.getOrDefault("USD")` (injectable/default `Locale.getDefault()` so unit tests can pass `Locale.GERMANY` and `Locale("es")` deterministically without mutating JVM globals).
  2. Key projects unambiguously by project ID (or composite `categoryId + name`) so two projects with the same name in different categories never overwrite each other.
- **Verify:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT R2-11:** Paste exact diff and confirm Gradle PASSED.

---

## PHASE 3 — MANDATORY ROUND-2 UNIT TESTS (`RV7`)

Write fast, deterministic JVM unit tests (NO `@Ignore`, NO `Thread.sleep`, NO weakening existing tests). Every test below is REQUIRED:

1. **UTC Date Formatting Test** (in `apps/mobile/features/tasks/src/test/...`):
   - Runs with `TimeZone` set to `America/New_York` (and restores original `TimeZone` in `finally`).
   - Verifies UTC midnight millis for Oct 24 formats as Oct 24 (NOT Oct 23).
2. **Quick Expense & Ledger Parity Tests** (in `TaskDetailViewModelTest.kt`):
   - Dialog rejects `amount <= 0` and blank description.
   - Quick minus at `$0` is a no-op (0 rows inserted, spend remains `$0`).
   - Quick minus of `-$10` when `currentSpend == 4.0` records `-$4.0` and leaves `currentSpend == 0.0` (ledger sum == spend).
   - Quick `+` entry uses non-blank default description.
3. **Backstack Persistence & Tab Deduplication Tests** (in `apps/mobile/src/test/.../PhotoDoMainViewModelTest.kt`):
   - Navigating `Home → TaskDetail` persists JSON into `SavedStateHandle`; constructing a new `PhotoDoMainViewModel` with that same `SavedStateHandle` restores `TaskDetail`.
   - Corrupt JSON in `SavedStateHandle` falls back cleanly to `Home` without crashing.
   - Tab-hopping `Home → TasksList(catA) → Home → TasksList(null)` does NOT accumulate duplicate tab roots.
4. **Double-Submit & Negative Budget Tests** (in `TasksViewModelTest.kt` + `SavePhotoViewModelTest.kt`):
   - Double-tap save before completion inserts exactly 1 record; exception during save resets the guard so a retry succeeds.
   - Budget `"-50"` is clamped/rejected (`>= 0.0`) on both create and SavePhoto merge paths (never shrinks an existing project's budget).
5. **Financial Context Tests** (in `apps/mobile/src/test/.../PhotoDoFinancialContextProviderTest.kt`):
   - `Locale.GERMANY` produces `"EUR"`.
   - Countryless `Locale("es")` falls back cleanly to `"USD"` without throwing.
   - Two projects both named `"Kitchen"` in different categories both appear in output (no key collision).

- **Run all tests:**
  ```bash
  ./gradlew \
    :applications:photodo:apps:mobile:testDebugUnitTest \
    :applications:photodo:apps:mobile:features:home:testDebugUnitTest \
    :applications:photodo:apps:mobile:features:tasks:testDebugUnitTest \
    :applications:photodo:apps:mobile:features:settings:testDebugUnitTest \
    :applications:photodo:data:testDebugUnitTest \
    :applications:photodo:features:smartadvice:testDebugUnitTest \
    :applications:photodo:apps:wear:testDebugUnitTest
  ```
- **CHECKPOINT 12:** Confirm ALL new and pre-existing tests pass (`>= 34` total PhotoDo tests, `0 failures`, `0 errors`, `0 skipped`).

---

## PHASE 4 — FINAL FULL-SYSTEM END-TO-END GATE

1. **Hard Scope Verification (MUST PRINT VERBATIM):**
   ```bash
   git status --porcelain
   git diff --stat
   ```
   **ASSERT:** Zero edits outside `applications/photodo/**` (and zero edits to `build.gradle.kts`, `AlphaPunchList.md`, `RelDev.md`, or shared `:core/*` / `:features/*`).

2. **Full Automated E2E Run (NO `--fast` FLAG):**
   ```bash
   ./scripts/test_photodo_e2e.sh
   ```
   **HARD PASS CRITERIA:**
   - Zero `command not found` or bash errors
   - `FAIL : 0`
   - JUnit total strictly `> 22` (`>= 34` target) with `0` failures, `0` errors, `0` skipped
   - Both mobile and wear `lintRelease` and `bundleRelease` PASSED
   - 16 KB ELF alignment PASSED
   - Live GitHub Privacy Policy HTTP 200 PASSED

3. **Write Final Sign-Off Report** to a NEW file: `applications/photodo/docs/dev/AlphaSignOffRound2.md` (do NOT overwrite `RelDev.md` or `AlphaPunchList.md`), AND paste the following verbatim in your final reply:
   - Punch List Scorecard (`R2-1` through `R2-12` + `RV7`) with exact files modified
   - Verbatim `JUNIT SCOREBOARD` and `FINAL END-TO-END SCOREBOARD` from `./scripts/test_photodo_e2e.sh`
   - `git status --porcelain` and `git diff --stat`
   - Shared-module handoff ticket (`Shared R2-1` for `:core/.../alarm/AlarmReceiver.kt`).