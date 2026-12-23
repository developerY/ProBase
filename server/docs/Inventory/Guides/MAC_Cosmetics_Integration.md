# Comprehensive Guide: Integrating MAC Cosmetics into KoColor

This document provides a highly detailed, end-to-end walkthrough for integrating **MAC Cosmetics** into the KoColor ecosystem. 

Because we strictly follow a **Local-First, Static-First** architecture, the Android application will *never* query MAC's APIs directly. Instead, we use a server-side ingestion adapter to standardize MAC's data, sign it cryptographically, host it on an independent Cloudflare Pages CDN, and configure the Android app to sync it.

---

## Phase 1: Data Ingestion (The Rust Adapter)

MAC does not offer a cleanly structured REST API for KoColor's exact taxonomy. Instead, we use an AI-assisted Rust adapter that consumes their unstructured text (e.g., `llms-full.txt`) and maps it to our Canonical Schema.

1. **Locate the Adapter:** 
   Navigate to `server/Inventory/adapters/mac/`. We have already scaffolded a Rust application here that uses `tokio` and `serde`.
2. **Review the Logic (`src/main.rs`):**
   The adapter takes raw MAC text (like "Shade: Ruby Woo - Very matte vivid blue-red") and passes it through an LLM (Gemini/Claude) with a strict JSON schema prompt to infer the exact `#HEX` color and KoColor Category (`LIPS` / `LIPSTICK`).
3. **Execute the Adapter:**
   ```bash
   cd server/Inventory/adapters/mac/
   cargo run
   ```
   **Output:** This will generate a `mac_staging.json` file containing standardized data.
4. **Stage the Output & Images:**
   - Create a directory: `server/Inventory/package/input/MacCosmetics/LIPS/`
   - Move the parsed products into JSON files here (e.g., `mac-lip-001.json`).
   - Download the corresponding MAC product images (high-res PNGs) and place them alongside the JSON files (e.g., `mac-lip-001.png`).

---

## Phase 2: Package Configuration

The Rust Normalization Compiler (`kc-optimizer`) needs instructions on how to group MAC's products into downloadable vaults (`.kpkg` files).

1. **Create TOML Configurations:**
   Create a new directory: `server/Inventory/package/input/package_configs/mac/`
2. **Add a Lips Vault (`mac-lips-vault.toml`):**
   ```toml
   [package_metadata]
   id = "mac-lips"
   name = "MAC Lipstick Collection"
   description = "Iconic matte and satin finishes from MAC Cosmetics."
   publisher = "MAC Cosmetics"
   pack_type = "COSMETICS"
   version = 1

   [assortment]
   includes = [
       "mac-lip-rubywoo",
       "mac-lip-velvetteddy"
   ]
   ```

---

## Phase 3: Cryptography & The Deployment Script

We need a dedicated signing key and deployment script to push MAC's catalog to a completely independent Cloudflare CDN.

1. **Generate an Ed25519 Key Pair:**
   Use the `gotmind-learn` CLI or an OpenSSL Ed25519 generator to create a 64-character private seed and a 64-character public key.
   *   **Save the Private Seed** in your password manager (e.g., `MAC_SIGNING_SEED_HEX`).
   *   **Save the Public Key** for the Android app.
   *   **Define the Key ID:** `mac-prod-01`.

2. **Create the Deployment Script:**
   Create `server/Inventory/package/deploy_mac.sh`:
   ```bash
   #!/usr/bin/env bash
   set -euo pipefail

   ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
   DIST_DIR="$ROOT/dist/staging"

   echo "========================================"
   echo " Cloudflare Pages Deployment (MAC Cosmetics)"
   echo "========================================"

   export CATALOG_TARGET="mac"
   export KOCOLOR_KEY_ID="mac-prod-01"
   # Make sure you export MAC_SIGNING_SEED_HEX to KOCOLOR_SIGNING_SEED_HEX before running

   bash "$ROOT/runMe.sh"

   echo "🧹 Cleaning up..."
   rm -rf "$DIST_DIR/inventory/dist/json"

   echo "📝 Writing Cloudflare _headers..."
   cat << 'HEADERS' > "$DIST_DIR/_headers"
   /*
     Access-Control-Allow-Origin: *
   /inventory/dist/assets/*
     Cache-Control: public, max-age=31536000, immutable
   /inventory/dist/*.kpkg
     Cache-Control: public, max-age=31536000, immutable
   /inventory/dist/notes/*
     Cache-Control: public, max-age=31536000, immutable
   /inventory/dist/search_index.json
     Cache-Control: public, max-age=300
   /inventory/dist/*manifest.json
     Cache-Control: public, max-age=300
   HEADERS

   echo "🚀 Deploying to mac-cosmetics-cdn..."
   npx wrangler pages deploy "$DIST_DIR" --project-name mac-cosmetics-cdn
   ```
   Run `chmod +x deploy_mac.sh`.

