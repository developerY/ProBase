# PhotoDo Alpha Punch List (Closed Testing) — Code Only

Scope: application code under `applications/photodo`. Deliberately out of scope per
owner direction: build process, signing, database management/migrations, backup rules,
key management, Play Store listing, and dependency-version strategy.

Rule for shared modules: `:core/*` and `:features/*` are used by other apps. Fix
PhotoDo behavior inside PhotoDo modules; shared-module findings are flagged for the
owning team, not for unilateral edits here.

Status legend: `[ ]` open, `[x]` done. Check items off as you land them.

---

## P0 — Broken or wrong behavior (must fix for alpha)

- [ ] **1. SmartAdviceEngine ignores the user's BYOK key**
  - File: `features/smartadvice/src/main/java/com/zoewave/probase/photodo/features/smartadvice/data/SmartAdviceEngine.kt`
  - Both `getAdvice()` and `askQuestion()` accept `apiKey` but never use it; they
    call `Firebase.ai(GenerativeBackend.googleAI())`, which bills the developer
    Firebase project while the UI still gates on the user entering a key.
  - Fix: send the user's key like `CloudCaptureEngineImpl` does (direct
    `generativelanguage.googleapis.com` REST with `?key=`), or drop the key
    requirement from `SmartAdviceViewModel` if Firebase-billed is intended.
  - Accept: with key set, advice works and usage lands on the user's key; with no
    key, UI shows the key-required state (no silent developer-billed calls).
  - Note: `:core/.../BYOKLiveAiRepository.kt` has the same unused-key pattern.
    Flag to the core owner; do not fix from here.

- [ ] **2. Stale phone sync intent filter `/photodo/task_update/`**
  - Files: `apps/mobile/src/main/AndroidManifest.xml`,
    `data/src/main/java/com/zoewave/probase/photodo/data/PhotoDoSyncListenerService.kt`
  - The phone service declares a `DATA_CHANGED` filter for `/photodo/task_update/`,
    but nothing in the codebase writes to that path and the listener only handles
    `/photodo/sync_state`. Wear side is consistent (`/photodo/sync_state` +
    `/photodo/request_sync`); phone has a dead filter.
  - Fix: align the manifest filter with the paths actually handled, or implement
    the missing sender if task-level updates were planned.
  - Accept: every declared Wearable path has a sender and a handler; grep for
    `/photodo/` shows no orphans.

- [ ] **3. Camera permission denial is silent**
  - File: `apps/mobile/features/tasks/.../ui/detail/TaskDetailScreen.kt`
    (`permissionLauncher` callback, empty `else` branch).
  - Fix: show a Snackbar/Toast explaining the feature needs the camera, with an
    action to retry or open app settings. Note `:features/camera` `CameraScreen`
    already has its own rationale flow — keep one permission path, not two.
  - Accept: deny → visible message; "don't ask again" → settings deep-link works.

- [ ] **4. Analytics `app_id` hardcodes the wrong package**
  - File: `apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/MainActivity.kt`
  - Sets `app_id = "com.zoewave.probase.photodo.mobile"`; real applicationId is
    `com.zoewave.probase.photodo`.
  - Fix: use `BuildConfig.APPLICATION_ID`.
  - Accept: Firebase user property matches the installed package.

---

## P1 — Dead code and hygiene (code only)

- [ ] **5. Delete `ComposeFileProvider`**
  - File: `apps/mobile/core/.../util/ComposeFileProvider.kt`
  - Zero callers; references a `FileProvider` authority declared in no manifest
    (would crash if called) and writes to evictable `cacheDir`. Real capture
    already persists to `filesDir/CapturedImages` via shared `CameraUIRoute`.
  - Accept: file deleted, no references remain.

- [ ] **6. Delete `ThemeSettingsCardAI`**
  - File: `apps/mobile/features/settings/.../ui/components/ThemeSettingsCardAI.kt`
  - Zero callers; despite the name it is a theme picker, and `SettingsScreen`
    uses the shared `AiConfigurationCard` for AI settings.
  - Accept: file deleted, no references remain.

- [ ] **7. Remove unwired key/AI plumbing in photodo Settings**
  - Files: `apps/mobile/features/settings/.../ui/SettingsEvent.kt`
    (`OnGeminiApiKeyChanged`, `OnAiEnabledToggled`), `SettingsUiState.kt`
    (`isApiKeySet`), `SettingsViewModel.kt` (their handlers).
  - The live key UI is the shared `AiConfigurationCard` with its own ViewModel,
    bound to the same store (`AppSettingsRepository : AiConfigurationSettings`),
    and the live `isAiEnabled` consumers (`PhotoDoMainViewModel`,
    `TaskDetailViewModel`, nav provider) read the repository directly. The
    Settings copies have no UI writers/readers — a second source of truth
    waiting to diverge.
  - Fix: verify no writer/reader, then delete the dead events/state/handlers.
  - Accept: one settings path for AI state; `OnGeminiApiKeyChanged` gone or wired.

