# PhotoDo Alpha Punch List — Round 3 (Code Only)

Follow-up to `AlphaPunchList.md` and `AlphaPunchListRound2.md` (do not edit those
files). Only newly found issues are listed here; everything in Rounds 1–2 is assumed
covered.

Scope: same standing rules — application code under `applications/photodo` only.
Out of scope: build process, signing, database management/migrations/schemas, backup
rules, key management, Play Store listing, and dependency-version strategy.

Rule for shared modules: `:core/*` and `:features/*` serve other apps. Fix PhotoDo
behavior inside PhotoDo modules; shared-module findings go in the handoff section.

Status legend: `[ ]` open, `[x]` done.

---

## P0 — Broken or wrong behavior (must fix for alpha)

- [ ] **R3-1. Sync decodes full-size photos: OOM risk plus a stream leak**
  - File: `data/src/main/java/com/zoewave/probase/photodo/data/PhotoDoSyncEngine.kt`
    (`loadBitmapFromUri`).
  - Every photo is decoded at full resolution via bare
    `BitmapFactory.decodeStream(inputStream)` — a 12–48MP capture transiently
    costs tens/hundreds of MB per photo, on every broadcast — and the
    `InputStream` is never closed.
  - Fix: decode bounds first, set `inSampleSize` so the longest edge lands near
    the 150px thumbnail target, and wrap the stream in `.use { }`.
  - Accept: sync a library containing 48MP photos without an OOM or FD growth;
    thumbnails on the watch are pixel-identical to today.

- [ ] **R3-2. Phone and watch disagree on how many photos to expect**
  - Files: `data/.../PhotoDoSyncEngine.kt` (`mapToSyncModels`, attach block),
    `apps/wear/.../task/TaskDetailScreen.kt`.
  - `SyncProject.photoCount` is the *uncapped* DB photo total, but attachments
    are globally capped (`attachedPhotos < MAX_TOTAL_PHOTOS`) with indices
    restarting at 0 per project — so later projects advertise photos that were
    never attached. The watch task screen ignores the count anyway and hardcodes
    `for (i in 0 until 5)`, relying on break-on-miss.
  - Fix: send the per-project *attached* count (or the key list) and have the
    watch iterate exactly that; keep per-project caps consistent instead of
    first-projects-win global capping.
  - Accept: a library over the cap shows every attached thumbnail and zero blank
    slots or "asset not found" warnings on the watch.

- [ ] **R3-3. Overview FAB sends `SmartCapture("")`, skipping the empty-photo state**
  - File: `apps/mobile/features/home/.../categories/HomeOverviewScreen.kt`
    (`onSmartCaptureClick`).
  - Passes `photoUri = ""`, which is non-null, so the shared route calls
    `setCapturedUri("")` and lands in the context-input state with an empty URI
    instead of the EmptyState the other two home screens reach by passing null.
  - Fix: pass null (one line), matching `HomeScreen` and `AdaptiveHomeScreen`.
  - Accept: FAB smart-capture from all three home surfaces behaves identically
    with no photo present.

---

## P1 — Correctness and hygiene (code only)

- [ ] **R3-4. AI-extracted due date is dropped by both prefill consumers**
  - Files: `features/camera/.../ui/SavePhotoViewModel.kt` (`setInitialData`),
    `apps/mobile/features/tasks/.../ui/TasksViewModel.kt` (AI-hook prefill).
  - Neither maps `SmartTaskDraft.dueDate` into the form; the AI can extract a
    date and the user never sees it. Engine output is free-form text (local
    engine emits `MM/DD/YYYY` or `YYYY-MM-DD` substrings; cloud output varies).
  - Fix: lenient-parse (try ISO `yyyy-MM-dd`, then common numeric variants) into
    `dueDateMillis`; silently leave null when unparseable — never crash on LLM
    output.
  - Accept: AI draft with due date `"2026-12-31"` prefills the date field;
    draft with `"next Friday-ish"` leaves it empty without error.

- [ ] **R3-5. Category names dedupe by exact match, so near-dupes pile up**
  - Files: `db/.../repo/PhotoDoRepoImpl.kt` (`getOrCreateCategoryByName`),
    `db/.../PhotoDoDao.kt` (`getCategoryByName`), `HomeViewModel` (`OnAddCategory`).
  - Lookup is `WHERE name = :name` (case-sensitive, no trim): `"Work"`,
    `"work"`, and `" Work"` become three categories, and AI/template flows
    scatter projects across them.
  - Fix (code/query only, no schema change): trim at entry in the VMs and match
    case-insensitively in the lookup (`COLLATE NOCASE` + trimmed parameter).
  - Accept: creating `"work"` when `"Work"` exists reuses it; leading/trailing
    spaces never create lookalike categories.

