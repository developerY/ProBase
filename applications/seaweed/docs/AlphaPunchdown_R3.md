# Seaweed Alpha Punchdown List — R3 (re-verified)

Date: 2026-12-13 (round 3). Re-check of every R1/R2 item against current
code. R1 (`docs/AlphaPunchdown.md`) and R2 (`docs/AlphaPunchdown_R2.md`)
are left untouched. Commits covered since R2: `5defeaa6f`, `c8a0a90c8`,
`e73f1117c`, `0e114d361`, `4dc76010a`, `3b8ad9d82`, `8be3b8f11`,
`ae09d4045`, `6baccb686`, `b8953d017`, `673bf465b`, `fdb1f5149`.
Tree is clean (the Stripe-removal WIP was committed).

Headline: strong round. Categories-by-ID, budget merge, envelope delete,
SmartReceipt resolution, PII logs, lifecycle collectors, privacy-link
wiring, docs rewrite, and manifest hygiene all verified fixed. What is
left is smaller but still alpha-blocking: the v1→v2 migration crash,
the mobile/wear versionCode clash, Stripe remnants + test secret, the
receipt scale bug, float write-path math, and two Play-submission
truthfulness traps (privacy URL serves the wrong page; Data Safety
guide answers "no collection" while Firebase ships).

---

## Scoreboard: R2 items → R3 status

| ID | R2 item | R3 status |
|----|---------|-----------|
| ALPHA-014 | Category ops by ID + budget merge | CLOSED (verified) |
| ALPHA-015b | SmartReceipt IDs | CLOSED (residue: R3-006) |
| ALPHA-018b | False Gear-8 log | CLOSED (line gone) |
| ALPHA-018c | Receipt scale bug | OPEN → R3-004 |
| ALPHA-034 | Float write-path math | OPEN → R3-005 |
| ALPHA-030b | Envelope delete / MoveFunds | PARTIAL (delete closed; MoveFunds → R3-009) |
| ALPHA-052 | PII logging | CLOSED (lines gone) |
| ALPHA-035b | Correctness leftovers | OPEN → R3-009 |
| ALPHA-031b | Dead-code finish | CLOSED (dirs gone; residue: R3-012) |
| ALPHA-050/051b | Strings/ProGuard/baseline | OPEN → R3-010 |
| ALPHA-061/062 | Clock + tests | OPEN → R3-011 |
| NEW-001 | v1→v2 migration crash | OPEN → R3-001 |
| NEW-002 | versionCode clash | OPEN → R3-002 (scheme documented, not coded) |
| NEW-003/004 | Stripe cut | PARTIAL → R3-003 (provider gone; dep/UI/secret stay) |
| NEW-005 | Resolver junk categories | OPEN → R3-006 |
| NEW-006 | Clear-all scope | OPEN → R3-007 |
| NEW-007 | Listing duplication | CLOSED (single PlayStore.md + Release.md) |
| NEW-008 | Wear signing | DECIDED (Studio signs both); code residue → R3-012 |
| NEW-009 | collectAsState | CLOSED (all three converted) |
| NEW-010 | NDK level conflict | FLIPPED (code SYMBOL_TABLE; PreLaunch stale → R3-010) |
| NEW-011 | Privacy URL | WIRED but serves wrong page → R3-006b |
| NEW-012 | SW-001/SW-002 | CLOSED (production sources clean) |
| NEW-013 | Residue sweep | OPEN → R3-012 |
| R2 docs | Truth pass | MOSTLY CLOSED (residue → R3-008, R3-010) |

---

## P1 — blocks alpha

### R3-001 — v1→v2 migration still crashes upgrades (was NEW-001)

- Files: `database/.../di/DatabaseModule.kt` (only `MIGRATION_1_2`),
  `database/.../UserSettingsEntity.kt` (no `currency` column),
  `SeaweedDatabase.kt` (version 2, no destructive fallback).
- State: unchanged since R2. Room validation fails on any v1 database
  (stale `currency` column) → crash on launch for upgraders.
- Fix: R2 options stand — v3 migration handling `user_settings`, or
  alpha-only destructive fallback with a note.
- Acceptance: v1-seeded install upgrades without crash.

### R3-002 — mobile and wear still share versionCode 5 (was NEW-002)

