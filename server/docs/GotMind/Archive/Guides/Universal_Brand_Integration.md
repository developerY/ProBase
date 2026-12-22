# Universal Brand Integration Guide: MAC, Zoe Nude, & Beyond

**Objective:** This document outlines the generic, universal pipeline for ingesting product catalogs from *any* cosmetic or fashion brand (such as MAC Cosmetics, Zoe Nude, or Sephora) into the KoColor ecosystem. 

By enforcing our **Local-First, Static-First** architecture, the mobile client remains completely agnostic to where the data originated. All brand-specific chaos is resolved on the server.

---

## 1. The Canonical Invariant
No matter what format a brand uses—whether it's a legacy XML feed, a modern Shopify GraphQL API, or an AI-optimized text dump—**the Android client only ever sees the Canonical KoColor Schema**. 

If MAC changes their website structure tomorrow, the Android app does not need an update. We simply update the server-side ingestion script, recompile the canonical `.pack`, and distribute it via the CDN.

---

## 2. Ingestion Strategies (The "Adapter" Layer)

To make our solution truly universal, the server operates a flexible "Adapter Layer" that translates external sources into our internal staging JSON.

### Strategy A: AI-Optimized Text Dumps (e.g., MAC Cosmetics)
Many modern brands are adopting LLM-friendly plain text endpoints, such as `https://www.maccosmetics.com/llms-full.txt`. 
Because this is unstructured (or semi-structured) text designed for AI consumption, we use a **Server-Side LLM Parsing Pipeline** to map it.

**The Workflow:**
1. **Fetch:** A server cron job fetches `llms-full.txt`.
2. **Chunk & Extract:** The text is chunked and passed through a server-side Gemini/Claude script with a strict `responseSchema`.
3. **Map:** The LLM is instructed to extract products and map them directly to KoColor's taxonomy:
   - Extract the Shade Name.
   - Infer the exact `colorHex` (e.g., "Ruby Woo" $\rightarrow$ `#E00129`).
   - Map to `MacroCategory.LIPS` and `MicroCategory.LIPSTICK`.
4. **Output:** The script outputs a structured `mac_staging.json` file.

### Strategy B: Structured Vendor APIs (e.g., Zoe Nude)
For in-house brands like **Zoe Nude Cosmetics** or partners utilizing Shopify/CommerceLayer, we bypass the LLM and use a direct deterministic mapping script.
- **Fetch:** Poll the Zoe Nude inventory REST/GraphQL API.
- **Transform:** A simple TypeScript/Python script maps the vendor fields (`product_type`, `hex_color`, `brand_name`) to the `KoColor` JSON schema.
- **Output:** Outputs `zoenude_staging.json`.

---

## 3. The Compilation & Distribution Pipeline

Once the adapter layer has produced a standardized `*_staging.json` file (regardless of whether it came from MAC's `llms-full.txt` or Zoe Nude's API), it enters the universal compilation pipeline.

### Step 3.1: Rust Normalization Compiler
The `mac_staging.json` and `zoenude_staging.json` files are fed into our Rust-based Normalization Compiler.
*   **Validation:** The compiler strictly enforces required fields (rejecting items missing a valid `#HEX` code or a recognized `MacroCategory`).
*   **Format:** Converts the JSON into a highly optimized, flat binary representation or deterministic canonical JSON payload.

### Step 3.2: Cryptographic Signing
The compiler signs the finalized payload using our offline/secure private key (`atelier-prod-01`).
*   This generates the Ed25519 cryptographic signature.
*   The payload is hashed (SHA-256).

### Step 3.3: Compression & Edge CDN
The signed payload is compressed using `zstd` (yielding `mac-cosmetics-v1.pack` and `zoe-nude-v1.pack`).
These files, along with an updated `manifest.json`, are uploaded to our Cloudflare CDN (R2 / Pages).

---

## 4. Mobile Client Consumption (Zero Changes Required)

Because we adhered to the Universal Pipeline, **the Android code requires zero modifications to support MAC or Zoe Nude.**

1. The Android app periodically fetches `manifest.json` from Cloudflare.
2. It detects new packages (`mac-cosmetics-v1.pack`, `zoe-nude-v1.pack`).
3. It downloads them, checks the SHA-256 hashes, verifies the Ed25519 signature against its pinned public key, and decompresses the `zstd` payload.
4. The items are seamlessly inserted into the local Room database as standard `CosmeticItem` entities.
5. The `StyleSimulatorEngine` instantly begins recommending MAC and Zoe Nude products based on their parsed `#HEX` values and thermal compatibilities.

---

## Summary of the Universal Process
To add **any** brand in the future:
1. Write a 50-line adapter script (API parser or LLM prompt) to generate a staging JSON.
2. Run the Rust compiler.
3. Upload to Cloudflare.
*The Android App handles the rest automatically.*
