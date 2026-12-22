# KoColor & Zoe Nude Cosmetics → Cloudflare Free-Tier CDN Runbook

This runbook provides the complete, step-by-step instructions to **build, sign, install locally, and deploy** both the **KoColor Atelier** and **Zoe Nude Cosmetics** product catalogs to **Cloudflare Pages (`kocolor-cdn`)** on the **100% Free Tier** ($0/month, unmetered bandwidth, no R2 billing), and verify end-to-end ingestion inside the **KoColor Android app**.

> **Related Documentation**
> - **Master Pipeline Architecture**: [Inventory_Master_Architecture.md](./Release/Inventory_Master_Architecture.md)
> - **Zoe Nude V1.0 Catalog Spec**: [ZoeNude_Catalog_V1.md](./Catalog/ZoeNude_Catalog_V1.md)
> - **Git Ignore & External Asset Policy**: [Git&Storage.md](./Git&Storage.md)
> - **Brand Adapter Overview**: [server/Inventory/adapters/README.md](../../Inventory/adapters/README.md)
> - **Quick Deploy Summary**: [deploy.md](./deploy.md)

---

## Table of Contents

0. [Architecture & Data Flow](#step-0--architecture--data-flow)
1. [Why Cloudflare Pages Free Tier Works Forever ($0/Month Quotas)](#step-1--why-cloudflare-pages-free-tier-works-forever-0month-quotas)
2. [Prerequisites & Toolchain Installation](#step-2--prerequisites--toolchain-installation)
3. [Restore Backed-Up Studio Images (Gitignored Assets)](#step-3--restore-backed-up-studio-images-gitignored-assets)
4. [Generate Zoe Nude Authoring Triads & Package Manifests](#step-4--generate-zoe-nude-authoring-triads--package-manifests)
5. [Ed25519 Signing Keys & Android Keyring Setup](#step-5--ed25519-signing-keys--android-keyring-setup)
6. [Choose Your CDN Hostname (`cdn.kocolor.com` vs `kocolor-cdn.pages.dev`)](#step-6--choose-your-cdn-hostname-cdnkocolorcom-vs-kocolor-cdnpagesdev)
7. [Compile & Sign Both Catalogs Locally (`kc-optimizer` + `kc-distributor`)](#step-7--compile--sign-both-catalogs-locally-kc-optimizer--kc-distributor)
8. [Install into KoColor Android App (Hybrid Offline Mode vs Pure CDN Mode)](#step-8--install-into-kocolor-android-app-hybrid-offline-mode-vs-pure-cdn-mode)
9. [Deploy Atomically to Cloudflare Pages Free Tier (`kocolor-cdn`)](#step-9--deploy-atomically-to-cloudflare-pages-free-tier-kocolor-cdn)
10. [Attach Custom Domain & Critical Cloudflare Free-Tier Settings](#step-10--attach-custom-domain--critical-cloudflare-free-tier-settings)
11. [Verify Live CDN & Android Client End-to-End](#step-11--verify-live-cdn--android-client-end-to-end)
12. [Routine Updates, Instant Rollback & Key Rotation](#step-12--routine-updates-instant-rollback--key-rotation)
13. [Troubleshooting Guide](#step-13--troubleshooting-guide)

---

## Step 0 — Architecture & Data Flow

```mermaid
flowchart LR
    subgraph Authoring["1. Source Feeds & Backed-Up Images"]
        ZN_RAW["adapters/zoe_nude/<br/>raw_api_response.json"]
        ZN_ADP["zoe_nude Rust Adapter<br/>(cargo run)"]
        KC_IN["package/input/KoColor/<br/>232 JSON + Notes + PNGs"]
        ZN_IN["package/input/ZoeNude/<br/>38 JSON + Notes + PNGs"]
        TOML["package/input/package_configs/<br/>20 KoColor + 7 Zoe Nude .toml"]
        ZN_RAW --> ZN_ADP
        ZN_ADP --> ZN_IN
        ZN_ADP --> TOML
    end

    subgraph Compiler["2. Rust Sovereign Asset Compiler"]
        KEY["KOCOLOR_SIGNING_SEED_HEX<br/>(In-memory Ed25519 seed)"]
        OPT["kc-optimizer<br/>CIELAB + BlurHash + Zstd-19 + SHA-256 + Ed25519"]
        DIST["kc-distributor<br/>1024px Hero & 256px Thumb WebP + Notes + ZIP"]
        KC_IN --> OPT
        ZN_IN --> OPT
        TOML --> OPT
        KEY --> OPT
        OPT --> DIST
    end

    subgraph Edge["3. Cloudflare Pages Free Tier (kocolor-cdn)"]
        STAGE["dist/staging/inventory/dist/<br/>manifest.json · search_index.json<br/>27 *.kpkg · assets/*.webp · notes/*.notes.json"]
        CF["Cloudflare Global Edge<br/>https://cdn.kocolor.com/inventory/dist/<br/>(or kocolor-cdn.pages.dev/inventory/dist/)"]
        DIST --> STAGE
        STAGE --> CF
    end

    subgraph Android["4. KoColor Android App"]
        ASSET["Optional Offline Bundle<br/>assets/zoenude/ (7 .kpkg + WebP + Notes)"]
        REPO["StarterPackRepository<br/>Multi-Key Ed25519 -> SHA-256 -> Zstd"]
        UI["SyncHubScreen & StoreScreen<br/>1-Tap CatalogBrandSwitcher"]
        STAGE -.-> ASSET
        ASSET --> REPO
        CF --> REPO
        REPO --> UI
    end
```

### What the Android App Requests on Sync
`KocolorApiService` (`applications/kocolor/features/starterpack/src/main/java/com/zoewave/probase/kocolor/features/starterpack/data/remote/KocolorApiService.kt`) resolves every endpoint relative to `BASE_URL` (`https://cdn.kocolor.com/inventory/dist/`):

| Relative Endpoint | Purpose | Verification Gate |
| :--- | :--- | :--- |
| `GET manifest.json` | Master catalog listing all KoColor & Zoe Nude packs | Exact raw `"data":{...}` byte extraction $\rightarrow$ pinned `key_id` lookup in `SecurityConstants.TRUSTED_KEYS` $\rightarrow$ Ed25519 signature check |
| `GET {packId}.kpkg` | Compressed KCPS v1 product payload (e.g. `com.zoenude.pack.cosmetics.complete.kpkg`) | Compressed size cap $\rightarrow$ streaming SHA-256 check $\rightarrow$ Ed25519 signature check $\rightarrow$ Zstd magic header check $\rightarrow$ bounded `Zstd.decompress` |
| `GET search_index.json` | Lightweight `productId -> [tokens]` index for instant hub search | JSON schema decode & merge with bundled index |
| `GET notes/{id}.notes.json` | Rich editorial story, shade notes, and packaging breakdown | Loaded on demand when opening a product detail sheet |
| `GET assets/hero/{id}.webp` | `1024×1024` studio hero product image | BlurHash placeholder rendered immediately while Coil streams WebP |
| `GET assets/thumb/{id}_thumb.webp` | `256×256` grid/carousel thumbnail | Cached on disk by Coil |

---

## Step 1 — Why Cloudflare Pages Free Tier Works Forever ($0/Month Quotas)

Static deployments on **Cloudflare Pages** require **zero Workers compute billing and zero R2 storage/egress fees**:

| Cloudflare Pages Free-Tier Limit | Limit Value | KoColor + Zoe Nude Combined Usage | Headroom |
| :--- | :--- | :--- | :--- |
| **Bandwidth & Requests** | **Unlimited / Unmetered** | Static `.kpkg`, `.json`, `.webp` | **$0/month** at any traffic scale |
| **Max Files per Deployment** | **20,000 files** | ~845 files total (27 `.kpkg`, 540 `.webp`, 270 `.notes.json`, manifests & indexes) | **~4.2% used** (~19,150 files spare) |
| **Max Single File Size** | **25 MiB** | Largest `.kpkg` is ~35 KB; hero WebPs are ~25–85 KB | **< 0.4% of limit** |
| **Direct Uploads / Month** | **500 Git builds/mo** (CLI Direct Upload supported) | Typically 1–10 catalog releases/month | Ample |
| **Custom Domains + SSL** | **Up to 100 custom domains** (Free Universal TLS) | 1 (`cdn.kocolor.com`) + `kocolor-cdn.pages.dev` | Included free |

---

## Step 2 — Prerequisites & Toolchain Installation

Run these once on your macOS/Linux build machine:

1. **Rust Toolchain (`cargo` & `rustc` 1.80+)**:
   ```bash
   curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh
   rustc --version && cargo --version
   ```
2. **Node.js 18+ & Cloudflare Wrangler CLI**:
   ```bash
   node --version
   # Authenticate Wrangler with your Cloudflare account (opens browser):
   npx -y wrangler login
   npx -y wrangler whoami
   ```
3. **CLI Verification Utilities (`jq`, `zstd`, `openssl`)**:
   ```bash
   # macOS (Homebrew):
   brew install jq zstd openssl
   ```
4. **JDK 21 & Android SDK** (for building/testing the KoColor Android app via `./gradlew`).

---

## Step 3 — Restore Backed-Up Studio Images (Gitignored Assets)

Per [Git&Storage.md](./Git&Storage.md), all master `.png` product images (`*.png`) and generated Zoe Nude inputs (`server/Inventory/package/input/ZoeNude/`) are **excluded from Git** so binary media never bloats the repository.

Before running the compiler on a fresh clone, place your backed-up `1024×1024` master `.png` studio images into their matching input folders:

1. **KoColor Atelier Master PNGs (232 images)**:
   Place under `server/Inventory/package/input/KoColor/<MACRO>/<Micro>/<id>.png` alongside each `<id>.json` file (for example, `server/Inventory/package/input/KoColor/LIPS/Lipstick/kc-lip-101.png`).
2. **Zoe Nude Cosmetics Master PNGs (38 images)**:
   Place under `server/Inventory/package/input/ZoeNude/<MACRO>/<Micro>/<id>.png`:
   ```text
   server/Inventory/package/input/ZoeNude/
   ├── PREP/{Cleanser,Toner,Serum,Moisturizer,SPF,Primer}/zn-prep-001..006.png
   ├── COMPLEXION/{Foundation,Concealer,Powder}/zn-cmp-102..301.png
   ├── DIMENSION/{Blush,Highlighter,Bronzer,Contour}/zn-chk-021..023.png, zn-eye-042.png, zn-dim-051..061.png
   ├── EYES/{Brows,BrowGel,Eyeshadow,Mascara}/zn-eye-011..031.png
   ├── LIPS/{Lipstick,LipBalm,LipStain,LipLiner}/zn-lip-001..031.png
   ├── NAILS/NailPolish/zn-nail-001..002.png
   ├── HYGIENE/HandCream/zn-hyg-001.png
   ├── FRAGRANCE/EauDeParfum/zn-frg-001.png
   └── TOOLS/{Brushes,Sponges}/zn-tool-001..002.png
   ```

---

## Step 4 — Generate Zoe Nude Authoring Triads & Package Manifests

The Zoe Nude Rust adapter (`server/Inventory/adapters/zoe_nude`) deterministically reads `raw_api_response.json` (which **is** tracked in Git) and generates:
- `server/Inventory/adapters/zoe_nude/zoe_nude_staging.json` (38 normalized items),
- All 38 `<id>.json` + `<id>.notes.json` KPSS v1 files under `server/Inventory/package/input/ZoeNude/`, and
- All 7 `zoenude-*.toml` vault manifests under `server/Inventory/package/input/package_configs/` (`com.zoenude.pack.cosmetics.complete` + 6 category vaults).

Run the adapter:

```bash
cd server/Inventory/adapters/zoe_nude
cargo run --release
```

Expected output:
```text
🌿 Running Zoe Nude Cosmetics Adapter...
✅ Wrote canonical staging JSON (38 items) -> "zoe_nude_staging.json"
✅ Emitted 38 KPSS authoring triads (.json + .notes.json) -> "../../package/input/ZoeNude"
✅ Emitted 7 Zoe Nude package manifests -> "../../package/input/package_configs/zoenude-*.toml"
```

Verify that every authored `.json` item across **both** KoColor and Zoe Nude has a matching `.png` image before compiling:

```bash
cd ../../package
python3 - <<'PY'
import pathlib, sys
missing = [
    str(p.with_suffix(".png"))
    for p in pathlib.Path("input").rglob("*.json")
    if not p.name.endswith(".notes.json") and not p.name.endswith(".meta.json")
    and not p.with_suffix(".png").exists()
]
if missing:
    print(f"❌ Missing {len(missing)} PNG files (first 5):", missing[:5])
    sys.exit(1)
print("✅ All product JSON files have matching studio PNG images!")
PY
```

---

## Step 5 — Ed25519 Signing Keys & Android Keyring Setup

The KoColor Android app enforces **Ed25519 cryptographic signature verification** before decompressing any `.kpkg` archive or parsing `manifest.json`. It supports **multiple trusted publisher keys** via `SecurityConstants.TRUSTED_KEYS` in:
`applications/kocolor/features/starterpack/src/main/java/com/zoewave/probase/kocolor/features/starterpack/data/SecurityConstants.kt`

### How Multi-Key Verification Works
1. Every compiled `manifest.json` stamps `"key_id": "<KOCOLOR_KEY_ID>"` inside `"data"`.
2. `StarterPackRepository` looks up `key_id` in `SecurityConstants.TRUSTED_KEYS`. If `key_id` is unknown, or if the Ed25519 signature over the exact `"data"` bytes fails, sync aborts immediately.
3. Every `.kpkg` listed in that manifest is verified using that same `key_id`'s pinned 32-byte hex public key.

> [!IMPORTANT]
> **Never use `atelier-dev-01` for a public Play Store release.** Generate a dedicated production keypair (e.g., `atelier-prod-01`), store the 64-hex-character private seed **only** in your password manager / CI secrets, and pin only the **public key** in `SecurityConstants.kt`.

### Generate a Fresh Production Ed25519 Keypair
Use the built-in Rust key generator (never writes keys to disk):

```bash
cd server/Inventory/gen/Key
cargo run --quiet
```

Output format:
```text
🔒 PRIVATE KEY (Keep Secret! Store in 1Password / Bitwarden / GitHub Secrets):
<64-hex-char-private-seed>

🔑 PUBLIC KEY (Ship in Android App SecurityConstants.kt):
<64-hex-char-public-key>
```

### Pin the Public Key in Android (`SecurityConstants.kt`)
When hosting **both** KoColor Atelier and Zoe Nude Cosmetics together on your Cloudflare CDN, one unified production key (`atelier-prod-01`) signs the master `manifest.json` and all 27 `.kpkg` vaults (while `zoenude-atelier-01` remains pinned if you also ship pre-bundled offline Zoe Nude vaults in `assets/zoenude/`):

```kotlin
object SecurityConstants {
    const val KOCOLOR_PROD_PUBLIC_KEY = "<YOUR_64_HEX_CHAR_PUBLIC_KEY>"
    const val KOCOLOR_PROD_KEY_ID = "atelier-prod-01"

    const val ZOENUDE_ROOT_PUBLIC_KEY = "d8fcee05ce89663e80e53f77cfb4761e12d64743a1313499fc0206cae772b409"
    const val ZOENUDE_TRUSTED_KEY_ID = "zoenude-atelier-01"

    val TRUSTED_KEYS: Map<String, String> = mapOf(
        KOCOLOR_PROD_KEY_ID to KOCOLOR_PROD_PUBLIC_KEY,
        ZOENUDE_TRUSTED_KEY_ID to ZOENUDE_ROOT_PUBLIC_KEY,
        // Keep dev key only if needed for local staging builds:
        "atelier-dev-01" to "cb2958775e659815c07275134366f9702dc7a8c542c61faf41b9b340f9957ce5"
    )
}
```

---

## Step 6 — Choose Your CDN Hostname (`cdn.kocolor.com` vs `kocolor-cdn.pages.dev`)

Your Cloudflare Pages project **`kocolor-cdn`** automatically serves `https://kocolor-cdn.pages.dev`, and also supports attaching custom domains for free. Choose **Option A** or **Option B** before running the compiler:

### Option A (Recommended — Already Configured in Code): `https://cdn.kocolor.com/inventory/dist/`
If you own `kocolor.com` on Cloudflare DNS, attach `cdn.kocolor.com` to the `kocolor-cdn` Pages project ([Step 10](#step-10--attach-custom-domain--critical-cloudflare-free-tier-settings)).
- **No URL code changes required** — `KocolorApiService.BASE_URL` and `kc-optimizer` already default to `https://cdn.kocolor.com/inventory/dist/`.

### Option B (Zero-Domain Free Hostname): `https://kocolor-cdn.pages.dev/inventory/dist/`
If you want to run purely on Cloudflare's free `*.pages.dev` subdomain without attaching a custom domain, update the base URL in **3 places** before compiling:

1. **`kc-optimizer/src/composer.rs`** (`server/Inventory/package/kc-optimizer/src/composer.rs`):
   Replace `https://cdn.kocolor.com/inventory/dist/` with `https://kocolor-cdn.pages.dev/inventory/dist/` for `image_url` and `thumbnail_url`.
2. **`KocolorApiService.kt`** (`applications/kocolor/features/starterpack/src/main/java/com/zoewave/probase/kocolor/features/starterpack/data/remote/KocolorApiService.kt`):
   ```kotlin
   const val BASE_URL = "https://kocolor-cdn.pages.dev/inventory/dist/"
   ```
3. **`StarterPackRepository.kt`** (`applications/kocolor/features/starterpack/src/main/java/com/zoewave/probase/kocolor/features/starterpack/data/StarterPackRepository.kt`):
   ```kotlin
   private const val CDN_DIST_PREFIX = "https://kocolor-cdn.pages.dev/inventory/dist/"
   ```

---

## Step 7 — Compile & Sign Both Catalogs Locally (`kc-optimizer` + `kc-distributor`)

From `server/Inventory/package`, export your signing key in memory and run `./runMe.sh` (which executes `kc-optimizer` followed by `kc-distributor` in `--release` mode):

```bash
cd server/Inventory/package

# Export your 64-hex-char private seed in memory (read silently so it isn't saved in shell history):
read -rsp "Enter KOCOLOR_SIGNING_SEED_HEX: " KOCOLOR_SIGNING_SEED_HEX && echo
export KOCOLOR_SIGNING_SEED_HEX
export KOCOLOR_KEY_ID="atelier-prod-01"

./runMe.sh
```

### Generated Output Tree (`dist/staging/`)
In ~2 seconds, the Rust pipeline produces the exact `/inventory/dist/*` directory hierarchy required by Cloudflare Pages:

```text
server/Inventory/package/dist/
├── kocolor-v1-deploy.zip                     # Full backup / drag-and-drop archive
└── staging/                                  # <-- Cloudflare Pages deployment root
    └── inventory/
        └── dist/
            ├── manifest.json                 # Signed master manifest (20 KoColor + 7 Zoe Nude = 27 packs)
            ├── zoenude_manifest.json         # Signed Zoe Nude-only sub-manifest (7 packs, for APK bundling)
            ├── search_index.json             # Global search token index (270 items)
            ├── zoenude_search_index.json     # Zoe Nude-only search index (38 items)
            ├── info.txt                      # Build timestamp & release metadata
            ├── com.kocolor.pack.cosmetics.complete.kpkg
            ├── com.kocolor.pack.fashion.complete.kpkg
            ├── com.zoenude.pack.cosmetics.complete.kpkg
            ├── zoenude-prep-vault.kpkg
            ├── zoenude-complexion-vault.kpkg
            ├── zoenude-dimension-vault.kpkg
            ├── zoenude-eyes-vault.kpkg
            ├── zoenude-lips-vault.kpkg
            ├── zoenude-rituals-vault.kpkg
            ├── ... (all 27 .kpkg Zstd-19 archives)
            ├── assets/
            │   ├── hero/*.webp               # 270 hero images (1024×1024 Lanczos3 WebP)
            │   └── thumb/*_thumb.webp        # 270 thumbnails (256×256 WebP)
            └── notes/
                └── *.notes.json              # 270 product editorial notes sidecars
```

### Verify the Compiled Output Locally Before Deploying
Run these quick terminal checks to confirm pack counts, Zstd decompression, and SHA-256 integrity:

```bash
DIST_OUT="dist/staging/inventory/dist"

# 1. Confirm key_id and pack counts (27 total: 20 KoColor + 7 Zoe Nude)
jq '{key_id: .data.key_id, total_packs: (.data.packs | length), zoenude_packs: ([.data.packs[] | select(.publisher == "Zoe Nude Cosmetics")] | length)}' \
  "$DIST_OUT/manifest.json"

# 2. Verify every .kpkg file's SHA-256 matches manifest.json
jq -r '.data.packs[] | "\(.sha256)  dist/staging/inventory/dist/\(.endpoint)"' \
  "$DIST_OUT/manifest.json" | shasum -a 256 -c -

# 3. Confirm Zstd decompression works on Complete Zoe Nude Collection (38 items)
zstd -dc "$DIST_OUT/com.zoenude.pack.cosmetics.complete.kpkg" | jq '.cosmetics | length'
```

---

## Step 8 — Install into KoColor Android App (Hybrid Offline Mode vs Pure CDN Mode)

KoColor supports two seamless deployment modes for Zoe Nude Cosmetics:

### Mode A: Hybrid Offline-First Mode (Recommended)
Bundles the 3.2 MB Zoe Nude catalog (`7 .kpkg` vaults + `38 .notes.json` + `76 .webp` images) into `applications/kocolor/features/starterpack/src/main/assets/zoenude/` (which is gitignored) while also serving both KoColor and Zoe Nude on Cloudflare Pages.
- **Benefit**: Zoe Nude works **100% offline on first app launch** with zero network latency, and KoColor Atelier streams from Cloudflare CDN (along with any future Zoe Nude pack updates).

Copy the freshly compiled Zoe Nude artifacts into the Android module's gitignored `assets/zoenude/` directory:

```bash
# Run from repository root (/Users/developer/AndroidStudioProjects/ProBase):
DIST_OUT="server/Inventory/package/dist/staging/inventory/dist"
APP_ZN_ASSETS="applications/kocolor/features/starterpack/src/main/assets/zoenude"

rm -rf "$APP_ZN_ASSETS"
mkdir -p "$APP_ZN_ASSETS/assets/hero" "$APP_ZN_ASSETS/assets/thumb" "$APP_ZN_ASSETS/notes"

cp "$DIST_OUT/zoenude_manifest.json"     "$APP_ZN_ASSETS/manifest.json"
cp "$DIST_OUT/zoenude_search_index.json" "$APP_ZN_ASSETS/search_index.json"
cp "$DIST_OUT/com.zoenude.pack.cosmetics.complete.kpkg" "$APP_ZN_ASSETS/"
cp "$DIST_OUT"/zoenude-*-vault.kpkg      "$APP_ZN_ASSETS/"
cp "$DIST_OUT"/notes/zn-*.notes.json     "$APP_ZN_ASSETS/notes/"
cp "$DIST_OUT"/assets/hero/zn-*.webp     "$APP_ZN_ASSETS/assets/hero/"
cp "$DIST_OUT"/assets/thumb/zn-*_thumb.webp "$APP_ZN_ASSETS/assets/thumb/"
```

### Mode B: Pure Cloudflare CDN Mode (Smallest APK/AAB Size)
Leave `applications/kocolor/features/starterpack/src/main/assets/zoenude/` empty. Because `manifest.json` on Cloudflare Pages contains **all 27 packs** (both KoColor Atelier and Zoe Nude Cosmetics), `StarterPackRepository` automatically fetches both brands' manifests, `.kpkg` archives, `.notes.json`, and `.webp` images directly from Cloudflare Pages!

### Run Cryptographic Unit Tests & Install the Android App
```bash
# 1. Verify Ed25519 signatures, SHA-256 hashes, Zstd decompression, and Brand Switcher tests:
./gradlew :applications:kocolor:features:starterpack:testDebugUnitTest \
          :applications:kocolor:features:store:testDebugUnitTest

# 2. Build the debug APK:
./gradlew :applications:kocolor:apps:mobile:assembleDebug

# 3. Install onto a connected Android device or emulator:
adb install -r applications/kocolor/apps/mobile/build/outputs/apk/debug/mobile-debug.apk
```

---

## Step 9 — Deploy Atomically to Cloudflare Pages Free Tier (`kocolor-cdn`)

### 9.1 One-Time Project Creation (Skip if `kocolor-cdn` Already Exists)
If `kocolor-cdn` is not yet in **Cloudflare Dashboard → Compute → Workers & Pages** (`kocolor-cdn.pages.dev`), create it once:

```bash
npx -y wrangler pages project create kocolor-cdn --production-branch main
```

### 9.2 Prepare `_headers` & Strip Raw Authoring Copies
Cloudflare Pages uses a root `_headers` file to control edge and mobile HTTP caching:
- `manifest.json`, `search_index.json`, `notes/*.notes.json`, and `*.kpkg` use `Cache-Control: public, max-age=0, must-revalidate` so OkHttp always revalidates `ETag`s after a catalog update and **never** fails SHA-256 checks due to stale cached binaries.
- `assets/**/*.webp` images can be cached longer (`max-age=86400, stale-while-revalidate=604800`) for fast scrolling in Discover Cosmetics and Boutique.
- Remove `dist/staging/inventory/dist/json/` before uploading so raw uncompiled KPSS JSONs aren't uploaded to the public edge (saving ~270 files against the 20,000-file quota).

Run from `server/Inventory/package`:

```bash
cd server/Inventory/package

# 1. Remove raw uncompiled authoring JSON copies from staging before upload
rm -rf dist/staging/inventory/dist/json

# 2. Write Cloudflare Pages _headers file at the staging root
cat << 'EOF' > dist/staging/_headers
/inventory/dist/manifest.json
  Content-Type: application/json; charset=utf-8
  Cache-Control: public, max-age=0, must-revalidate
  X-Content-Type-Options: nosniff

/inventory/dist/zoenude_manifest.json
  Content-Type: application/json; charset=utf-8
  Cache-Control: public, max-age=0, must-revalidate
  X-Content-Type-Options: nosniff

/inventory/dist/search_index.json
  Content-Type: application/json; charset=utf-8
  Cache-Control: public, max-age=0, must-revalidate
  X-Content-Type-Options: nosniff

/inventory/dist/*.kpkg
  Content-Type: application/octet-stream
  Cache-Control: public, max-age=0, must-revalidate
  X-Content-Type-Options: nosniff

/inventory/dist/notes/*.notes.json
  Content-Type: application/json; charset=utf-8
  Cache-Control: public, max-age=0, must-revalidate
  X-Content-Type-Options: nosniff

/inventory/dist/assets/*
  Cache-Control: public, max-age=86400, stale-while-revalidate=604800
  X-Content-Type-Options: nosniff
EOF
```

### 9.3 Deploy Method A (Recommended — Atomic Wrangler CLI Upload)
Deploy the entire `dist/staging` directory (containing `/inventory/dist/*` and `/_headers`) atomically to Cloudflare Pages production (`main` branch):

```bash
npx -y wrangler pages deploy dist/staging \
  --project-name "kocolor-cdn" \
  --branch main \
  --commit-dirty=true
```

> [!TIP]
> **Why `wrangler pages deploy dist/staging` is safer than legacy partial upload scripts:**
> Unlike `server/Inventory/utils/prog_rs/deploy_cdn.sh` (which only staged `manifest.json` and `*.kpkg`), deploying `dist/staging` uploads **all** `.kpkg` vaults, `manifest.json`, `search_index.json`, `notes/*.notes.json`, and `assets/{hero,thumb}/*.webp` together in a **single immutable snapshot**. Cloudflare only switches traffic once 100% of files are uploaded—eliminating any window where `manifest.json` references a `.kpkg` or `.webp` not yet on the edge.

### 9.4 Deploy Method B (Cloudflare Dashboard Browser Upload — Zero CLI)
If you prefer deploying through the Cloudflare web UI:
1. After generating `dist/staging/_headers` in Step 9.2, zip the contents of `dist/staging`:
   ```bash
   (cd dist/staging && zip -r ../kocolor-pages-upload.zip .)
   ```
2. Open **Cloudflare Dashboard → Compute → Workers & Pages → `kocolor-cdn`**.
3. Click **Create deployment** (top-right blue button).
4. Set **Branch** to `main` (Production), drag and drop `dist/kocolor-pages-upload.zip` (or the `dist/staging` folder), and click **Save and Deploy**.

---

## Step 10 — Attach Custom Domain & Critical Cloudflare Free-Tier Settings

### 10.1 Attach `cdn.kocolor.com` (Skip if Using Option B `kocolor-cdn.pages.dev`)
1. Open **Cloudflare Dashboard → Compute → Workers & Pages → `kocolor-cdn` → Custom domains** tab.
2. Click **Set up a custom domain**.
3. Enter `cdn.kocolor.com` and click **Continue → Activate domain**.
   - If `kocolor.com` DNS is managed in the same Cloudflare account, Cloudflare automatically adds the proxied `CNAME` record (`cdn` $\rightarrow$ `kocolor-cdn.pages.dev`) and provisions the Universal SSL certificate in ~60 seconds.

### 10.2 Critical Cloudflare Settings Checklist (Do Not Skip!)
Because the Android client verifies **exact raw JSON bytes** on `manifest.json` and **exact SHA-256 binary hashes** on `.kpkg` payloads, Cloudflare must serve `/inventory/dist/*` untouched:

| Cloudflare Zone / Pages Setting | Required State | Why It Matters |
| :--- | :--- | :--- |
| **SSL/TLS Encryption Mode** | **Full (strict)** + **Always Use HTTPS** | Android network security config rejects cleartext HTTP |
| **Auto Minify (JS / CSS / HTML)** | **OFF** for `cdn.kocolor.com` | Any whitespace rewrite inside `manifest.json` invalidates its Ed25519 signature |
| **Cloudflare Zero Trust / Access** | **OFF** on `cdn.kocolor.com` (`kocolor-cdn`) | HTML login redirects break Retrofit JSON/binary streaming |
| **Bot Fight Mode / Managed Challenge** | **Exempt `cdn.kocolor.com`** (if enabled on root domain) | JS/CAPTCHA challenges block mobile OkHttp requests |
| **Redirect Rules on `/inventory/dist/*`** | **None** (serve `200 OK` directly) | Direct `200 OK` keeps streaming verification fast and deterministic |

---

## Step 11 — Verify Live CDN & Android Client End-to-End

Set `CDN_URL` to your live endpoint (`https://cdn.kocolor.com/inventory/dist` or `https://kocolor-cdn.pages.dev/inventory/dist`) and verify all 5 asset endpoints from your terminal:

```bash
CDN_URL="https://kocolor-cdn.pages.dev/inventory/dist"   # or https://cdn.kocolor.com/inventory/dist

# 1. Verify live manifest returns 27 packs (KoColor + Zoe Nude) and expected key_id
curl -fsSL "$CDN_URL/manifest.json" | jq '{
  key_id: .data.key_id,
  pack_count: (.data.packs | length),
  zoenude_complete: (.data.packs[] | select(.id == "com.zoenude.pack.cosmetics.complete") | {id, item_count, sha256}),
  kocolor_complete: (.data.packs[] | select(.id == "com.kocolor.pack.cosmetics.complete") | {id, item_count, sha256})
}'

# 2. Verify ETag & Cache-Control headers on manifest and .kpkg binaries
curl -sI "$CDN_URL/manifest.json" | grep -iE "HTTP/|content-type|cache-control|etag"
curl -sI "$CDN_URL/com.zoenude.pack.cosmetics.complete.kpkg" | grep -iE "HTTP/|content-type|cache-control|etag"

# 3. Download live Zoe Nude .kpkg, verify SHA-256 against live manifest, and decompress
EXPECTED_SHA="$(curl -fsSL "$CDN_URL/manifest.json" | jq -r '.data.packs[] | select(.id == "com.zoenude.pack.cosmetics.complete") | .sha256')"
ACTUAL_SHA="$(curl -fsSL "$CDN_URL/com.zoenude.pack.cosmetics.complete.kpkg" | shasum -a 256 | awk '{print $1}')"
echo "Expected: $EXPECTED_SHA"
echo "Actual  : $ACTUAL_SHA"
[ "$EXPECTED_SHA" = "$ACTUAL_SHA" ] && echo "✅ Live CDN SHA-256 verified!" || echo "❌ SHA-256 MISMATCH!"

# 4. Verify live search_index.json, editorial notes, and hero WebP artwork
curl -fsSL "$CDN_URL/search_index.json" | jq '."zn-cmp-104"'
curl -fsSL "$CDN_URL/notes/zn-cmp-104.notes.json" | jq '{product_id, card_title}'
curl -sI "$CDN_URL/assets/hero/zn-cmp-104.webp" | grep -iE "HTTP/|content-type|content-length"
```

### Verify Inside the KoColor Android App
1. Launch **KoColor** on your device or emulator.
2. Open **Discover Cosmetics** (`SyncHubScreen`):
   - Tap the top **Catalog Brand Switcher** pill between **KoColor Atelier** and **Zoe Nude Cosmetics**.
   - Confirm **Zoe Nude Cosmetics** displays the **Complete Zoe Nude Collection** hero vault (38 items), 6 category vaults (`PREP`, `COMPLEXION`, `DIMENSION`, `EYES`, `LIPS`, `RITUALS`), and accurate category progress bars.
   - Tap any vault to open **Pack Preview**, inspect a product's editorial notes and studio WebP photo, and tap **Import to Vanity**.
3. Open **Boutique** (`StoreScreen`):
   - Confirm the brand switcher stays synchronized with your selection (and switches in 1 tap from either screen), updating the hero showcase, bamboo sustainability badges, and live product carousel.

---

## Step 12 — Routine Updates, Instant Rollback & Key Rotation

### Routine Content Update (One-Screen Checklist)
Whenever you add or edit products in `raw_api_response.json` or `input/KoColor/`:
1. Restore/add any new `.png` images in `server/Inventory/package/input/`.
2. Regenerate Zoe Nude authoring triads:
   ```bash
   (cd server/Inventory/adapters/zoe_nude && cargo run --release)
   ```
3. Compile & sign with your production key:
   ```bash
   cd server/Inventory/package
   export KOCOLOR_KEY_ID="atelier-prod-01"
   # (Ensure KOCOLOR_SIGNING_SEED_HEX is exported in memory)
   ./runMe.sh
   ```
4. Strip raw authoring JSONs, write `_headers` ([Step 9.2](#92-prepare-_headers--strip-raw-authoring-copies)), and deploy atomically:
   ```bash
   rm -rf dist/staging/inventory/dist/json
   npx -y wrangler pages deploy dist/staging --project-name "kocolor-cdn" --branch main --commit-dirty=true
   ```
5. *(Optional, if shipping an app update with offline Zoe Nude assets)* Refresh `assets/zoenude/` using the copy commands in [Step 8 Mode A](#mode-a-hybrid-offline-first-mode-recommended).

### Instant Zero-Downtime Rollback (Cloudflare Dashboard)
Every Cloudflare Pages deployment is immutable:
1. Go to **Cloudflare Dashboard → Compute → Workers & Pages → `kocolor-cdn` → Deployments**.
2. Find the last known-good **Production** deployment under **All deployments**.
3. Click the **`⋯`** menu on that row and select **Rollback to this deployment**.
4. Traffic reverts globally in seconds, and `max-age=0, must-revalidate` ensures Android clients pick up the rolled-back `ETag` immediately.

### Zero-Downtime Ed25519 Key Rotation
Because `SecurityConstants.TRUSTED_KEYS` is a multi-key map:
1. **App Release N**: Generate a new keypair (e.g. `atelier-prod-02`), add `"atelier-prod-02" to "<NEW_PUBKEY_HEX>"` to `SecurityConstants.TRUSTED_KEYS` **alongside** `"atelier-prod-01"`, and ship the Android app update.
2. **CDN Cutover**: Once users are on Release N, compile and deploy the CDN catalog with `KOCOLOR_KEY_ID="atelier-prod-02"` and the new seed.
3. **App Release N+1**: If retiring an old/compromised key, remove the old `key_id` entry from `SecurityConstants.TRUSTED_KEYS`.

---

## Step 13 — Troubleshooting Guide

| Symptom / Error | Root Cause | Fix |
| :--- | :--- | :--- |
| `❌ FATAL: KOCOLOR_SIGNING_SEED_HEX is not set` | Compiler refuses to sign without an in-memory seed | Export your 64-hex-char Ed25519 private seed (`export KOCOLOR_SIGNING_SEED_HEX=...`) before running `./runMe.sh` |
| `Trust Bootstrap Failed: Key ID '...' is not trusted!` | `KOCOLOR_KEY_ID` stamped in `manifest.json` is missing from `SecurityConstants.TRUSTED_KEYS` | Match `KOCOLOR_KEY_ID` to a key registered in `SecurityConstants.kt` (`TRUSTED_KEYS`) |
| `Trust Bootstrap Failed: Manifest signature is invalid!` | Public key in `SecurityConstants.kt` does not match `KOCOLOR_SIGNING_SEED_HEX`, or Cloudflare minified `manifest.json` | Verify the public key printed by `kc-optimizer` matches `SecurityConstants.kt` and turn **OFF** Cloudflare Auto Minify |
| `IntegrityException: SHA-256 mismatch` | Partial non-atomic upload or stale cached `.kpkg` | Deploy `dist/staging` atomically with `dist/staging/_headers` (`must-revalidate`) via `wrangler pages deploy` |
| Product images 404 on CDN while `.kpkg` downloads work | Deployed via legacy `prog_rs/deploy_cdn.sh` (which only copies `*.kpkg` + `manifest.json`) or `cdn.kocolor.com` isn't attached yet | Deploy full `dist/staging` ([Step 9](#step-9--deploy-atomically-to-cloudflare-pages-free-tier-kocolor-cdn)) and attach `cdn.kocolor.com` ([Step 10](#step-10--attach-custom-domain--critical-cloudflare-free-tier-settings)) or switch base URL to `kocolor-cdn.pages.dev` ([Step 6](#step-6--choose-your-cdn-hostname-cdnkocolorcom-vs-kocolor-cdnpagesdev)) |
| `Composition Error: Missing optimized assets for 'zn-...'` | Backed-up `.png` studio images are not present in `input/ZoeNude/` or `zoe_nude` adapter wasn't run | Restore `.png` files ([Step 3](#step-3--restore-backed-up-studio-images-gitignored-assets)) and run `cargo run --release` in `server/Inventory/adapters/zoe_nude` ([Step 4](#step-4--generate-zoe-nude-authoring-triads--package-manifests)) |