- Files: `apps/mobile/build.gradle.kts`, `apps/wear/build.gradle.kts`.
- State: code unchanged, but `docs/publishing/Release.md` now documents
  the split scheme (mobile 5, wear 50005-or-6). Implement what the doc
  says.
- Acceptance: both AABs upload to one Internal-track release.

### R3-003 — Stripe remnants + test secret still in tree (was NEW-003/004)

- Files: `apps/mobile/features/transaction/build.gradle.kts` (line ~26,
  dep still present), `.../AddTransactionUiRoute.kt` (imports, launcher
  read, `"pi_test_123_secret_abc"`, pay button UI, all dead since the
  provider is gone), `.../transaction/.../strings.xml`
  (`pay_with_stripe`), `apps/mobile/src/main/res/values/strings.xml`
  (`third_party_desc` still promises Stripe/Google Pay handling).
- State: provider removal is committed and the wallet manifest flag and
  Stripe/Health services are stripped from the manifest (verified), but
  the dep, dead UI, test secret, and user-facing legal string remain.
- Fix: delete the dep, the Stripe UI block + imports, the secret, and
  the orphan string; rewrite `third_party_desc` to match the cut
  (Firebase/Play only, mirroring `docs/legal/PrivacyPolicy.md`, whose
  payment section was already removed).
- Acceptance: repo-wide grep for `tripe|PaymentSheet|pi_test` (outside
  `build/`, docs history, and this list) returns nothing; manifest
  snapshot clean.

### R3-004 — receipt amount still ignores currency scale (was ALPHA-018c)

- File: `AddTransactionViewModel.kt` (~line 234: `amountMinor / 100.0`).
- Fix: scale-aware conversion via `CurrencyAmount.toBigDecimal()`.
- Acceptance: non-2-scale receipt totals prefill exactly.

### R3-005 — float write-path math unchanged (was ALPHA-034)

- Files: `data/.../FinancialRepository.kt` (~30-48),
  `BillsViewModel.kt` (~56, ~72), `BudgetViewModel.kt` (~35).
- Fix: R1/R2 fix stands — `CurrencyUtils` at the UI boundary for every
  write path. Listing already declares US-only; keep it.
- Acceptance: no `(Double*100).toLong()` outside `CurrencyUtils`/tests.

### R3-006 — privacy URL is wired but serves the wrong page (was NEW-011)

- Evidence: `SettingsUiRoute.kt` opens
  `https://zoewave.com/seaweed/privacy_policy.html` (verified wired),
  but the URL redirects to `www.` and returns HTTP 200 with the generic
  ZoeWave homepage content — no Seaweed policy text.
- Fix: publish the actual policy (mirror `docs/legal/PrivacyPolicy.md`)
  at that route, or point the constant + listing at the real page.
- Acceptance: fresh fetch of the exact in-app URL shows Seaweed policy
  text (this gates honest Play submission, not just E2E).

### R3-007 — Data Safety guide answers "no collection" while Firebase ships

- File: `docs/publishing/GooglePlaySubmissionGuide.md` (§2: collect-or-
  share = "No").
- Problem: the app bundles Firebase Analytics, Crashlytics, and
  Firebase AI Logic (cloud receipt parsing). A "No" data-collection
  answer contradicts the SDKs and the AI path; the PlayStore "No
  central servers" line has the same tension.
