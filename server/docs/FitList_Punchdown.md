# Pre-Launch FitList Execution Punchdown

This document tracks the step-by-step resolution of the 7 mission-critical architecture cleanups defined in `FitList.md` prior to the first user install.

## 1. Delete burned `atelier-dev-01` completely
- [ ] Remove `KOCOLOR_TRUSTED_KEY_ID = "atelier-dev-01"` from `SecurityConstants.kt`.
- [ ] Remove `atelier-dev-01` from `SecurityConstants.TRUSTED_KEYS` mapping.
- [ ] Ensure `KOCOLOR_ROOT_PUBLIC_KEY` is explicitly mapped to the new production key ID (`atelier-prod-01`).
- [ ] Update `server/kc-optimizer/src/main.rs` to crash if `KOCOLOR_KEY_ID` environment variable is missing (remove the `atelier-dev-01` fallback).
- [ ] Update `runMe.sh` to inject `export KOCOLOR_KEY_ID="atelier-prod-01"`.

## 2. Store relative asset paths inside `.kpkg` & `manifest.json`
- [ ] Update `server/kc-optimizer/src/composer.rs` to generate relative URLs (`assets/hero/<name>.webp` and `assets/thumb/<name>_thumb.webp`) instead of absolute URLs (`https://cdn.kocolor.com/...`).
- [ ] Update Android `StarterPackRepository.kt` to resolve relative image paths against the unified `KocolorApiService.BASE_URL` (or local `file:///android_asset/...`).
- [ ] Remove hardcoded `https://cdn.kocolor.com` strings in `CatalogPackageCard.kt` and `HeroPackageCard.kt`.

## 3. Make pack version dynamic & content-hash `.kpkg` filenames
- [ ] Update `server/kc-optimizer/src/models.rs` and `composer.rs` to parse the `version` integer from the `[package_metadata]` block of each input TOML file (default to 1 if missing).
- [ ] Calculate the SHA-256 hash of the final `.kpkg` bytes in `composer.rs` and append the first 8 characters to the filename (e.g., `zoenude-complexion.a1b2c3d4.kpkg`).
- [ ] Update `manifest.json` generation to reflect the new hashed filenames and dynamic versions.

## 4. Fix `package/deploy_cdn.sh` & `wrangler.jsonc`
- [ ] Update `server/Inventory/package/deploy_cdn.sh` to remove the call to the legacy `prog_rs` script.
- [ ] Ensure `deploy_cdn.sh` correctly copies all `.webp` images, `search_index.json`, and `.notes.json` into the deployment directory.
- [ ] Edit `wrangler.jsonc` to change the project name from `"super-star-7240"` to `"kocolor-cdn"`.
- [ ] Execute Wrangler deployment targeting the full `dist/staging/` atomic folder.

## 5. Point default CDN host to `kocolor-cdn.pages.dev`
- [ ] Locate `KocolorApiService.BASE_URL` (or equivalent constants in Android networking modules) and update it to `https://kocolor-cdn.pages.dev/inventory/dist/`.
- [ ] Verify `StarterPackViewModel` and `SyncHubScreen` load correctly from the new Cloudflare Pages domain.

## 6. Harden `StarterPackModule` OkHttp Client
- [ ] Open `StarterPackModule.kt`.
- [ ] Apply `.followRedirects(false)` and `.followSslRedirects(false)` to the `OkHttpClient.Builder()`.
- [ ] Update `StarterPackRepository.fetchVerifiedPackage` to explicitly reject any response where `response.request.url.host` does not match the expected `kocolor-cdn.pages.dev` host.

## 7. Decide symmetric offline strategy & untrack `.wrangler` cache
- [ ] Determine if Zoe Nude will be served 100% via CDN or remain as an offline asset bundle. (Default action: Configure purely for CDN to reduce APK size, unless specified otherwise).
- [ ] Execute `git rm --cached wrangler-account.json` and ensure it is covered by `.gitignore`.
