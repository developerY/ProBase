Mirroring **KoColor’s** static-first pipeline is the ideal fit for **GotMind Learn** on Cloudflare Pages’ free tier: static asset requests and bandwidth are unlimited at $0/month (up to 20,000 files per site, 25 MiB per file, 500 builds/month, and up to 100 custom domains with HTTPS), with zero Cloudflare Workers or Functions needed.

Because your `ProBase` repo already contains KoColor’s Rust bundle compiler under `server/`, its cryptographic ingestion flow under `applications/kocolor/`, and every required Android library in `gradle/libs.versions.toml` (`zstd-jni 1.5.7-21`, `tink-android`, `retrofit`, `okhttp`, `work-runtime-ktx`, `hilt-work`, `coil-compose`, and `room3`), run these **two sequential prompts** so the coding agent reuses your proven patterns instead of reinventing them.

---

## Prompt 1: Rust Static CDN Bundle Compiler (`server/`)

Run this first to build the deterministic Rust compiler, extract GotMind’s Learn catalog + Daily Words + Crosswords into source data, and generate a signed, `zstd`-compressed Cloudflare Pages static output directory.

```markdown
# TASK: Build GotMind Learn Rust Static CDN Compiler (Mirroring KoColor)

Build a Rust CLI compiler under `server/` (mirroring KoColor's existing Rust catalog pipeline) that validates GotMind Learn content (Lessons, Subjects, Learning Paths, Daily Words, Crosswords, and WebP assets), compiles a deterministic canonical JSON bundle, compresses it with `zstd`, computes SHA-256, signs it with **Ed25519**, and outputs a 100% static Cloudflare Pages directory (`public/` or `dist/`) with `_headers`.

Follow EVERY phase and checkpoint in order. Read KoColor's existing `server/` code FIRST and reuse its exact conventions, crate versions, manifest envelope format, and Ed25519 signing/key format.

---

## HARD RED LINES

1. **Strict Scope:** ONLY create or edit files under `server/gotmind*` (and `server/Cargo.toml` ONLY if `server/` is a Cargo workspace). **NEVER** modify KoColor's server code, `applications/kocolor/**`, or any Android app code in this task.
2. **100% Static Cloudflare Pages Free Tier:** ZERO Cloudflare Workers, ZERO Pages Functions, ZERO server-side APIs or runtime secrets. Output MUST be pure static files ready for Cloudflare Pages (`_headers` + `/v1/...`), staying well under Cloudflare's 25 MiB per-file and 20,000-file limits.
3. **Key Security (CRITICAL):**
   - **NEVER** commit any Ed25519 private key (`.pem`, `.key`, `.json`, raw hex/base64) to git.
   - Support reading the signing key from an environment variable (e.g., `GOTMIND_SIGNING_KEY_B64` / `GOTMIND_SIGNING_KEY_PATH`) plus a `keygen` subcommand that outputs a dev keypair to a `.gitignore`d path and prints the **public key** to pin in Android.
4. **Deterministic Builds:** Sort all JSON object keys and arrays deterministically (by `id` / `publishDate`) before serializing and compressing so identical inputs always produce byte-identical `.zst` bundles, SHA-256 hashes, and Ed25519 signatures.
5. **Immutable Asset Versioning:** Never serve mutable image paths with `immutable`. Either content-hash asset filenames (e.g., `img_learn_ocean_tides.<8-char-sha>.webp`) when emitting `Cache-Control: public, max-age=31536000, immutable`, OR use `max-age=86400` without `immutable`. Content-hashed filenames with `immutable` are preferred.

---

## PHASE 0 — READ-ONLY DISCOVERY (STOP & PRINT PLAN FIRST)

Inspect these existing files before writing any code:
1. `server/` (all existing KoColor Rust crates, `Cargo.toml`, signing scripts, manifest format, `zstd` compression settings, and `server/docs/`).
2. `applications/gotmind/data/src/main/java/**/LearnCatalog.kt` and `applications/gotmind/model/src/main/java/**/learn/**` (exact current fields so the canonical schema is 100% compatible with existing Learn UI screens).
3. `applications/gotmind/features/learn/src/main/res/drawable-nodpi/*.webp` (the 3 optimized Learn hero images).

**CHECKPOINT 0:** Print a concise plan listing:
- The KoColor Rust crate path and exact signing/manifest conventions you are mirroring (key ID, signature encoding, SHA-256 format, `zstd` level).
- The new Rust crate/binary path under `server/`.
- The exact canonical JSON schemas for `catalog`, `word_of_the_day`, `crosswords`, and `manifest.json`.

---

## PHASE 1 — SOURCE CONTENT & CANONICAL SCHEMAS

Create the source content directory (e.g., `server/gotmind-learn/content/`):
1. **Migrate Existing Lessons & Paths:** Extract all subjects, learning paths, lessons, key points, vocabulary, and knowledge checks currently in `LearnCatalog.kt` into clean source JSON (`subjects.json`, `paths.json`, `lessons.json`).
2. **Add Daily Words (`word_of_the_day.json`):** Include an initial schedule of words with fields: `id`, `publishDate` (`YYYY-MM-DD`), `word`, `pronunciation`, `partOfSpeech`, `definition`, `exampleSentence`, `origin`.
3. **Add Complete Crossword Schema (`crosswords.json`):** Include an initial set of valid crosswords with complete playable data (NOT stub coordinates):
   - `id`, `title`, `difficulty`, `publishDate`, `width`, `height`
   - `solutionGrid`: array of `height` strings of length `width` (`'.'` for black squares, `'A'-'Z'` for letters)
   - `clues`: `{ "across": [{ "number": 1, "row": 0, "col": 0, "length": 4, "clue": "..." }], "down": [...] }`
4. **Copy Optimized WebP Assets:** Copy the 3 optimized `.webp` images into `content/assets/`.

---

## PHASE 2 — RUST COMPILER, VALIDATOR & SIGNER

Implement the Rust CLI (mirroring KoColor's crate dependencies, e.g., `serde`, `serde_json`, `zstd`, `sha2`, `ed25519-dalek`, `base64`/`hex`, `clap`):

1. **Strict Schema & Content Validator (Fail-Fast):**
   - Reject duplicate IDs across subjects, paths, lessons, words, and crosswords.
   - Reject dangling references (lesson referencing unknown `subjectId` or missing asset file; path referencing unknown `lessonId`).
   - Validate every crossword: `solutionGrid` dimensions match `width x height`, every clue's `(row, col, length)` fits in-bounds, crosses no black cell `'.'`, and matches valid uppercase letters.
   - Verify no output file exceeds 20 MiB (safety margin under Cloudflare's 25 MiB limit).
2. **Canonical Bundle Generation:**
   - Emit deterministic canonical JSON (`bundle.json`) containing `schemaVersion: 1`, `bundleVersion`, `generatedAt`, `subjects`, `paths`, `lessons`, `dailyWords`, `crosswords`.
   - Content-hash each WebP asset into `public/v1/assets/<name>.<hash8>.webp` and rewrite each lesson's `imagePath` to `/v1/assets/<name>.<hash8>.webp` (or full CDN URL via `--base-url`).
   - Compress canonical JSON with `zstd` -> `public/v1/bundles/learn-v1.<hash12>.json.zst`.
   - Compute raw SHA-256 hex of the compressed `.zst` bytes AND sign the `.zst` bytes (or exact canonical digest matching KoColor's convention—document which one explicitly!) with **Ed25519** using key ID `gotmind-learn-prod-01` (configurable via `--key-id`).
   - Emit `public/v1/manifest.json`:
     ```json
     {
       "schemaVersion": 1,
       "bundleVersion": 1,
       "keyId": "gotmind-learn-prod-01",
       "bundlePath": "/v1/bundles/learn-v1.<hash12>.json.zst",
       "sha256": "<64-char-hex>",
       "signature": "<base64-ed25519-sig>",
       "uncompressedBytes": 12345,
       "compressedBytes": 4567,
       "generatedAt": "2026-12-20T00:00:00Z"
     }
     ```
   - Also emit `public/_headers` for Cloudflare Pages:
     ```text
     /v1/assets/*
       Cache-Control: public, max-age=31536000, immutable
       Access-Control-Allow-Origin: *

     /v1/bundles/*
       Cache-Control: public, max-age=31536000, immutable
       Access-Control-Allow-Origin: *

     /v1/manifest.json
       Cache-Control: public, max-age=300
       Access-Control-Allow-Origin: *
     ```
3. **Subcommands:**
   - `keygen`: Generates an Ed25519 keypair safely (prints public key in the exact format Android expects; writes private key to `.gitignore`d path).
   - `build --input <dir> --output <dir> --base-url <url>`: Validates, builds, compresses, signs, and emits static Cloudflare Pages bundle.
   - `verify --dir <public_dir> --public-key <pub>`: Independently re-verifies `manifest.json` SHA-256, Ed25519 signature, `zstd` decompression, and JSON round-trip parsing.
4. **Add `.gitignore` rules** for local private keys and `target/`/`public/` build outputs as appropriate, plus a short `README.md` with exact `wrangler pages deploy` / GitHub Actions Cloudflare Pages deployment commands.

---

## PHASE 3 — RUST TESTS & ROUND-TRIP CHECKPOINT

Write comprehensive Rust unit & integration tests (`cargo test`):
1. Schema validator rejects duplicate IDs, missing image references, and malformed crossword grids/clues.
2. Deterministic output test: building twice with the same inputs produces identical `.zst` bytes and SHA-256 hash.
3. Cryptographic round-trip test: `build` -> `verify` succeeds with valid key, FAILS on tampered `.zst` byte (SHA-256 mismatch), and FAILS on tampered signature or wrong public key.

Run and paste raw output of:
```bash
cargo test
cargo clippy -- -D warnings
```
And run a full local `keygen` (to `/tmp`) -> `build` -> `verify` smoke test, pasting the resulting `manifest.json` (with the private key NEVER printed or committed).

```

---

## Prompt 2: Android Cryptographic Ingestion, Room 3 (`version = 1`), WorkManager & E2E Updates

Run this second, after Prompt 1 finishes, so the Android client pins the exact public key format and matches the Rust compiler's `manifest.json` and `.zst` bundle schema byte-for-byte.

```markdown
# TASK: Integrate Static CDN Cryptographic Ingestion for GotMind Learn (Mirroring KoColor)

Upgrade **GotMind Learn** (`applications/gotmind/`) from hardcoded `LearnCatalog.kt` to an **Offline-First, Static-CDN** architecture mirroring **KoColor's** cryptographic ingestion pattern:
- Fetch `/v1/manifest.json` and compressed `/v1/bundles/learn-v1.<hash>.json.zst` over HTTPS from Cloudflare Pages (static free tier).
- Verify **SHA-256** integrity and **Ed25519** signature against a public key pinned in GotMind before touching the payload.
- Decompress with **`zstd-jni`** (preserving 16 KB ELF page-size alignment).
- Cache parsed Learn content in **`GotMindDatabase` at `version = 1`** (pre-launch: NO migrations, regenerate `1.json`).
- Keep a compact bundled seed fallback (or clean offline retry) so first-launch offline mode never crashes or strands the user.
- Load lesson images via **Coil `AsyncImage`** with disk caching and crossfade.
- Sync quietly via **WorkManager (`@HiltWorker`)** plus a lightweight freshness check when Learn opens.

Follow EVERY phase and checkpoint in exact order. Read KoColor's Android ingestion code AND Prompt 1's Rust manifest/signing output FIRST. You are NOT done until `./scripts/test_gotmind_e2e.sh` runs to completion (WITHOUT `--fast`) with **0 FAIL**.

---

## HARD RED LINES (VIOLATING ANY = FAILURE)

1. **Strict Scope:** ONLY create or edit files under:
   - `applications/gotmind/**`
   - `scripts/test_gotmind_e2e.sh`
   - **NEVER** modify `gradle/libs.versions.toml` (all needed dependencies—`squareup-retrofit`, `retrofit-kotlinx-serialization-converter`, `squareup-okhttp`, `squareup-okhttp3-logging-interceptor`, `squareup-mockwebserver`, `work-runtime-ktx`, `hilt-work`, `coil-compose`, `tinkAndroid`, `zstdJni`, `room-runtime`, `sqlite-bundled`—are ALREADY declared in `gradle/libs.versions.toml`), `build-logic/`, `core/`, `features/xr/`, or sibling apps (`applications/kocolor`, etc.).
2. **Pre-Launch Room 3 Policy (`version = 1`, NO Migrations):**
   - Use **Room 3** (`androidx.room3.*`) ONLY.
   - Keep `GotMindDatabase` at **`version = 1`** with `exportSchema = true` and regenerate `1.json` cleanly. **DO NOT** bump to `version = 2`, **DO NOT** write `MIGRATION_1_2`, and **DO NOT** add `fallbackToDestructiveMigration()`.
3. **Cryptographic Trust & Security Guardrails (Mirroring KoColor):**
   - **Verify BEFORE Decompressing:** Always verify SHA-256 AND Ed25519 signature on the downloaded `.zst` bytes BEFORE calling `Zstd.decompress(...)`. Guard against zip/zstd bombs by enforcing a hard max decompressed size cap (e.g., 10 MiB).
   - **Release Logging Gate:** Gate OkHttp `HttpLoggingInterceptor` strictly to `Level.NONE` in release builds (`if (BuildConfig.DEBUG) Level.BASIC else Level.NONE`) so URLs/headers never leak to Logcat. ZERO `Log.d`/`println`/`TODO`/`FIXME` in production sources.
   - **16 KB Page-Size Compliance:** Verify `libzstd-jni.so` passes Section 8's 16 KB ELF alignment check (`p_align >= 16384`) in the release AAB.
   - **Zero New Permissions & Zero User Data Uploaded:** Pull-only HTTPS downloads (`INTERNET` is already present). Never upload user bookmarks, streaks, or identifiers to the CDN.
4. **Offline-First UX:**
   - UI ALWAYS observes Room (`Flow`) as the single source of truth.
   - On first launch with no network, seed Room from a lightweight bundled `assets/learn_seed.json` (or initial seed fixture—do NOT leave users on an infinite spinner) AND provide a clean offline/refresh state. Keep user bookmarks, completed lessons, and saved vocabulary safely in `LearnPreferencesRepository` DataStore so CDN catalog refreshes NEVER wipe user progress.
5. **Never Weaken E2E Checks:** Update `scripts/test_gotmind_e2e.sh` cleanly—replace deprecated static-only `LearnCatalog` checks with the new CDN verifier/sync/worker checks without removing any security, manifest, 16 KB, or other pillar checks.

---

## PHASE 0 — READ-ONLY DISCOVERY (STOP & PRINT PLAN BEFORE EDITING)

Inspect before editing anything:
1. KoColor's Android cryptographic ingestion implementation under `applications/kocolor/` (how it verifies SHA-256 + Ed25519 with Tink/Java Crypto, decompresses `zstd-jni`, configures Retrofit/OkHttp, and handles R8 keep rules).
2. The Rust compiler built in Prompt 1 under `server/` (`manifest.json` structure, exact Ed25519 signature target bytes, public key format, and canonical bundle schema).
3. Existing GotMind files:
   - `applications/gotmind/database/**` (`GotMindDatabase`, DAOs, Hilt module, `schemas/.../1.json`)
   - `applications/gotmind/data/**` (`LearnCatalog`, `LearnPreferencesRepository`, `AppSettingsRepository`)
   - `applications/gotmind/features/learn/**` (`LearnViewModel`, `DiscoverScreen`, `PathsScreen`, `ExploreScreen`, `SavedScreen`, `MyLearningScreen`, `LessonDetailScreen`)
   - `applications/gotmind/apps/mobile/**` (`build.gradle.kts`, `AndroidManifest.xml`, `GotMindApplication`, `MainActivity.kt`, `proguard-rules.pro`)
   - `applications/gotmind/Docs/Privacy_Policy.md`
   - `scripts/test_gotmind_e2e.sh`

**CHECKPOINT 0:** Print a concise plan listing:
- Exact crypto verifier design (matching KoColor & the Rust compiler byte-for-byte).
- New Room 3 entities & DAOs added to `GotMindDatabase` (`version = 1`).
- `@HiltWorker` + `Configuration.Provider` + `AndroidManifest.xml` `WorkManagerInitializer` removal setup.
- First-launch offline seed strategy and CDN base URL configuration (`BuildConfig` or clean constant).

---

## PHASE 1 — NETWORKING, CRYPTO VERIFIER & ROOM 3 (`version = 1`)

1. **`:applications:gotmind:model`**
   - Add/align `@Serializable` models for `LearnDailyWord` and `LearnCrossword` (with `solutionGrid` and `clues`), plus `remoteImageUrl: String` on `LearnLesson` / `LearnPath` as needed.
2. **`:applications:gotmind:database` (Room 3, `version = 1`)**
   - Add entities: `LearnSubjectEntity`, `LearnPathEntity`, `LearnLessonEntity`, `LearnDailyWordEntity`, `LearnCrosswordEntity`.
   - Add `LearnCatalogDao` with `Flow` queries and an atomic `@Transaction` `replaceAllCatalog(...)` helper that clears stale catalog rows and inserts the newly verified bundle cleanly.
   - Register the entities in `GotMindDatabase` while **keeping `version = 1`** and `exportSchema = true`. Regenerate `1.json`. Provide `LearnCatalogDao` via Hilt.
3. **`:applications:gotmind:data`**
   - Add existing `libs.*` dependencies (`squareup-retrofit`, `retrofit-kotlinx-serialization-converter`, `squareup-okhttp`, `squareup-okhttp3-logging-interceptor`, `tinkAndroid` or matching KoColor crypto lib, `zstdJni`, `work-runtime-ktx`, `hilt-work`).
   - Create `LearnBundleVerifier`:
     1. Checks `manifest.keyId` against pinned public key map (`gotmind-learn-prod-01`).
     2. Computes SHA-256 of raw `.zst` bytes and rejects mismatch in constant-time/safe comparison.
     3. Verifies Ed25519 signature over the exact signed payload (matching Prompt 1's Rust signer).
     4. Decompresses `zstd` bytes with a strict max-size guard (e.g., 10 MiB) to prevent decompression bombs.
     5. Parses canonical JSON with `kotlinx.serialization.json.Json { ignoreUnknownKeys = true }`.
   - Create `LearnCdnApi` (Retrofit): `@GET("v1/manifest.json")` and `@GET` `@Url` for the content-hashed bundle path (enforcing HTTPS-only URLs on the pinned CDN host—reject arbitrary third-party redirects/hosts).
   - Create `LearnNetworkModule` (Hilt) providing `OkHttpClient` (timeouts + `Level.NONE` in release), `Retrofit`, and `LearnCdnApi`.
   - Create `LearnSyncRepository`:
     - Exposes `Flow`s from `LearnCatalogDao` (Offline-First single source of truth).
     - Seeds Room from a compact bundled `learn_seed.json` if Room is empty on first launch so offline users immediately have starter content.
     - `syncIfNeeded(force: Boolean = false)`: fetches `manifest.json`, compares `bundleVersion` against the last synced version in DataStore, downloads `.zst` only when newer, runs `LearnBundleVerifier`, writes atomically via `LearnCatalogDao.replaceAllCatalog(...)`, updates synced version in DataStore, and logs non-fatal exceptions to Crashlytics on network/verification failure without disrupting local cache.

**CHECKPOINT 1 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest
```
All three must compile and pass with 0 errors.

---

## PHASE 2 — WORKMANAGER (`@HiltWorker`), COIL & UI MIGRATION

1. **Background Sync (`LearnSyncWorker`):**
   - Implement `@HiltWorker class LearnSyncWorker @AssistedInject constructor(...) : CoroutineWorker(...)` calling `learnSyncRepository.syncIfNeeded()`.
   - Configure `GotMindApplication` to implement `Configuration.Provider` using `HiltWorkerFactory` AND disable default `androidx.work.WorkManagerInitializer` in `applications/gotmind/apps/mobile/src/main/AndroidManifest.xml` (using `tools:node="remove"` inside `InitializationProvider`) so `@HiltWorker` never crashes at runtime with `NoSuchMethodException`.
   - Enqueue a unique `PeriodicWorkRequest` (24h, `NetworkType.CONNECTED`, `requiresBatteryNotLow = true`, `ExistingPeriodicWorkPolicy.KEEP`) AND trigger a lightweight non-blocking `syncIfNeeded()` check when `LearnViewModel` initializes so cellular/first-launch users don't wait 24 hours for updates.
2. **Refactor `:applications:gotmind:features:learn`:**
   - Update `LearnViewModel` to observe `LearnSyncRepository` Room Flows instead of static `LearnCatalog` singletons, exposing a clean loading/offline-refresh state alongside lessons, paths, subjects, daily word, and crosswords.
   - Migrate `DiscoverScreen`, `PathsScreen`, and `LessonDetailScreen` image rendering to **Coil `AsyncImage`** (`coil-compose`) using the lesson's CDN URL with crossfade and a clean placeholder/error fallback (falling back gracefully when offline).
   - Remove obsolete hardcoded `LearnCatalog.kt` and duplicate local lesson JPEGs/WebPs only if replaced cleanly by the compact seed / Coil placeholder fallback (do NOT leave broken `R.drawable.*` references).
3. **R8 / ProGuard Rules (`applications/gotmind/apps/mobile/proguard-rules.pro`):**
   - Add/verify keep rules for Retrofit `LearnCdnApi`, `@Serializable` CDN DTOs, `LearnSyncWorker`, Tink/Ed25519 crypto classes, and `com.github.luben.zstd.**` so R8 never strips JNI or serialization metadata in release builds.

**CHECKPOINT 2 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:apps:mobile:processReleaseMainManifest \
          :applications:gotmind:apps:mobile:assembleDebug \
          :applications:gotmind:apps:mobile:lintRelease \
          :applications:gotmind:apps:mobile:bundleRelease
```
Verify: 0 errors, `lintRelease` has 0 Fatal / 0 Error, and `bundleRelease` builds cleanly with R8.

---

## PHASE 3 — MANDATORY AUTOMATED TESTS (ZERO `@Ignore`)

Write real, passing unit tests:
1. **`LearnBundleVerifierTest`** (`data/src/test/...`):
   - Valid `zstd` + SHA-256 + Ed25519 signed bundle passes and decodes cleanly.
   - Tampered `.zst` byte fails SHA-256 check BEFORE decompression.
   - Valid SHA-256 with forged/wrong Ed25519 signature fails signature verification.
   - Unknown `keyId` fails cleanly.
   - Oversized decompression bomb fails max-size guard.
2. **`LearnSyncRepositoryTest`** (`data/src/test/...`, using `squareup-mockwebserver` or mocked API + verifier):
   - Skips bundle download when `manifest.bundleVersion <= localVersion`.
   - Downloads, verifies, replaces Room rows atomically, and updates DataStore version when `manifest.bundleVersion > localVersion`.
   - Preserves existing local Room data and logs non-fatal error when network fails or signature is invalid.
   - Seeds Room cleanly when database is empty on first offline launch.
3. **`GotMindDatabaseTest`** (`database/src/test/...`):
   - Verify inserting and atomically replacing `LearnLessonEntity`, `LearnDailyWordEntity`, and `LearnCrosswordEntity` inside `GotMindDatabase` (`version = 1`) without affecting existing Hall of Fame or Zen session tables.
4. **Update `LearnViewModelTest`** (`features/learn/src/test/...`):
   - Verify observing repository Flows, refreshing, completing lessons, bookmarks/vocabulary, and audio cleanup.

---

## PHASE 4 — PRIVACY POLICY & `scripts/test_gotmind_e2e.sh` UPDATES

1. **Update `applications/gotmind/Docs/Privacy_Policy.md`:**
   - Update Section 2/3 to state clearly that GotMind downloads read-only static educational content (lessons, daily words, puzzles, and images) over HTTPS from a static Cloudflare CDN, while keeping all user progress, bookmarks, and preferences 100% local on-device with zero user data uploaded.
2. **Update `scripts/test_gotmind_e2e.sh`:**
   - Section 3: Update Learn mandatory test suites to verify `LearnBundleVerifierTest`, `LearnSyncRepositoryTest`, `LearnViewModelTest`, `LearnPreferencesRepositoryTest`, and `LearnAmbientAudioControllerTest` (replacing deprecated static `LearnCatalogTest` if removed).
   - Section 5B: Verify release OkHttp logging is gated to `Level.NONE` (no unconditional `Level.BODY` in `applications/gotmind/data`).
   - Section 8: Update per-symbol Learn R8 survival check to verify `LearnViewModel`, `LearnSyncRepository`, `LearnBundleVerifier`, `LearnSyncWorker`, `LearnAmbientAudioController`, and `LearnPreferencesRepository` in release `mapping.txt`.
   - Confirm 16 KB ELF alignment check in Section 8 inspects every `.so` including `libzstd-jni.so` and passes with `p_align >= 16384`.

---

## PHASE 5 — FINAL VERIFICATION GATE (MANDATORY BEFORE FINISHING)

Run the FULL script WITHOUT `--fast` from the repo root:
```bash
./scripts/test_gotmind_e2e.sh
```

### Required Exit Criteria:
- `FAIL   : 0`
- All unit tests (including `LearnBundleVerifierTest` & `LearnSyncRepositoryTest`) PASS with 0 failures, 0 errors, 0 skipped.
- `lintRelease`: 0 Fatal, 0 Error.
- `bundleRelease`: R8 mapping generated, `proguard_map=True`, `baseline.prof=True`, and **16 KB ELF alignment PASSED** for ALL 64-bit `.so` files (including `libzstd-jni.so`).
- `GotMindDatabase` remains at `version = 1` with updated `1.json` schema and zero migrations / zero `fallbackToDestructiveMigration()`.
- `git status`: ZERO edits outside `applications/gotmind/**` and `scripts/test_gotmind_e2e.sh`.

### Final Report Format:
Output ONLY:
1. Exact `FINAL END-TO-END SCOREBOARD` from `./scripts/test_gotmind_e2e.sh` (without `--fast`), plus Section 3 JUnit totals and Section 8 AAB size & 16 KB `.so` alignment count.
2. Output of `git status --short`.
3. Confirmation of the Ed25519 key ID pinned in Android, `GotMindDatabase` version (`1`), and current `versionCode` / `versionName`.
4. Any remaining `WARN` items (e.g., `LIVE POLICY DRIFT` before pushing updated `Privacy_Policy.md` to `main`, or `debug_syms=0`) and why they are safe.

```

---

## Free-Tier Cloudflare Pages Deployment Flow (After Prompt 1 Builds `public/`)

Once Prompt 1 generates your static `public/` bundle, you can publish it at $0/month in two ways:

* **Git-connected (easiest for content edits):** Connect a `GotMind-Content` repo to **Cloudflare Pages** (set build output to `public/`, or run the Rust compiler in GitHub Actions with `GOTMIND_SIGNING_KEY_B64` stored as a GitHub Secret and push/deploy the signed output via `cloudflare/pages-action` or `wrangler pages deploy public --project-name=gotmind-cdn`).
* **Custom domain:** Bind `cdn.gotmind.app` under **Cloudflare Pages > Custom domains** (free HTTPS, unlimited static bandwidth).

Let me know if you want to pin a specific Cloudflare Pages subdomain (`*.pages.dev` vs. custom domain like `cdn.gotmind.app`) or add a GitHub Actions workflow file to automate building and signing whenever you add a new lesson or crossword.