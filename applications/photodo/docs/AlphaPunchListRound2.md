# PhotoDo Alpha Punch List — Round 2 (Code Only)

Follow-up to `AlphaPunchList.md` (do not edit that file). Everything in Round 1 is
complete (`65 PASS / 0 FAIL`, 22 unit tests passing); this list covers newly
identified code defects with locked architectural decisions.

Scope: application code under `applications/photodo` only. Out of scope: build
process, `build.gradle.kts` edits, signing, database management/migrations/schemas,
backup rules, key management, Play Store listing, and dependency-version strategy.

Rule for shared modules: `:core/*` and `:features/*` serve other apps. Fix PhotoDo
behavior inside PhotoDo modules; shared-module findings go in the handoff section.

Status legend: `[ ]` open, `[x]` done.

---

## P0 — Broken or wrong behavior (must fix for alpha)

- [ ] **R2-1. Due date shows the wrong day west of UTC**
  - Files: `apps/mobile/features/tasks/.../ui/components/PhotoDoDatePicker.kt`,
    `.../ui/detail/TaskDetailScreen.kt`,
    `.../ui/components/AddProjectBottomSheet.kt`, plus audit `Home` and
    `TasksList` for any additional due-date formatters.
  - Cause: Material 3 `DatePickerState.selectedDateMillis` represents UTC
    midnight, while display sites format it with device-timezone
    `SimpleDateFormat`, shifting the displayed date back one day west of UTC.
  - Locked Fix: keep stored timestamps as UTC midnight millis (required for
    re-opening `DatePickerState` accurately across timezones). Create ONE shared
    formatting helper using `java.time` (`minSdk` is 34 — do not use
    `SimpleDateFormat`):
    `Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()` formatted
    with `DateTimeFormatter`. Wire every due-date display site to this helper.
  - Accept: picking Oct 24 under `America/New_York` or `America/Los_Angeles`
    displays Oct 24 everywhere and re-opens the picker on Oct 24.

- [ ] **R2-2. Document alpha reminder posture (no feature creep, no Lint break)**
  - File: `apps/mobile/src/main/AndroidManifest.xml`.
  - Context: `:core:data` ships an `AlarmReceiver` whose bytecode calls
    `notify()`. Stripping `POST_NOTIFICATIONS` breaks `:apps:mobile:lintRelease`
    (`NotificationPermission`), while removing `tools:node="remove"` activates a
    broken shared receiver.
  - Locked Alpha Fix: keep `<receiver android:name="com.zoewave.probase.core.data.repository.alarm.AlarmReceiver" tools:node="remove" />`
    AND retain `POST_NOTIFICATIONS` strictly for transitive `:core:data` Lint
    compliance (on API 34+, declaring it without calling `requestPermissions`
    never prompts the user and requires no Play Console declaration). Add a
    concise XML comment above both lines citing `Shared R2-1` so future
    maintainers know why both coexist until `:core:data` decouples alarms.
  - Do NOT build a new alarm scheduler, `NotificationChannel`, or
    `SCHEDULE_EXACT_ALARM` flow in alpha.
  - Accept: manifest comment clearly documents the invariant; `:apps:mobile:lintRelease`
    remains 0 errors; no runtime notification prompt appears.

- [ ] **R2-3. Quick expenses bypass validation: blank rows and negative spend**
  - Files: `.../ui/detail/TaskDetailScreen.kt` (`QuickExpenseBar`),
    `.../ui/detail/TaskDetailViewModel.kt` (`OnAddExpenseClicked` / quick path).
  - Locked Fix (enforce in ViewModel, not only UI):
    1. **Full Add Expense dialog:** reject `amount <= 0.0` or blank description.
    2. **Quick Expense `+N` / `-N` bar:** use a localized string resource as the
       default description (never `""` — resolve via `UiText`/UI layer).
    3. **Quick minus ledger parity:** if `currentSpend <= 0.0`, ignore negative
       deltas (no-op). If `currentSpend > 0.0` and `currentSpend + delta < 0.0`,
       clamp the **recorded expense delta** to `-currentSpend` (so `sum(expenses)`
       always equals `project.currentSpend`, never drifting out of sync).
  - Accept: tapping minus at `$0` stays `$0` and creates no row; tapping `-$10`
    at `$4` records `-$4` and lands at `$0`; no blank-description rows ever
    exist; dialog and quick bar enforce consistent rules.

