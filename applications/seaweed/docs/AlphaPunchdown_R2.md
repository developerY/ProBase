# Seaweed Alpha Punchdown List — R2 (re-verified)

Date: 2026-12-13. This is a fresh code-truth re-check of every item in
`docs/AlphaPunchdown.md` (R1, 2026-12-12, left untouched). Each item below
was verified by reading the current source, not by trusting commit
messages. Commits covered: `7abae1e4a`, `0215e1e12`, `8d239aa5d`,
`7880cfd4e`, plus uncommitted changes in `apps/mobile/build.gradle.kts`
and `MainActivity.kt`.

Headline: the tree is much closer. The build break is gone, test-data
controls are out of production, envelopes persist, and versions are
bumped. But several "done" claims in the fix commits are false against
the code (details inline), two new release blockers appeared (broken
v1→v2 migration, duplicate mobile/wear versionCode), and a test Stripe
payment button was found in the production Add flow.

Process note: run `./scripts/test_seaweed_e2e.sh` on a real machine until
`FAIL : 0` (Gradle cannot run in this review sandbox, so no build or
test was executed here). Treat the E2E scoreboard, not commit text, as
the done gate. Related task docs: `docs/dev/DevRel1.md` (phased plan),
`docs/dev/DevFix1.md` (E2E FAIL fixes), `docs/assesment.md` (R1 paste).

---

## Scoreboard: R1 items → R2 status

| ID | R1 item | R2 status |
|----|---------|-----------|
| ALPHA-001 | Hilt missing-binding break | CLOSED (worker + finance DAO deleted) |
| ALPHA-010 | Home test-data button | CLOSED (residue: NEW-013) |
| ALPHA-011 | Settings test-data + clear | CLOSED (residue: NEW-006) |
| ALPHA-012 | SQLCipher decision | DECIDED, docs open (see R2 docs) |
| ALPHA-013 | Backup rules | CLOSED |
| ALPHA-014 | Category delete/combine/add | STILL OPEN (claim false, see below) |
| ALPHA-015 | Category-ID resolution | PARTIAL (Add fixed, SmartReceipt open) |
| ALPHA-016 | Analytics year grouping | CLOSED |
| ALPHA-017 | Purge worker | CODE closed, claims open (see R2 docs) |
| ALPHA-018 | Fake reconciliation | PARTIAL (reconciler wired; log + scale open) |
| ALPHA-019 | Evidence files | CLOSED (+ Robolectric test) |
| ALPHA-030 | Room envelopes | PARTIAL (persisted; delete/MoveFunds open) |
| ALPHA-031 | Dead code | PARTIAL (affordability orphaned; residue) |
| ALPHA-032 | Wear story | DECIDED standalone, seeded; README open |
| ALPHA-033 | AI defaults | CLOSED (minor: two literals) |
| ALPHA-034 | Minor-unit math | OPEN (currency gone; float math remains) |
| ALPHA-035 | Correctness batch | PARTIAL (flags done; rest open) |
| ALPHA-050 | Hardcoded strings | OPEN |
| ALPHA-051 | ProGuard/baseline | PARTIAL (kocolor gone; SQLCipher keeps stay) |
| ALPHA-052 | Logging hygiene | OPEN (PII log line still present) |
| ALPHA-053 | God files | DEFERRED (opportunistic) |
| ALPHA-060 | Vacuous benchmark | CLOSED (deleted) |
| ALPHA-061 | Clock + aggregator tests | OPEN |
| ALPHA-062 | DAO/repo tests | OPEN (1 encryptor test exists) |
| ALPHA-063 | Smoke script | RE-RUN required |
| ALPHA-070 | Docs truth | PARTIAL (Store touched; rest stale) |
| ALPHA-071 | Pocket Money scope | DECIDED (deferred to Alpha 2) |
| Release | Versions/artifacts | PARTIAL (bumped; vCode clash, see NEW-002) |

Closed items need no further work and are not repeated below except
where residue moved to a NEW item.

---

## Remaining P1 (blocks alpha)

### ALPHA-014 — Category delete/combine still silently broken (R1 claim false)

- Files: `apps/mobile/features/home/.../CategoryGridRoute.kt` (lines
  ~112-146 — still passes `it.name`), `.../HomeViewModel.kt` (lines
  ~47-59), `database/.../CategoryDao.kt` (deletes `WHERE id = :id`).
