# PhotoDo Alpha Punch List — Round 2 (Code Only)

Follow-up to `AlphaPunchList.md` (do not edit that file). Everything in Round 1 is
assumed covered; this list contains only newly found code issues.

Scope: same as Round 1 — application code under `applications/photodo` only. Out of
scope: build process, signing, database management/migrations/schemas, backup rules,
key management, Play Store listing, and dependency-version strategy.

Rule for shared modules: `:core/*` and `:features/*` serve other apps. Fix PhotoDo
behavior inside PhotoDo modules; shared-module findings go in the handoff section.

Status legend: `[ ]` open, `[x]` done.

---

## P0 — Broken or wrong behavior (must fix for alpha)

- [ ] **R2-1. Due date shows the wrong day west of UTC**
  - Files: `apps/mobile/features/tasks/.../ui/components/PhotoDoDatePicker.kt`,
    `.../ui/detail/TaskDetailScreen.kt` (display formatter),
    `.../ui/components/AddProjectBottomSheet.kt` (display formatter).
  - `DatePicker.selectedDateMillis` is UTC midnight; both display sites format it
    with device-timezone `SimpleDateFormat`. For US alpha testers the saved date
    renders as the previous day.
  - Fix: interpret the picked millis as a UTC calendar date and format in UTC
    (or convert to local-midnight millis at save time). One helper, used by all
    three call sites.
  - Accept: pick Oct 24 on a US-timezone device → Oct 24 displayed everywhere.

- [ ] **R2-2. Reminder plumbing is dead but half-present — pick a side**
  - File: `apps/mobile/src/main/AndroidManifest.xml` (receiver strip rule).
  - Current state is self-contradictory: photodo strips `:core`'s `AlarmReceiver`
    via `tools:node="remove"`, retains `POST_NOTIFICATIONS` "for AlarmReceiver",
    yet nothing schedules alarms and nothing ever requests the permission (only
    `CAMERA` is requested in code). Net effect: due dates have no reminders and
    the manifest carries a receiver-removal plus an unused permission.
  - Fix (choose one): (a) implement photodo-owned reminders — scheduler,
    photodo-owned receiver, registered `NotificationChannel`, runtime permission
    rationale (plus `SCHEDULE_EXACT_ALARM` if exact timing is needed); or
    (b) remove the strip rule and the permission together (needs a store-listing
    update since Play approved with it).
  - Accept: declared receivers/permissions match code that uses them; no
    `tools:node="remove"` fighting a retained permission.
  - Shared-module handoff: see Shared R2-1 (`:core` `AlarmReceiver` posts to an
    unregistered `"ALARM_CHANNEL"`, which is silently dropped on API 26+).

- [ ] **R2-3. Quick expenses bypass validation: blank rows and negative spend**
  - Files: `.../ui/detail/TaskDetailScreen.kt` (`QuickExpenseBar` block),
    `.../ui/detail/TaskDetailViewModel.kt` (`OnAddExpenseClicked`).
  - The quick bar fires `OnAddExpenseClicked(description = "", amount = ±N)`
    directly. The full dialog requires non-blank description and amount > 0, but
    the VM enforces nothing: quick entries save blank descriptions, and the
    minus button drives `currentSpend` below zero (the add path lacks the
    `coerceAtLeast(0.0)` the delete path has).
  - Fix: validate once in the VM (reject/ignore non-positive amounts or clamp
    spend at zero — decide which), and give quick entries a localized default
    description instead of `""`.
  - Accept: minus at $0 spend stays at $0; no blank-description rows in the
    expense list; dialog and quick bar agree on the rules.

- [ ] **R2-4. Bottom bar stays visible on full-screen destinations**
  - File: `apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/ui/components/PhotoDoMainScreen.kt`.
  - `Scaffold.bottomBar` renders unconditionally, so the tab bar overlays Camera,
    SmartCapture, SavePhoto, TaskDetail, and SmartAdvice.
  - Fix: show the bar only for top-level destinations (`Home`, root `TasksList`,
    `Settings`).
  - Accept: camera/capture/save/detail/advice screens have no tab bar; tab
    screens do.

- [ ] **R2-5. Backstack resets to Home on process death**
  - File: `.../ui/components/PhotoDoMainViewModel.kt`.
  - `_backStack` is a plain `StateFlow`, not `SavedStateHandle`-backed. The Nav3
    entry decorators preserve per-screen UI state, but the route list itself is
    lost — process death always lands back on Home.
  - Fix: persist the stack in `SavedStateHandle` (routes are already
    `@Serializable`, so this is a small change).
  - Accept: background-kill the app on TaskDetail → relaunch restores TaskDetail,
    not Home.

---

## P1 — Correctness and hygiene (code only)

- [ ] **R2-6. Add double-submit guards to all save paths**
  - `TasksViewModel.saveDraftToDatabase()` has no `isSaving` flag: rapid double
    tap on save creates duplicate projects (sheet dismiss is async).
  - `SavePhotoViewModel.saveTask()` sets `_isSaving = true` inside the launched
    coroutine with no re-entrancy check at function entry: two taps in the same
    frame both run.
  - Expense dialog confirm can fire twice before the dialog closes.
  - Fix: check-and-set an `isSaving`/`isSaved` guard at the top of each save
    entry point (button `enabled` state alone is not enough).
  - Accept: furious double/triple taps on save, quick-expense confirm, and
    project-create each produce exactly one record.

