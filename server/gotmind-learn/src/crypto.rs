use anyhow::{anyhow, bail, Context, Result};
use base64::engine::general_purpose::STANDARD as BASE64;
use base64::Engine;
use ed25519_dalek::{Signature, Signer, SigningKey, VerifyingKey};
use rand::rngs::OsRng;
use sha2::{Digest, Sha256};
use std::fs;
use std::path::Path;

pub struct GeneratedKeypairInfo {
    pub public_key_b64: String,
    pub public_key_hex: String,
}

/// Generates a fresh Ed25519 keypair using OS CSPRNG, writes the Base64-encoded 32-byte private
/// seed to `private_key_out` with strict 0600 permissions on Unix, and returns the public key
/// encodings for pinning in Android. The private seed is NEVER printed to stdout or stderr.
pub fn generate_keypair_to_path(private_key_out: &Path, force: bool) -> Result<GeneratedKeypairInfo> {
    if private_key_out.exists() && !force {
        bail!(
            "Refusing to overwrite existing private key at '{}'. Pass --force to rotate.",
            private_key_out.display()
        );
    }

    if let Some(parent) = private_key_out.parent() {
        if !parent.as_os_str().is_empty() {
            fs::create_dir_all(parent).with_context(|| {
                format!("Failed to create parent directory '{}'", parent.display())
            })?;
        }
    }

    let signing_key = SigningKey::generate(&mut OsRng);
    let seed_b64 = BASE64.encode(signing_key.to_bytes());

    write_secret_file(private_key_out, format!("{seed_b64}\n").as_bytes())?;

    let verifying_bytes = signing_key.verifying_key().to_bytes();
    Ok(GeneratedKeypairInfo {
        public_key_b64: BASE64.encode(verifying_bytes),
        public_key_hex: hex::encode(verifying_bytes),
    })
}

fn write_secret_file(path: &Path, contents: &[u8]) -> Result<()> {
    #[cfg(unix)]
    {
        use std::io::Write;
        use std::os::unix::fs::OpenOptionsExt;
        let mut file = fs::OpenOptions::new()
            .create(true)
            .write(true)
            .truncate(true)
            .mode(0o600)
            .open(path)
            .with_context(|| format!("Failed to open '{}' for writing private key", path.display()))?;
        file.write_all(contents)
            .with_context(|| format!("Failed to write private key to '{}'", path.display()))?;
    }
    #[cfg(not(unix))]
    {
        fs::write(path, contents)
            .with_context(|| format!("Failed to write private key to '{}'", path.display()))?;
    }
    Ok(())
}

/// Loads an Ed25519 signing key from either a raw Base64/Hex string (`GOTMIND_SIGNING_KEY_B64`)
/// or a file path (`GOTMIND_SIGNING_KEY_PATH`).
pub fn load_signing_key(
    signing_key_b64: Option<&str>,
    signing_key_path: Option<&Path>,
) -> Result<SigningKey> {
    let raw = if let Some(b64) = signing_key_b64.map(str::trim).filter(|s| !s.is_empty()) {
        b64.to_string()
    } else if let Some(path) = signing_key_path {
        fs::read_to_string(path)
            .with_context(|| format!("Failed to read signing key file '{}'", path.display()))?
            .trim()
            .to_string()
    } else {
        bail!(
            "No signing key provided. Set GOTMIND_SIGNING_KEY_B64 or GOTMIND_SIGNING_KEY_PATH (or pass --signing-key-path)."
        );
    };

    let seed_bytes = decode_32_byte_key(&raw, "Ed25519 private seed")?;
    Ok(SigningKey::from_bytes(&seed_bytes))
}

/// Decodes a 32-byte Ed25519 public key from standard Base64 (preferred) or 64-char hex.
pub fn decode_verifying_key(public_key: &str) -> Result<VerifyingKey> {
    let key_bytes = decode_32_byte_key(public_key.trim(), "Ed25519 public key")?;
    VerifyingKey::from_bytes(&key_bytes)
        .map_err(|e| anyhow!("Invalid Ed25519 public key curve point: {e}"))
}

fn decode_32_byte_key(encoded: &str, label: &str) -> Result<[u8; 32]> {
    let trimmed = encoded.trim();
    let decoded = if trimmed.len() == 64 && trimmed.chars().all(|c| c.is_ascii_hexdigit()) {
        hex::decode(trimmed).with_context(|| format!("Invalid hex encoding for {label}"))?
    } else {
        BASE64
            .decode(trimmed)
            .with_context(|| format!("Invalid Base64 encoding for {label}"))?
    };

    decoded
        .try_into()
        .map_err(|v: Vec<u8>| anyhow!("{label} must decode to exactly 32 bytes, got {}", v.len()))
}

/// Computes lowercase 64-character SHA-256 hex digest.
pub fn sha256_hex(bytes: &[u8]) -> String {
    let mut hasher = Sha256::new();
    hasher.update(bytes);
    hex::encode(hasher.finalize())
}

/// Signs the exact byte slice with Ed25519 and encodes the 64-byte signature as standard Base64.
pub fn sign_bytes_base64(signing_key: &SigningKey, payload: &[u8]) -> String {
    let signature: Signature = signing_key.sign(payload);
    BASE64.encode(signature.to_bytes())
}

/// Strictly verifies a Base64-encoded Ed25519 signature over `payload`.
pub fn verify_bytes_base64(
    verifying_key: &VerifyingKey,
    payload: &[u8],
    signature_b64: &str,
) -> Result<()> {
    let sig_vec = BASE64
        .decode(signature_b64.trim())
        .context("Invalid Base64 in manifest signature")?;
    let sig_bytes: [u8; 64] = sig_vec
        .try_into()
        .map_err(|v: Vec<u8>| anyhow!("Ed25519 signature must be 64 bytes, got {}", v.len()))?;
    let signature = Signature::from_bytes(&sig_bytes);
    verifying_key
        .verify_strict(payload, &signature)
        .map_err(|e| anyhow!("Ed25519 signature verification failed: {e}"))
}
