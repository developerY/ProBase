HOLD — DO NOT MARK COMPLETE. Your summary failed the runbook verification rules ("Proof or it did not happen") and skipped required work. Fix every gap below and reply ONLY with raw command outputs and exact diffs:

1. **Scope Audit:** Run and paste the verbatim output of `git status --porcelain` and `git diff --stat`. If you modified ANY file outside `applications/photodo/**` and `scripts/test_photodo_e2e.sh` (including `build.gradle.kts` or shared `:core/*` / `:features/*`), stop and explain why.
2. **Task 10 (Missing):** Run `rg -n '\b(Log\.d|println)\s*\(|//\s*(TODO|FIXME)\b|ProjectDebug' applications/photodo/ --glob '!**/build/**' --glob '!**/src/test/**' --glob '!**/src/androidTest/**' --glob '*.kt'` and fix any remaining hits.
3. **Sync Payload Cap Bug (Task 12):** `50 projects × 20 tasks = 1,000 tasks` and `50 × 3 = 150 photos` can still exceed Wear OS `DataClient`'s hard 100 KB `DataItem` limit. Add:
   - A **global** max photo asset cap per broadcast (preferring most-recent photos),
   - A verified **byte-size check** ensuring serialized metadata stays strictly under 100 KB (e.g., <= 80 KB safety cap),
   - Proof that thumbnails use Wearable `Asset` objects and bitmap work runs on `Dispatchers.Default`/`IO`.
4. **Wearable Manifest Paths (Task 3):** Run `rg -n "/photodo/" applications/photodo/ --glob '!**/build/**'` and confirm `/photodo/request_sync` from the watch still reaches the phone handler without being filtered out.
5. **Phase 4 Unit Tests (Missing):** Paste the file paths and Gradle JUnit results for:
   - `SmartAdviceEngineTest` (`x-goog-api-key` header, no `?key=`, default model, blank key, HTTP error)
   - `PhotoDoSyncEngineTest` (`mapToSyncModels`, debounce coalescing, hash deduplication, 100 KB / asset cap)
   - `SettingsViewModelTest` (surviving events + `getAppVersion()`)
   - Wear OS ViewModel unit tests (`> 0` executed).
6. **Phase 5 & Phase 6 (Missing Proof):** Paste `git diff scripts/test_photodo_e2e.sh` AND run `./scripts/test_photodo_e2e.sh` (NO `--fast` flag). Paste the verbatim `JUNIT SCOREBOARD`, `MERGED RELEASE MANIFEST AUDIT`, `RELEASE AAB / 16 KB / R8`, and `FINAL END-TO-END SCOREBOARD` sections. `FAIL` must equal `0`.
7. **Restore `RelDev.md` if clobbered:** Check `git diff applications/photodo/docs/dev/RelDev.md`—if you overwrote prior documentation, restore it and write the sign-off report to `applications/photodo/docs/dev/AlphaSignOff.md` instead.