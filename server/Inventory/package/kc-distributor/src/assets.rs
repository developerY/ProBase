use anyhow::{bail, Context, Result};
use image::imageops::FilterType;
use std::collections::HashSet;
use std::env;
use std::fs;
use std::path::Path;
use walkdir::WalkDir;

/// Parses `[assortment] includes = [...]` from all `.toml` manifests under
/// `input/package_configs/<target_catalog>` so `kc-distributor` stages ONLY
/// the `.notes.json`, `.json`, and `.webp` files belonging to `CATALOG_TARGET`.
fn collect_target_product_ids(input_dir: &Path, target_catalog: &str) -> Result<HashSet<String>> {
    let config_dir = input_dir.join("package_configs").join(target_catalog);
    if !config_dir.exists() {
        bail!("Target config directory '{}' does not exist", config_dir.display());
    }

    let mut target_ids = HashSet::new();
    let mut toml_count = 0usize;

    for entry in fs::read_dir(&config_dir)
        .with_context(|| format!("Failed to read {}", config_dir.display()))?
        .flatten()
    {
        let path = entry.path();
        if !path.is_file() || path.extension().and_then(|s| s.to_str()) != Some("toml") {
            continue;
        }
        toml_count += 1;
        let content = fs::read_to_string(&path)
            .with_context(|| format!("Failed to read {}", path.display()))?;

        let mut in_assortment = false;
        let mut in_includes = false;

        for raw_line in content.lines() {
            let line = raw_line.split('#').next().unwrap_or("").trim();
            if line.is_empty() {
                continue;
            }
            if line.starts_with('[') && line.ends_with(']') && !in_includes {
                in_assortment = line == "[assortment]";
                continue;
            }
            if !in_assortment {
                continue;
            }

            let scan_slice = if !in_includes {
                if let Some(idx) = line.find("includes") {
                    let after_key = &line[idx + "includes".len()..];
                    if let Some(bracket_idx) = after_key.find('[') {
                        in_includes = true;
                        &after_key[bracket_idx + 1..]
                    } else {
                        continue;
                    }
                } else {
                    continue;
                }
            } else {
                line
            };

            let end_slice = if let Some(close_idx) = scan_slice.find(']') {
                in_includes = false;
                &scan_slice[..close_idx]
            } else {
                scan_slice
            };

            // Extract double-quoted product IDs on this line
            let mut rest = end_slice;
            while let Some(start_q) = rest.find('"') {
                let after_start = &rest[start_q + 1..];
                if let Some(end_q) = after_start.find('"') {
                    let id = after_start[..end_q].trim();
                    if !id.is_empty() {
                        target_ids.insert(id.to_string());
                    }
                    rest = &after_start[end_q + 1..];
                } else {
                    break;
                }
            }
        }
    }

    if toml_count == 0 {
        bail!("No .toml manifests found in {}", config_dir.display());
    }

    println!(
        "🎯 Distributor scoped to '{}' ({} manifests -> {} unique SKUs).",
        target_catalog,
        toml_count,
        target_ids.len()
    );
    Ok(target_ids)
}

pub fn process_and_flatten_assets(input_dir: &Path, inventory_dir: &Path) -> Result<()> {
    println!("🧹 Preparing distribution directories...");

    let target_catalog = env::var("CATALOG_TARGET").unwrap_or_else(|_| {
        eprintln!("⚠️ CATALOG_TARGET not set; defaulting to 'fashion'");
        "fashion".to_string()
    });
    let target_ids = collect_target_product_ids(input_dir, &target_catalog)?;

    // The "Source of Truth" for the ZIP & Cloudflare Pages bundle
    let deployment_dir = inventory_dir.join("dist");

    let hero_dir = deployment_dir.join("assets/hero");
    let thumb_dir = deployment_dir.join("assets/thumb");
    let notes_dir = deployment_dir.join("notes");
    let json_dir = deployment_dir.join("json");

    fs::create_dir_all(&hero_dir)?;
    fs::create_dir_all(&thumb_dir)?;
    fs::create_dir_all(&notes_dir)?;
    fs::create_dir_all(&json_dir)?;

    println!("🔍 Scanning input for target '{}' images, notes, and JSON...", target_catalog);

    for entry in WalkDir::new(input_dir).into_iter().filter_map(|e| e.ok()) {
        let path = entry.path();
        if !path.is_file() {
            continue;
        }

        let file_name = match path.file_name().and_then(|s| s.to_str()) {
            Some(name) => name,
            None => continue,
        };

        // Route: Notes JSON (<product_id>.notes.json)
        if let Some(product_id) = file_name.strip_suffix(".notes.json") {
            if !target_ids.contains(product_id) {
                continue;
            }
            let target = notes_dir.join(file_name);
            fs::copy(path, target)?;
            println!("  📝 Flattened Note: {}", file_name);
        }
        // Route: Core Product JSON (<product_id>.json, ignoring .meta.json)
        else if let Some(product_id) = file_name.strip_suffix(".json") {
            if file_name.ends_with(".meta.json") || !target_ids.contains(product_id) {
                continue;
            }
            let target = json_dir.join(file_name);
            fs::copy(path, target)?;
            println!("  📄 Flattened JSON: {}", file_name);
        }
        // Route: Images (<product_id>.png or <product_id>.jpg)
        else if file_name.ends_with(".png") || file_name.ends_with(".jpg") {
            let stem = match path.file_stem().and_then(|s| s.to_str()) {
                Some(s) => s,
                None => continue,
            };
            if !target_ids.contains(stem) {
                continue;
            }

            let hero_path = hero_dir.join(format!("{}.webp", stem));
            let thumb_path = thumb_dir.join(format!("{}_thumb.webp", stem));

            // Skip duplicate WebP transcoding if kc-optimizer already produced both streams
            if hero_path.exists() && thumb_path.exists() {
                continue;
            }

            println!("  🖼️ Transcoding Image: {}", file_name);
            let img = image::open(path)?;

            let hero_img = img.resize_to_fill(1024, 1024, FilterType::Lanczos3);
            hero_img.save(&hero_path)?;

            let thumb_img = img.resize_to_fill(256, 256, FilterType::Triangle);
            thumb_img.save(&thumb_path)?;
        }
    }

    Ok(())
}
