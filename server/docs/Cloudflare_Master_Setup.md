# Master Setup Guide: Cloudflare, Server, & Android Integration

This is the definitive, step-by-step guide to configuring the entire multi-CDN and AI proxy architecture from scratch. It bridges the Cloudflare Dashboard, the Rust compiler, and the Android client into a cohesive, secure ecosystem.

---

## Phase 1: Cloudflare Infrastructure Setup

We are migrating away from the monolithic `kocolor-cdn.pages.dev` to a decentralized architecture. You will need to create four separate projects in your Cloudflare Dashboard.

### Step 1: Create the AI Proxy (Cloudflare Worker)
This worker hides your Gemini API key and validates Android traffic via Firebase App Check.
1. Log into your Cloudflare Dashboard.
2. Navigate to **Workers & Pages** in the left sidebar.
3. Click **Create Application** $\rightarrow$ **Create Worker**.
4. Name the worker `kocolor-gemma-proxy` and click **Deploy** (we will overwrite the default code shortly).
5. **Set the Encrypted Secret:**
   - Open your terminal locally.
   - Run `npx wrangler secret put GEMINI_API_KEY`.
   - When prompted, paste your raw Google Gemini API key (starts with `AIzaSy...`).

### Step 2: Create the Three Static Pages Projects
These will host your compiled, signed inventory catalogs.
1. In **Workers & Pages**, click **Create application** $\rightarrow$ **Pages** $\rightarrow$ **Upload assets**.
2. **Name the first project:** `kocolor-fashion-cdn`. Upload any dummy file to create the project.
3. **Repeat for the second:** `kocolor-cosmetics-cdn`.
4. **Repeat for the third:** `zoenude-cdn`.

### Step 3: Crucial Cloudflare Security Settings
By default, Cloudflare applies aggressive bot protection and HTML minification that will corrupt binary `.kpkg` files or block the Android app. 
For **all three Pages projects** (`fashion`, `cosmetics`, `zoenude`):
1. Go to the project **Settings** tab.
2. Under **Optimization**, disable *Auto Minify* (HTML, CSS, JS).
3. Under **Security**, ensure *Bot Fight Mode* is disabled for these specific subdomains, as the Android `OkHttpClient` lacks standard browser fingerprints.
4. Ensure no **Redirect Rules** are active. The Android app enforces `.followRedirects(false)` for security; any HTTP 301/302 will intentionally crash the sync.

---

## Phase 2: Local Server Compilation

Now we generate and sign the binary payloads locally using Rust before deploying to the Cloudflare endpoints we just created.

### Step 1: Prepare the Cryptographic Keys
The `.kpkg` files are signed using Ed25519 cryptography so the Android app can trust them over an open CDN.
1. You must have the production signing seed (a 64-character hex string). **Never commit this to Git.**
2. In your terminal, export it into your environment:
   ```bash
   export KOCOLOR_SIGNING_SEED_HEX="<your_64_char_secret_seed>"
   ```

### Step 2: Deploy the AI Proxy
1. Navigate to the proxy directory:
   ```bash
   cd server/Gemma/kocolor-gemma-proxy/
   ```
2. Verify `wrangler.jsonc` has your `FIREBASE_PROJECT_NUMBER` under the `vars` block.
3. Run the deployment script:
   ```bash
   ./deploy_proxy.sh
   ```

### Step 3: Compile and Deploy the Three Catalogs
We wrote a master script that builds and pushes the Fashion, Cosmetics, and Zoe Nude catalogs in sequence.
1. Navigate to the inventory package directory:
   ```bash
   cd server/Inventory/package/
   ```
2. Run the master orchestrator:
   ```bash
   ./deploy_all.sh
   ```
*What happens here:* The Rust `kc-optimizer` compiles the raw JSONs into binary `.kpkg` files, compresses them with Zstd, signs them with your seed, injects a `_headers` file for immutable caching, and uses Wrangler to push them to the three Cloudflare Pages projects you created in Phase 1.

---

## Phase 3: Android Client Configuration

The Android client (`KoColor`) is engineered to be highly defensive. It will reject the CDN payloads unless its internal security constraints match the server.

### Step 1: Update Networking Endpoints
Open `applications/kocolor/features/starterpack/src/main/java/com/zoewave/probase/kocolor/features/starterpack/data/StarterPackRepository.kt` and confirm the `CDN_ENDPOINTS` array matches your newly deployed Cloudflare pages:

```kotlin
val CDN_ENDPOINTS = listOf(
    "https://kocolor-fashion-cdn.pages.dev/inventory/dist/",
    "https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/",
    "https://zoenude-cdn.pages.dev/inventory/dist/"
)
```
*Note: If you later add a custom domain in Cloudflare (e.g., `cdn.kocolor.com`), you update these strings. No server recompilation is required because the payloads use relative asset paths.*

### Step 2: Pin the Public Keys
Open `SecurityConstants.kt`. The Android app must have the public keys that mathematically correspond to the `KOCOLOR_SIGNING_SEED_HEX` you used in Phase 2.

```kotlin
const val KOCOLOR_ROOT_PUBLIC_KEY = "<your_64_char_public_key_for_fashion_and_cosmetics>"
const val KOCOLOR_TRUSTED_KEY_ID = "fashion-prod-01" // (or whatever you named the key)

const val ZOENUDE_ROOT_PUBLIC_KEY = "<your_64_char_public_key_for_zoe_nude>"
const val ZOENUDE_TRUSTED_KEY_ID = "zoenude-prod-01"
```

### Step 3: App Check Configuration
To authenticate against the Gemma Proxy, your Firebase App Check must be actively registering tokens.
1. In Android Studio, ensure `KoColorApp.kt` initiates `Firebase.appCheck`.
2. For local debugging, filter Logcat for `DebugAppCheckProvider`.
3. Copy the UUID it outputs.
4. Go to the **Firebase Console** $\rightarrow$ **App Check** $\rightarrow$ **Apps** $\rightarrow$ **Manage debug tokens**.
5. Paste the UUID. This allows your local emulator to pass the proxy's RS256 JWT verification.

### Step 4: Final Compilation
```bash
./gradlew :applications:kocolor:apps:mobile:assembleDebug
```
Launch the app. It will reach out to all three CDNs, download the manifests, verify the cryptographic signatures, decompress the Zstd payloads, and populate the Room database. The entire ecosystem is now live, decentralized, and secured!
