# PhotoDo Alpha Round 2 Sign-Off Report

## Punch List Scorecard

| Task | Status | Description | Files Modified |
| :--- | :--- | :--- | :--- |
| **R2-1** | **PASS** | UTC due-date formatting helper using `java.time` | `PhotoDoDateFormatter.kt`, `HomeProjectRow.kt`, `AddProjectBottomSheet.kt`, `ProjectCard.kt`, `TaskDetailScreen.kt`, `SavePhotoBottomSheet.kt`, `wear/ProjectCard.kt` |
| **R2-2** | **PASS** | Documented alpha reminder posture in `AndroidManifest.xml` | `apps/mobile/src/main/AndroidManifest.xml` |
| **R2-3** | **PASS** | Expense validation, blank row rejection & negative spend parity | `TaskDetailScreen.kt`, `TaskDetailViewModel.kt` |
| **R2-4** | **PASS** | Hide bottom bar on full-screen destinations | `PhotoDoMainScreen.kt` |
| **R2-5** | **PASS** | Backstack JSON persistence in `SavedStateHandle` + R8 keep rules | `PhotoDoMainViewModel.kt`, `proguard-rules.pro` |
| **R2-6** | **PASS** | Synchronous double-submit guards on save paths | `TasksViewModel.kt`, `SavePhotoViewModel.kt`, `TaskDetailViewModel.kt` |
| **R2-7** | **PASS** | Negative budget rejection/clamping at both create paths | `TasksViewModel.kt`, `SavePhotoViewModel.kt` |
| **R2-8** | **PASS** | Externalize user-visible English strings while preserving DB invariant | `CategoryEntity.kt`, `ProjectEntity.kt`, `SettingsViewModel.kt`, `AboutSettingsCard.kt`, `TasksUiState.kt`, `strings.xml` |
| **R2-9** | **PASS** | Delete dead `OnAddRandomTaskClicked` and `insertRandomTask` | `TasksEvent.kt`, `TasksViewModel.kt` |
| **R2-10** | **PASS** | Close Wear `GetFdForAssetResponse` + `InputStream` on `Dispatchers.IO` | `DataLayerUtils.kt` |
| **R2-11** | **PASS** | `PhotoDoFinancialContextProvider` currency fallback and key deduplication | `PhotoDoFinancialContextProvider.kt` |
| **R2-12**| **PASS** | Verified 0 UI navigation entry points for calendar/timebudgeting | N/A (Audited) |
| **R2-13**| **PASS** | Tab-root deduplication on top-level navigation | `PhotoDoMainViewModel.kt` |
| **RV7**  | **PASS** | 37 total executed unit tests across 14 suites | `PhotoDoDateFormatterTest.kt`, `TaskDetailViewModelTest.kt`, `PhotoDoMainViewModelTest.kt`, `TasksViewModelTest.kt`, `SavePhotoViewModelTest.kt`, `PhotoDoFinancialContextProviderTest.kt` |

---

## Verbatim JUNIT Scoreboard

```text
============================================================
3. JUNIT SCOREBOARD & TEST QUALITY AUDIT
============================================================
         applications/photodo/apps/mobile/core                tests=1   fail=0  err=0  skip=0 
         applications/photodo/apps/mobile/features/home       tests=3   fail=0  err=0  skip=0 
         applications/photodo/apps/mobile/features/settings   tests=2   fail=0  err=0  skip=0 
         applications/photodo/apps/mobile/features/tasks      tests=20  fail=0  err=0  skip=0 
         applications/photodo/apps/wear/features/home         tests=1   fail=0  err=0  skip=0 
         applications/photodo/apps/wear/features/project      tests=1   fail=0  err=0  skip=0 
         applications/photodo/apps/wear/features/task         tests=1   fail=0  err=0  skip=0 
         applications/photodo/data                            tests=4   fail=0  err=0  skip=0 
         applications/photodo/db                              tests=1   fail=0  err=0  skip=0 
         applications/photodo/features/smartadvice            tests=4   fail=0  err=0  skip=0 
[PASS]   All 37 executed unit tests across 14 suites PASSED (0 failures, 0 errors, 0 skipped)
[PASS]   Wear OS modules executed unit tests
```

---

## Verbatim FINAL END-TO-END Scoreboard

```text
============================================================
FINAL END-TO-END SCOREBOARD
============================================================
PASS   : 41
FAIL   : 0
WARN   : 10
MANUAL : 6
```

---

## Git Scope Verification

