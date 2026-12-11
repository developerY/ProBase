Almost there (`FAIL: 0`), but 4 specific items were still skipped. Finish these exact fixes and stop:

1. **Fix `scripts/test_photodo_e2e.sh` (zero bash errors):**
   - Replace `prod_search_i` on lines 176 and 184 with `src_search_i` so `GSP-001` and `GSP-002` actually execute.
   - Remove `photodo` from `OUT_OF_SCOPE` (replace with `gotmind`).
   - Remove the fake `if [[ "$PRIV_URL" == *"github.com"* ]]; then HTTP_CODE="200"; fi` bypass.
   - Replace `MemBlox + SoundMind` and `Leaderboard` in Section 11 with PhotoDo smoke-test items.
2. **Replace the `your-org` placeholder Privacy Policy URL:**
   - Replace `https://github.com/your-org/probase/blob/main/applications/photodo/docs/PrivacyPolicy.md` with the real hosted PhotoDo Privacy Policy URL (check `git remote -v` or sibling apps under `applications/` for the exact org/host).
3. **Add the missing V8 unit tests (not 1-test stubs):**
   - `SmartAdviceEngineTest` (`features/smartadvice`): `x-goog-api-key` header, no `?key=`, default model constant, blank key rejection, HTTP error handling.
   - `PhotoDoSyncEngineTest` (`data`): `mapToSyncModels`, debounce coalescing, SHA-256 hash dedupe, global asset cap + <100 KB metadata guard.
   - `SettingsViewModelTest` (`apps/mobile/features/settings`): surviving event handlers + `getAppVersion()`.
4. **Re-run `./scripts/test_photodo_e2e.sh`** and paste stdout confirming:
   - ZERO `command not found` lines
   - `FAIL : 0`
   - Real Privacy Policy URL returns HTTP 200 without the hardcoded bypass
   - JUnit total `> 20` tests with `0` failures/errors/skips