- [ ] **R2-7. Reject negative budgets at both create paths**
  - `TasksViewModel` (`budgetInput.toDoubleOrNull() ?: 0.0`) and
    `SavePhotoViewModel` (`inputBudget`) accept `"-5"`. Worse, SavePhoto's merge
    logic *adds* it to an existing project's budget, silently shrinking it.
  - Fix: clamp to `>= 0` (or surface an inline error) in both VMs.
  - Accept: typing `-50` yields a $0 budget or a visible error, never a
    negative or merged-down budget.

- [ ] **R2-8. Move hardcoded user-visible English into resources**
  - `"Uncategorized"` (`TasksViewModel`, `SavePhotoViewModel`),
    `"New Project"` (`SavePhotoViewModel`), `"Loading..."` / `"Unavailable"` /
    `"Not applicable"` (`SettingsViewModel`). These render for users (category
    names persist as data) and bypass localization.
  - Accept: no hardcoded user-facing literals in VM/UI code paths; `Uncategorized`
    for a Spanish-locale alpha tester is Spanish.

- [ ] **R2-9. Delete dead `OnAddRandomTaskClicked` event and stub**
  - `TasksEvent.OnAddRandomTaskClicked` → `insertRandomTask()` ("Implementation
    omitted for brevity"). No UI fires it.
  - Fix: delete the event, the handler branch, and the stub together.
  - Accept: no references to `OnAddRandomTaskClicked` / `insertRandomTask`.

- [ ] **R2-10. Close the Wear asset stream (`loadAssetAsBitmap`)**
  - File: `data/src/main/java/com/zoewave/probase/photodo/data/util/DataLayerUtils.kt`.
  - The file descriptor / input stream from `getFdForAsset()` is never closed —
    every watch thumbnail load leaks an FD.
  - Fix: wrap the stream in `.use { }`.
  - Accept: repeated watch scrolling shows no FD growth (or, minimally, code
    inspection shows deterministic close on all paths including decode failure).

- [ ] **R2-11. Financial context: locale currency and colliding keys**
  - File: `apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/financial/PhotoDoFinancialContextProvider.kt`.
  - Hardcodes `"currency": "USD"` while the UI formats money with the device
    locale (a euro user gets a USD-labelled context), and keys projects by
    `name.lowercase()` so two same-named projects in different categories
    overwrite each other.
  - Fix: derive the currency code from the device locale and key projects
    unambiguously (e.g. category + name composite or project id).
  - Accept: euro-locale device reports EUR; duplicate project names both appear.

---

## P2 — Confirm and Park

- [ ] **R2-12. Unwired calendar / time-tracking surface**
  - `:applications:photodo:features:calendar` (contains a "coming soon" screen),
    `:applications:photodo:features:timebudgeting`, and the `TimeLog` /
    `TimeTracking` storage layer have zero references from either app and no
    nav route. Currently harmless (not packaged into the apps), but confirm no
    alpha path reaches the placeholder screen, then decide wire-or-remove for
    beta. (Removing Room entities is schema work — out of scope here.)

- [ ] **R2-13. Tab taps should behave like tabs, not pushes**
  - Tapping Tasks while viewing `TasksList(categoryA)` pushes a *second*
    `TasksList(null)` because the VM guard only ignores identical consecutive
    routes; A→B→A tab-hopping grows the stack and Back walks tab history.
  - Fix (alpha-polish, optional): pop back to an existing tab root instead of
    pushing duplicates.
  - Accept: tab-hopping never deepens the stack; Back from a tab root exits the
    tab flow instead of replaying tab history.

---

## P2 — Round-2 verification (run on device)

- [ ] **RV1.** Due-date round trip on a US timezone: set → close → reopen → same
  day shown in list, detail, and sheet (post R2-1).
- [ ] **RV2.** Quick-expense minus at $0 spend: stays $0, no blank rows (post R2-3).
- [ ] **RV3.** Double/triple-tap every save confirm: exactly one record (post R2-6).
- [ ] **RV4.** Background-kill on TaskDetail/SmartAdvice/Camera: relaunch restores
  the same destination (post R2-5); camera sheet state degrades gracefully.
- [ ] **RV5.** Camera, capture, save, detail, advice: no tab bar (post R2-4); tab
  screens: bar present with correct tab highlighted.
- [ ] **RV6.** Negative budget input (`-50`) in both create flows: $0 or inline
  error, never negative (post R2-7).

---

## Flagged for shared-module owners (do not edit from PhotoDo)

- [ ] **Shared R2-1 (`:core/.../alarm/AlarmReceiver.kt`)**: posts to channel
  `"ALARM_CHANNEL"` without ever creating it (silent drop on API 26+) and uses
  a framework icon; needs channel registration plus a real small icon before any
  app can rely on it (see R2-2).

---

## Explicitly not in this list (same standing exclusions as Round 1)

Build setup, release signing, Room migrations/schemas, backup rules, Firebase key
restrictions/App Check, Play listing/docs, `minSdk`/`targetSdk`, dependency
versioning, and Round 1's deferred orphaned-image cleanup.
