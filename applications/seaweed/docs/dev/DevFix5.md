# Surgical Pre-Upload Fix: R3-003, R3-006/007, R3-008 & R3-001 (2 Checkpoints Only)

You are fixing ONLY 4 specific pre-upload blockers in `applications/seaweed` so we can sign and upload Mobile Internal Testing (`0.1.0-alpha01`).

## 🚨 STRICT RULES (READ FIRST)
1. **READ BEFORE EDITING.** Always read the full surrounding section (at least ±30 lines) of every file before modifying it. Never insert a `const val` under `@Composable` or put `<service>`/`<activity>` tags outside `<application>`.
2. **STOP AT CHECKPOINT 1.** Do NOT start Part 2 until Part 1 compiles cleanly and you get user approval (`"Proceed to Part 2"`).
3. **DO NOT TOUCH SIBLING APPS.** Only modify files under `applications/seaweed/`.
4. **NO `fallbackToDestructiveMigration()`.** Use an explicit Room migration for R3-001.
5. **NEVER CLAIM DONE WITHOUT RUNNING THE EXACT COMMANDS.** Paste the literal terminal output of every required command.

---

## PART 1: Remove Stripe Completely (`R3-003`) + Fix Privacy URL & Data Safety Guide (`R3-006`, `R3-007`)

### Task 1A — Complete Stripe Removal (`R3-003`)
Read these files first, then clean them up:
1. `applications/seaweed/apps/mobile/features/transaction/build.gradle.kts`: remove the Stripe SDK dependency (around line 26).
2. `applications/seaweed/apps/mobile/features/transaction/.../AddTransactionUiRoute.kt`: remove all Stripe imports, the PaymentSheet/launcher reference, the hardcoded `"pi_test_123_secret_abc"` string, and the dead "Pay with Stripe" button/UI block.
3. `applications/seaweed/apps/mobile/features/transaction/src/main/res/values/strings.xml`: remove the unused `pay_with_stripe` string.
4. `applications/seaweed/apps/mobile/src/main/res/values/strings.xml`: rewrite `third_party_desc` so it no longer mentions Stripe or Google Pay (state Firebase Analytics/Crashlytics and Google Play Services only, matching `docs/legal/PrivacyPolicy.md`).
5. `applications/seaweed/apps/mobile/src/main/AndroidManifest.xml`: remove any dead `<service ... com.stripe.android... tools:node="remove" />` line if Stripe is no longer on the classpath (verify `lintRelease` passes with 0 errors).

### Task 1B — Update In-App Privacy URL (`R3-006`) & Data Safety Guide (`R3-007`)
1. Open `applications/seaweed/apps/mobile/features/settings/.../SettingsUiRoute.kt` and update ONLY the value of `PRIVACY_POLICY_URL` (leave its declaration at top-level below `import`s—do NOT move it near `@Composable`):
   ```kotlin
   private const val PRIVACY_POLICY_URL =
       "[https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md](https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md)"
   ```
2. Open `applications/seaweed/docs/publishing/GooglePlaySubmissionGuide.md` (§2 Data Safety):
   - Change the data-collection answer from `"No"` to truthfully declare **Firebase Analytics** (app interactions/diagnostics), **Firebase Crashlytics** (crash logs), and **optional ephemeral cloud AI receipt text processing** (PII-redacted, encrypted in transit via HTTPS, not used to train models), with local-first device storage and the `DataDeletion.md` path.
   - Check `applications/seaweed/docs/publishing/PlayStore.md` and soften any absolute `"No central servers"` phrasing to match (`"Local-first storage; optional cloud AI processes redacted receipt text in transit"`).

### 🛑 CHECKPOINT 1 (STOP HERE AND WAIT FOR APPROVAL)
Run ALL FOUR commands and paste their exact output:
```bash
grep -rnE 'Stripe|PaymentSheet|pi_test' applications/seaweed --exclude-dir=build --exclude-dir=docs || echo "STRIPE_CLEAN"
./gradlew :applications:seaweed:apps:mobile:features:transaction:compileDebugKotlin :applications:seaweed:apps:mobile:features:settings:compileDebugKotlin
./gradlew :applications:seaweed:apps:mobile:lintRelease :applications:seaweed:apps:mobile:bundleRelease
```
Confirm:
- `STRIPE_CLEAN` printed (0 matches).
- All Gradle tasks PASSED.
- Report the new `mobile-release.aab` file size (it should shrink noticeably without Stripe).

