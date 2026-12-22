# GotMind Learn Static CDN Compiler (`gotmind-learn`)

Deterministic Rust CLI compiler, validator, and Ed25519 signer for **GotMind Learn** on **Cloudflare Pages** (100% static free tier: zero Workers, zero Pages Functions, zero runtime secrets).

## Cryptographic & Packaging Specification

Mirrors KoColor's `kc-optimizer` static-first security architecture:
- **Canonical Serialization:** All JSON object keys are recursively sorted in lexicographical order (`BTreeMap`), and all content arrays are deterministically sorted (`id` / `(publishDate, id)`).
- **Immutable Assets:** Source `.webp` files in `content/assets/` are content-hashed to `/v1/assets/<stem>.<sha256_8>.webp` and served with `Cache-Control: public, max-age=31536000, immutable`.
- **Compression:** Canonical JSON is compressed with `zstd` level `19` (without `--ultra`, ensuring 100% compatibility with Android `zstd-jni` on 16 KB page-size devices) into `/v1/bundles/learn-v1.<sha256_12>.json.zst`.
- **Verify-Before-Decompress Signing Target:** Both `sha256` (64-char lowercase hex) and `signature` (standard RFC 4648 Base64 64-byte **Ed25519** signature) are computed over the **exact raw compressed `.zst` bytes**, allowing Android clients to verify SHA-256 and Ed25519 authenticity before invoking `Zstd.decompress(...)`.

## CLI Usage

### 1. Generate a Signing Keypair (Local / Provisioning)
```bash
cargo run -- keygen \
  --private-key-out .keys/gotmind-learn-prod-01.key \
  --key-id gotmind-learn-prod-01
```
- Writes the 32-byte Base64 private seed with `0600` permissions to `.keys/` (gitignored; **never** commit private keys).
- Prints the Base64 (and Hex) **Public Key** to pin in Android (`LearnBundleVerifier`).

### 2. Build Static Cloudflare Pages Directory
```bash
GOTMIND_SIGNING_KEY_PATH=.keys/gotmind-learn-prod-01.key \
  cargo run -- build \
  --input content \
  --output public \
  --base-url https://cdn.gotmind.app \
  --key-id gotmind-learn-prod-01
```

### 3. Verify Output Directory Independently
```bash
cargo run -- verify \
  --dir public \
  --public-key "<BASE64_PUBLIC_KEY>" \
  --key-id gotmind-learn-prod-01
```

## Deploying to Cloudflare Pages (Free Tier)

### Direct CLI Deployment (`wrangler`)
```bash
npx -y wrangler pages deploy public \
  --project-name gotmind-cdn \
  --branch main
```

### GitHub Actions Automated Build & Deploy
Store the Base64 32-byte Ed25519 seed in GitHub Secrets as `GOTMIND_SIGNING_KEY_B64` (along with `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID`):

```yaml
- name: Compile & Sign GotMind Learn Static Bundle
  working-directory: server/gotmind-learn
  env:
    GOTMIND_SIGNING_KEY_B64: ${{ secrets.GOTMIND_SIGNING_KEY_B64 }}
  run: |
    cargo test --locked
    cargo run --release --locked -- build \
      --input content \
      --output public \
      --base-url https://cdn.gotmind.app \
      --key-id gotmind-learn-prod-01

- name: Deploy Static Bundle to Cloudflare Pages
  working-directory: server/gotmind-learn
  env:
    CLOUDFLARE_API_TOKEN: ${{ secrets.CLOUDFLARE_API_TOKEN }}
    CLOUDFLARE_ACCOUNT_ID: ${{ secrets.CLOUDFLARE_ACCOUNT_ID }}
  run: |
    npx -y wrangler pages deploy public --project-name=gotmind-cdn --branch=main
```