- Current state: the route still sends category *names*; the new
  `categoryRepository.deleteCategory(...)` matches nothing, so delete is
  still a no-op. Combine reads two budgets into unused `Flow` vals and
  still drops the from-budget (no merge). Only `AddCategory` now works
  (always `WANT` + hardcoded 📦 icon — crude but functional).
- Fix: pass `CategoryOverview.id` through `DeleteCategory`/
  `CombineCategories` (rename the event fields to `categoryId`/`fromId`/
  `toId`); collect the budget Flows and save the merged limit to `to`
  before deleting `from`; let Add pick a type instead of forcing WANT.
- Acceptance: delete removes transactions + budget + entity; combine
  moves transactions and sums limits; grid shows the result; no orphan
  IDs in DB.

### ALPHA-015b — SmartReceipt still saves bogus category IDs

- File: `features/receiptcapture/.../SmartReceiptViewModel.kt` (line ~109:
  `categoryId = draft.category ?: "general_id"`).
- Fix: same resolve-or-create used by `AddTransactionViewModel`, honoring
  NEW-005 (check by ID first, then name).
- Acceptance: ALPHA-015 R1 criterion holds for the SmartReceipt flow too.

### ALPHA-018b — False Gear-8 log line still shipped

- File: `apps/mobile/features/transaction/.../AddTransactionViewModel.kt`
  (line ~327: "Generated 4 HMAC-SHA256 ... committed ... to SQLCipher DB").
- Fix: delete the block or rewrite it to describe the real save (plain
  `Transaction` insert). (Reconciler wiring from R1 is done; note it
  hardcodes `DocumentFamily.RECEIPT` — pass
  `extraction.detectedFamilies.firstOrNull()` instead.)
- Acceptance: no log line claims HMAC, SQLCipher, manifests, or
  `FinancialEventEntity` anywhere in `:data`, `:database`, or `:apps`.

### ALPHA-018c — Receipt amount ignores currency scale

- File: `AddTransactionViewModel.kt` (line ~234:
  `amountMinor / 100.0`).
- Fix: convert via `CurrencyAmount.toBigDecimal()` (scale-aware), then
  format. Same for any other `/ 100.0` on engine-sourced amounts.
- Acceptance: JPY/KWD/CLF receipt totals prefill exactly.

### ALPHA-034 — Float money math still pervasive (R1 "purged" claim false)

- Files: `data/.../FinancialRepository.kt` (lines ~30-48:
  `(x * 100).toLong()`), `BillsViewModel.kt` (~56, ~72),
  `BudgetViewModel.kt` (~35), display `/ 100.0` across Analytics/Bills/
  Budget UI.
- Fix: R1 fix stands — funnel conversions through `CurrencyUtils` at the
  UI boundary; `currency` field removal (done) means US-only, so say so
  in the listing (R2 docs). Display-only `/ 100.0` may stay if grep-clean
  and documented; `(Double*100).toLong()` on the write path must go.
- Acceptance: R1 criterion (no `* 100` outside `CurrencyUtils`/tests).

### ALPHA-030b — Envelope delete + MoveFunds still stubbed/broken

- Files: `features/spendingcontrol/.../EnvelopeViewModel.kt` (line ~71
  TODO), `.../domain/EnvelopeRepository.kt` (no delete/move API),
  `.../domain/InterventionFlowOrchestrator.kt` (lines ~60-64),
  `database/.../EnvelopeDao.kt` (`moveFunds` exists but unreachable).
- Current state: persistence works, but delete is still a TODO (the
  interface has no delete method, so the VM cannot implement it), and
  `MoveFunds` still only decrements the source. Mitigating: the dialog
  offers only Override/Cancel, so MoveFunds is unreachable from UI.
- Fix: add `deleteEnvelope(id)` to the repository + Room impl and wire
  the VM event; either wire `MoveFunds` to the atomic DAO method with a
  real target+amount, or delete the action end-to-end (event, dialog,
  orchestrator branch).
- Acceptance: delete round-trips and persists; no dead `MoveFunds` path.

### ALPHA-052 — PII still logged on the receipt path

- File: `AddTransactionViewModel.kt` (line ~253:
  `Log.d("AddTransactionVM", "Pipeline Result: ${...}")`; line ~256
  `Log.e` with raw exception).
- Fix: delete the dump or route a redacted summary through
  `PipelineGearLogger` (already debug-gated in `SeaweedApp`); scrub the
  error path of receipt text/amounts. Then run the R1 release-logcat
  check. (Also a `DevFix1.md` §3 item.)