- [ ] **R2-4. Bottom bar stays visible on full-screen destinations**
  - File: `apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/ui/components/PhotoDoMainScreen.kt`.
  - `Scaffold.bottomBar` renders unconditionally, overlaying Camera,
    SmartCapture, SavePhoto, TaskDetail, and SmartAdvice.
  - Locked Fix: render `bottomBar` ONLY when the current destination is a
    top-level tab root (`Home`, root `TasksList`, `Settings`).
  - Accept: Camera, SmartCapture, SavePhoto, TaskDetail, and SmartAdvice have no
    bottom bar; top-level tab screens show it with the active tab highlighted.

- [ ] **R2-5. Persist backstack across process death + tab-root deduplication (includes R2-13)**
  - File: `.../ui/components/PhotoDoMainViewModel.kt` (and `proguard-rules.pro`
    if needed for R8 verification).
  - Cause: `_backStack` is an in-memory `StateFlow`, so process death resets to
    `Home`. Tapping a tab while inside `TasksList(categoryA)` also pushes
    duplicate tab roots onto the stack.
  - Locked Fix:
    1. Persist the route list inside `SavedStateHandle` as a **JSON string**
       using `kotlinx.serialization.json.Json` (do NOT put raw `@Serializable`
       objects directly into `SavedStateHandle`/`Bundle`, which crashes at
       runtime because they are not `Parcelable`).
    2. On restore: decode safely with `runCatching`; if decoding fails, the
       stack is empty, or the restored top route is a transient camera capture
       state that cannot be resumed safely, fall back cleanly to `listOf(Home)`.
    3. Verify R8 release minification keeps the polymorphic route serializer
       (confirm via `bundleRelease` + `mapping.txt` / unit test).
    4. **Tab behavior (R2-13):** when navigating to a top-level tab root
       (`Home`, root `TasksList`, `Settings`), pop/switch back to the existing
       tab root instead of pushing duplicates onto the stack.
  - Accept: background-kill on `TaskDetail` restores `TaskDetail` (not `Home`);
    corrupt/empty saved state recovers to `Home` without crashing; A→B→A
    tab-hopping never grows stack depth.

---

## P1 — Correctness and hygiene (code only)

- [ ] **R2-6. Add synchronous double-submit guards to all save paths**
  - Files: `TasksViewModel.saveDraftToDatabase()`, `SavePhotoViewModel.saveTask()`,
    and the Expense dialog / quick-expense confirm handler in `TaskDetailViewModel`.
  - Locked Fix: check-and-set an in-flight guard (`isSaving`) **synchronously on
    the entry point before `viewModelScope.launch`** (never inside the launched
    coroutine), and **always reset it in a `finally` block** so a DB/IO failure
    never permanently deadlocks the Save button.
  - Accept: rapid double/triple taps on project create, photo save, and expense
    confirm each produce exactly one record; simulated save failure re-enables
    saving.

- [ ] **R2-7. Reject negative budgets at both create paths**
  - Files: `TasksViewModel` (`budgetInput`) and `SavePhotoViewModel`
    (`inputBudget`, including the merge-into-existing-project path).
  - Locked Fix: reject or clamp budgets to `>= 0.0` (and reject `NaN`/`Infinite`)
    in both ViewModels before saving or merging into an existing project.
  - Accept: `-50` yields `$0` or an inline validation error—never a negative
    budget and never shrinks an existing project's budget on merge.

- [ ] **R2-8. Move hardcoded user-visible English into string resources (without polluting DB)**
  - Targets: `"Uncategorized"` (`TasksViewModel`, `SavePhotoViewModel`),
    `"New Project"` (`SavePhotoViewModel`), `"Loading..."` / `"Unavailable"` /
    `"Not applicable"` (`SettingsViewModel`).
  - Locked Fix:
    1. Move all user-visible labels to `res/values/strings.xml`.
    2. Do NOT inject `Context` into ViewModels for UI labels—expose a sealed
       `UiText` / `@StringRes` state resolved in Compose.
    3. **Database invariant:** do NOT persist localized `"Uncategorized"` text
       as a lookup key in Room (switching device languages would split data into
       duplicate categories). Keep a stable internal sentinel/ID (or `null`) in
       storage and display the localized string resource in the UI.
  - Accept: no hardcoded user-facing English literals in these ViewModels/UIs;
    locale switch does not create duplicate `"Uncategorized"` categories.

- [ ] **R2-9. Delete dead `OnAddRandomTaskClicked` event and stub**
  - Delete `TasksEvent.OnAddRandomTaskClicked`, its `when` handler branch, and
    `insertRandomTask()` after confirming zero callers.
  - Accept: `rg "OnAddRandomTaskClicked|insertRandomTask" applications/photodo`
    returns 0 hits.

