use crate::crypto::{sha256_hex, sign_bytes_base64, verify_bytes_base64};
use crate::models::{
    BundleManifest, CanonicalBundle, CanonicalLesson, CanonicalPath, Crossword, DailyWord,
    SourceContent, SourceLesson, SourceMetadata, SourcePath, SourceSubject,
    MAX_CLOUDFLARE_ASSET_BYTES, ZSTD_COMPRESSION_LEVEL,
};
use crate::validator::validate_source_content;
use anyhow::{anyhow, bail, Context, Result};
use ed25519_dalek::{SigningKey, VerifyingKey};
use serde::de::DeserializeOwned;
use std::collections::BTreeMap;
use std::fs;
use std::io::Read;
use std::path::{Path, PathBuf};

pub const CLOUDFLARE_HEADERS_CONTENT: &str = "\
/v1/assets/*
  Cache-Control: public, max-age=31536000, immutable
  Access-Control-Allow-Origin: *

/v1/bundles/*
  Cache-Control: public, max-age=31536000, immutable
  Access-Control-Allow-Origin: *

/v1/manifest.json
  Cache-Control: public, max-age=300
  Access-Control-Allow-Origin: *
";

pub struct BuildOptions<'a> {
    pub input_dir: &'a Path,
    pub output_dir: &'a Path,
    pub base_url: Option<&'a str>,
    pub key_id: &'a str,
    pub bundle_version_override: Option<u32>,
    pub generated_at_override: Option<&'a str>,
    pub signing_key: &'a SigningKey,
}

#[derive(Debug, Clone)]
pub struct BuildArtifacts {
    pub manifest: BundleManifest,
    pub manifest_path: PathBuf,
    pub bundle_zst_path: PathBuf,
    pub canonical_json_bytes: Vec<u8>,
    pub compressed_zst_bytes: Vec<u8>,
}

pub fn load_source_content(input_dir: &Path) -> Result<SourceContent> {
    let metadata: SourceMetadata = read_json_file(&input_dir.join("metadata.json"))?;
    let subjects: Vec<SourceSubject> = read_json_file(&input_dir.join("subjects.json"))?;
    let paths: Vec<SourcePath> = read_json_file(&input_dir.join("paths.json"))?;
    let lessons: Vec<SourceLesson> = read_json_file(&input_dir.join("lessons.json"))?;
    let daily_words: Vec<DailyWord> = read_json_file(&input_dir.join("word_of_the_day.json"))?;
    let crosswords: Vec<Crossword> = read_json_file(&input_dir.join("crosswords.json"))?;

    Ok(SourceContent {
        metadata,
        subjects,
        paths,
        lessons,
        daily_words,
        crosswords,
    })
}

fn read_json_file<T: DeserializeOwned>(path: &Path) -> Result<T> {
    let raw = fs::read_to_string(path)
        .with_context(|| format!("Failed to read JSON input '{}'", path.display()))?;
    serde_json::from_str(&raw)
        .with_context(|| format!("Failed to parse JSON input '{}'", path.display()))
}

pub fn build_static_cdn_output(opts: &BuildOptions<'_>) -> Result<BuildArtifacts> {
    let mut source = load_source_content(opts.input_dir)?;
    if let Some(version) = opts.bundle_version_override {
        source.metadata.bundle_version = version;
    }
    if let Some(ts) = opts.generated_at_override {
        source.metadata.generated_at = ts.to_string();
    }

    let assets_src_dir = opts.input_dir.join("assets");
    validate_source_content(&source, &assets_src_dir)?;

    let v1_dir = opts.output_dir.join("v1");
    let out_assets_dir = v1_dir.join("assets");
    let out_bundles_dir = v1_dir.join("bundles");
    if v1_dir.exists() {
        fs::remove_dir_all(&v1_dir)
            .with_context(|| format!("Failed to clean existing '{}'", v1_dir.display()))?;
    }
    fs::create_dir_all(&out_assets_dir)
        .with_context(|| format!("Failed to create '{}'", out_assets_dir.display()))?;
    fs::create_dir_all(&out_bundles_dir)
        .with_context(|| format!("Failed to create '{}'", out_bundles_dir.display()))?;

    let normalized_base = opts
        .base_url
        .map(str::trim)
        .filter(|s| !s.is_empty())
        .map(|s| s.trim_end_matches('/').to_string());

    let mut referenced_assets: Vec<String> = source
        .lessons
        .iter()
        .map(|l| l.image_asset.clone())
        .chain(source.paths.iter().map(|p| p.image_asset.clone()))
        .collect();
    referenced_assets.sort();
    referenced_assets.dedup();

    let mut asset_url_map: BTreeMap<String, String> = BTreeMap::new();
    for asset_name in &referenced_assets {
        let src_path = assets_src_dir.join(asset_name);
        let asset_bytes = fs::read(&src_path)
            .with_context(|| format!("Failed reading asset '{}'", src_path.display()))?;
        check_size_cap(asset_bytes.len() as u64, asset_name)?;

        let hash8 = &sha256_hex(&asset_bytes)[..8];
        let stem = asset_name
            .strip_suffix(".webp")
            .ok_or_else(|| anyhow!("Asset '{asset_name}' must end with .webp"))?;
        let hashed_filename = format!("{stem}.{hash8}.webp");
        let dst_path = out_assets_dir.join(&hashed_filename);
        fs::write(&dst_path, &asset_bytes)
            .with_context(|| format!("Failed writing hashed asset '{}'", dst_path.display()))?;

        let relative_url = format!("/v1/assets/{hashed_filename}");
        let rewritten_url = match &normalized_base {
            Some(base) => format!("{base}{relative_url}"),
            None => relative_url,
        };
        asset_url_map.insert(asset_name.clone(), rewritten_url);
    }

    let canonical_bundle = assemble_canonical_bundle(source, &asset_url_map)?;
    let canonical_json_bytes = to_canonical_sorted_json_vec(&canonical_bundle)?;
    check_size_cap(canonical_json_bytes.len() as u64, "canonical bundle.json")?;

    // Compress with zstd level 19 (matching KoColor's kc-optimizer without --ultra for zstd-jni compatibility)
    let compressed_zst_bytes =
        zstd::stream::encode_all(canonical_json_bytes.as_slice(), ZSTD_COMPRESSION_LEVEL)
            .context("zstd compression failed")?;
    check_size_cap(compressed_zst_bytes.len() as u64, "compressed .json.zst")?;

    // Cryptographic Signing & Integrity Convention (mirroring KoColor's packager.rs):
    // Both SHA-256 and Ed25519 cover the exact raw compressed `.zst` bytes served on the CDN,
    // allowing the Android client to verify SHA-256 and Ed25519 BEFORE decompressing zstd.
    let sha256 = sha256_hex(&compressed_zst_bytes);
    let hash12 = &sha256[..12];
    let bundle_filename = format!("learn-v1.{hash12}.json.zst");
    let bundle_path_url = format!("/v1/bundles/{bundle_filename}");
    let bundle_zst_path = out_bundles_dir.join(&bundle_filename);
    fs::write(&bundle_zst_path, &compressed_zst_bytes).with_context(|| {
        format!(
            "Failed to write compressed bundle '{}'",
            bundle_zst_path.display()
        )
    })?;

    let signature = sign_bytes_base64(opts.signing_key, &compressed_zst_bytes);

    let manifest = BundleManifest {
        schema_version: 1,
        bundle_version: canonical_bundle.bundle_version,
        key_id: opts.key_id.to_string(),
        bundle_path: bundle_path_url,
        sha256,
        signature,
        uncompressed_bytes: canonical_json_bytes.len() as u64,
        compressed_bytes: compressed_zst_bytes.len() as u64,
        generated_at: canonical_bundle.generated_at.clone(),
    };

    let manifest_value = serde_json::to_value(&manifest).context("Failed to serialize manifest")?;
    let mut manifest_pretty =
        serde_json::to_string_pretty(&manifest_value).context("Failed to format manifest.json")?;
    manifest_pretty.push('\n');
    check_size_cap(manifest_pretty.len() as u64, "manifest.json")?;

    let manifest_path = v1_dir.join("manifest.json");
    fs::write(&manifest_path, manifest_pretty.as_bytes())
        .with_context(|| format!("Failed writing '{}'", manifest_path.display()))?;

    let headers_path = opts.output_dir.join("_headers");
    fs::write(&headers_path, CLOUDFLARE_HEADERS_CONTENT.as_bytes())
        .with_context(|| format!("Failed writing '{}'", headers_path.display()))?;

    Ok(BuildArtifacts {
        manifest,
        manifest_path,
        bundle_zst_path,
        canonical_json_bytes,
        compressed_zst_bytes,
    })
}

fn assemble_canonical_bundle(
    mut source: SourceContent,
    asset_url_map: &BTreeMap<String, String>,
) -> Result<CanonicalBundle> {
    source.subjects.sort_by(|a, b| a.id.cmp(&b.id));

    let mut paths: Vec<CanonicalPath> = source
        .paths
        .into_iter()
        .map(|p| {
            let image_path = asset_url_map
                .get(&p.image_asset)
                .cloned()
                .ok_or_else(|| anyhow!("Missing hashed asset mapping for '{}'", p.image_asset))?;
            Ok(CanonicalPath {
                id: p.id,
                sort_order: p.sort_order,
                title: p.title,
                subtitle: p.subtitle,
                total_lessons: p.total_lessons,
                lesson_titles: p.lesson_titles,
                lesson_ids: p.lesson_ids,
                image_path,
                is_featured: p.is_featured,
            })
        })
        .collect::<Result<Vec<_>>>()?;
    paths.sort_by(|a, b| a.id.cmp(&b.id));

    let mut lessons: Vec<CanonicalLesson> = source
        .lessons
        .into_iter()
        .map(|mut l| {
            l.points.sort_by_key(|pt| pt.number);
            let image_path = asset_url_map
                .get(&l.image_asset)
                .cloned()
                .ok_or_else(|| anyhow!("Missing hashed asset mapping for '{}'", l.image_asset))?;
            Ok(CanonicalLesson {
                id: l.id,
                sort_order: l.sort_order,
                subject_id: l.subject_id,
                category_label: l.category_label,
                title: l.title,
                hook: l.hook,
                read_minutes: l.read_minutes,
                image_path,
                image_content_description: l.image_content_description,
                points: l.points,
                knowledge_check: l.knowledge_check,
                zen_connection_title: l.zen_connection_title,
                zen_soundscape_id: l.zen_soundscape_id,
            })
        })
        .collect::<Result<Vec<_>>>()?;
    lessons.sort_by(|a, b| a.id.cmp(&b.id));

    source
        .daily_words
        .sort_by(|a, b| (&a.publish_date, &a.id).cmp(&(&b.publish_date, &b.id)));

    for cw in &mut source.crosswords {
        cw.clues.across.sort_by_key(|c| c.number);
        cw.clues.down.sort_by_key(|c| c.number);
    }
    source
        .crosswords
        .sort_by(|a, b| (&a.publish_date, &a.id).cmp(&(&b.publish_date, &b.id)));

    let mut all_interests = source.metadata.all_interests;
    all_interests.sort();
    all_interests.dedup();

    Ok(CanonicalBundle {
        schema_version: 1,
        bundle_version: source.metadata.bundle_version,
        generated_at: source.metadata.generated_at,
        daily_discovery_lesson_id: source.metadata.daily_discovery_lesson_id,
        all_interests,
        subjects: source.subjects,
        paths,
        lessons,
        daily_words: source.daily_words,
        crosswords: source.crosswords,
    })
}

pub fn to_canonical_sorted_json_vec<T: serde::Serialize>(value: &T) -> Result<Vec<u8>> {
    let json_val = serde_json::to_value(value).context("Failed converting to serde_json::Value")?;
    serde_json::to_vec(&json_val).context("Failed serializing canonical JSON bytes")
}

fn check_size_cap(size_bytes: u64, label: &str) -> Result<()> {
    if size_bytes > MAX_CLOUDFLARE_ASSET_BYTES {
        bail!(
            "Artifact '{label}' ({size_bytes} bytes) exceeds 20 MiB Cloudflare Pages safety cap"
        );
    }
    Ok(())
}

pub fn verify_static_cdn_output(
    public_dir: &Path,
    verifying_key: &VerifyingKey,
    expected_key_id: Option<&str>,
) -> Result<(BundleManifest, CanonicalBundle)> {
    let manifest_path = public_dir.join("v1").join("manifest.json");
    let manifest_raw = fs::read_to_string(&manifest_path)
        .with_context(|| format!("Failed reading '{}'", manifest_path.display()))?;
    let manifest: BundleManifest =
        serde_json::from_str(&manifest_raw).context("Failed parsing v1/manifest.json")?;

    if manifest.schema_version != 1 {
        bail!(
            "Unsupported manifest schemaVersion {} (expected 1)",
            manifest.schema_version
        );
    }
    if let Some(expected_id) = expected_key_id {
        if manifest.key_id != expected_id {
            bail!(
                "Key ID mismatch: manifest has '{}', expected '{}'",
                manifest.key_id,
                expected_id
            );
        }
    }
    check_size_cap(manifest.compressed_bytes, "manifest.compressedBytes")?;
    check_size_cap(manifest.uncompressed_bytes, "manifest.uncompressedBytes")?;

    let rel_bundle = manifest.bundle_path.trim_start_matches('/');
    if rel_bundle.contains("..") {
        bail!("Invalid bundlePath '{}' in manifest.json", manifest.bundle_path);
    }
    let bundle_file_path = public_dir.join(rel_bundle);
    let compressed_bytes = fs::read(&bundle_file_path).with_context(|| {
        format!(
            "Failed reading compressed bundle '{}'",
            bundle_file_path.display()
        )
    })?;

    if compressed_bytes.len() as u64 != manifest.compressed_bytes {
        bail!(
            "Compressed byte size mismatch: file has {} bytes, manifest declares {}",
            compressed_bytes.len(),
            manifest.compressed_bytes
        );
    }

    // 1. Verify SHA-256 BEFORE Ed25519 & decompression
    let actual_sha256 = sha256_hex(&compressed_bytes);
    if !actual_sha256.eq_ignore_ascii_case(&manifest.sha256) {
        bail!(
            "SHA-256 integrity mismatch: computed {}, manifest expected {}",
            actual_sha256,
            manifest.sha256
        );
    }

    // 2. Verify Ed25519 signature over compressed .zst bytes BEFORE decompression
    verify_bytes_base64(verifying_key, &compressed_bytes, &manifest.signature)?;

    // 3. Bounded zstd decompression (guarded against decompression bombs)
    let mut decoder = zstd::stream::read::Decoder::new(compressed_bytes.as_slice())
        .context("Failed initializing zstd decoder")?;
    let mut decompressed = Vec::new();
    let max_read = MAX_CLOUDFLARE_ASSET_BYTES + 1;
    decoder
        .by_ref()
        .take(max_read)
        .read_to_end(&mut decompressed)
        .context("zstd decompression failed")?;
    if decompressed.len() as u64 > MAX_CLOUDFLARE_ASSET_BYTES {
        bail!("Decompressed bundle exceeds 20 MiB safety cap");
    }
    if decompressed.len() as u64 != manifest.uncompressed_bytes {
        bail!(
            "Uncompressed byte size mismatch: decoded {} bytes, manifest declares {}",
            decompressed.len(),
            manifest.uncompressed_bytes
        );
    }

    // 4. Canonical JSON round-trip parsing + asset presence verification
    let bundle: CanonicalBundle =
        serde_json::from_slice(&decompressed).context("Failed parsing decompressed bundle JSON")?;
    if bundle.schema_version != 1 {
        bail!("Unsupported bundle schemaVersion {}", bundle.schema_version);
    }
    if bundle.bundle_version != manifest.bundle_version {
        bail!(
            "Bundle version mismatch: bundle has {}, manifest has {}",
            bundle.bundle_version,
            manifest.bundle_version
        );
    }

    for lesson in &bundle.lessons {
        if let Some(rel_asset) = lesson.image_path.strip_prefix('/') {
            let asset_file = public_dir.join(rel_asset);
            if !asset_file.is_file() {
                bail!(
                    "Verified bundle lesson '{}' references missing output asset '{}'",
                    lesson.id,
                    asset_file.display()
                );
            }
        }
    }

    Ok((manifest, bundle))
}