- Fix: rework §2 to answer truthfully (declare Analytics/Crashlytics +
  ephemeral AI processing, HTTPS in transit, deletion path), and
  qualify the listing ("on-device first; receipt AI may process
  redacted data in the cloud" or gate cloud behind explicit consent).
- Acceptance: every submission-form answer traces to a true SDK/code
  fact; listing privacy section matches.

---

## P2 — should fix before alpha

### R3-008 — harden both category resolvers (was NEW-005)

- Files: `AddTransactionViewModel.kt` and `SmartReceiptViewModel.kt`
  (`resolveCategoryId` — by-name only in both).
- Problem: IDs picked from `recentCategories` (which still lists IDs,
  not names) mint duplicate categories named after the ID; receipt
  free-text IDs (`"uncategorized"`, `"coffee"`) mint junk on first save.
- Fix: `getCategoryById` first, then `getCategoryByName`; map the
  pipeline's fixed IDs to canonical IDs; show names in suggestions.
- Acceptance: R2 NEW-005 criterion.

### R3-009 — correctness leftovers batch (ALPHA-035b + MoveFunds)

- `BillsViewModel.AddExpense` still hardcodes `"misc_id"`.
- `CashFlowEngine.daysUntilOverrun = 5`, English domain messages, and
  placeholder `getHistoricalTrends()` — all unchanged.
- `AddTransactionViewModel` still injects unused `ReceiptOrchestrator`,
  ignores `userComment`, nulls `transactionDate`, assumes 30-day month.
- `RulesBasedClassifier` still 3 hardcoded merchants (POC).
- `RoomEnvelopeRepository.updateSpentAmount` still read-modify-write;
  make it an atomic `UPDATE ... SET spentMinor = spentMinor + :delta`.
- `MoveFunds` still source-decrement-only and UI-unreachable — cut it
  end-to-end or wire it to atomic `EnvelopeDao.moveFunds`.
- Acceptance: R2 ALPHA-035b/030b criteria.

### R3-010 — strings, keeps, and doc-code alignment (ALPHA-050/051b)

- Hardcoded UI text: CashFlow messages, Analytics `$%.2f` labels, Bills
  frequency/icon mapping. (Debug-only Settings dialog strings may stay
  marked.)
- Remove stale SQLCipher keeps in `apps/mobile/proguard-rules.pro`
  (~25-26); confirm the `@Serializable` Companion/`$$serializer` keeps
  via a release build.
- Align `PreLaunchReadinessReport.md` (says NDK `FULL`) with the build
  file (now `SYMBOL_TABLE`).
- Re-baseline `lint-baseline.xml` after this round.
- Acceptance: R1 ALPHA-050/051 criteria.

### R3-011 — clock injection + tests (was ALPHA-061/062)

- Unchanged: no injectable `Clock`; no aggregator/DAO/repo tests beyond
  `:model` + `EvidenceFileEncryptionTest`.
- Fix: R1 scope stands (at minimum: repository aggregation, analytics
  grouping incl. year boundaries, envelope CRUD/move/delete, migration
  v1→v2→v3 path test).
- Acceptance: R1 ALPHA-061/062 criteria.

### R3-012 — residue sweep (was NEW-013 + NEW-008 code)

- Still present, all verified: unused `testDataGenerator` injection in
  `HomeViewModel`; unused `envelopeRepository` + `Envelope`/
  `EnvelopePriority` imports + stale "Register Stripe EARLY" comment in
  `MainActivity`; empty `actions = {}` in `HomeUiRoute` top bar; nested
  `viewModelScope.launch` in Settings `ClearAllData`; stale "Assuming
  category is the ID" comment in `AddTransactionViewModel`; empty dirs
  (`data/.../finance/worker/`, `database/.../finance/`,
  `model/.../finance/benchmark/`); ragged manifest indentation
  (cosmetic); dead `signingConfigs.release` block in
  `apps/wear/build.gradle.kts` (Release.md says Studio signs both —
  delete the block).
- Acceptance: all gone; warning-quiet build.

---

## Verification gate (must all pass before upload)

- [ ] `./scripts/test_seaweed_e2e.sh` → `FAIL : 0` on a real machine
  (SW-001/SW-002 now pass by scope; re-run after R3-003).
- [ ] `lintRelease` + `bundleRelease` for mobile and wear.
- [ ] R1 ALPHA-063 smoke script re-run on a physical latest-gen phone.
- [ ] Upgrade test: v1-seeded install → current (R3-001).
- [ ] Privacy URL fetch shows Seaweed policy text (R3-006).
- [ ] `:model`/`:data`/`:database` unit tests green.
- [ ] Docs-truth pass incl. submission guide answers (R3-007).
- [ ] Play Internal upload (mobile + wear), crash-report + analytics
  spot check.

## Appendix — review inputs

Round-3 commits: `5defeaa6f` (envelope save fix), `c8a0a90c8`
(envelope delete wiring), `0e114d361` (category IDs + budget merge),
`4dc76010a` (privacy policy payments cut), `3b8ad9d82` + `8be3b8f11`
(submission guide + release docs), `ae09d4045`/`6baccb686`
(`DevFix2/3.md`), `b8953d017` (affordability deletion + manifest),
`673bf465b` (privacy link + `DevFix4.md`), `fdb1f5149` (manifest
lint). Unverified (sandbox blocks Gradle + the E2E script runs
builds): compilation, test runs, lint, assembly, E2E — fixers report
green `assembleDebug`/`lintRelease`/`bundleRelease`; re-run per the
gate before upload.