---

## Phase 4: Cloudflare Setup

1. **Create the Project:**
   Open a terminal and run:
   ```bash
   npx wrangler pages project create mac-cosmetics-cdn --production-branch main
   ```
2. **Adjust Security Settings:**
   Go to the Cloudflare Dashboard → **Workers & Pages** → `mac-cosmetics-cdn`.
   *   **Settings → Optimization:** Turn OFF Auto Minify.
   *   **Settings → Security (if custom domain attached):** Turn OFF Bot Fight Mode.
   *   **Rules:** Ensure no redirect rules are enabled, as Android will block HTTP 301/302s.

3. **Deploy the Catalog:**
   ```bash
   export KOCOLOR_SIGNING_SEED_HEX="<your_mac_private_seed_here>"
   ./deploy_mac.sh
   ```

---

## Phase 5: Android App Integration

To make KoColor aware of the new MAC catalog, update three files in the Android client.

### 1. `SecurityConstants.kt`
Add the MAC public key so the app can verify the downloaded packages:
```kotlin
const val MAC_ROOT_PUBLIC_KEY = "<the_64_char_public_key_generated_in_phase_3>"
const val MAC_TRUSTED_KEY_ID = "mac-prod-01"

val TRUSTED_KEYS: Map<String, String> = mapOf(
    KOCOLOR_TRUSTED_KEY_ID to KOCOLOR_ROOT_PUBLIC_KEY,
    ZOENUDE_TRUSTED_KEY_ID to ZOENUDE_ROOT_PUBLIC_KEY,
    MAC_TRUSTED_KEY_ID to MAC_ROOT_PUBLIC_KEY // <-- ADD THIS
)
```

### 2. `StarterPackRepository.kt`
Add the Cloudflare URL to the sync array:
```kotlin
val CDN_ENDPOINTS = listOf(
    "https://kocolor-fashion-cdn.pages.dev/inventory/dist/",
    "https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/",
    "https://zoenude-cdn.pages.dev/inventory/dist/",
    "https://mac-cosmetics-cdn.pages.dev/inventory/dist/" // <-- ADD THIS
)
```

### 3. `CatalogBrand.kt`
Add MAC to the `CatalogBrand` enum so it receives distinct UI styling in the Boutique and Sync Hub.
```kotlin
enum class CatalogBrand(...) {
    // ... KOCOLOR, ZOE_NUDE ...
    MAC_COSMETICS(
        id = "MAC_COSMETICS",
        displayName = "MAC Cosmetics",
        shortTitle = "MAC",
        badgeLabel = "ICONIC PIGMENTS",
        subtitle = "ALL AGES, ALL RACES, ALL GENDERS",
        tagline = "Professional-grade cosmetics known for high-impact color.",
        heroCosmeticsPackId = "mac-lips"
    );

    companion object {
        fun matchesPack(brand: CatalogBrand, pack: PackInfo): Boolean {
            return when (brand) {
                MAC_COSMETICS -> pack.id.startsWith("mac-") || pack.publisher.contains("MAC")
                // ...
            }
        }
    }
}
```

## Conclusion
Build and run the Android app! 

**Result:** The KoColor app will silently pull down `mac-lips-vault`, verify the Ed25519 signature natively using Tink, unzip the payload using Zstd, and inject MAC products right alongside Zoe Nude and KoColor Atelier inside the local Room database, making them instantly available to the `StyleSimulatorEngine` AI logic without ever talking directly to a MAC server.
