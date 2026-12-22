mod models;
mod indexer;
mod optimizer;
mod composer;
mod packager;
mod enrichment;

use rayon::prelude::*;
use std::env;
use std::fs;
use std::path::Path;
use std::time::Instant;
use ed25519_dalek::SigningKey;

fn main() {
    println!("🚀 Starting KoColor Asset Engineering Pipeline (v1.0)...");
    let start_time = Instant::now();

    // Root of Trust: the Ed25519 signing seed MUST come from the environment.
    // Never hardcode or commit this value — whoever holds it can forge any catalog bundle.
    // Generate once per environment (`openssl rand -hex 32`) and store it in a secret manager.
    // This matches the KOCOLOR_SIGNING_SEED_HEX convention already used by utils/prog_rs.
    let seed_hex = env::var("KOCOLOR_SIGNING_SEED_HEX").unwrap_or_default();
    if seed_hex.trim().is_empty() {
        eprintln!("❌ FATAL: KOCOLOR_SIGNING_SEED_HEX is not set. Refusing to sign with a fallback key.");
        eprintln!("   Export the 64-hex-char Ed25519 seed for this environment and retry.");
        std::process::exit(1);
    }
    let private_key_bytes =
        hex::decode(seed_hex.trim()).expect("❌ Invalid hex in KOCOLOR_SIGNING_SEED_HEX");
    let signing_key = SigningKey::from_bytes(
        &private_key_bytes
            .try_into()
            .expect("❌ KOCOLOR_SIGNING_SEED_HEX must be 32 bytes (64 hex chars)"),
    );

    println!("🚀 Starting KoColor Asset Engineering Pipeline (v1.0)...");
    println!("🔑 Root of Trust Keypair:");
    println!("   Public Key (Hex):  {}", hex::encode(signing_key.verifying_key().to_bytes()));
    println!("   ⚠️  Update SecurityConstants.kt in Android with this Public Key for verification to pass.\n");

    let raw_assets_dir = "./input";
    let output_staging_dir = Path::new("./dist/staging/inventory/dist");
    let assets_dist_dir = output_staging_dir.join("assets");

    // Ensure the output directories exist
    fs::create_dir_all(&assets_dist_dir).expect("Failed to create staging directories");

    // --- PASS 1: DATA INGESTION ---
    println!("\n--- PASS 1: DATA INGESTION ---");
    let canonical_index = indexer::build_canonical_index(raw_assets_dir);

    // --- PASS 2: CONCURRENT ASSET OPTIMIZATION ---
    println!("\n--- PASS 2: CONCURRENT ASSET OPTIMIZATION ---");

    // We convert the HashMap values to a parallel iterator to process all images concurrently
    // Collect the results into a HashMap for the Composer
    let optimized_asset_map: std::collections::HashMap<String, optimizer::OptimizedAssets> = canonical_index
        .par_iter()
        .map(|(id, kpss_data)| {
            println!("⚙️  Optimizing assets for: {}...", id);
            let assets = optimizer::process_asset_stream(&kpss_data.raw_image_input, &assets_dist_dir);
            (id.clone(), assets)
        })
        .collect();

    // --- PASS 3: COMPOSITION & PACKAGING ---
    println!("\n--- PASS 3: COMPOSITION & PACKAGING ---");
    let target_catalog = env::var("CATALOG_TARGET").unwrap_or_else(|_| {
        eprintln!("⚠️ CATALOG_TARGET not set; defaulting to 'fashion'");
        "fashion".to_string()
    });
    let config_dir = format!("./input/package_configs/{}", target_catalog);

    let manifest_records = composer::assemble_packages(
        &canonical_index,
        &optimized_asset_map,
        &config_dir,
        &output_staging_dir,
        &signing_key
    );

    // --- PASS 4: GENERATE MASTER MANIFEST ---
    println!("\n--- PASS 4: GENERATE MASTER MANIFEST ---");

    // Key id is stamped into the manifest so clients and operators can see which
    // root key signed a bundle. Production releases must set KOCOLOR_KEY_ID
    // (e.g. "atelier-prod-01").
    let key_id = env::var("KOCOLOR_KEY_ID").expect("⚠️  KOCOLOR_KEY_ID environment variable is missing!");

    let manifest_data = models::PackManifestOutput {
        manifest_version: 1,
        generated_at: chrono::Utc::now().to_rfc3339(),
        compiler_version: env!("CARGO_PKG_VERSION").to_string(),
        key_id,
        packs: manifest_records,
    };

    let manifest_data_json = serde_json::to_string(&manifest_data)
        .expect("❌ Failed to serialize manifest data");

    // ⚠️ CRITICAL: Root of Trust must be generated on the EXACT bytes written to the file.
    // We sign the compact version and write the file compactly to avoid canonicalization errors.
    let signature = packager::sign_data(manifest_data_json.as_bytes(), &signing_key);

    let envelope = models::SignedPayloadEnvelope {
        data: manifest_data.clone(),
        signature,
        package_version: "1.0.0".to_string(),
        schema_version: 1,
    };

    let manifest_json = serde_json::to_string(&envelope)
        .expect("❌ Failed to generate master manifest envelope");

    let manifest_path = output_staging_dir.join("manifest.json");
    fs::write(manifest_path, manifest_json).expect("❌ Failed to write manifest.json");
    println!("  📜 master manifest.json written (Compact Binary Trust established).");

    // Also emit a dedicated signed Zoe Nude sub-manifest when Zoe Nude packs exist,
    // allowing zero-latency offline bundling in Android assets alongside remote KoColor CDN packs.
    let zoenude_packs: Vec<models::PackInfo> = manifest_data
        .packs
        .iter()
        .filter(|p| {
            p.id.to_lowercase().contains("zoenude")
                || p.publisher.to_lowercase().contains("zoe nude")
        })
        .cloned()
        .collect();

    if !zoenude_packs.is_empty() {
        let zn_manifest_data = models::PackManifestOutput {
            manifest_version: 1,
            generated_at: manifest_data.generated_at.clone(),
            compiler_version: manifest_data.compiler_version.clone(),
            key_id: manifest_data.key_id.clone(),
            packs: zoenude_packs,
        };
        let zn_data_json = serde_json::to_string(&zn_manifest_data)
            .expect("❌ Failed to serialize Zoe Nude manifest data");
        let zn_signature = packager::sign_data(zn_data_json.as_bytes(), &signing_key);
        let zn_envelope = models::SignedPayloadEnvelope {
            data: zn_manifest_data,
            signature: zn_signature,
            package_version: "1.0.0".to_string(),
            schema_version: 1,
        };
        let zn_manifest_json = serde_json::to_string(&zn_envelope)
            .expect("❌ Failed to serialize Zoe Nude manifest envelope");
        fs::write(output_staging_dir.join("zoenude_manifest.json"), zn_manifest_json)
            .expect("❌ Failed to write zoenude_manifest.json");
        println!("  🌿 zoenude_manifest.json written ({} signed packs).", zn_envelope.data.packs.len());
    }

    // --- PASS 5: GENERATE GLOBAL SEARCH INDEX ---
    println!("\n--- PASS 5: GENERATE SEARCH INDEX ---");

    // Build a lightweight mapping of ID -> Search Tokens for the mobile Hub
    let mut search_index = std::collections::HashMap::new();
    let mut zoenude_search_index = std::collections::HashMap::new();

    for (id, data) in &canonical_index {
        let tokens = enrichment::generate_search_tokens(
            &data.name,
            &data.brand,
            &data.macro_category
        );
        if data.brand.to_lowercase().contains("zoe nude") || id.starts_with("zn-") {
            zoenude_search_index.insert(id.clone(), tokens.clone());
        }
        search_index.insert(id.clone(), tokens);
    }

    // Use to_string (compact) to match manifest trust style and Retrofit expectations
    let search_json = serde_json::to_string(&search_index)
        .expect("❌ Failed to generate search index");

    let search_path = output_staging_dir.join("search_index.json");
    fs::write(search_path, search_json).expect("❌ Failed to write search_index.json");
    println!("  🔍 search_index.json written (Compact Map format).");

    if !zoenude_search_index.is_empty() {
        let zn_search_json = serde_json::to_string(&zoenude_search_index)
            .expect("❌ Failed to generate Zoe Nude search index");
        fs::write(output_staging_dir.join("zoenude_search_index.json"), zn_search_json)
            .expect("❌ Failed to write zoenude_search_index.json");
        println!("  🌿 zoenude_search_index.json written ({} items).", zoenude_search_index.len());
    }

    println!("\n✅ CCT Build completed in {:.2?}.", start_time.elapsed());
}