- [ ] **8. Centralize the default AI model name**
  - `"gemini-1.5-flash"` is hardcoded in at least: `SmartAdviceEngine` (2
    defaults), `SmartAdviceViewModel` (2 fallbacks),
    `DataStoreAppSettingsRepository` (DataStore default), while the shared
    config card lists 2.5/1.5 models. Confirm the default model still exists and
    put it in one constant.
  - Accept: single source for the default; changing it changes all fallbacks.

- [ ] **9. Replace deprecated `getPackageInfo(String, int)`**
  - File: `SettingsViewModel.getAppVersion()`. Deprecated since API 33; use the
    compat accessor.
  - Accept: no deprecation warning on that call.

- [ ] **10. Scrub photodo-owned debug log chatter**
  - e.g. `TaskDetailViewModel` `"ProjectDebug"` tag. Keep `Log.e` with
    exceptions; drop or gate chatty debug tags behind `BuildConfig.DEBUG`.
  - Shared `:features/camera` `"CameraDebug ... warp pipe"` logs belong to the
    owning team — flag, don't edit from here.

---

## P1 — Robustness / performance (code only)

- [ ] **11. Stop full-state sync rebroadcast on every DB emission**
  - File: `data/src/main/java/com/zoewave/probase/photodo/data/PhotoDoSyncEngine.kt`
  - `combine(...).collectLatest { broadcast() }` re-sends the entire payload and
    re-decodes all photo bitmaps on every database change (including rapid
    successive edits), waking the radio each time.
  - Fix: debounce/conflate rapid emissions and skip unchanged payloads (e.g.
    compare payload hash or `timestamp` before `putDataItem`).
  - Accept: typing five characters fast triggers ~1 broadcast, not ~5; BT
    off → edits coalesce and one sync fires on reconnect.

- [ ] **12. Cap sync payload growth**
  - Same file. Thumbnails are already sensibly small (150px grayscale). Add a
    guard so an extreme library (hundreds of projects × 5 assets) can't build a
    multi-MB `DataMap`: bound total assets per broadcast and prefer most-recent
    photos.
  - Accept: documented cap; oversized libraries sync metadata without OOM or
    dropped DataItems.

---

## P2 — Alpha verification (run on device, code behavior)

Unit-test runner note: 3 JVM tests exist (`TasksViewModelTest`,
`TaskDetailViewModelTest`, `HomeViewModelTest`). Run them plus these flows:

- [ ] **V1.** Fresh install → onboarding seed renders → create category, project,
  task → take photo → kill process → all state and photo survive.
- [ ] **V2.** Paste BYOK key in Settings → enable AI → camera-with-no-project
  routes to SmartCapture (not SavePhoto); cloud extraction returns a draft;
  SmartAdvice returns real advice (post item 1); invalid key shows a readable
  error, not a hang.
- [ ] **V3.** Deny camera permission → graceful message (post item 3); grant via
  settings deep-link → capture works.
- [ ] **V4.** Phone→watch: edit tasks on phone → watch Home/Project/Task update;
  disable Bluetooth → watch shows last-known state; re-enable → "Sync Now"
  recovers without duplicates.
- [ ] **V5.** Theming: dark/light/system, palette, pane contrast, and
  animations-off respected on every screen including dialogs, bottom sheets,
  and the AI sparkle affordance (static icon when animations off).
- [ ] **V6.** Rotation + "Don't keep activities" on every route: no crashes, no
  lost form input, back stack returns to the right destination.
- [ ] **V7.** Repeat V1–V4 on the minified release build and confirm one forced
  test crash arrives in Crashlytics with a readable stack trace.
- [ ] **V8.** Add unit tests for: SmartAdviceEngine actually attaching the user
  key (post item 1), sync-model mapping (`mapToSyncModels`), and the
  SettingsViewModel event handlers that survive item 7.

---

## Explicitly not in this list (owner direction)

Build setup, release signing, Room migrations/schemas, backup rules, Firebase key
restrictions/App Check, Play listing/docs, minSdk/targetSdk, and dependency
versioning — including the KSP/Kotlin skew and alpha/beta library freeze debate.
Revisit for beta.
