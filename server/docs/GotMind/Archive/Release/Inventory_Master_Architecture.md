# GotMind Inventory & Curriculum Master Architecture

## Objective
GotMind's server-side data architecture dictates the secure, deterministic, and verifiable delivery of structured educational content (Lessons, Categories, Crosswords) to the mobile client. It enforces a strict **Local-First, Static-First** design where clients consume normalized, cryptographically signed packages rather than engaging with fragile REST APIs or live databases.

## 1. Canonical Schema Normalization
External data from curriculum authors or content generators is piped through a Rust-based Normalization Compiler (`gotmind-learn` CLI).
*   **Purpose**: Protects the mobile client from upstream schema mutations.
*   **Result**: The server outputs purely deterministic JSON payloads conforming to the `LearnCanonicalBundle` schema, containing exact arrays for `.lessons`, `.categories`, `.paths`, `.vocabulary`, and `.crosswords`.

## 2. Cryptographic Security Framework (Ed25519)
Every catalog bundle distributed by the server must be verifiably authentic.
*   **Seed Generation**: The server holds an ultra-secure `Ed25519` private key (`gotmind-learn-prod-01`) used to sign the finalized JSON output from the normalization compiler.
*   **Client Verification**: The Android app contains the pinned `Ed25519` public key in `LearnSecurityConstants.kt`. When an OTA catalog update is pulled via `LearnSyncWorker`, the app instantly rejects and discards the payload if the cryptographic signature fails validation via Tink.
*   **Data Integrity**: Constant-time SHA-256 hashes (`MessageDigest.isEqual`) are used as primary content verification against corruption during transport before decompression.

## 3. Package Lifecycle
1.  **Generation**: The Rust compiler standardizes upstream curriculum inputs (from `content/`).
2.  **Signing**: The payload is securely signed with the `gotmind-learn-prod-01` private key.
3.  **Compression**: The final canonical artifact is compressed using `zstd` (yielding e.g. `learn-v1.<hash>.json.zst`) for maximum bandwidth efficiency over mobile connections.
4.  **Distribution**: The resulting artifacts (`manifest.json`, `.zst` bundles, and `.webp` imagery) are atomically deployed to a Cloudflare static CDN edge network (`cdn.gotmind.app`), ensuring 99.99% uptime with zero database overhead.

## 4. Architectural Enhancements for Production
*   **Decompression Bomb Defenses**: The mobile client's `LearnBundleVerifier.kt` strictly enforces byte-size bounds on the `ZstdInputStream` during decompression to mitigate Zip/Zstd bombs, protecting device memory.
*   **Atomic Database Replacements**: Content updates inside the Room 3 database execute via an `@Transaction` to `replaceAllCatalog()`, swapping out the old catalog while perfectly preserving user progression (`LearnUserLearningState` hall of fame rows, vocabulary tracking, bookmarks).
*   **16KB Alignment**: Ensuring any server-provided native compression handlers (like `libzstd-jni.so`) strictly conform to Android 15's 16KB page-size execution matrix.

By enforcing these boundaries, the backend ensures the GotMind mobile app operates with absolute determinism, instant offline boot times, and complete insulation from API outages.