- Acceptance: release logcat during a full receipt flow shows no
  amounts, merchants, dates, or receipt text.

---

## Remaining P2/P3

### ALPHA-035b — Correctness batch leftovers

- `BillsViewModel.AddExpense` still hardcodes `categoryId = "misc_id"`
  and ignores the picked category — thread a real picker through
  `AddBillDialog` (or reuse the ALPHA-014 resolver).
- `CashFlowEngine.daysUntilOverrun = 5` still hardcoded; awareness
  messages still English domain strings; `getHistoricalTrends()` still a
  placeholder — compute, externalize, or cut per R1.
- `AddTransactionViewModel` still injects unused `ReceiptOrchestrator`
  (zero call sites), still ignores `userComment`, still resets
  `transactionDate` to null, still assumes a 30-day month — remove/wire
  per R1. (`TransactionsViewModel` flags: done.)
- `RulesBasedClassifier` still 3 hardcoded merchants — keep only with an
  explicit POC comment + alpha note, or match real category IDs.
- `RoomEnvelopeRepository.updateSpentAmount` is read-modify-write
  without a transaction — use an atomic `UPDATE ... SET spentMinor =
  spentMinor + :delta` in the DAO.
- Acceptance: R1 ALPHA-035 criterion, minus the completed flags item.

### ALPHA-031b — Finish dead-code removal

- Delete orphaned `features/affordability/` sources (module already out
  of `settings.gradle.kts` and app deps; also a `DevFix1.md` §2 item).
- Delete empty leftover dirs: `data/.../finance/worker/`,
  `database/.../finance/`, `model/.../finance/benchmark/`.
- Remove the commented smartcamera import in
  `seaweedNavEntryProvider.kt` (line ~3).
- Acceptance: R1 ALPHA-031 criterion; `git status` clean of orphans.

### ALPHA-050/051b — Strings, ProGuard, baseline

- Move remaining hardcoded UI text to resources (CashFlow messages,
  Analytics `$%.2f` labels, Bills frequency/icon mapping). Debug-only
  dialog strings in `SettingsUiRoute` may stay; mark them.
- Remove stale SQLCipher keeps from `apps/mobile/proguard-rules.pro`
  (lines ~25-26; kocolor removal: done).
- Re-baseline `lint-baseline.xml` after this round; confirm the R8
  `@Serializable` Companion/`$$serializer` keeps `DevFix1.md` §5 asks
  for are present and sufficient via a release build.
- Acceptance: R1 ALPHA-050/051 criteria.

### ALPHA-061/062 — Injectable clock + tests (still missing)

- R1 scope stands: inject `Clock` into `FinancialRepository`,
  cash-flow, and analytics date logic; add the aggregator, grouping,
  repository, and DAO tests. Existing coverage: `:model` unit tests and
  `EvidenceFileEncryptionTest` (reviewed: real assertions on distinct
  outputs + cache cleanliness — good).
- Acceptance: R1 ALPHA-061/062 criteria.

---

## New issues found in R2 (NEW-001…)

### NEW-001 — P1: v1→v2 migration is incomplete, upgrades from v1 will crash

- Files: `database/.../di/DatabaseModule.kt` (`MIGRATION_1_2` only
  creates `envelopes`), `database/.../UserSettingsEntity.kt`
  (`currency` column removed after the migration was written),
  `SeaweedDatabase.kt` (version 2, no destructive fallback).
- Problem: Room validates the migrated schema. A v1 database still has
  the `currency` column in `user_settings`, so migration validation
  fails ("didn't properly handle") and the app crashes on launch for
  anyone upgrading. Fresh installs are unaffected.
- Fix: bump to version 3 with `MIGRATION_2_3` that drops/recreates
  `user_settings` without `currency` (or `ALTER TABLE ... DROP COLUMN`
  where supported), keeping `MIGRATION_1_2`; or, alpha-only, restore
  `fallbackToDestructiveMigration()` with a comment + alpha note.
- Acceptance: install v1 build, seed data, upgrade to current: no
  crash, data (or documented wipe) as decided.

### NEW-002 — P1: mobile and wear share versionCode 5

- Files: `apps/mobile/build.gradle.kts`, `apps/wear/build.gradle.kts`
  (both `versionCode = 5`, `0.1.0-alpha01`).
- Problem: Play rejects duplicate version codes across form factors in
  one release; previously they were 3 vs 4.