Write: **"Part 1 complete. Ready for approval to start Part 2."** and STOP.

---

## PART 2: Fix Category Resolvers (`R3-008`) & Room v1→v2→v3 Upgrade Migration (`R3-001`)

### Task 2A — Harden Category Resolvers (`R3-008`)
Read `AddTransactionViewModel.kt`, `SmartReceiptViewModel.kt`, and `CategoryRepository.kt` first:
1. In BOTH `AddTransactionViewModel.kt` and `SmartReceiptViewModel.kt`, update `resolveCategoryId(input: String)`:
   - **Step 1:** Check `categoryRepository.getCategoryById(input.trim())` FIRST. If found, return that exact `category.id`.
   - **Step 2:** Check `categoryRepository.getCategoryByName(input.trim())` (case-insensitive). If found, return that `category.id`.
   - **Step 3:** Map common AI/pipeline fallback tokens (e.g., `"uncategorized"`, `"general"`, `"general_id"`, `"other"`, `"misc"`, `"misc_id"`) to an existing canonical seeded category ID (such as the seeded "Other"/"Miscellaneous" category—or map `"coffee"`/`"dining"`/`"restaurant"` to the seeded food/dining category if present) instead of minting junk categories.
   - **Step 4:** Only create a new `CategoryEntity` if the user explicitly typed a new custom category name (never mint a category whose name looks like a raw ID or UUID).
2. In `AddTransactionViewModel.kt` (and its UI consumer), ensure `recentCategories` displays human-readable **category names** (e.g., `Pair<String, String>` / `Category` object) while passing the real `category.id` when tapped.

### Task 2B — Fix Room v1→v2→v3 `user_settings` Upgrade Crash (`R3-001`)
Read `SeaweedDatabase.kt`, `UserSettingsEntity.kt`, and `DatabaseModule.kt` first so you use the **exact** table name and column definitions:
1. Keep `MIGRATION_1_2` intact, and bump `@Database(version = 3)` in `SeaweedDatabase.kt`.
2. Add an explicit `MIGRATION_2_3 = object : Migration(2, 3)` in `DatabaseModule.kt` and register `.addMigrations(MIGRATION_1_2, MIGRATION_2_3)` on the Room builder.
3. Inside `MIGRATION_2_3`, rebuild `user_settings` using the standard SQLite table-recreation pattern so any leftover `currency` column from v1 is cleanly dropped without failing on either v1→v2→v3 OR v2→v3 upgrades:
   - `CREATE TABLE user_settings_new (...)` matching `UserSettingsEntity`'s EXACT columns, types, nullability, defaults, and primary key.
   - `INSERT INTO user_settings_new (<exact_current_columns>) SELECT <exact_current_columns> FROM user_settings` (listing ONLY the current columns that exist in `UserSettingsEntity`, NOT `currency`).
   - `DROP TABLE user_settings`
   - `ALTER TABLE user_settings_new RENAME TO user_settings`
4. Write a unit test (or Room migration test if `MigrationTestHelper` is configured) verifying the `MIGRATION_2_3` SQL executes cleanly against a v1-shaped `user_settings` table containing a stale `currency` column AND against a v2-shaped table without `currency`.

### 🛑 CHECKPOINT 2 (FINAL VERIFICATION)
Run ALL commands and paste their exact output:
```bash
./gradlew :applications:seaweed:database:testDebugUnitTest :applications:seaweed:apps:mobile:testDebugUnitTest
./scripts/test_seaweed_e2e.sh
```
Do NOT respond until `./scripts/test_seaweed_e2e.sh` prints **`FAIL : 0`**. Paste:
1. Section 6 (Privacy Policy URL check).
2. Section 8 (New `mobile-release.aab` size & 16 KB check).
3. Section 10 (Manifest Snapshot confirming **zero** `com.stripe.android.*` components).
4. The Final Scoreboard (`FAIL : 0`).