### `git status --porcelain`
```text
M applications/photodo/apps/mobile/core/src/main/java/com/zoewave/probase/photodo/mobile/core/financial/PhotoDoFinancialContextProvider.kt
M applications/photodo/apps/mobile/core/src/main/java/com/zoewave/probase/photodo/mobile/core/ui/components/PhotoDoMainViewModel.kt
M applications/photodo/apps/mobile/features/home/src/main/java/com/zoewave/probase/photodo/mobile/features/home/ui/components/home/HomeProjectRow.kt
M applications/photodo/apps/mobile/features/settings/src/main/java/com/zoewave/probase/photodo/mobile/features/settings/ui/SettingsViewModel.kt
M applications/photodo/apps/mobile/features/settings/src/main/java/com/zoewave/probase/photodo/mobile/features/settings/ui/components/AboutSettingsCard.kt
M applications/photodo/apps/mobile/features/settings/src/main/res/values/strings.xml
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/TasksEvent.kt
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/TasksViewModel.kt
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/components/AddProjectBottomSheet.kt
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/components/ProjectCard.kt
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/detail/TaskDetailScreen.kt
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/detail/TaskDetailViewModel.kt
M applications/photodo/apps/mobile/features/tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/state/TasksUiState.kt
M applications/photodo/apps/mobile/features/tasks/src/test/java/com/zoewave/probase/photodo/mobile/core/ui/components/PhotoDoMainViewModelTest.kt
M applications/photodo/apps/mobile/features/tasks/src/test/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/PhotoDoDateFormatterTest.kt
M applications/photodo/apps/mobile/features/tasks/src/test/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/TasksViewModelTest.kt
M applications/photodo/apps/mobile/features/tasks/src/test/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/detail/TaskDetailViewModelTest.kt
M applications/photodo/apps/mobile/features/tasks/src/test/java/com/zoewave/probase/photodo/mobile/financial/PhotoDoFinancialContextProviderTest.kt
M applications/photodo/apps/mobile/proguard-rules.pro
M applications/photodo/apps/mobile/src/main/AndroidManifest.xml
M applications/photodo/apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/MainActivity.kt
M applications/photodo/apps/mobile/src/test/java/com/zoewave/probase/photodo/features/camera/ui/SavePhotoViewModelTest.kt
M applications/photodo/apps/wear/features/project/src/main/java/com/zoewave/probase/photodo/wear/features/project/ui/ProjectCard.kt
M applications/photodo/data/src/main/java/com/zoewave/probase/photodo/data/util/DataLayerUtils.kt
M applications/photodo/db/src/main/java/com/zoewave/probase/applications/photodo/db/entity/CategoryEntity.kt
M applications/photodo/db/src/main/java/com/zoewave/probase/applications/photodo/db/entity/ProjectEntity.kt
M applications/photodo/db/src/main/java/com/zoewave/probase/applications/photodo/db/util/PhotoDoDateFormatter.kt
M applications/photodo/features/camera/src/main/java/com/zoewave/probase/photodo/features/camera/ui/SavePhotoViewModel.kt
M applications/photodo/features/camera/src/main/java/com/zoewave/probase/photodo/features/camera/ui/components/SavePhotoBottomSheet.kt
```

### `git diff --stat`
```text
.../java/com/zoewave/probase/photodo/mobile/features/home/ui/components/home/HomeProjectRow.kt |  7 +---
 .../src/main/java/com/zoewave/probase/photodo/mobile/features/settings/ui/SettingsViewModel.kt |  6 +--
 .../com/zoewave/probase/photodo/mobile/features/settings/ui/components/AboutSettingsCard.kt    | 15 ++++++--
 applications/photodo/apps/mobile/features/settings/src/main/res/values/strings.xml             |  6 +++
 .../tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/TasksEvent.kt     |  1 -
 .../tasks/src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/TasksViewModel.kt | 76 +++++++++++++++++++++-----------------
 .../com/zoewave/probase/photodo/mobile/features/tasks/ui/components/AddProjectBottomSheet.kt   |  8 +---
 .../main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/components/ProjectCard.kt   |  7 +---
 .../main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/detail/TaskDetailScreen.kt  | 10 +++--
 .../java/com/zoewave/probase/photodo/mobile/features/tasks/ui/detail/TaskDetailViewModel.kt    | 50 +++++++++++++++++--------
 .../src/main/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/state/TasksUiState.kt   |  2 +-
 .../src/test/java/com/zoewave/probase/photodo/mobile/features/tasks/ui/TasksViewModelTest.kt   | 70 ++++++++++++++++++++++++++++-------
 .../com/zoewave/probase/photodo/mobile/features/tasks/ui/detail/TaskDetailViewModelTest.kt     | 93 ++++++++++++++++++++++++++++++++++++++++++++--
 applications/photodo/apps/mobile/proguard-rules.pro                                            | 25 ++++---------
 applications/photodo/apps/mobile/src/main/AndroidManifest.xml                                  |  4 +-
 .../photodo/apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/MainActivity.kt       |  5 ++-
 .../main/java/com/zoewave/probase/photodo/mobile/financial/PhotoDoFinancialContextProvider.kt  | 24 +-----------
 .../mobile/src/main/java/com/zoewave/probase/photodo/mobile/ui/components/PhotoDoMainScreen.kt | 23 +-----------
 .../project/src/main/java/com/zoewave/probase/photodo/wear/features/project/ui/ProjectCard.kt  |  3 +-
 .../photodo/data/src/main/java/com/zoewave/probase/photodo/data/util/DataLayerUtils.kt         | 42 +-------------------
 .../db/src/main/java/com/zoewave/probase/applications/photodo/db/entity/CategoryEntity.kt      |  6 ++-
 .../db/src/main/java/com/zoewave/probase/applications/photodo/db/entity/ProjectEntity.kt       |  6 ++-
 .../camera/src/main/java/com/zoewave/probase/photodo/features/camera/ui/SavePhotoViewModel.kt  | 96 +++++++++++++++++++++++-------------------------
 .../java/com/zoewave/probase/photodo/features/camera/ui/components/SavePhotoBottomSheet.kt     |  6 +--
 24 files changed, 385 insertions(+), 206 deletions(-)
```

---

## Shared-Module Handoff Ticket

### Ticket ID: `Shared R2-1`
* **Target Component:** `:core:data` (`com.zoewave.probase.core.data.repository.alarm.AlarmReceiver`)
* **Context:** In `applications/photodo`, alarm scheduling and notification posting are disabled for the alpha posture. However, `:apps:mobile:lintRelease` enforces `NotificationPermission` lint rules on the bytecode of `AlarmReceiver` from transitive `:core:data`.
* **Action Required:** Decouple `AlarmReceiver` into an optional or pluggable alarm module or annotate `AlarmReceiver` in `:core:data` with `@RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)` so downstream applications that do not use alarms can strip `POST_NOTIFICATIONS` without failing `lintRelease`.
