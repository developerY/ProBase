# PhotoDo Alpha Punch List (Closed Testing) — Code Only

Scope: application code under `applications/photodo`. Deliberately out of scope per
owner direction: build process, signing, database management/migrations, backup rules,
key management, Play Store listing, and dependency-version strategy.

Rule for shared modules: `:core/*` and `:features/*` are used by other apps. Fix
PhotoDo behavior inside PhotoDo modules; shared-module findings are tracked in the
handoff section at the bottom for their owning teams, not for unilateral edits here.

Status legend: `[ ]` open, `[x]` done. Check items off as you land them.

---

## P0 — Broken or wrong behavior (must fix for alpha)

- [ ] **1. SmartAdviceEngine ignores the user's BYOK key**
  - File: `features/smartadvice/src/main/java/com/zoewave/probase/photodo/features/smartadvice/data/SmartAdviceEngine.kt`
  - Both `getAdvice()` and `askQuestion()` accept `apiKey` but never use it; they
    call `Firebase.ai(GenerativeBackend.googleAI())`, which bills the developer
    Firebase project while the UI still gates on the user entering a key.
  - Fix: call `generativelanguage.googleapis.com` directly using the user's key
    in the `x-goog-api-key` HTTP header (avoid `?key=` query strings so keys do
    not leak into HTTP logs, proxies, or crash breadcrumbs), or drop the key
    requirement from `SmartAdviceViewModel` if Firebase-billed is intended.
  - Accept: with key set, advice works, usage lands on the user's key, and no
    key appears in Logcat or crash breadcrumbs; with no key, UI shows the
    key-required state (no silent developer-billed calls).
  - Shared-module handoff: see Shared #1 (`BYOKLiveAiRepository.kt`).

- [ ] **2. Replace retired `"gemini-1.5-flash"` default and centralize model constant**
  - Files: `SmartAdviceEngine` (2 defaults), `SmartAdviceViewModel` (2 fallbacks),
    `DataStoreAppSettingsRepository` (DataStore default).
  - `"gemini-1.5-flash"` is shut down on the Gemini API (and `gemini-2.5-flash`
    was retired and rerouted on December 1, 2026), so fresh BYOK installs fail
    out of the box unless the user manually selects a different model.
  - Fix: replace all hardcoded `"gemini-1.5-flash"` strings with a single shared
    constant inside PhotoDo pointing to a live default (e.g.,
    `gemini-3.5-flash-lite` for lowest cost/latency or `gemini-4-hydrogen` for
    general-purpose use; both offer a Gemini API free tier).
  - Accept: single constant governs all defaults and fallbacks; fresh install
    with a valid BYOK key succeeds without changing model settings.
  - Shared-module handoff: see Shared #2 (`AiConfigurationCard`).

- [ ] **3. Stale phone sync intent filter `/photodo/task_update/`**
  - Files: `apps/mobile/src/main/AndroidManifest.xml`,
    `data/src/main/java/com/zoewave/probase/photodo/data/PhotoDoSyncListenerService.kt`
  - The phone service declares a `DATA_CHANGED` filter for `/photodo/task_update/`,
    but nothing in the codebase writes to that path and the listener only handles
    `/photodo/sync_state`. Wear side is consistent (`/photodo/sync_state` +
    `/photodo/request_sync`); phone has a dead filter.
  - Fix: align the manifest filter with the paths actually handled (checking
    `android:path` vs. `android:pathPrefix` so `/photodo/sync_state` is not
    filtered out), or implement the missing sender if task-level updates were
    planned.
  - Accept: every declared Wearable path has a sender and a handler; grep for
    `/photodo/` shows no orphans.

- [ ] **4. Camera permission denial is silent**
  - File: `apps/mobile/features/tasks/.../ui/detail/TaskDetailScreen.kt`
    (`permissionLauncher` callback, empty `else` branch).
  - Fix: show a Snackbar/Toast explaining the feature needs the camera, with an
    action to retry or open app settings. Track whether permission has already
    been requested once, since `shouldShowRequestPermissionRationale()` returns
    `false` both before the first request and after permanent denial. Note
    `:features/camera` `CameraScreen` already has its own rationale flow — keep
    one permission path, not two.
  - Accept: first deny → visible rationale + retry action; "don't ask again" →
    settings deep-link works; first-time prompt never jumps straight to Settings.

- [ ] **5. Analytics `app_id` hardcodes the wrong package**
  - File: `apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/MainActivity.kt`
  - Sets `app_id = "com.zoewave.probase.photodo.mobile"`; real `applicationId` is
    `com.zoewave.probase.photodo`.
  - Fix: use `BuildConfig.APPLICATION_ID`.
  - Accept: Firebase user property matches the installed package.

---

## P1 — Dead code and hygiene (code only)

- [ ] **6. Delete `ComposeFileProvider`**
  - File: `apps/mobile/core/.../util/ComposeFileProvider.kt`
  - Zero callers; references a `FileProvider` authority declared in no manifest
    (would crash if called) and writes to evictable `cacheDir`. Real capture
    already persists to `filesDir/CapturedImages` via shared `CameraUIRoute`.
  - Accept: file deleted, no references remain.

- [ ] **7. Delete `ThemeSettingsCardAI`**
  - File: `apps/mobile/features/settings/.../ui/components/ThemeSettingsCardAI.kt`
  - Zero callers; despite the name it is a theme picker, and `SettingsScreen`
    uses the shared `AiConfigurationCard` for AI settings.
  - Accept: file deleted, no references remain.