- [ ] **R3-6. Dead `CategoryTasks` route and nav entry**
  - Files: `model/.../navigation/PhotoTodoRoute.kt`, `apps/mobile/.../navigation/photoTodoNavEntryProvider.kt`.
  - Zero navigators reference `CategoryTasks`, and its nav entry never passes
    `key.categoryId`/`key.categoryName` into the ViewModel (unlike the
    `TasksList` entry), so it would show the wrong content if reached.
  - Fix: delete the route and its entry (or wire it properly if a design needs it).
  - Accept: no `CategoryTasks` references outside git history.

- [ ] **R3-7. Dead home events and empty handlers**
  - Files: `apps/mobile/features/home/.../home/HomeEvent.kt`,
    `.../home/HomeViewModel.kt`.
  - `OnRefresh`, `OnTaskClicked`, `OnTaskToggled` have no senders and empty
    `{}` handlers; the task events also carry a stale `String` taskId
    (`TaskEntity` uses `Long`).
  - Fix: delete the three events plus their handler branches.
  - Accept: no references to any of the three.

- [ ] **R3-8. Watch "Sync Now" gives no feedback on failure**
  - File: `apps/wear/features/home/.../HomeViewModel.kt` (`requestSync`).
  - No-connected-nodes and send failures are only `Log` calls: the user taps
    sync in airplane mode and nothing visibly happens.
  - Fix: expose a small sync-request state (sending / sent / failed-no
    connection) and render it on the watch home screen.
  - Accept: airplane-mode tap shows a "not connected" indication; reconnect +
    tap shows success.

- [ ] **R3-9. Strip Markdown fences before decoding AI advice JSON**
  - File: `features/smartadvice/.../data/SmartAdviceEngine.kt` (`getAdvice`).
  - `decodeFromString<ProjectAdvice>(textOutput.trim())` assumes raw JSON, but
    Gemini still sometimes wraps `application/json` output in ` ```json ` fences,
    turning good advice into an "Error getting advice" state.
  - Fix: strip leading/trailing fences (and language tag) before decoding.
  - Accept: fenced and raw responses both decode; unit test covers both shapes.

- [ ] **R3-10. Add VM-side blank guard to `OnAddItemClicked`**
  - File: `.../tasks/ui/detail/TaskDetailViewModel.kt`.
  - Only the dialog checks `isNotBlank()`; the VM persists whatever text the
    event carries. Cheap defense-in-depth matching the R2-3/R2-6 pattern.
  - Fix: `if (event.text.isBlank()) return` (trim before save).
  - Accept: blank/whitespace task text can never reach the database from any caller.

---

## P2 — Round-3 verification (run on device)

- [ ] **RV1.** Sync a project holding a 48MP photo: no OOM, watch gets its
  thumbnail (post R3-1).
- [ ] **RV2.** Library over the photo cap: watch shows attached thumbnails only,
  no blank slots or asset warnings (post R3-2).
- [ ] **RV3.** FAB smart-capture with no photo from Home, Overview, and Adaptive
  home: identical EmptyState on all three (post R3-3).
- [ ] **RV4.** AI draft carrying due date `"2026-12-31"`: date prefilled in the
  save form; draft with garbage date: empty, no crash (post R3-4).
- [ ] **RV5.** Create `"work"` when `"Work"` exists: reused, not duplicated
  (post R3-5).
- [ ] **RV6.** Airplane-mode "Sync Now" on the watch: visible failure state;
  reconnect + retry: success (post R3-8).

---

## Flagged for shared-module owners (do not edit from PhotoDo)

- [ ] **Shared R3-1 (`:features/ai` engine toggles are display-only).** Nothing
  outside the config card/telemetry reads `useByokKey` / `useLocalAi` /
  `useFirebaseVertexAi` / `useDownloadAi`; `SmartCaptureOrchestrator` routes
  purely on key presence. Either wire the flags into routing or remove the
  toggles — today a user who "turns off cloud" still gets cloud. (Also: delete
  the giant commented-out compliance block in `SmartCaptureOrchestrator`.)
- [ ] **Shared R3-2 (`CloudCaptureEngineImpl` key handling).**
  `getAvailableModels(apiKey)` ignores the key entirely (request has neither
  `?key=` nor header), so live model fetch always fails and the UI silently
  falls back to the hardcoded list. `testModel(apiKey, …)` ignores the key and
  calls developer-billed `Firebase.ai` — the same unused-key pattern as Round 1
  item 1. Both should send the user's key via the `x-goog-api-key` header.

---

## Explicitly not in this list (same standing exclusions)

Build setup, release signing, Room migrations/schemas, backup rules, Firebase key
restrictions/App Check, Play listing/docs, `minSdk`/`targetSdk`, dependency
versioning, and Round 1's deferred orphaned-image cleanup. Also deliberately
skipped as zero-runtime-effect: the unused `List<String>` Room converters.
