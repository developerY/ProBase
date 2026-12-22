# Engineering Onboarding: GotMind System Architecture Guide

Welcome to the team! This document is your technical compass. It provides a comprehensive, end-to-end view of the system's architecture, philosophy, and data pipelines for the **GotMind** educational application.

We operate under three non-negotiable engineering principles:
1. **Local-First & Static-First:** We do not rely on fragile, heavy REST APIs for curriculum data. Everything is packaged, pushed to the edge, and processed locally on-device for instant loading and zero offline disruptions.
2. **Absolute Privacy & Compliance:** Zero tracking (`AD_ID` purged), zero hidden health queries, and strict HTTP log redaction.
3. **Data Authenticity:** The Android client consumes curriculum catalogs that are cryptographically verified to prevent tampering or Zip/Zstd decompression bombs.

---

## 1. The Backend (Serverless Edge Infrastructure)

Our backend infrastructure is completely serverless, utilizing Cloudflare Pages and global CDNs.

### The Curriculum Pipeline (Catalog Distribution)
Educational content (lessons, vocabulary, paths, crosswords) requires rapid, over-the-air updates without submitting a new APK to the Play Store.
- **Rust Normalization Compiler (`gotmind-learn`):** We pipe all structured curriculum JSONs through a Rust CLI compiler that validates integrity, ensures zero missing references, and outputs a deterministic "Canonical KoColor Schema" bundle.
- **Cryptographic Trust (Ed25519):** The server signs the final bundle using a highly secure Ed25519 private key (`gotmind-learn-prod-01`).
- **Compression & CDN:** The payload is compressed with `zstd` (yielding massive bandwidth savings) and hosted on Cloudflare's static edge (`cdn.gotmind.app`).

---

## 2. The Android Client (Data & Security)

The mobile app is built natively in Kotlin, emphasizing performance, modularity, and strict safety guardrails.

### 2.1. Cryptographic Package Ingestion (`LearnBundleVerifier.kt`)
When the `LearnSyncWorker` pulls an Over-The-Air (OTA) curriculum bundle from the CDN:
1. It computes the **SHA-256** hash (using constant-time evaluation `MessageDigest.isEqual`) to ensure transmission integrity.
2. It verifies the **Ed25519 signature** against a public key pinned in the app (`LearnSecurityConstants.kt`).
3. If verified, it decompresses the `zstd` payload. The stream is strictly bounded (max-size limits) to protect against decompression bomb attacks. (Native libraries like `libzstd-jni` are rigidly compiled to **16KB page-size alignment** to support Android 15+).

### 2.2. Atomic Database Replacements
Once verified, the payload is parsed and pushed into Room 3 (`GotMindDatabase`).
- We use a transactional `@Query` to wipe the old static tables and insert the new ones (`replaceAllCatalog`).
- **User Progress Safety:** We NEVER wipe `LearnUserLearningState` (hall of fame scores) or the `LearnPreferencesRepository` (bookmarks). The user's historical state perfectly maps onto the new incoming curriculum IDs.

### 2.3. Security Guardrails
- **Fail-Fast Release Signing:** Our `build.gradle.kts` enforces a strict `GradleException` if environmental keystore credentials are missing, preventing silent test-signed or unsigned `.aab` production builds.
- **ProGuard & Logging:** Production builds strip all internal logging (`Log.v`, `Log.d`, `Log.i`) and gate HTTP interceptors to `Level.NONE` so API keys and network manifests never leak into device Logcat.

---

## 3. UI Architecture & Feature Modularity

### 3.1. Navigation & State
- **Jetpack Compose:** The entire UI is declarative.
- **Navigation (`GotMindRoute`):** We use a type-safe, sealed class navigation architecture (Navigation 3).
- **Sub-Tab Routing:** Sections like `LearnPaths`, `LearnExplore`, and `LearnSaved` are top-level destinations within the bottom bar architecture, maintaining independent backstacks without internal hacks.

### 3.2. Procedural Audio Exclusivity
- **LearnAmbientAudioController:** Manages procedural learning soundscapes (ocean waves, pine rain).
- **GotMindAudioCoordinator:** Acts as a `@Singleton` coordinator. If a user starts playing Zen Tea audio (`TeaAudioEngine`) and then navigates to a Learn lesson, the Coordinator seamlessly stops the Zen audio and transitions to the learning soundscape.

### 3.3. Asset Optimization
- Instead of bundling massive JPEGs, the app uses **lossy WebP** (quality 76) to shave megabytes off the base APK. Images fetched from the CDN are dynamically loaded via `Coil`, complete with graceful offline fallbacks to local vector graphics.

---

## 4. Development & Testing
- We rely heavily on unit testing, boasting robust suites for both the data layer and UI (e.g., `LearnSyncRepositoryTest`, `LearnBundleVerifierTest`, `GotMindDatabaseTest`).
- The `test_gotmind_e2e.sh` script enforces architecture invariant checks on every run.
- **To test your changes locally:**
  ```bash
  ./scripts/test_gotmind_e2e.sh
  ```

Welcome aboard! If you touch the data layer, ensure Room migrations are tested. If you modify the Rust compiler, ensure the Cloudflare CLI deployment targets `cdn.gotmind.app`.
