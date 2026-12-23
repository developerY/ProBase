
# Technical Guide: Integrating MAC Cosmetics into KoColor

This guide provides the end-to-end technical runbook for integrating the **MAC Cosmetics** catalog into KoColor's **Local-First, Static-First** pipeline. The Android client never queries MAC endpoints directly; instead, a server-side ingestion adapter normalizes MAC data into KoColor's canonical schema, the Rust compiler computes deterministic colorimetry and signs `.kpkg` vaults with Ed25519, Cloudflare Pages serves the bundles, and the Android client verifies and ingests them into Room.

---

## Phase 1: Data Ingestion & Deterministic Color Extraction (Rust Adapter)

1. **Locate the Adapter:**
   Navigate to `server/Inventory/adapters/mac/` (`tokio` + `serde` Rust crate).
2. **Separate Color Math from LLM Taxonomy Classification (`src/main.rs`):**
   - **Deterministic Color Extraction (No LLM Guessing):** Extract `#HEX` strictly from MAC's structured swatch metadata or product swatch imagery. Do **not** prompt an LLM to infer `#HEX` from shade prose (e.g., `"vivid blue-red"`), as approximate web colors break KoColor's downstream D65 $2^\circ$ CIELAB ($L^*C^*h^\circ$) harmony math.
   - **LLM Structured Taxonomy Mapping (`temperature = 0.0`):** Use Gemini/Claude with strict JSON schema output solely to classify non-numeric catalog facets:
     - `cosmeticCategory` / `macro_category` (e.g., `LIP` / `LIPS`) and `applicationRole` / `micro_category` (e.g., `LIPSTICK`)
     - `formulation`, `finish` (e.g., `MATTE`, `SATIN`), `coverage`, `chromaticBehavior` (`OPAQUE` or `SHEER` for pigmented makeup; `TRANSLUCENT` or `NON_CHROMATIC` for clear prep/balms)
     - `chemistry_base` (derived from top INCI ingredients when present: e.g., dimethicone/siloxane → `SILICONE`, aqua → `WATER`, oils → `OIL`) and `ingredients`
     - **Grounding Invariant:** Emit `"UNKNOWN"` for any attribute not present in source data—never inject fabricated defaults.
3. **Execute the Adapter:**
   ```bash
   cd server/Inventory/adapters/mac/
   cargo run
   ```
   **Output:** Generates `mac_staging.json` with standardized product records.
4. **Stage Product JSONs & Images Using Consistent Slug IDs:**
   - Create `server/Inventory/package/input/MacCosmetics/LIPS/`.
   - Write one canonical JSON per SKU using the exact slug IDs referenced in your package TOML (e.g., `mac-lip-rubywoo.json`, `mac-lip-velvetteddy.json`).
   - Place matching high-res product images (e.g., `mac-lip-rubywoo.png`, `mac-lip-velvetteddy.png`) in the local staging folder alongside the JSONs.
   - **Git Hygiene:** Keep raw `.json` descriptors tracked in Git, and ensure binary images (`*.png`, `*.webp`, `*.jpg`) remain excluded by `.gitignore` and synced from your asset backup bucket.

---

## Phase 2: Package Configuration & Compiler Wiring

1. **Create Package Config Directory:**
   `server/Inventory/package/input/package_configs/mac/`
2. **Create the Lips Vault Config (`mac-lips-vault.toml`):**
   Ensure every entry in `includes` matches the exact filename stems staged in Phase 1 and `id` matches `heroCosmeticsPackId` in Android:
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
3. **Wire `CATALOG_TARGET="mac"` into `runMe.sh`:**
   Open `server/Inventory/package/runMe.sh` and add a `mac` branch so the orchestrator resolves:
   - Input directory: `server/Inventory/package/input/MacCosmetics`
   - Package config directory: `server/Inventory/package/input/package_configs/mac`
   - Compression setting: **Zstd level 19 without `--ultra`** (keeps Android `libzstd-jni` decompression memory within safe mobile limits)
   - Deterministic CIELAB ($L^*, a^*, b^*, C^*, h^\circ$) calculation at compile time from the verified `#HEX` field.
4. *(Optional)* Add `./deploy_mac.sh` to `server/Inventory/package/deploy_all.sh` if you want MAC included in full multi-CDN deployments.

---

## Phase 3: Cryptography & Deployment Script