- [ ] **R2-10. Deterministically close Wear asset FD and stream (`loadAssetAsBitmap`)**
  - File: `data/src/main/java/com/zoewave/probase/photodo/data/util/DataLayerUtils.kt`.
  - Locked Fix: `DataClient.getFdForAsset()` returns a `GetFdForAssetResponse`
    implementing `Releasable`. Close BOTH the stream and the response on
    `Dispatchers.IO`:
    ```kotlin
    withContext(Dispatchers.IO) {
        val response = dataClient.getFdForAsset(asset).await()
        try {
            response.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } finally {
            response.release()
        }
    }
    ```
  - Accept: stream and `GetFdForAssetResponse` are deterministically released on
    both normal return and exception paths; decode runs on `Dispatchers.IO`.

- [ ] **R2-11. Financial context: safe locale currency and collision-free keys**
  - File: `apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/financial/PhotoDoFinancialContextProvider.kt`.
  - Locked Fix:
    1. Derive currency safely for locales without a country code (e.g., `es`,
       `en_001`):
       `runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrDefault("USD")`.
    2. Key projects unambiguously by project ID (or composite `categoryId + name`)
       so two same-named projects in different categories never overwrite each
       other.
  - Accept: `Locale.GERMANY` reports `"EUR"`; countryless `Locale("es")` falls
    back cleanly to `"USD"` without throwing; two projects named `"Kitchen"` in
    different categories both appear.

---

## P2 — Confirm and Park

- [ ] **R2-12. Confirm unwired calendar / time-tracking surface is unreachable**
  - Verify `:applications:photodo:features:calendar` ("coming soon" screen) and
    `:applications:photodo:features:timebudgeting` have zero navigation entry
    points from either mobile or wear apps. Park wire-or-remove for beta
    (removing Room entities is schema work — out of scope here).

---

## P2 — Round-2 Verification

### Automated JVM Unit Tests (Required before sign-off)
- [ ] **RV7.** Add deterministic JVM unit tests covering:
  - UTC date formatting helper under `America/New_York` and `America/Los_Angeles`
    (R2-1).
  - Quick expense validation: dialog rejects `<= 0` / blank; minus at `$0` is
    no-op; minus exceeding `currentSpend` clamps recorded delta so ledger sum
    equals `currentSpend` (R2-3).
  - Backstack JSON save/restore round-trip, corrupt-JSON fallback to `Home`, and
    tab-root deduplication (R2-5).
  - Double-submit guard blocks concurrent saves and unlocks on exception (R2-6).
  - Negative budget rejection/clamping in both `TasksViewModel` and
    `SavePhotoViewModel` merge path (R2-7).
  - `PhotoDoFinancialContextProvider` with `Locale.GERMANY`, countryless locale
    fallback, and duplicate project names across categories (R2-11).

### On-Device Alpha QA (Minified Release Build)
- [ ] **RV1.** Due-date round trip on a US timezone: set Oct 24 → close → reopen
  → Oct 24 shown in list, detail, and picker (post R2-1).
- [ ] **RV2.** Quick-expense minus at `$0` spend: stays `$0`, no blank rows;
  `-$10` at `$4` lands at `$0` with matching ledger history (post R2-3).
- [ ] **RV3.** Double/triple-tap every save confirm: exactly one record (post R2-6).
- [ ] **RV4.** Background-kill on `TaskDetail` / `SmartAdvice`: relaunch
  restores the destination (post R2-5); transient camera state degrades cleanly.
- [ ] **RV5.** Camera, SmartCapture, SavePhoto, TaskDetail, SmartAdvice: no tab
  bar (post R2-4); tab screens: bar present with active tab highlighted;
  tab-hopping does not stack duplicate tabs.
- [ ] **RV6.** Negative budget input (`-50`) in both create flows: `$0` or
  inline error, never negative or shrinking an existing project (post R2-7).

---

## Flagged for shared-module owners (do not edit from PhotoDo)

- [ ] **Shared R2-1 (`:core/.../alarm/AlarmReceiver.kt`)**:
  1. Posts to channel `"ALARM_CHANNEL"` without creating it (silently dropped on
     API 26+) and uses a framework icon; needs channel registration and a real
     small icon.
  2. Move `AlarmReceiver` out of `:core:data` into an opt-in alarms module so
     apps without reminders (like PhotoDo) can drop both `tools:node="remove"`
     and `POST_NOTIFICATIONS` without triggering Android Lint's
     `NotificationPermission` error.

---

## Explicitly not in this list (revisit for beta)

Build setup, `build.gradle.kts` edits, release signing, Room migrations/schemas,
backup rules, Firebase key restrictions/App Check, Play listing/docs,
`minSdk`/`targetSdk`, dependency versioning, Round 1's orphaned-image cleanup,
and native debug symbol packaging (`ndk.debugSymbolLevel`).