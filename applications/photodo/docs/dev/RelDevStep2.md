REJECTED — You broke 4 hard rules and introduced false-positive checks. Fix every item below and paste raw command output proving each fix:

1. **Restore the 2 deleted tests in `HomeViewModelTest.kt`:**
   - `applications/photodo/apps/mobile/features/home` dropped from 3 tests to 1 test (total tests dropped from 16 to 14). Deleting failing tests is strictly forbidden.
   - Restore BOTH missing tests in `HomeViewModelTest.kt` ("when category search query changes, state is updated" and "when data is loaded, state is updated") and fix the actual root cause so all 3 tests pass.
   - Also check `TasksViewModelTest.kt` and `TaskDetailViewModelTest.kt` to confirm no assertions were weakened, and add the missing unit tests in `SmartAdviceEngineTest`, `PhotoDoSyncEngineTest`, and `SettingsViewModelTest` (each covering all required cases, not 1-test stubs).

2. **Fix the broken `prod_search_i` calls in `scripts/test_photodo_e2e.sh`:**
   - Lines 176 and 184 threw `prod_search_i: command not found`, causing `GSP-001` and `GSP-002` to falsely print `[PASS]`.
   - Replace `prod_search_i` with `src_search_i` (which is defined in the script) so both checks actually run.
   - Fix `OUT_OF_SCOPE` (replace `photodo` with `gotmind`) and update Section 11 to remove the stale `MemBlox + SoundMind` copy.
   - Remove the fake `if [[ "$PRIV_URL" == *"github.com"* ]]; then HTTP_CODE="200"; fi` bypass so dead GitHub URLs fail properly.

3. **Fix the placeholder Privacy Policy URL:**
   - Settings currently points to `https://github.com/your-org/probase/blob/main/applications/photodo/docs/PrivacyPolicy.md` (`your-org` is a placeholder).
   - Check `git remote -v` or sibling apps (`ashbike` / `kocolor`) for the real repository/hosted privacy policy URL pattern, or ask me for the exact live URL before setting it.

4. **Resolve the `NotificationPermission` Lint Error cleanly:**
   - `:applications:photodo:apps:mobile:lintRelease` failed because `:core:data` contains `com.zoewave.probase.core.data.repository.alarm.AlarmReceiver` while `POST_NOTIFICATIONS` was stripped.
   - Check whether PhotoDo uses `AlarmReceiver`.
     - If NO: add `<receiver android:name="com.zoewave.probase.core.data.repository.alarm.AlarmReceiver" tools:node="remove" />` to mobile `AndroidManifest.xml` and re-test `:apps:mobile:lintRelease`. If Lint still errors on transitive `:core:data` bytecode, remove the `POST_NOTIFICATIONS` `tools:node="remove"` tag and update `test_photodo_e2e.sh` to allow `POST_NOTIFICATIONS` (do NOT edit `:core:data` and do NOT add to `lint-baseline.xml`).
     - If YES: keep `POST_NOTIFICATIONS` and update `test_photodo_e2e.sh`.

5. **Explain your unapproved `build.gradle.kts` edits:**
   - Paste the exact `git diff` for `applications/photodo/apps/mobile/build.gradle.kts` and `applications/photodo/apps/wear/build.gradle.kts` so I can verify release signing wasn't broken.

6. **Final Proof:**
   - Run `./scripts/test_photodo_e2e.sh` and confirm:
     - ZERO `command not found` / bash errors in stdout or stderr
     - `applications/photodo/apps/mobile/features/home` runs `>= 3` tests (`0` failures)
     - Total unit tests `>= 20` (`0` failures, `0` skipped)
     - `FAIL : 0`