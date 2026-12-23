# Master Catalog Generation & Deployment Guide

This document outlines the end-to-end operational runbook for configuring, building, and deploying the three primary product catalogs to the Cloudflare CDN:
1. **KoColor Wardrobe Inventory** (Apparel / Fashion)
2. **KoColor Cosmetics Inventory** (In-house Beauty)
3. **Zoe Nude Cosmetics Inventory** (Partner Brand)

Because of our strict **Local-First, Static-First** architecture, all three catalogs follow the exact same secure compilation and distribution pipeline. 

---

## Phase 1: Data Ingestion & Staging

Before compiling, raw data must be staged into the `server/Inventory/package/input/` directory.

### 1. KoColor Wardrobe & KoColor Cosmetics
KoColor's native catalogs are authored directly as `.json` (KPSS format) and `.notes.json` files accompanied by raw `.png` imagery.
*   **Path:** `server/Inventory/package/input/KoColor/APPAREL/` (Wardrobe)
*   **Path:** `server/Inventory/package/input/KoColor/LIPS/`, `EYES/`, etc. (Cosmetics)
*   **Action:** No adapter is required. Simply add or edit the JSON files and high-res PNGs in these directories.

### 2. Zoe Nude Cosmetics
Zoe Nude is a partner brand ingested via an API adapter.
*   **Path:** `server/Inventory/adapters/zoe_nude/`
*   **Action:** 
    1. Navigate to the adapter directory: `cd server/Inventory/adapters/zoe_nude`
    2. Run the Rust integration adapter: `cargo run`
    3. This fetches the structured vendor API, maps it to the Canonical Schema, and outputs `zoe_nude_staging.json`. 
    4. Move the output and associated images to `server/Inventory/package/input/ZoeNude/`.

---

## Phase 2: TOML Vault Configuration

The Rust compiler uses `.toml` manifests to decide how to group individual SKUs into compressed `.kpkg` vaults. 
*   **Path:** `server/Inventory/package/input/package_configs/`

When you update a product (e.g., change a price or add a new Zoe Nude lipstick), you **must increment the version** in the corresponding TOML file. Because of our recent architectural upgrades, this dynamically dictates the client's OTA update logic.

**Example: `zoenude-lips.toml`**
```toml
[package_metadata]
id = "zoenude-lips"
name = "Zoe Nude Lip Collection"
description = "Velvet liquid lipsticks."
publisher = "Zoe Nude Cosmetics"
pack_type = "COSMETICS"
version = 2  # <-- INCREMENT THIS WHEN CONTENT CHANGES

[assortment]
includes = [
    "zn-lip-001",
    "zn-lip-002"
]
```

---

## Phase 3: Compilation & Cryptographic Signing (`runMe.sh`)

This phase invokes the Rust `kc-optimizer` and `kc-distributor`. It converts the raw JSONs and PNGs into 16KB-aligned, Zstd-compressed, Ed25519-signed `.kpkg` binaries and highly compressed `WebP` images.

**Prerequisites:** You must have your secure 64-character signing seed.

1.  **Set Environment Variables:**
    ```bash
    # Inject the private Ed25519 seed (never commit this)
    export KOCOLOR_SIGNING_SEED_HEX="<your_64_char_secret_seed>"
    
    # Declare the official Production Key ID pinned in the Android App
    export KOCOLOR_KEY_ID="atelier-prod-01"
    ```

2.  **Run the Build Script:**
    ```bash
    cd server/Inventory/package/
    ./runMe.sh
    ```

3.  **What Happens Automatically:**
    *   **Image Processing:** Raw `.png` files are converted into `assets/hero/*.webp` and `assets/thumb/*.webp`.
    *   **Relative Pathing:** The compiler injects relative paths (not absolute URLs) so the packages work seamlessly across any CDN environment or offline asset folder.
    *   **Hashing & Signing:** The `.kpkg` payloads are signed with `atelier-prod-01`. The script calculates the SHA-256 hash and renames the file (e.g., `zoenude-lips.a1b2c3d4.kpkg`) for immutable caching.
    *   **Output:** The final deployable payload is generated at `dist/staging/`.

---

## Phase 4: Cloudflare CDN Deployment (`deploy_cdn.sh`)

We use Cloudflare Pages to host the static assets for free, guaranteeing sub-millisecond edge delivery worldwide.

1.  **Execute the Deployment Script:**
    ```bash
    cd server/Inventory/package/
    ./deploy_cdn.sh
    ```

2.  **What Happens Automatically:**
    *   **Cleanup:** Strips out intermediate uncompressed JSON artifacts.
    *   **Headers:** Generates a Cloudflare `_headers` file enforcing `max-age=0, must-revalidate` for `manifest.json`, `search_index.json`, and `.kpkg` files, while keeping `.webp` assets locked at `max-age=31536000, immutable`.
    *   **Wrangler Upload:** Invokes `npx wrangler pages deploy` to push the atomic folder state to `kocolor-cdn.pages.dev`.

---

## Phase 5: Verification

Because the Android client's `StarterPackModule` is now hardened:
1. Open the KoColor app.
2. The app fetches `https://kocolor-cdn.pages.dev/inventory/dist/manifest.json`.
3. If the TOML `version` is higher than the local database, it streams the new `.kpkg`.
4. It computes the SHA-256 hash in real-time, verifies the `atelier-prod-01` signature using Tink, and atomically updates the Room database.
5. The new KoColor Wardrobe, KoColor Cosmetics, and Zoe Nude catalogs instantly appear in the Boutique and Sync Hub.