- Fix: adopt a split scheme (e.g. mobile `5`, wear `50005`; or wear 6)
  and document it in the release checklist.
- Acceptance: both AABs upload to one Internal-track release.

### NEW-003 — P1: test Stripe payment button in the production Add flow

- Files: `apps/mobile/features/transaction/.../AddTransactionUiRoute.kt`
  (lines ~231-235, ~332-336, ~494-522; hardcoded
  `"pi_test_123_secret_abc"`), `.../transaction/build.gradle.kts`
  (line ~26, still depends on `:features:payment:stripe`),
  `apps/mobile/src/main/AndroidManifest.xml` (wallet `meta-data`).
- Current state: in committed code the button is live with a test
  secret; the uncommitted `MainActivity` edit removes the provider, so
  the button silently disables (`LocalStripeLauncher` defaults null)
  but the dep, code, secret, and manifest flag remain.
- Fix (finish `DevFix1.md` §4): decide ship-or-cut. Either remove the
  dep + UI + secret + manifest flag entirely, or implement a real
  (non-test) flow behind correct entitlements. Never ship a test
  secret, live or disabled.
- Acceptance: no `pi_test`, no Stripe dep, no wallet flag — or a real,
  reviewed payment flow; E2E manifest snapshot clean.

### NEW-004 — P1: land or revert the uncommitted Stripe-removal WIP

- Files: `apps/mobile/build.gradle.kts` (assetPacks + Stripe dep
  removed), `MainActivity.kt` (provider removed; stale "Register
  Stripe EARLY" comment left; now-unused `envelopeRepository`
  injection + `Envelope`/`EnvelopePriority` imports).
- Fix: complete NEW-003, delete the stale comment/imports/injection,
  and commit; or revert to the committed state. Do not leave the tree
  half-migrated.
- Acceptance: tree builds from a clean checkout; no Stripe references
  outside the decided scope; `git status` clean.

### NEW-005 — P2: category resolver creates junk categories

- File: `AddTransactionViewModel.kt` (`resolveCategoryId`, ~line 349).
- Problem: lookup is by-name only, so an existing *ID* (e.g. picked
  from `recentCategories`, which currently lists IDs, not names) mints
  a duplicate category named after the ID. Receipt `categoryId` values
  (`"uncategorized"`, `"coffee"`, ...) that match no real name also
  mint junk on first save.
- Fix: check `getCategoryById` first, then `getCategoryByName`; map the
  pipeline's fixed category IDs to real category IDs explicitly;
  show names (not IDs) in suggestions.
- Acceptance: no category whose name equals another category's ID;
  receipt saves reuse canonical IDs.

### NEW-006 — P2: "Clear All Local Data" under-clears vs its own dialog

- Files: `SettingsViewModel.kt` (~69-74), `SettingsUiRoute.kt` (~203).
- Problem: only transactions + settings are wiped; envelopes, budgets,
  recurring expenses, and created categories survive, contradicting
  the dialog ("transactions, envelopes, and settings").
- Fix: extend clearing to every repository/DAO (or wipe + reseed
  defaults), or narrow the dialog text to what is actually cleared.
- Acceptance: post-clear state equals the documented promise; app
  usable without reinstall.

### NEW-007 — P2: duplicate Store listing + empty Release.md

- Files: `docs/publishing/Store.md` and `docs/publishing/PlayStore.md`
  are byte-identical; `docs/publishing/Release.md` is empty (0 lines).
- Fix: keep one listing, delete the other (update references); either
  write `Release.md` (track, versioning scheme per NEW-002, upload
  steps) or delete it.
- Acceptance: one listing source of truth; no empty placeholder docs.

### NEW-008 — P2: wear release signing dropped — confirm intent

- File: `apps/wear/build.gradle.kts` (`buildTypes.release` is now
  empty; `signingConfigs.release` block retained but unreferenced).
- Fix: confirm the Studio-signing flow covers wear; either re-attach
  the config or delete the dead block and document "Studio signs
  both AABs" in `Release.md`/checklist.
- Acceptance: documented signing path produces signed mobile + wear
  AABs (see release checklist).

### NEW-009 — P2: `collectAsState()` in three screens (lifecycle risk)

- Files: `SmartReceiptScreen.kt:38`, `CashFlowScreen.kt:59`,
  `EnvelopeManagementUiRoute.kt:44`. (Also `DevFix1.md` §3.)
