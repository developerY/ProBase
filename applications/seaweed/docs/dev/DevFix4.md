# Surgical Fix: Fix `AndroidManifest.xml` Lint Errors (`WrongManifestParent` & `MissingClass`)

Every single unit test and check now passes except 9 Lint errors in `applications/seaweed/apps/mobile/src/main/AndroidManifest.xml`. Fix ONLY this file.

1. **Read both files first:**
   - `applications/seaweed/apps/mobile/build/intermediates/lint_intermediate_text_report/release/lintReportRelease/lint-results-release.txt`
   - `applications/seaweed/apps/mobile/src/main/AndroidManifest.xml`

2. **Fix `applications/seaweed/apps/mobile/src/main/AndroidManifest.xml`:**
   - Remove any duplicate `<service ... tools:node="remove" />` entries.
   - Move ALL `<service ... tools:node="remove" />` and `<activity ... tools:node="remove" />` tags **inside `<application> ... </application>`** (never directly under `<manifest>`).
   - Keep `<uses-permission ... tools:node="remove" />` directly under `<manifest>`.
   - On every `<service>` or `<activity>` tag that uses `tools:node="remove"`, add `tools:ignore="MissingClass"` so Android Lint does not error on transitive runtime-only class names (and remove any `tools:node="remove"` line for components that are no longer pulled in at all).

3. **Verify Before Responding (MANDATORY):**
   Run:
   ```bash
   ./gradlew :applications:seaweed:apps:mobile:lintRelease :applications:seaweed:apps:mobile:bundleRelease
   ./scripts/test_seaweed_e2e.sh
   ```
   Do NOT respond until `lintRelease`, `bundleRelease`, and `./scripts/test_seaweed_e2e.sh` all pass with **`FAIL : 0`**. Paste Section 8 (AAB inspection) and the Final Scoreboard.