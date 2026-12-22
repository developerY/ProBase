Here are the 7 changes I would make right now before your first user installs the app, ordered by impact:

### Pre-Launch Architecture Cleanup (Zero-User Window)
High-leverage changes that cost 0 migration effort today vs. multi-release migrations after launch

| # | What to Change Now | Why Now (Before Any Users Exist) |
| :--- | :--- | :--- |
| 1 | Delete burned atelier-dev-01 completely | Stage 2 audit notes atelier-dev-01 was once committed to Git. With 0 users, delete it outright from SecurityConstants.kt & kc-optimizer —no 2-release key rotation needed. |
| 2 | Store relative asset paths inside .kpkg & manifest.json | kc-optimizer currently bakes https://cdn.kocolor.com/... into signed payloads. Relative paths (assets/hero/zn-cmp-104.webp) let the exact same signed .kpkg work on kocolor-cdn.pages.dev, cdn.kocolor.com, preview URLs, and offline assets without re-signing. |
| 3 | Make pack version dynamic & content-hash .kpkg filenames | composer.rs currently hardcodes version: 1 for every pack. Reading version from TOML + naming files <packId>.<sha8>.kpkg enables automatic client update detection and immutable Cloudflare edge caching. |
| 4 | Fix package/deploy_cdn.sh & wrangler.jsonc to deploy full dist/staging | package/deploy_cdn.sh currently delegates to legacy prog_rs (which misses WebPs, search_index.json, and notes/), and wrangler.jsonc points to a stale path/project name. |
| 5 | Point default CDN host to kocolor-cdn.pages.dev (until custom domain is live) | Your Cloudflare Pages screenshot shows kocolor-cdn.pages.dev active today. Using one centralized CDN_BASE_URL constant makes the app work against live Cloudflare Pages immediately. |
| 6 | Harden OkHttp CDN client (followRedirects = false + host check) | StarterPackModule.kt uses bare OkHttpClient.Builder().build(). Disabling redirects and validating HTTPS host matches GotMind's security bar. |
| 7 | Decide symmetric offline strategy & untrack .wrangler cache | Either serve both KoColor + Zoe Nude 100% from Cloudflare Pages under one key (smaller APK) or ship symmetric offline seeds; also git rm --cached wrangler-account.json. |


### Detailed Breakdown of Key Code Spots

1. **Remove `atelier-dev-01` Outright (Zero Key-Rotation Ceremony)**
   * **Current State:** `SecurityConstants.kt`, `kc-optimizer/src/main.rs`, and `runMe.sh` still reference or default to `atelier-dev-01`.
   * **Change:** Require `KOCOLOR_KEY_ID` (no dev fallback in release builds), remove `atelier-dev-01` from `SecurityConstants.TRUSTED_KEYS`, and use one fresh production key (`atelier-prod-01`) to sign the unified 27-pack Cloudflare catalog (plus `zoenude-atelier-01` only if you keep separate offline Zoe Nude signing).

2. **Switch Signed Payloads from Absolute URLs to Relative Paths (Just Like GotMind)**
   * **Current State:** `composer.rs` hardcodes `https://cdn.kocolor.com/inventory/dist/assets/hero/...` inside signed `.kpkg` binaries, and `CatalogPackageCard.kt` / `HeroPackageCard.kt` have hardcoded `cdn.kocolor.com` fallbacks.
   * **Change:** Emit relative paths (`assets/hero/zn-cmp-104.webp`, `assets/thumb/zn-cmp-104_thumb.webp`) from `kc-optimizer` and resolve them on Android against one `KocolorApiService.BASE_URL` (or `zoenude` when present locally). Then you can test on `https://kocolor-cdn.pages.dev/inventory/dist/` today and switch to `https://cdn.kocolor.com/inventory/dist/` anytime without re-compiling or re-signing a single `.kpkg`.

3. **Un-hardcode `version: 1` in `kc-optimizer`**
   * **Current State:** `composer.rs` hardcodes `version: 1` on every `PackInfo`, which makes client update detection blind when you edit a pack later.
   * **Change:** Read `version` from each `.toml` `[package_metadata]` (defaulting to `1`) and optionally content-hash `.kpkg` filenames (`<packId>.<sha8>.kpkg`) so Cloudflare can cache binaries immutably (`max-age=31536000, immutable`).

4. **Fix `server/Inventory/package/deploy_cdn.sh` & `wrangler.jsonc`**
   * **Current State:** `package/deploy_cdn.sh` delegates to `utils/prog_rs/deploy_cdn.sh` (which only copies `*.kpkg` + `manifest.json` and misses all `.webp` images, `search_index.json`, and `notes/*.notes.json`), and `wrangler.jsonc` still has project `"super-star-7240"` and a missing `/Inventory/` path segment.
   * **Change:** Make `server/Inventory/package/deploy_cdn.sh` self-contained so it strips `dist/staging/inventory/dist/json/`, writes `_headers`, and deploys `dist/staging` atomically to `kocolor-cdn`.

5. **Harden `StarterPackModule` OkHttp Client**
   * **Current State:** `StarterPackModule.kt` builds a default `OkHttpClient`.
   * **Change:** Set `followRedirects(false)` and `followSslRedirects(false)`, and enforce HTTPS + host matching in `StarterPackRepository.fetchVerifiedPackage`, matching GotMind's hardened CDN verifier.

6. **Decide Offline APK Size vs Pure CDN**
   * If you don't strictly need offline Airplane-Mode Zoe Nude browsing on a user's very first cold boot, **Pure CDN Mode** (hosting all 20 KoColor + 7 Zoe Nude vaults on `kocolor-cdn.pages.dev`) shrinks the APK/AAB by ~3.2 MB and lets you update Zoe Nude shades/prices over the air anytime without a Play Store release. (And if you do want offline first-boot, keeping the `assets/zoenude/` fallback works seamlessly with relative paths.)

---

> **Next Step:** Which CDN hostname do you want as your v1.0 default right now (`https://kocolor-cdn.pages.dev/inventory/dist/` vs `https://cdn.kocolor.com/inventory/dist/`), and would you like me to apply these cleanups now?