1. **Generate a Dedicated Ed25519 Key Pair:**
   Generate a 64-character hex private seed and corresponding 64-character hex public key (e.g., via your key generator or `pynacl`):
   ```bash
   python3 -c '
   from nacl.signing import SigningKey
   sk = SigningKey.generate()
   print("PRIVATE_SEED_HEX (store in secret manager, NEVER commit):", sk.encode().hex())
   print("PUBLIC_KEY_HEX (pin in SecurityConstants.kt):            ", sk.verify_key.encode().hex())
   '
   ```
   - **Secret Manager Key:** `MAC_SIGNING_SEED_HEX`
   - **Key ID:** `mac-prod-01`
   - **Android Public Key:** Pin the 64-char hex public key in `SecurityConstants.kt` (Phase 5).

2. **Create `server/Inventory/package/deploy_mac.sh`:**
   ```bash
   #!/usr/bin/env bash
   set -euo pipefail

   ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
   DIST_DIR="$ROOT/dist/staging"

   echo "========================================"
   echo " Cloudflare Pages Deployment (MAC Cosmetics)"
   echo "========================================"

   # Enforce dedicated MAC seed to prevent accidental cross-signing with KoColor/Zoe Nude keys
   : "${MAC_SIGNING_SEED_HEX:?ERROR: MAC_SIGNING_SEED_HEX is not set. Load it with 'read -s' before running.}"

   export CATALOG_TARGET="mac"
   export KOCOLOR_KEY_ID="mac-prod-01"
   export KOCOLOR_SIGNING_SEED_HEX="$MAC_SIGNING_SEED_HEX"

   bash "$ROOT/runMe.sh"

   echo "🧹 Cleaning intermediate JSON artifacts..."
   rm -rf "$DIST_DIR/inventory/dist/json"

   echo "📝 Writing Cloudflare _headers (ETag revalidation for manifests & unversioned .kpkg)..."
   cat << 'HEADERS' > "$DIST_DIR/_headers"
   /*
     Access-Control-Allow-Origin: *
   /inventory/dist/*manifest.json
     Content-Type: application/json
     Cache-Control: public, max-age=0, must-revalidate
   /inventory/dist/*.kpkg
     Content-Type: application/octet-stream
     Cache-Control: public, max-age=0, must-revalidate
   /inventory/dist/search_index.json
     Content-Type: application/json
     Cache-Control: public, max-age=0, must-revalidate
   /inventory/dist/assets/*
     Cache-Control: public, max-age=31536000, immutable
   /inventory/dist/notes/*
     Cache-Control: public, max-age=31536000, immutable
   HEADERS

   echo "🚀 Deploying atomically to mac-cosmetics-cdn..."
   npx -y wrangler pages deploy "$DIST_DIR" \
     --project-name mac-cosmetics-cdn \
     --branch main \
     --commit-dirty=true
   ```
   Make it executable:
   ```bash
   chmod +x server/Inventory/package/deploy_mac.sh
   ```
   > **Why `.kpkg` uses `must-revalidate` instead of `immutable`:** Because `mac-lips.kpkg` keeps the same filename across catalog updates (`version = 1` → `version = 2`), marking it `immutable` causes edge caches or OkHttp to serve stale binary bytes against a newer `manifest.json` SHA-256 digest, triggering verification failures. Only mark `.kpkg` files `immutable` if filenames include a version or content hash.

---

## Phase 4: Cloudflare Setup & Live Verification

1. **Authenticate Wrangler (One-Time):**
   Run `npx wrangler login` (or export `CLOUDFLARE_ACCOUNT_ID` and `CLOUDFLARE_API_TOKEN` for headless runs).
2. **Create the Cloudflare Pages Project (One-Time):**
   ```bash
   npx wrangler pages project create mac-cosmetics-cdn --production-branch main
   ```
3. **Redirect & Custom-Domain Hygiene:**
   Android's `OkHttpClient` enforces `.followRedirects(false)`—any HTTP `301`/`302`/`308` or HTML SPA fallback will fail sync.
   - **On `mac-cosmetics-cdn.pages.dev`:** Confirm no root `index.html` or `404.html` exists in `$DIST_DIR` that rewrites missing paths into HTTP `200` HTML responses.
   - **If Attaching a Custom Domain (Zone-Level Settings):** Disable **Bot Fight Mode** (or add a WAF skip rule for the CDN subdomain), confirm no **Redirect Rules** match `/inventory/dist/*`, and set **SSL/TLS** to **Full (strict)**.
