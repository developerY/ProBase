use anyhow::Result;
use base64::engine::general_purpose::STANDARD as BASE64;
use base64::Engine;
use clap::{Parser, Subcommand};
use gotmind_learn::compiler::{build_static_cdn_output, verify_static_cdn_output, BuildOptions};
use gotmind_learn::crypto::{decode_verifying_key, generate_keypair_to_path, load_signing_key};
use gotmind_learn::models::DEFAULT_KEY_ID;
use std::path::PathBuf;

#[derive(Debug, Parser)]
#[command(
    name = "gotmind-learn",
    version,
    about = "Deterministic static Cloudflare Pages bundle compiler & Ed25519 signer for GotMind Learn"
)]
struct Cli {
    #[command(subcommand)]
    command: Commands,
}

#[derive(Debug, Subcommand)]
enum Commands {
    /// Generates an Ed25519 signing keypair, writes the private seed to a gitignored file (0600),
    /// and prints ONLY the public key to pin in Android.
    Keygen {
        /// Output path for the Base64-encoded 32-byte private signing seed (never committed to git)
        #[arg(long, default_value = ".keys/gotmind-learn-dev.key")]
        private_key_out: PathBuf,

        /// Key identifier associated with this keypair
        #[arg(long, default_value = DEFAULT_KEY_ID)]
        key_id: String,

        /// Overwrite existing private key file if present
        #[arg(long, default_value_t = false)]
        force: bool,
    },

    /// Validates content, content-hashes WebP assets, compiles canonical JSON, compresses with zstd,
    /// signs with Ed25519, and outputs a 100% static Cloudflare Pages directory.
    Build {
        /// Source content directory containing metadata.json, subjects.json, paths.json, lessons.json, word_of_the_day.json, crosswords.json, and assets/
        #[arg(long, default_value = "content")]
        input: PathBuf,

        /// Target static output directory for Cloudflare Pages
        #[arg(long, default_value = "public")]
        output: PathBuf,

        /// Optional CDN base URL prefix for rewritten asset URLs (e.g. https://cdn.gotmind.app)
        #[arg(long)]
        base_url: Option<String>,

        /// Ed25519 key ID stamped into manifest.json
        #[arg(long, env = "GOTMIND_KEY_ID", default_value = DEFAULT_KEY_ID)]
        key_id: String,

        /// Optional override for bundleVersion (defaults to content/metadata.json)
        #[arg(long)]
        bundle_version: Option<u32>,

        /// Optional override for RFC3339 generatedAt timestamp (defaults to content/metadata.json for deterministic builds)
        #[arg(long)]
        generated_at: Option<String>,

        /// Base64-encoded 32-byte Ed25519 signing seed (prefer env var in CI/CD)
        #[arg(long, env = "GOTMIND_SIGNING_KEY_B64", hide_env_values = true)]
        signing_key_b64: Option<String>,

        /// Path to file containing Base64-encoded 32-byte Ed25519 signing seed
        #[arg(long, env = "GOTMIND_SIGNING_KEY_PATH")]
        signing_key_path: Option<PathBuf>,
    },

    /// Independently verifies v1/manifest.json SHA-256, Ed25519 signature, zstd decompression, and JSON schema round-trip.
    Verify {
        /// Built static Cloudflare Pages directory containing v1/manifest.json
        #[arg(long, default_value = "public")]
        dir: PathBuf,

        /// Base64 (or 64-char hex) Ed25519 public key
        #[arg(long, env = "GOTMIND_PUBLIC_KEY")]
        public_key: String,

        /// Optional expected keyId to enforce
        #[arg(long)]
        key_id: Option<String>,
    },
}

fn main() -> Result<()> {
    let cli = Cli::parse();

    match cli.command {
        Commands::Keygen {
            private_key_out,
            key_id,
            force,
        } => {
            let info = generate_keypair_to_path(&private_key_out, force)?;
            println!("Generated Ed25519 signing keypair:");
            println!("  Key ID             : {key_id}");
            println!(
                "  Private Key File   : {} (mode 0600, gitignored)",
                private_key_out.display()
            );
            println!("  Public Key (Base64): {}", info.public_key_b64);
            println!("  Public Key (Hex)   : {}", info.public_key_hex);
        }
        Commands::Build {
            input,
            output,
            base_url,
            key_id,
            bundle_version,
            generated_at,
            signing_key_b64,
            signing_key_path,
        } => {
            let signing_key =
                load_signing_key(signing_key_b64.as_deref(), signing_key_path.as_deref())?;
            let pub_b64 = BASE64.encode(signing_key.verifying_key().to_bytes());

            let artifacts = build_static_cdn_output(&BuildOptions {
                input_dir: &input,
                output_dir: &output,
                base_url: base_url.as_deref(),
                key_id: &key_id,
                bundle_version_override: bundle_version,
                generated_at_override: generated_at.as_deref(),
                signing_key: &signing_key,
            })?;

            println!("Built GotMind Learn static CDN bundle:");
            println!("  Key ID           : {}", artifacts.manifest.key_id);
            println!("  Public Key (B64) : {pub_b64}");
            println!("  Bundle Version   : {}", artifacts.manifest.bundle_version);
            println!("  Bundle Path      : {}", artifacts.manifest.bundle_path);
            println!(
                "  Uncompressed     : {} bytes",
                artifacts.manifest.uncompressed_bytes
            );
            println!(
                "  Compressed (zst) : {} bytes",
                artifacts.manifest.compressed_bytes
            );
            println!("  SHA-256          : {}", artifacts.manifest.sha256);
            println!("  Manifest         : {}", artifacts.manifest_path.display());
        }
        Commands::Verify {
            dir,
            public_key,
            key_id,
        } => {
            let verifying_key = decode_verifying_key(&public_key)?;
            let (manifest, bundle) =
                verify_static_cdn_output(&dir, &verifying_key, key_id.as_deref())?;

            println!("Verification PASSED:");
            println!("  Key ID         : {}", manifest.key_id);
            println!("  Bundle Version : {}", manifest.bundle_version);
            println!("  SHA-256        : {}", manifest.sha256);
            println!(
                "  Catalog Counts : {} subjects, {} paths, {} lessons, {} daily words, {} crosswords",
                bundle.subjects.len(),
                bundle.paths.len(),
                bundle.lessons.len(),
                bundle.daily_words.len(),
                bundle.crosswords.len()
            );
        }
    }

    Ok(())
}