- Fix: switch to `collectAsStateWithLifecycle()` like the rest of the
  app.
- Acceptance: no `collectAsState()` in shipped composables.

### NEW-010 — P3: NDK symbol level conflict (FULL vs SYMBOL_TABLE)

- File: `apps/mobile/build.gradle.kts` (line ~37: `FULL`;
  `DevFix1.md` §5 says `SYMBOL_TABLE`).
- Fix: pick one deliberately (FULL = larger symbols upload; either is
  fine for alpha) and align the doc.
- Acceptance: build file and `DevFix1.md` agree.

### NEW-011 — P2: hosted privacy-policy URL still missing

- Context: `DevFix1.md` §2 wants a clickable hosted privacy URL in
  Settings; Play listing requires a hosted policy regardless. Only the
  in-app screen exists (`SettingsUiRoute.kt` ~165).
- Fix: host `docs/legal/PrivacyPolicy.md` content, add the link row in
  Settings + listing URLs.
- Acceptance: listing + in-app link open the same live URL.

### NEW-012 — P2: shared `:features:ai` E2E failures (SW-001/SW-002)

- Context: `DevFix1.md` §1 — retired `gemini-1.5/2.5` defaults and
  `?key=` API keys in URLs live outside seaweed but gate `FAIL : 0`.
- Fix: per `DevFix1.md` (model swaps, `x-goog-api-key` header,
  `AiConfigurationViewModelTest` repair).
- Acceptance: E2E SW-001/SW-002 pass.

### NEW-013 — P3: dead-code residue sweep

- Unused `testDataGenerator` injection in `HomeViewModel` (event
  removed); unused `envelopeRepository` + imports in `MainActivity`;
  empty `actions = {}` block in `HomeUiRoute` top bar; stale
  "Assuming category is the ID" comment in `AddTransactionViewModel`;
  unused `getBudget` Flow vals + drifting comment in `HomeViewModel`
  combine branch; nested `viewModelScope.launch` in Settings
  `ClearAllData`; stale "Register Stripe EARLY" comment.
- Fix: delete or correct each; keep the tree warning-quiet.
- Acceptance: none of the above remain; no new compiler warnings.

---

## R2 docs + release checklist

Docs (updates R1 ALPHA-070): `docs/architecture/seaweed_security_privacy_architecture.md`
still claims SQLCipher/AES-256, HMAC provenance, 30-day purge, and
Keystore-wrapped passphrases — rewrite to the decided reality (plain
Room + backup excludes + Tink file encryption only). `README.md` still
promises watch "synced from your phone" and stale `:features:*` paths.
`docs/publishing/PreLaunchReadinessReport.md` still reports PASS with
SQLCipher/JNI claims — re-run or retract. Store listing: keep one copy
(NEW-007), declare US-only, drop anything ALPHA-018c/030b/034 did not
deliver. Pocket Money: stays deferred per commit decision; keep it out
of alpha messaging.

Release checklist (updates R1):

- [ ] NEW-001 migration fixed; upgrade-from-v1 tested.
- [ ] NEW-002 version split; NEW-008 signing path documented.
- [ ] NEW-003/004 Stripe decided, tree clean and committed.
- [ ] All remaining P1 (ALPHA-014/015b/018b/018c/034/030b/052) accepted.
- [ ] P2 accepted or explicitly deferred with alpha-note coverage.
- [ ] `./scripts/test_seaweed_e2e.sh` → `FAIL : 0` on a real machine.
- [ ] R1 ALPHA-063 smoke script re-run on a physical latest-gen phone.
- [ ] `:model`/`:data`/`:database` unit tests green; lint release clean.
- [ ] Docs-truth pass: every listing/README/policy/in-app claim verified
  against the uploaded AABs.
- [ ] Play Internal upload (mobile + wear), crash-report + analytics
  spot check.

## Appendix — review inputs

Commits: `7abae1e4a` (envelopes/Room/router/cleanup/version),
`0215e1e12` (reconciler/currency/wear-signing),
`8d239aa5d` (manifest/NDK/privacy + publishing docs),
`7880cfd4e` (`DevFix1.md`), plus uncommitted Stripe-removal WIP.
Unverified (sandbox blocks Gradle): compilation, all test runs, lint,
assembly, and the E2E script — the fixer commits report green builds
(`bundleRelease` mobile + wear, `:model` 32 tests, `:data` 1 test);
re-run everything per the checklist before upload.