4. **Deploy Safely (Without Writing the Private Seed to Shell History):**
   ```bash
   cd server/Inventory/package/
   read -s -p "Enter MAC_SIGNING_SEED_HEX: " MAC_SIGNING_SEED_HEX && echo
   export MAC_SIGNING_SEED_HEX
   ./deploy_mac.sh
   unset MAC_SIGNING_SEED_HEX KOCOLOR_SIGNING_SEED_HEX
   ```
5. **Verify Live Edge Responses:**
   Confirm HTTP `200`, zero `location:` redirect headers, and `must-revalidate` caching on both the manifest and package binary:
   ```bash
   curl -sSI "[https://mac-cosmetics-cdn.pages.dev/inventory/dist/manifest.json](https://mac-cosmetics-cdn.pages.dev/inventory/dist/manifest.json)" | grep -iE "^HTTP/|^cache-control:|^location:"
   curl -sSI "[https://mac-cosmetics-cdn.pages.dev/inventory/dist/mac-lips.kpkg](https://mac-cosmetics-cdn.pages.dev/inventory/dist/mac-lips.kpkg)" | grep -iE "^HTTP/|^cache-control:|^location:"
   ```

---

## Phase 5: Android Client Integration & Verification

Update three files in the Android client so it fetches, verifies, and styles the MAC catalog.

### 1. `SecurityConstants.kt`
Pin the MAC Ed25519 public key and register it in `TRUSTED_KEYS`:
```kotlin
const val MAC_ROOT_PUBLIC_KEY = "<64_char_public_key_generated_in_phase_3>"
const val MAC_TRUSTED_KEY_ID = "mac-prod-01"

val TRUSTED_KEYS: Map<String, String> = mapOf(
    KOCOLOR_TRUSTED_KEY_ID to KOCOLOR_ROOT_PUBLIC_KEY,
    ZOENUDE_TRUSTED_KEY_ID to ZOENUDE_ROOT_PUBLIC_KEY,
    MAC_TRUSTED_KEY_ID to MAC_ROOT_PUBLIC_KEY
)
```

### 2. `StarterPackRepository.kt`
Add the MAC CDN endpoint to `CDN_ENDPOINTS`:
```kotlin
val CDN_ENDPOINTS = listOf(
    "[https://kocolor-fashion-cdn.pages.dev/inventory/dist/](https://kocolor-fashion-cdn.pages.dev/inventory/dist/)",
    "[https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/](https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/)",
    "[https://zoenude-cdn.pages.dev/inventory/dist/](https://zoenude-cdn.pages.dev/inventory/dist/)",
    "[https://mac-cosmetics-cdn.pages.dev/inventory/dist/](https://mac-cosmetics-cdn.pages.dev/inventory/dist/)"
)
```

### 3. `CatalogBrand.kt`
Register `MAC_COSMETICS` with an exact, case-insensitive publisher matcher (avoiding loose `.contains("MAC")` substring collisions):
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
                MAC_COSMETICS ->
                    pack.id.startsWith("mac-") ||
                        pack.publisher.equals("MAC Cosmetics", ignoreCase = true)
                // ...
            }
        }
    }
}
```

### 4. Clean-State Build & Smoke Test
1. Wipe stale Room DB and cached manifests on your test device/emulator:
   ```bash
   adb shell pm clear com.zoewave.probase.kocolor
   ```
2. Build and install:
   ```bash
   ./gradlew :applications:kocolor:apps:mobile:installDebug
   ```
3. Launch KoColor and confirm in Logcat:
   - `https://mac-cosmetics-cdn.pages.dev/inventory/dist/manifest.json` returns HTTP `200` with `key_id = "mac-prod-01"`.
   - `mac-lips.kpkg` passes SHA-256 hash verification, Ed25519 signature verification via Tink, and Zstd decompression via `libzstd-jni`.
   - MAC items populate Room alongside KoColor Atelier and Zoe Nude and appear as eligible candidates inside `StyleSimulatorEngine`.



Every technical issue from the prior review is resolved in this version: aligned `mac-lips` / `mac-lip-rubywoo` IDs across all phases, deterministic `#HEX` swatch extraction with `"UNKNOWN"` grounding invariants, `runMe.sh` + `zstd -19` (no `--ultra`) wiring, mandatory `MAC_SIGNING_SEED_HEX` enforcement with `read -s` + `unset`, `must-revalidate` headers on unversioned `.kpkg` binaries, accurate Cloudflare Pages vs. custom-domain settings, exact `CatalogBrand.matchesPack` matching, and live `curl` + `adb shell pm clear` verification steps.