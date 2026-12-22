# GotMind Learn → Cloudflare CDN: Step-by-Step Connection Runbook

This runbook walks you from **zero** to a **live, signed GotMind Learn catalog** served from Cloudflare Pages and consumed by the GotMind Android app. Follow the steps in order the first time. After that, use the short **[Routine Publishing](#step-12--routine-publishing-every-content-update)** runbook for content updates.

> **Related docs**
> - Build spec: [ServerSide.md](./ServerSide.md)
> - Pinned values: [version_db_summary.md](./version_db_summary.md)
> - Compiler CLI: [server/gotmind-learn/README.md](../../gotmind-learn/README.md)
> - KoColor's equivalent pipeline (same pattern): [Inventory/deploy.md](../Inventory/deploy.md)

---

## Table of Contents

0. [How the pieces fit together](#step-0--how-the-pieces-fit-together)
1. [Prerequisites](#step-1--prerequisites)
2. [Choose the CDN hostname](#step-2--choose-the-cdn-hostname)
3. [Create (or confirm) the production signing key](#step-3--create-or-confirm-the-production-signing-key)
4. [Prepare content and bump `bundleVersion`](#step-4--prepare-content-and-bump-bundleversion)
5. [Build and verify locally](#step-5--build-and-verify-locally)
6. [Create the Cloudflare Pages project](#step-6--create-the-cloudflare-pages-project)
7. [First deployment](#step-7--first-deployment)
8. [Attach the custom domain `cdn.gotmind.app`](#step-8--attach-the-custom-domain-cdngotmindapp)
9. [Cloudflare settings checklist](#step-9--cloudflare-settings-checklist)
10. [Verify the live CDN from your terminal](#step-10--verify-the-live-cdn-from-your-terminal)
11. [Connect and verify the Android app](#step-11--connect-and-verify-the-android-app)
12. [Routine publishing (every content update)](#step-12--routine-publishing-every-content-update)
13. [Optional: GitHub Actions automation](#step-13--optional-github-actions-automation)
14. [Rollback](#step-14--rollback)
15. [Signing key rotation](#step-15--signing-key-rotation)
16. [Troubleshooting](#step-16--troubleshooting)
17. [Final security checklist](#step-17--final-security-checklist)

---

## Step 0 — How the pieces fit together

```mermaid
flowchart LR
    A["content/*.json + assets/*.webp<br/>(server/gotmind-learn)"] --> B["gotmind-learn build<br/>(validate, hash, zstd, Ed25519 sign)"]
    K[".keys/*.key<br/>(private seed, never in git)"] --> B
    B --> C["public/<br/>v1/manifest.json<br/>v1/bundles/learn-v1.HASH.json.zst<br/>v1/assets/STEM.HASH.webp<br/>_headers"]
    C --> D["wrangler pages deploy<br/>(project: gotmind-cdn)"]
    D --> E["Cloudflare Pages edge<br/>https://cdn.gotmind.app"]
    E --> F["GotMind app<br/>LearnSyncWorker (24h)"]
    F --> G["LearnBundleVerifier<br/>SHA-256 → Ed25519 → bounded zstd"]
    G --> H["Room 3 GotMindDatabase<br/>replaceAllCatalog()"]
    E --> I["Coil AsyncImage<br/>(lesson / path artwork)"]
```

**What the app does on every sync** ([LearnSyncRepository.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/repository/LearnSyncRepository.kt)):

1. `GET https://cdn.gotmind.app/v1/manifest.json`
2. If `manifest.bundleVersion <= local synced version` → **stop** (UpToDate). Nothing is downloaded.
3. Resolve `bundlePath` against `CDN_BASE_URL`; reject if not `https` or host ≠ `cdn.gotmind.app`.
4. Download the `.zst` bundle (hard cap 5 MiB).
5. Verify, in this exact order ([LearnBundleVerifier.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/cdn/LearnBundleVerifier.kt)): `schemaVersion == 1` → `keyId` is pinned → sizes → constant‑time SHA‑256 → Ed25519 signature → bounded zstd decompression (10 MiB cap) → JSON decode.
6. Atomically replace the Learn tables in Room; user progress, bookmarks, Hall of Fame and Zen sessions are untouched.
7. On **any** failure: log a Crashlytics non‑fatal and keep the existing local catalog.

**What the app ships with** (so it works offline before the CDN is ever reached): [learn_seed.json](../../../applications/gotmind/data/src/main/assets/learn_seed.json) = **bundleVersion 1**, with relative image paths (`/v1/assets/<stem>.<hash8>.webp`) that are resolved against the CDN host at load time.

**Values currently hard‑coded in the app** ([LearnSecurityConstants.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/cdn/LearnSecurityConstants.kt)):

| Constant | Value |
| :--- | :--- |
| `CDN_BASE_URL` | `https://cdn.gotmind.app/` |
| `PINNED_CDN_HOST` | `cdn.gotmind.app` |
| `TRUSTED_KEY_ID` | `gotmind-learn-prod-01` |
| `PINNED_PUBLIC_KEY_B64` | `fg+woovCKcHNRF9X0/GaoV6B3J8N1jXL47aWvPSjdRc=` |
| `MAX_BUNDLE_COMPRESSED_BYTES` | 5 MiB |
| `MAX_BUNDLE_DECOMPRESSED_BYTES` | 10 MiB |

---

## Step 1 — Prerequisites

Do this once per machine.

1. **Cloudflare account** (free plan is enough). Sign in at <https://dash.cloudflare.com>.
2. **Domain `gotmind.app`** registered and ideally **added to Cloudflare as a zone** (Dashboard → *Add a domain* → follow the nameserver change at your registrar). If the domain stays at another DNS provider that's fine too — see Step 8B.
   - `.app` is on the HSTS preload list, so it is **HTTPS‑only** in every client. That matches the app, which refuses non‑HTTPS URLs.
3. **Rust toolchain** (stable): `rustup --version` and `cargo --version` must work.
4. **Node.js 18+** (for `npx wrangler`): `node --version`.
5. **Log Wrangler into Cloudflare:**
   ```bash
   npx -y wrangler login        # opens a browser, approve access
   npx -y wrangler whoami       # confirm the right account is selected
   ```
   Note the **Account ID** printed by `whoami` — you need it for CI (Step 13).
6. **Optional tools** used by the verification steps: `jq`, `zstd`, `curl`, `shasum` (`brew install jq zstd`).

Sanity check the compiler builds and its tests pass:

```bash
cd server/gotmind-learn
cargo test
cargo clippy -- -D warnings
```

---

## Step 2 — Choose the CDN hostname

The app **pins one host**. Pick one option and keep it forever (changing it later requires an app update).

### Option A (recommended, already wired in code): `cdn.gotmind.app`

Nothing to change in the app. Continue to Step 3.

### Option B: use the free `*.pages.dev` hostname (no custom domain)

Only if you don't want to use `gotmind.app`. After Step 7 you'll know the exact hostname (e.g. `gotmind-cdn.pages.dev`; Cloudflare may append a suffix if the name is taken). Then:

1. Edit [LearnSecurityConstants.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/cdn/LearnSecurityConstants.kt):
   ```kotlin
   const val CDN_BASE_URL: String = "https://gotmind-cdn.pages.dev/"   // keep the trailing slash
   const val PINNED_CDN_HOST: String = "gotmind-cdn.pages.dev"
   ```
2. Use that same URL anywhere this runbook says `https://cdn.gotmind.app`.
3. Skip Step 8.

> [!WARNING]
> `CDN_BASE_URL` **must end with `/`** — Retrofit requires it and relative paths like `v1/manifest.json` are resolved against it.

---

## Step 3 — Create (or confirm) the production signing key

The private key signs every bundle. The app only trusts bundles whose `keyId` maps to a pinned public key.

### 3.1 — Understand the current state

The public key currently pinned in the app (`fg+woovCKcHNRF9X0/GaoV6B3J8N1jXL47aWvPSjdRc=`) belongs to the local, gitignored file:

```
server/gotmind-learn/.keys/smoke.key
```

It was generated during development for the end‑to‑end smoke test and has never been committed. You have two choices:

| Choice | When to use it | What to do |
| :--- | :--- | :--- |
| **3A. Rotate to a fresh production key (recommended)** | Before the first public release that contains the CDN sync (versionCode 8). Zero cost now — nobody has the old key pinned yet. | Steps 3.2 → 3.5 |
| **3B. Promote `smoke.key` to production** | You are certain the file never left this machine and you accept it as the prod key. | Rename it to `.keys/gotmind-learn-prod-01.key`, then do Step 3.4 (backup) only. |

### 3.2 — Generate the production keypair (choice 3A)

```bash
cd server/gotmind-learn
cargo run --release -- keygen \
  --private-key-out .keys/gotmind-learn-prod-01.key \
  --key-id gotmind-learn-prod-01
```

Output looks like:

```
Generated Ed25519 signing keypair:
  Key ID             : gotmind-learn-prod-01
  Private Key File   : .keys/gotmind-learn-prod-01.key (mode 0600, gitignored)
  Public Key (Base64): <NEW_PUBLIC_KEY_B64>
  Public Key (Hex)   : <hex>
```

Copy the **Public Key (Base64)** value.

### 3.3 — Confirm the key is NOT tracked by git

```bash
git check-ignore -v .keys/gotmind-learn-prod-01.key
# expected: server/gotmind-learn/.gitignore:9:/.keys/   .keys/gotmind-learn-prod-01.key
git status --short --untracked-files=all .   # must NOT list anything under .keys/
```

### 3.4 — Back up the private key (both choices)

The key file contains a single Base64 line (the 32‑byte seed).

1. Store it in your password manager (e.g. 1Password secure note titled *GotMind Learn signing key — gotmind-learn-prod-01*).
2. If you will use CI (Step 13), add it as the GitHub secret `GOTMIND_SIGNING_KEY_B64`:
   ```bash
   cat .keys/gotmind-learn-prod-01.key   # copy the single line, paste into the secret
   ```
3. Never paste it in chat, issues, PRs, Slack, or commit messages.

> [!CAUTION]
> If the private key is lost you cannot publish updates that existing installs will accept until you ship an app update with a new pinned key. If it leaks, an attacker who can also serve content on your CDN host could push a malicious catalog. Treat it like a release keystore.

### 3.5 — Pin the new public key in the app (choice 3A only)

Edit [LearnSecurityConstants.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/cdn/LearnSecurityConstants.kt):

```kotlin
const val TRUSTED_KEY_ID: String = "gotmind-learn-prod-01"
const val PINNED_PUBLIC_KEY_B64: String = "<NEW_PUBLIC_KEY_B64>"
```

Then delete the dev key so it can never be used by accident:

```bash
rm server/gotmind-learn/.keys/smoke.key
```

Update the table in [version_db_summary.md](./version_db_summary.md) with the new public key.

---

## Step 4 — Prepare content and bump `bundleVersion`

All Learn content lives in `server/gotmind-learn/content/`:

| File | Contents |
| :--- | :--- |
| `metadata.json` | `bundleVersion`, `generatedAt`, `dailyDiscoveryLessonId`, `allInterests` |
| `subjects.json` | Subject categories |
| `paths.json` | Learning paths |
| `lessons.json` | Lessons (text, points, quiz, `imagePath`) |
| `word_of_the_day.json` | Daily words |
| `crosswords.json` | Daily mini crosswords |
| `assets/*.webp` | Source artwork (WebP only) |

### The `bundleVersion` rule (most important rule in this document)

Devices download a bundle **only if `manifest.bundleVersion` is strictly greater** than what they already have. The APK's built‑in seed is **version 1**.

- First CDN publish with **unchanged** content → keep `bundleVersion: 1`. Devices answer *UpToDate* and keep the seed; images still load from the CDN. This is a valid "hello world" deploy.
- **Any** content change → increment `bundleVersion` (1 → 2 → 3 …) **and** update `generatedAt`. If you forget, **no device will ever see the change**.
- Never decrease `bundleVersion`.

Example `metadata.json` for the first real content update:

```json
{
  "bundleVersion": 2,
  "generatedAt": "2027-01-05T00:00:00Z",
  "dailyDiscoveryLessonId": "ocean_tides",
  "allInterests": ["Science", "Nature", "History", "Technology", "Language", "Philosophy"]
}
```

### Adding a new image

1. Export as `.webp` and place it in `content/assets/` (e.g. `img_learn_volcanoes.webp`).
2. Reference it from the lesson/path by its **source** file name in `imagePath` exactly as existing entries do. The compiler rewrites it to `/v1/assets/img_learn_volcanoes.<hash8>.webp`.
3. Images not referenced by any lesson/path are not published.

---

## Step 5 — Build and verify locally

```bash
cd server/gotmind-learn

# 5.1 Build (signs with the production key)
GOTMIND_SIGNING_KEY_PATH=.keys/gotmind-learn-prod-01.key \
  cargo run --release -- build \
  --input content \
  --output public \
  --key-id gotmind-learn-prod-01
```

> [!TIP]
> **Leave out `--base-url`.** Without it, image paths stay relative (`/v1/assets/...`) exactly like the bundled seed, and the app resolves them against its pinned `CDN_BASE_URL`. If you pass `--base-url`, it **must** be exactly `https://cdn.gotmind.app` (same host the app pins) — any other host makes the app drop the image URL and show the gradient placeholder.

Expected output:

```
Built GotMind Learn static CDN bundle:
  Key ID           : gotmind-learn-prod-01
  Public Key (B64) : <must equal PINNED_PUBLIC_KEY_B64 in the app>
  Bundle Version   : <your bundleVersion>
  Bundle Path      : /v1/bundles/learn-v1.<hash12>.json.zst
  Uncompressed     : ... bytes
  Compressed (zst) : ... bytes
  SHA-256          : <64 hex chars>
  Manifest         : public/v1/manifest.json
```

**5.2 — Check the printed public key equals the one pinned in the app.** If it doesn't, stop: you're signing with the wrong key and every device will reject the bundle.

**5.3 — Verify the output independently:**

```bash
cargo run --release -- verify \
  --dir public \
  --public-key "<PINNED_PUBLIC_KEY_B64>" \
  --key-id gotmind-learn-prod-01
```

Expected: `Verification PASSED` with catalog counts (subjects, paths, lessons, daily words, crosswords).

**5.4 — Inspect what will be uploaded:**

```bash
find public -type f | sort
cat public/_headers
```

You should see exactly:

```
public/_headers
public/v1/assets/img_learn_cosmos_path.<hash8>.webp
public/v1/assets/img_learn_japanese_chado.<hash8>.webp
public/v1/assets/img_learn_ocean_tides.<hash8>.webp
public/v1/bundles/learn-v1.<hash12>.json.zst
public/v1/manifest.json
```

and `_headers`:

```
/v1/assets/*
  Cache-Control: public, max-age=31536000, immutable
  Access-Control-Allow-Origin: *

/v1/bundles/*
  Cache-Control: public, max-age=31536000, immutable
  Access-Control-Allow-Origin: *

/v1/manifest.json
  Cache-Control: public, max-age=300
  Access-Control-Allow-Origin: *
```

Why: assets and bundles have content hashes in their names, so they can be cached forever. The manifest is the only mutable file and is cached for at most 5 minutes.

---

## Step 6 — Create the Cloudflare Pages project

Run once:

```bash
npx -y wrangler pages project create gotmind-cdn --production-branch main
```

- Project name: `gotmind-cdn` (used by every deploy command below).
- Production branch: `main` — deploys with `--branch main` go live on the production URLs; any other branch name creates a preview URL only.

Dashboard equivalent: **Workers & Pages → Create → Pages → Upload assets** → name `gotmind-cdn`.

> [!NOTE]
> This is a **Direct Upload** project (no Git integration, no build command on Cloudflare's side). Cloudflare never sees the private key; it only receives the already‑signed `public/` folder. No Workers, Functions, KV, R2 or secrets are needed.

---

## Step 7 — First deployment

```bash
cd server/gotmind-learn
npx -y wrangler pages deploy public \
  --project-name gotmind-cdn \
  --branch main \
  --commit-dirty=true
```

Wrangler prints two URLs:

- a unique deployment URL, e.g. `https://a1b2c3d4.gotmind-cdn.pages.dev`
- the production alias, e.g. `https://gotmind-cdn.pages.dev`

Smoke‑test the production alias right away:

```bash
curl -fsS https://gotmind-cdn.pages.dev/v1/manifest.json | jq .
```

You should see the same JSON as `public/v1/manifest.json`.

Deployments are **atomic**: all files upload first, then the production pointer flips. Clients never see a manifest that points at a bundle that isn't there yet.

---

## Step 8 — Attach the custom domain `cdn.gotmind.app`

Skip if you chose Option B in Step 2.

1. Dashboard → **Workers & Pages** → **gotmind-cdn** → **Custom domains** → **Set up a custom domain**.
2. Enter `cdn.gotmind.app` → **Continue**.

### 8A — `gotmind.app` zone is on Cloudflare (recommended)

3. Cloudflare offers to create the DNS record for you: a **CNAME `cdn` → `gotmind-cdn.pages.dev`**, proxied (orange cloud). Click **Activate domain**.
4. Status goes *Initializing → Active* (usually 1–5 minutes) once the certificate is issued.

### 8B — `gotmind.app` DNS is hosted elsewhere

3. At your DNS provider add:
   | Type | Name | Target | TTL |
   | :--- | :--- | :--- | :--- |
   | `CNAME` | `cdn` | `gotmind-cdn.pages.dev` | Auto / 300 |
4. Back in the Pages dashboard click **Check DNS records / Verify**. Wait until status is **Active** (can take up to 24 h depending on DNS propagation).
5. If your DNS has a CAA record, it must allow Cloudflare's CAs (e.g. `letsencrypt.org`, `pki.goog`), otherwise the certificate can't be issued.

### 8C — Confirm

```bash
dig +short cdn.gotmind.app
curl -fsSI https://cdn.gotmind.app/v1/manifest.json
```

Expect `HTTP/2 200` and a valid certificate (curl fails loudly on certificate errors).

> [!IMPORTANT]
> Do **not** add a custom domain to the app before it is **Active**. Until then, the app's syncs fail (safely — it keeps the local catalog) and CDN images show the offline gradient placeholder.

---

## Step 9 — Cloudflare settings checklist

The app's OkHttp client has **`followRedirects(false)`** and **`followSslRedirects(false)`** (anti‑hijack hardening). Anything that answers with a 3xx breaks sync. Check the following in the dashboard for the `gotmind.app` zone:

| Setting | Required value | Where |
| :--- | :--- | :--- |
| Redirect Rules / Page Rules / Bulk Redirects touching `cdn.gotmind.app` | **None** | Rules → Overview |
| Cloudflare Access / Zero Trust on `cdn.gotmind.app` or the Pages project | **Off** (content is public) | Pages project → Settings → Access policy |
| Pages "Preview deployments" access policy | Optional (doesn't affect production) | Pages project → Settings |
| Bot Fight Mode / Under Attack mode | **Off** for `cdn.gotmind.app` (challenges return HTML, not JSON) | Security → Bots / Settings |
| WAF custom rules blocking `okhttp` User‑Agent or mobile ASNs | **None** | Security → WAF |
| Transform Rules rewriting `/v1/*` | **None** | Rules → Transform Rules |
| SSL/TLS → Minimum TLS version | 1.2 (default) | SSL/TLS → Edge Certificates |
| Always Use HTTPS | On or off (harmless: the app only ever uses HTTPS) | SSL/TLS → Edge Certificates |

Cache: the `_headers` file controls browser/client caching. Cloudflare's edge additionally caches Pages assets automatically and purges on every deploy — **no manual cache purge is needed**.

---

## Step 10 — Verify the live CDN from your terminal

Run from `server/gotmind-learn/`. This re‑downloads everything from the public internet and verifies it with the **same** Rust verifier.

```bash
CDN=https://cdn.gotmind.app
rm -rf target/live && mkdir -p target/live/v1/bundles target/live/v1/assets

# 10.1 Manifest
curl -fsS "$CDN/v1/manifest.json" -o target/live/v1/manifest.json
jq . target/live/v1/manifest.json

# 10.2 Bundle
BUNDLE=$(jq -r .bundlePath target/live/v1/manifest.json)
curl -fsS "$CDN$BUNDLE" -o "target/live$BUNDLE"

# 10.3 SHA-256 must match the manifest
echo "manifest: $(jq -r .sha256 target/live/v1/manifest.json)"
echo "download: $(shasum -a 256 "target/live$BUNDLE" | cut -d' ' -f1)"

# 10.4 Assets referenced by the bundle
zstd -dc "target/live$BUNDLE" \
  | jq -r '.lessons[].imagePath, .paths[].imagePath' \
  | grep '^/v1/assets/' | sort -u \
  | while read -r p; do curl -fsS "$CDN$p" -o "target/live$p" && echo "OK $p"; done

# 10.5 Full cryptographic verification of what the internet serves
cargo run --release -- verify \
  --dir target/live \
  --public-key "<PINNED_PUBLIC_KEY_B64>" \
  --key-id gotmind-learn-prod-01
```

Then confirm the caching headers:

```bash
curl -sI "$CDN/v1/manifest.json"  | grep -i -E '^(HTTP|cache-control|content-type)'
curl -sI "$CDN$BUNDLE"            | grep -i -E '^(HTTP|cache-control|content-length)'
curl -sI "$CDN$(ls public/v1/assets | head -1 | sed 's#^#/v1/assets/#')" | grep -i -E '^(HTTP|cache-control|content-type)'
```

Expected:

| URL | Status | `cache-control` |
| :--- | :--- | :--- |
| `/v1/manifest.json` | `200` | `public, max-age=300` |
| `/v1/bundles/learn-v1.*.json.zst` | `200` | `public, max-age=31536000, immutable` |
| `/v1/assets/*.webp` | `200` | `public, max-age=31536000, immutable` |

Also confirm a missing file returns `404`, not a redirect:

```bash
curl -sI "$CDN/v1/does-not-exist.json" | head -1   # expect HTTP/2 404
```

---

## Step 11 — Connect and verify the Android app

### 11.1 — Confirm the app configuration

Open [LearnSecurityConstants.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/cdn/LearnSecurityConstants.kt) and check:

- `CDN_BASE_URL` = `https://<your host>/` (with trailing slash)
- `PINNED_CDN_HOST` = `<your host>`
- `TRUSTED_KEY_ID` = `gotmind-learn-prod-01`
- `PINNED_PUBLIC_KEY_B64` = the key printed in Step 5.1

Everything else is already wired:

| Piece | File |
| :--- | :--- |
| `INTERNET` permission + default `WorkManagerInitializer` removed | [AndroidManifest.xml](../../../applications/gotmind/apps/mobile/src/main/AndroidManifest.xml) |
| Hilt `WorkManager` config + `LearnSyncWorker.enqueuePeriodic(this)` on app start | [GotMindApp.kt](../../../applications/gotmind/apps/mobile/src/main/java/com/zoewave/probase/gotmind/mobile/GotMindApp.kt) |
| 24 h periodic sync, `NetworkType.CONNECTED`, battery‑not‑low, unique work `gotmind_learn_cdn_periodic_sync` | [LearnSyncWorker.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/worker/LearnSyncWorker.kt) |
| OkHttp (no redirects, logging `NONE` in release) + Retrofit | [LearnNetworkModule.kt](../../../applications/gotmind/data/src/main/java/com/zoewave/probase/gotmind/data/di/LearnNetworkModule.kt) |
| Image loading from CDN with offline placeholder | `LearnCdnArtwork` in [LearnComponents.kt](../../../applications/gotmind/features/learn/src/main/java/com/zoewave/probase/gotmind/features/learn/ui/components/LearnComponents.kt) |

### 11.2 — Run unit tests and build

From Android Studio (or a terminal):

```bash
./gradlew :applications:gotmind:data:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:features:learn:testDebugUnitTest \
          :applications:gotmind:apps:mobile:assembleDebug
```

### 11.3 — Fresh install on a device

1. Uninstall any previous GotMind build (or *Settings → Apps → GotMind → Storage → Clear storage*) so the local synced version resets to the seed.
2. Run the `:applications:gotmind:apps:mobile` configuration from Android Studio.
3. Make sure the device has internet and is not in battery saver (the worker requires battery‑not‑low).

A periodic WorkManager job runs its **first** execution as soon as its constraints are met, so the first sync happens within moments of first launch.

### 11.4 — Watch it work with Android Studio's App Inspection

Open **View → Tool Windows → App Inspection** and select the GotMind process.

1. **Network Inspector** — you should see:
   - `GET https://cdn.gotmind.app/v1/manifest.json` → `200`
   - if the CDN `bundleVersion` > local: `GET https://cdn.gotmind.app/v1/bundles/learn-v1.<hash12>.json.zst` → `200`
   - `GET https://cdn.gotmind.app/v1/assets/*.webp` → `200` (Coil, when Learn screens with artwork are shown)
2. **Background Task Inspector** — `LearnSyncWorker` should go `ENQUEUED → RUNNING → SUCCEEDED`, then back to `ENQUEUED` for the next 24 h window.
3. **Database Inspector** → `gotmind` database:
   - `learn_lessons`, `learn_paths`, `learn_subjects`, `learn_daily_words`, `learn_crosswords` populated.
   - `remoteImageUrl` values start with `https://cdn.gotmind.app/v1/assets/`.
   - Hall of Fame / Zen session tables untouched.

### 11.5 — Prove an update reaches the device (end‑to‑end)

1. In `content/lessons.json` change one lesson title (e.g. append " ✨").
2. Bump `metadata.json` → `bundleVersion` by 1.
3. Repeat Step 5 (build + verify) and Step 7 (deploy).
4. Wait ≥ 5 minutes (manifest cache) — or test immediately on a fresh install.
5. Force a run: uninstall/reinstall, or clear storage and relaunch (re‑enqueues the periodic work and runs it immediately).
6. Open Learn → the lesson shows the new title. Network Inspector shows the new bundle hash.

### 11.6 — Prove tampering is rejected (optional, recommended once)

Deploy a deliberately broken build to a **preview branch** (not production) and point a debug build at it only if you want to exercise this live. The automated tests already cover it: `LearnBundleVerifierTest` (tampered bytes, forged signature, unknown `keyId`, decompression bomb) and `LearnSyncRepositoryTest` (tampered payload keeps local cache).

### 11.7 — Release

1. `./scripts/test_gotmind_e2e.sh` (from a normal terminal) → expect `FAIL : 0`.
2. Build and sign the release AAB in Android Studio, upload to Play.
3. Push the updated [Privacy_Policy.md](../../../applications/gotmind/Docs/Privacy_Policy.md) to `main` so the hosted policy discloses the read‑only CDN downloads.

---

## Step 12 — Routine publishing (every content update)

```bash
cd server/gotmind-learn

# 1. Edit content/*.json and/or content/assets/*.webp
# 2. Bump content/metadata.json: bundleVersion += 1, update generatedAt
# 3. Build + sign
GOTMIND_SIGNING_KEY_PATH=.keys/gotmind-learn-prod-01.key \
  cargo run --release -- build --input content --output public --key-id gotmind-learn-prod-01
# 4. Verify
cargo run --release -- verify --dir public \
  --public-key "<PINNED_PUBLIC_KEY_B64>" --key-id gotmind-learn-prod-01
# 5. Deploy
npx -y wrangler pages deploy public --project-name gotmind-cdn --branch main --commit-dirty=true
# 6. Live check
curl -fsS https://cdn.gotmind.app/v1/manifest.json | jq '.bundleVersion, .bundlePath'
# 7. Commit the content changes (never public/ or .keys/ — both are gitignored)
git add content && git commit -m "GotMind Learn: content bundleVersion N"
```

Devices pick up the update on their next 24 h sync window (≤ 24 h + up to 5 min manifest cache).

**Optional — keep the bundled seed in step with the CDN.** New installs start from `learn_seed.json` and then sync, so this is not required. If you want the APK to ship the latest content offline, regenerate the seed from the uncompressed canonical bundle and copy it to [learn_seed.json](../../../applications/gotmind/data/src/main/assets/learn_seed.json):

```bash
zstd -dc public/v1/bundles/learn-v1.*.json.zst > ../../applications/gotmind/data/src/main/assets/learn_seed.json
```

Build without `--base-url` (as recommended) so the seed keeps relative image paths.

---

## Step 13 — Optional: GitHub Actions automation

Add three repository secrets (**Settings → Secrets and variables → Actions**):

| Secret | Value |
| :--- | :--- |
| `GOTMIND_SIGNING_KEY_B64` | The single line in `.keys/gotmind-learn-prod-01.key` |
| `CLOUDFLARE_API_TOKEN` | Cloudflare → My Profile → API Tokens → *Create Token* → template **Edit Cloudflare Workers** or a custom token with **Account → Cloudflare Pages → Edit** only |
| `CLOUDFLARE_ACCOUNT_ID` | From `npx wrangler whoami` |

Then create `.github/workflows/gotmind-learn-cdn.yml`:

```yaml
name: GotMind Learn CDN

on:
  push:
    branches: [main]
    paths:
      - "server/gotmind-learn/**"
  workflow_dispatch:

concurrency:
  group: gotmind-learn-cdn
  cancel-in-progress: false

jobs:
  build-sign-deploy:
    runs-on: ubuntu-latest
    environment: production        # add required reviewers on this environment for a manual gate
    permissions:
      contents: read
    defaults:
      run:
        working-directory: server/gotmind-learn
    steps:
      - uses: actions/checkout@v4

      - uses: dtolnay/rust-toolchain@stable

      - name: Test
        run: |
          cargo test --locked
          cargo clippy --locked -- -D warnings

      - name: Build & sign
        env:
          GOTMIND_SIGNING_KEY_B64: ${{ secrets.GOTMIND_SIGNING_KEY_B64 }}
        run: |
          cargo run --release --locked -- build \
            --input content --output public --key-id gotmind-learn-prod-01

      - name: Verify against pinned public key
        run: |
          cargo run --release --locked -- verify --dir public \
            --public-key "fg+woovCKcHNRF9X0/GaoV6B3J8N1jXL47aWvPSjdRc=" \
            --key-id gotmind-learn-prod-01

      - name: Deploy to Cloudflare Pages
        env:
          CLOUDFLARE_API_TOKEN: ${{ secrets.CLOUDFLARE_API_TOKEN }}
          CLOUDFLARE_ACCOUNT_ID: ${{ secrets.CLOUDFLARE_ACCOUNT_ID }}
        run: |
          npx -y wrangler pages deploy public --project-name=gotmind-cdn --branch=main
```

> [!IMPORTANT]
> Replace the `--public-key` value in the workflow with the key from Step 3 if you rotated. The verify step is your guard against signing with the wrong secret.

---

## Step 14 — Rollback

Cloudflare keeps every deployment.

**Instant rollback of the CDN files:** Dashboard → **Workers & Pages → gotmind-cdn → Deployments** → pick a previous production deployment → **⋯ → Rollback to this deployment**.

Understand what that does on devices:

- Devices that **already synced the newer version** keep it (the app never downgrades: it only accepts `bundleVersion` greater than local). Their artwork for any images that only existed in the newer deployment will show the offline placeholder.
- Devices that **haven't synced yet** stay on the older version.

**Preferred fix: roll forward.** Revert the content in git, bump `bundleVersion` past the bad one (e.g. bad = 5 → publish 6), build, verify, deploy. Every device converges on the good content at its next sync.

---

## Step 15 — Signing key rotation

The verifier looks keys up by `keyId` in `PINNED_PUBLIC_KEYS`, so rotation is a two‑release process with no downtime:

1. Generate `gotmind-learn-prod-02` (Step 3.2 with the new key ID).
2. **Ship an app update that trusts both keys:**
   ```kotlin
   val PINNED_PUBLIC_KEYS: Map<String, String> = mapOf(
       "gotmind-learn-prod-01" to "<OLD_PUBLIC_KEY_B64>",
       "gotmind-learn-prod-02" to "<NEW_PUBLIC_KEY_B64>"
   )
   ```
3. Wait until the large majority of active installs run that version (Play Console → Statistics → by app version).
4. Start signing with `--key-id gotmind-learn-prod-02` and the new key file / CI secret. Bump `bundleVersion`.
5. In a later app release, remove `gotmind-learn-prod-01` from the map. Destroy the old private key.

**Emergency (suspected key leak):** do steps 1–2 immediately, removing the leaked key from the map in the same release, and publish a new bundle signed with the new key. Older app versions will keep their current local catalog (they reject the new signature safely) until they update.

---

## Step 16 — Troubleshooting

| Symptom | Likely cause | Fix |
| :--- | :--- | :--- |
| App never downloads the bundle; Network Inspector shows only `manifest.json` | `bundleVersion` not higher than the device's local version | Bump `bundleVersion`, rebuild, redeploy |
| Change deployed but devices still show old content after a day | Manifest cached ≤5 min; device hasn't hit its 24 h window; battery saver / no network | Wait, or clear storage and relaunch to force a run |
| Crashlytics non‑fatal `Untrusted signing keyId='…'` | Built with a different `--key-id` than the app pins | Rebuild with `--key-id gotmind-learn-prod-01` |
| Crashlytics non‑fatal `Ed25519 signature verification failed` | Signed with a key whose public half isn't pinned | Compare `build` output "Public Key (B64)" to `PINNED_PUBLIC_KEY_B64`; rebuild with the right key |
| Crashlytics non‑fatal SHA‑256 mismatch | Partial/edited upload, or a proxy/transform modified the file | Redeploy the untouched `public/`; remove any Transform Rules |
| `Bundle download host '…' does not match pinned CDN host` | `bundlePath` is absolute with another host (built with wrong `--base-url`) | Rebuild without `--base-url` |
| Sync fails with HTTP 3xx | Redirect rule, Access policy, or bot challenge on the host | Remove per Step 9 (`followRedirects(false)` by design) |
| `curl` OK but app gets HTML / 403 | Bot Fight Mode / WAF challenge | Disable for `cdn.gotmind.app` |
| Artwork shows gradient placeholder | Offline; asset 404; or image URL host ≠ pinned host | Check `/v1/assets/...` returns 200; rebuild without `--base-url` |
| Custom domain stuck on *Initializing* | DNS CNAME missing/wrong, or CAA blocks issuance | Fix CNAME → `gotmind-cdn.pages.dev`; allow Cloudflare CAs in CAA |
| `wrangler` "Project not found" | Not logged in / wrong account | `npx wrangler whoami`; `npx wrangler login` |
| `build` fails: size cap / validation error | Content over limits or dangling references (lesson id, asset) | Read the error; fix `content/*.json`. Bundles must stay ≤5 MiB compressed / ≤10 MiB uncompressed |

---

## Step 17 — Final security checklist

- [ ] Private key exists only in `.keys/` (gitignored), the password manager, and (optionally) the `GOTMIND_SIGNING_KEY_B64` CI secret.
- [ ] `git status --untracked-files=all server/gotmind-learn` never lists `.keys/` or `public/`.
- [ ] `build` output public key == `PINNED_PUBLIC_KEY_B64` in the app.
- [ ] `verify` passes locally **and** against the live CDN (Step 10).
- [ ] `cdn.gotmind.app` serves `200` for manifest, bundle and assets with the expected `cache-control`; `404` for missing files; no redirects.
- [ ] No Access policy, redirect rule, bot challenge or transform rule on `cdn.gotmind.app`.
- [ ] Cloudflare API token is scoped to **Pages: Edit** only.
- [ ] `bundleVersion` strictly increased for every content change.
- [ ] Hosted Privacy Policy on `main` discloses read‑only CDN downloads (no user data is ever uploaded).
