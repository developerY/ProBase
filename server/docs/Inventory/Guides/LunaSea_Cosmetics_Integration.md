# Comprehensive Guide: Integrating LunaSea Cosmetics into KoColor

This document provides a highly detailed, end-to-end walkthrough for integrating **LunaSea Cosmetics** into the KoColor ecosystem.

*LunaSea Cosmetics* is characterized by its oceanic, ethereal, bioluminescent aesthetic, prioritizing sustainable seaweed-infused formulas. 

Because we strictly follow a **Local-First, Static-First** architecture, the Android application will *never* query LunaSea's APIs directly. Instead, we use a server-side ingestion adapter to standardize their Shopify GraphQL data, sign it cryptographically, host it on an independent Cloudflare Pages CDN, and configure the Android app to sync it.

---

## Phase 1: Data Ingestion (The Rust Adapter)

LunaSea operates a robust Shopify backend, meaning we can query their GraphQL Admin API to extract product tags, variants, and metafields deterministically without relying on AI text parsing.

1. **Locate the Adapter:**
   Navigate to `server/Inventory/adapters/lunasea/`. We have scaffolded a Rust application here that uses `tokio` for async fetching and `serde` for GraphQL payload deserialization.
2. **Review the Logic (`src/main.rs`):**
   The adapter queries the GraphQL API to extract the `ShopifyNode` (Product) and its `ShopifyVariants`. It maps custom Shopify tags (e.g., `"highlighter"`) directly to KoColor's taxonomy (`DIMENSION` / `HIGHLIGHTER`) and extracts the precise `#HEX` code from the variant metafields.
3. **Execute the Adapter:**
   ```bash
   cd server/Inventory/adapters/lunasea/
   cargo run
   ```
   **Output:** This generates a `lunasea_staging.json` file containing standardized data, shielding the Android app from any future Shopify API deprecations.
4. **Stage the Output & Images:**
   - Create a directory: `server/Inventory/package/input/LunaSea/DIMENSION/`
   - Move the parsed products into JSON files here (e.g., `ls-glow-01.json`).
   - Download the corresponding LunaSea product images (high-res PNGs) and place them alongside the JSON files.

---

## Phase 2: Package Configuration

The Rust Normalization Compiler (`kc-optimizer`) needs instructions on how to group LunaSea's products into downloadable vaults (`.kpkg` files).

1. **Create TOML Configurations:**
   Create a new directory: `server/Inventory/package/input/package_configs/lunasea/`
2. **Add a Dimension Vault (`lunasea-dimension-vault.toml`):**
   ```toml
   [package_metadata]
   id = "lunasea-dimension"
   name = "LunaSea Bioluminescent Glow"
   description = "Seaweed-infused liquid highlighters and blushes."
   publisher = "LunaSea Cosmetics"
   pack_type = "COSMETICS"
   version = 1

   [assortment]
   includes = [
       "ls-glow-01",
       "ls-blush-04"
   ]
   ```

---

## Phase 3: Cryptography & The Deployment Script

We need a dedicated signing key and deployment script to push LunaSea's catalog to a completely independent Cloudflare CDN.

1. **Generate an Ed25519 Key Pair:**
   Create a 64-character private seed and a 64-character public key.
   *   **Save the Private Seed** in your password manager.
   *   **Save the Public Key** for the Android app.
   *   **Define the Key ID:** `lunasea-prod-01`.

2. **Create the Deployment Script:**
   Create `server/Inventory/package/deploy_lunasea.sh`:
   ```bash
   #!/usr/bin/env bash
   set -euo pipefail

   ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
   DIST_DIR="$ROOT/dist/staging"

   echo "========================================"
   echo " Cloudflare Pages Deployment (LunaSea)"
   echo "========================================"

   export CATALOG_TARGET="lunasea"
   export KOCOLOR_KEY_ID="lunasea-prod-01"
   # Make sure you export LUNASEA_SIGNING_SEED_HEX to KOCOLOR_SIGNING_SEED_HEX before running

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

   echo "🚀 Deploying to lunasea-cdn..."
   npx wrangler pages deploy "$DIST_DIR" --project-name lunasea-cdn
   ```
   Run `chmod +x deploy_lunasea.sh`.

