### KoColor & Zoe Nude → Cloudflare Pages Free-Tier Runbook
`server/docs/Inventory/Cloudflare_CDN_Setup.md` (Steps 0–13)

| Steps | What It Covers |
| :--- | :--- |
| Steps 0–1 | Mermaid architecture diagram, endpoints, & Cloudflare Pages $0/mo quotas (~845 files vs 20,000 limit; < 85 KB vs 25 MiB limit) |
| Steps 2–4 | Toolchain setup, restoring gitignored studio PNG backups, & running the zoe_nude Rust adapter (38 triads + 7 TOMLs) |
| Steps 5–6 | Generating Ed25519 keys, pinning TRUSTED_KEYS in SecurityConstants.kt, & choosing https://kocolor.com vs kocolor-cdn.pages.dev |
| Step 7 | Compiling & signing all 27 .kpkg vaults + WebPs + notes via runMe.sh, plus local jq / shasum / zstd verification |
| Step 8 | Hybrid offline-first Android bundling (assets/zoenude/) vs pure CDN mode, Gradle tests, & APK install |
| Steps 9–10 | Full atomic staging deploy to kocolor-cdn (CLI wrangler pages deploy & Dashboard Create deployment UI), _headers, & Auto-Minify/Challenge checklist |
| Steps 11–13 | Live curl SHA-256 verification, in-app 1-tap brand switching checks, routine updates, instant rollback, key rotation, & troubleshooting |

> ⚠️ **Important Detail Documented in Step 6 & Step 9**
> Your Cloudflare Pages project kocolor-cdn currently lists kocolor-cdn.pages.dev, whereas KolorApiService.BASE_URL and kc-optimizer point to https://kocolor.com. Step 6 & Step 10 cover both attaching https://kocolor.com for free under Custom domains (zero code changes) OR switching the 3 base URL constants to kocolor-cdn.pages.dev. Step 9 also deploys full dist/staging (with WebPs, search_index.json, and notes/*.notes.json) rather than legacy prog_rs/deploy_cdn.sh (which only uploaded *.kpkg + manifest.json).
