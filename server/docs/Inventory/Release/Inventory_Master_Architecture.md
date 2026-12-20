# Inventory Master Architecture

## Objective
KoColor's server-side inventory architecture dictates the secure, deterministic, and verifiable delivery of structured product content (Apparel and Cosmetics) to the mobile client. It enforces a strict **Local-First, Static-First** design where clients consume normalized, cryptographically signed packages rather than engaging with live API endpoints.

## 1. Canonical Schema Normalization
External data from vendors (Shopify, Sephora, custom curation) is strictly forbidden from directly entering the mobile application. Instead, all incoming product inventory is piped through a Rust-based Normalization Compiler.
*   **Purpose**: Protects the mobile client from upstream schema mutations.
*   **Result**: The server outputs a purely deterministic JSON package (`Canonical KoColor Schema`) containing exact definitions for `.colorHex`, `.macroCategory`, `.microCategory`, and `.brand`.

## 2. Cryptographic Security Framework (Ed25519)
Every catalog package distributed by the server must be verifiably authentic.
*   **Seed Generation**: The server holds an ultra-secure `Ed25519` private key (`atelier-prod-01`) used to sign the finalized JSON output from the normalization compiler.
*   **Client Verification**: The Android app contains the pinned `Ed25519` public key. When a catalog OTA update is pulled, the app will instantly reject and discard the payload if the cryptographic signature fails validation.
*   **Data Integrity**: SHA-256 hashes are used as secondary content verification against corruption during transport.

## 3. Package Lifecycle
1.  **Generation**: The Rust compiler standardizes upstream inputs.
2.  **Signing**: The payload is securely signed with `atelier-prod-01`.
3.  **Compression**: The final canonical artifact is compressed using `zstd` for maximum bandwidth efficiency over mobile connections.
4.  **Distribution**: The resulting artifact (`manifest.json` and `.pack` files) is pushed to a Cloudflare static CDN edge network, ensuring 99.99% uptime with zero database overhead.

## 4. Architectural Enhancements for Production
*   **16KB Alignment**: Ensuring any server-provided native compression handlers conform to Android 15's 16KB page-size strict mode.
*   **JSON Sanitization**: Server-side output must ensure perfectly balanced string braces to prevent native parsing exceptions if AI-generated text or descriptions accidentally inject malformed arrays or raw JSON characters.

By enforcing these boundaries, the backend ensures the KoColor mobile app operates with absolute determinism, sub-millisecond local queries, and complete insulation from vendor API outages or schema tampering.