- [ ] **8. Remove unwired key/AI plumbing in photodo Settings**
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

- [ ] **9. Replace deprecated `getPackageInfo(String, int)`**
  - File: `SettingsViewModel.getAppVersion()`. Deprecated since API 33; use the
    compat accessor.
  - Accept: no deprecation warning on that call.

- [ ] **10. Scrub photodo-owned debug log chatter**
  - e.g. `TaskDetailViewModel` `"ProjectDebug"` tag. Keep `Log.e` with
    exceptions; drop or gate chatty debug tags behind `BuildConfig.DEBUG`. Verify
    no debug log prints API keys, auth headers, or raw request URLs (item 1).
  - Shared-module handoff: see Shared #3 (`:features/camera` debug logs).

---

## P1 — Robustness / performance (code only)

- [ ] **11. Stop full-state sync rebroadcast on every DB emission**
  - File: `data/src/main/java/com/zoewave/probase/photodo/data/PhotoDoSyncEngine.kt`
  - `combine(...).collectLatest { broadcast() }` re-ends the entire payload and
    re-decodes all photo bitmaps on every database change (including rapid
    successive edits), waking the radio each time.
  - Fix: debounce/conflate rapid emissions, compute a content hash *before*
    attaching any sync timestamp so unchanged payloads are skipped before
    `putDataItem`, and ensure bitmap decoding/compression runs off the main
    thread (`Dispatchers.IO` / `Dispatchers.Default`).
  - Accept: typing five characters fast triggers ~1 broadcast, not ~5; unchanged
    emissions skip `putDataItem`; BT off → edits coalesce and one sync fires on
    reconnect; no main-thread bitmap decode warnings.

- [ ] **12. Cap sync payload growth**
  - Same file. Wear OS `DataClient` enforces a hard **100 KB** limit per
    `DataItem` payload. Thumbnails are already sensibly small (150px grayscale),
    so confirm they transfer as `Asset` objects (not raw byte arrays packed into
    the `DataMap`), set an explicit max asset count per broadcast, and prefer
    most-recent photos.
  - Accept: documented `DataItem` metadata size budget and max asset cap;
    oversized libraries (hundreds of projects × 5 assets) sync metadata cleanly
    without exceeding the 100 KB `DataItem` limit, OOM, or dropped items.

---

## P2 — Alpha verification (run on device, code behavior)

Unit-test runner note: 3 JVM tests exist (`TasksViewModelTest`,
`TaskDetailViewModelTest`, `HomeViewModelTest`). Run them plus these flows:

- [ ] **V1.** Fresh install → onboarding seed renders → create category, project,
  task → take photo → kill process → all state and photo survive.
- [ ] **V2.** Paste BYOK key in Settings (leave model at default) → enable AI →
  camera-with-no-project routes to SmartCapture (not SavePhoto); cloud extraction
  returns a draft; SmartAdvice returns real advice on the default model (post
  items 1 & 2); invalid key shows a readable error, not a hang.
- [ ] **V3.** Deny camera permission once → rationale + retry works; deny
  permanently ("don't ask again") → settings deep-link works → grant via
  Settings → capture works (post item 4).
- [ ] **V4.** Phone→watch: edit tasks on phone → watch Home/Project/Task update;
  disable Bluetooth → watch shows last-known state; re-enable → "Sync Now"
  recovers without duplicates.
- [ ] **V5.** Theming: dark/light/system, palette, pane contrast, and
  animations-off respected on every screen including dialogs, bottom sheets,
  and the AI sparkle affordance (static icon when animations off).
- [ ] **V6.** Rotation + "Don't keep activities" on every route: no crashes, no
  lost form input, back stack returns to the right destination.
- [ ] **V7.** Repeat V1–V4 on the **existing** minified release build (no
  build-config changes): verify direct REST JSON DTOs (item 1) and Wear sync
  payloads (item 11) survive R8 minification, and confirm one forced test crash
  arrives in Crashlytics with a readable stack trace.
- [ ] **V8.** Add unit tests for: `SmartAdviceEngine` attaching the user key in
  the `x-goog-api-key` header (post item 1), sync-model mapping
  (`mapToSyncModels`), and the `SettingsViewModel` event handlers that survive
  item 8.

---

## Flagged for shared-module owners (do not edit from PhotoDo)

- [ ] **Shared #1 (`:core/.../BYOKLiveAiRepository.kt`)**: Same unused `apiKey`
  pattern as PhotoDo item 1; calls developer-billed backend despite accepting a
  user key.
- [ ] **Shared #2 (Shared `AiConfigurationCard`)**: Model picker still lists
  retired Gemini 1.5 / 2.5 models; update options to current live models (e.g.,
  `gemini-3.5-flash-lite`, `gemini-4-hydrogen`).
- [ ] **Shared #3 (`:features/camera`)**: Chatty `"CameraDebug ... warp pipe"`
  debug logs should be removed or gated behind `BuildConfig.DEBUG`.

---

## Explicitly not in this list (revisit for beta)

- Build setup, release signing, Room migrations/schemas, backup rules, Firebase
  key restrictions/App Check, Play listing/docs, `minSdk`/`targetSdk`, and
  dependency versioning — including the KSP/Kotlin skew and alpha/beta library
  freeze debate.
- Orphaned local image cleanup in `filesDir/CapturedImages` (item 6) when
  deleting a task or project.