---

## Phase 4: Cloudflare Setup

1. **Create the Project:**
   Open a terminal and run:
   ```bash
   npx wrangler pages project create lunasea-cdn --production-branch main
   ```
2. **Adjust Security Settings:**
   Go to the Cloudflare Dashboard → **Workers & Pages** → `lunasea-cdn`.
   *   **Settings → Optimization:** Turn OFF Auto Minify.
   *   **Settings → Security (if custom domain attached):** Turn OFF Bot Fight Mode.
   *   **Rules:** Ensure no redirect rules are enabled, as Android will block HTTP 301/302s.

3. **Deploy the Catalog:**
   ```bash
   export KOCOLOR_SIGNING_SEED_HEX="<your_lunasea_private_seed_here>"
   ./deploy_lunasea.sh
   ```

---

## Phase 5: Android App Integration

To make KoColor aware of the new LunaSea catalog, update three files in the Android client.

### 1. `SecurityConstants.kt`
Add the LunaSea public key so the app can verify the downloaded packages:
```kotlin
const val LUNASEA_ROOT_PUBLIC_KEY = "<the_64_char_public_key_generated_in_phase_3>"
const val LUNASEA_TRUSTED_KEY_ID = "lunasea-prod-01"

val TRUSTED_KEYS: Map<String, String> = mapOf(
    KOCOLOR_TRUSTED_KEY_ID to KOCOLOR_ROOT_PUBLIC_KEY,
    ZOENUDE_TRUSTED_KEY_ID to ZOENUDE_ROOT_PUBLIC_KEY,
    MAC_TRUSTED_KEY_ID to MAC_ROOT_PUBLIC_KEY,
    LUNASEA_TRUSTED_KEY_ID to LUNASEA_ROOT_PUBLIC_KEY // <-- ADD THIS
)
```

### 2. `StarterPackRepository.kt`
Add the Cloudflare URL to the sync array:
```kotlin
val CDN_ENDPOINTS = listOf(
    "https://kocolor-fashion-cdn.pages.dev/inventory/dist/",
    "https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/",
    "https://zoenude-cdn.pages.dev/inventory/dist/",
    "https://mac-cosmetics-cdn.pages.dev/inventory/dist/",
    "https://lunasea-cdn.pages.dev/inventory/dist/" // <-- ADD THIS
)
```

### 3. `CatalogBrand.kt`
Add LunaSea to the `CatalogBrand` enum so it receives distinct UI styling in the Boutique and Sync Hub.
```kotlin
enum class CatalogBrand(...) {
    // ... KOCOLOR, ZOE_NUDE, MAC_COSMETICS ...
    LUNASEA_COSMETICS(
        id = "LUNASEA_COSMETICS",
        displayName = "LunaSea Cosmetics",
        shortTitle = "LunaSea",
        badgeLabel = "BIOLUMINESCENT BEAUTY",
        subtitle = "HARNESS THE TIDE",
        tagline = "Oceanic, ethereal aesthetics powered by sustainable marine botanicals.",
        heroCosmeticsPackId = "lunasea-dimension"
    );

    companion object {
        fun matchesPack(brand: CatalogBrand, pack: PackInfo): Boolean {
            return when (brand) {
                LUNASEA_COSMETICS -> pack.id.startsWith("lunasea-") || pack.publisher.contains("LunaSea")
                // ...
            }
        }
    }
}
```

## Conclusion
Build and run the Android app! 

**Result:** The KoColor app will silently pull down `lunasea-dimension-vault`, verify the Ed25519 signature natively using Tink, unzip the payload using Zstd, and inject LunaSea products right alongside Zoe Nude, MAC, and KoColor Atelier inside the local Room database. The `StyleSimulatorEngine` AI logic will instantly begin recommending these bioluminescent shades without ever talking directly to LunaSea's Shopify API.
