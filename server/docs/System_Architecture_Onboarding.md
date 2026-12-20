# Engineering Onboarding: System Architecture Guide

Welcome to the team! This document is your technical compass. It provides a comprehensive, end-to-end view of the system's architecture, philosophy, and data pipelines. 

Our application (KoColor / ProBase) is an AI-driven, highly optimized personal styling and cosmetic inventory platform. We operate under three non-negotiable engineering principles:
1. **Local-First & Static-First:** We do not rely on fragile, heavy REST APIs for product data. Everything is packaged, pushed to the edge, and processed locally on-device.
2. **Absolute Privacy & Compliance:** Zero tracking (`AD_ID` purged), zero hidden health queries, and strict HTTP log redaction.
3. **Keyless Architecture:** The Android client ships with **zero** raw API keys. All integrations are brokered securely via cryptographic attestation.

---

## 1. The Backend (Serverless Edge Infrastructure)
Our backend infrastructure is completely serverless, utilizing Cloudflare Workers and global CDNs. There are two primary domains, documented in `server/docs/`.

### A. The Gemma Proxy (AI Inference)
To protect our Generative AI quotas and prevent key scraping, the Android app never talks to Google's AI directly.
- **Firebase App Check:** The mobile client generates an RS256 JWT using Google Play Integrity.
- **Cloudflare Worker:** The request hits our proxy (`https://kocolor-gemma-proxy...`). The Worker validates the App Check JWT against Google's public JWKS.
- **Key Injection:** Only upon successful validation does the Worker inject the hidden `GEMINI_API_KEY` (stored as an encrypted edge secret) and forward the prompt to Google's Generative Language API. It immediately fails over (e.g., from `gemini-3.8-flash` to `gemini-flash-lite-latest`) if it detects a 503 capacity error.

### B. The Inventory Pipeline (Catalog Distribution)
Vendor catalogs (Shopify, Sephora) are incredibly volatile. We insulate the mobile app from upstream changes.
- **Rust Normalization Compiler:** We pipe all external catalogs through a Rust compiler that outputs a deterministic, normalized "Canonical KoColor Schema".
- **Cryptographic Trust (Ed25519):** The server signs the final catalog package using a highly secure Ed25519 private key (`atelier-prod-01`).
- **Compression & CDN:** The payload is compressed with `zstd` and hosted on Cloudflare's static edge. 

---

## 2. The Android Client (Data & Security)
The mobile app is built natively in Kotlin, emphasizing performance, modularity, and strict safety guardrails.

### 2.1. Cryptographic Package Ingestion
When the app pulls an Over-The-Air (OTA) inventory catalog from the CDN:
1. It computes the **SHA-256** hash to ensure transmission integrity.
2. It verifies the **Ed25519 signature** against a public key pinned in the app.
3. If verified, it decompresses the `zstd` payload. (Native libraries like `libzstd-jni` are rigidly compiled to **16KB page-size alignment** to support Android 15+).

### 2.2. Security Guardrails
- **Fail-Fast Release Signing:** Our `build.gradle.kts` enforces a strict `GradleException` if environmental keystore credentials are missing, preventing silent test-signed or unsigned `.aab` production builds.
- **ProGuard & Logging:** Production builds strip all internal logging (`Log.v`, `Log.d`, `Log.i`) and gate HTTP interceptors to `Level.NONE` so API keys and wardrobe manifests never leak into device Logcat.

---

## 3. The AI Fashion Advisor Pipeline (`StyleSimulatorEngine`)
The core of the application is the AI styling engine. When a user requests an outfit, the app executes a highly orchestrated pipeline combining local deterministic math and cloud AI.

### Phase 1: NLP Context & Pruning
- **KeywordMatcher:** Uses canonical stemming and regex word-boundaries (`\b`) to analyze the user's local wardrobe. (e.g., ensuring "lip" doesn't falsely match "Eclipse Eyeshadow").
- **WardrobeCandidateFilter:** Eliminates inappropriate items (e.g., heavy boots are penalized by `-0.30f` in warm weather; outerwear is banned indoors/hot weather). 

### Phase 2: AI Preflight & Cache
- **RoleGapAnalyzer:** Evaluates the user's available items. If the user doesn't own enough items to build an outfit (`SHOES + (DRESSES || (TOPS + BOTTOMS))`), the system skips the AI call to save tokens and latency. Note: `ACTIVEWEAR` natively satisfies the `TOPS` slot requirement.
- **PromptCacheRepository:** Generates a fingerprint of the request. If cached, it decodes the response instantly.

### Phase 3: Cloud AI & Sanitization
- **FirebaseAiClient:** Requests a JSON response from the Gemma Proxy.
- **JsonSanitizer:** Uses a balanced-brace state machine to safely extract JSON in case the LLM hallucinates conversational text around the object.

### Phase 4: Validation & Deterministic Repair
- **RecommendationValidator:** Deduplicates output (preventing the AI from suggesting two pairs of shoes) and normalizes hallucinated IDs (e.g., if the AI returns `"93"`, the validator corrects it to `"c_93"`).
- **Deterministic Missing Role Backfill:** If the AI forgot a required cosmetic role (Eye, Cheek, Lip, Nail) or an outfit slot, local logic injects the highest-rated eligible item mathematically to rescue the blueprint.

### Phase 5: The 3-Axis Evaluator Pipeline
Every outfit (whether AI-generated or locally cached) passes through the `FashionistaEngine` for mathematical grading (`[0.0, 100.0]`).
1. **SilhouetteGrader (35%):** Evaluates physical proportions. Understands the "Rule of Thirds" (e.g., Cropped Tops paired with High-Waisted Culottes) and one-piece `DRESSES` structural cohesion.
2. **ColorHarmonicsEvaluator (40%):** Evaluates LCh (Lightness, Chroma, Hue) spatial geometry across the garments, utilizing continuous piecewise-linear curves to prevent artificial "score cliffs."
3. **ContrastAnchorEvaluator (25%):** Grades how well the outfit adheres to the user's skin depth and undertones.

---

## 4. UI Architecture & Navigation
- **Jetpack Compose:** The entire UI is declarative.
- **Navigation (`KoColorRoute`):** We use a type-safe, sealed class navigation architecture. E.g., clicking on a travel checklist item extracts the item ID and routes to `navTo(KoColorRoute.WardrobeDetail(id))` or `KoColorRoute.CosmeticDetail(id)`.
- **Modularization:** The codebase separates logic into distinct feature modules (e.g., `:features:ai:firebase`, `:features:inventory`, `:features:home`) keeping Gradle build times lightning fast.

## 5. Development & Testing
- We rely heavily on unit testing, boasting a 107-test suite for the data/analyzer modules alone.
- **To test your changes locally:**
  ```bash
  ./gradlew :applications:kocolor:data:testDebugUnitTest
  ./gradlew :applications:kocolor:apps:mobile:assembleDebug
  ```

Welcome aboard! If you touch the recommendation logic, remember to run the evaluator tests. If you touch the proxy, remember to update the Wrangler Cloudflare configuration.
