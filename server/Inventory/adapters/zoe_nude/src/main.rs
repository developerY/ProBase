use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use std::fs;
use std::path::Path;

const BRAND_NAME: &str = "Zoe Nude Cosmetics";
const INPUT_FILE: &str = "raw_api_response.json";
const OUTPUT_FILE: &str = "zoe_nude_staging.json";
const PACKAGE_INPUT_ROOT: &str = "../../package/input/ZoeNude";
const PACKAGE_CONFIGS_ROOT: &str = "../../package/input/package_configs/zoenude";

#[derive(Debug, Deserialize, Clone)]
struct ZoeNudeItem {
    product_id: String,
    display_name: String,
    shade_name: String,
    hex_code: String,
    primary_category: String,
    secondary_category: String,
    micro_folder: String,
    price_usd: f32,
    volume: String,
    formulation: String,
    chemistry_base: String,
    finish: String,
    coverage: String,
    temperature: String,
    pao_months: u32,
    hero_ingredient: String,
    ingredients: Vec<String>,
    #[serde(default)]
    allergens: Vec<String>,
    contains_fragrance: bool,
    description: String,
    usage_instructions: String,
    expert_tip: String,
    formulation_insight: String,
    sustainability_note: String,
    vault_id: String,
    image_url: Option<String>,
}

#[derive(Debug, Serialize)]
struct CanonicalItem {
    #[serde(rename = "internalId")]
    internal_id: String,
    name: String,
    brand: String,
    #[serde(rename = "shadeName")]
    shade_name: String,
    #[serde(rename = "colorHex")]
    color_hex: String,
    #[serde(rename = "macroCategory")]
    macro_category: String,
    #[serde(rename = "microCategory")]
    micro_category: String,
    formulation: String,
    #[serde(rename = "chemistryBase")]
    chemistry_base: String,
    finish: String,
    coverage: String,
    temperature: String,
    volume: String,
    #[serde(rename = "paoMonths")]
    pao_months: u32,
    #[serde(rename = "heroIngredient")]
    hero_ingredient: String,
    ingredients: Vec<String>,
    #[serde(rename = "imageUrl")]
    image_url: Option<String>,
    description: String,
    #[serde(rename = "usageInstructions")]
    usage_instructions: String,
    #[serde(rename = "priceUsd")]
    price_usd: f32,
}

#[derive(Debug, Serialize)]
struct KpssAuthoringFile {
    schema_version: u8,
    id: String,
    name: String,
    brand: String,
    macro_category: String,
    micro_category: String,
    shade_name: String,
    color_hex: String,
    raw_image_input: String,
    notes: String,
    hero_ingredient: String,
    price: f32,
    volume: String,
    eco_score: String,
    ingredients: Vec<String>,
    #[serde(rename = "Contains_Fragrance")]
    contains_fragrance: bool,
    recycling_instructions: String,
    fda_data_verified: bool,
    formulation: String,
    chemistry_base: String,
    finish: String,
    coverage: String,
    temperature: String,
    pao_months: u32,
    instructions: String,
    allergens: Vec<String>,
    is_vegan: bool,
    is_cruelty_free: bool,
}

#[derive(Debug, Serialize)]
struct DynamicAttribute {
    label: String,
    body: String,
}

#[derive(Debug, Serialize)]
struct EditorialNotesFile {
    product_id: String,
    card_title: String,
    description: String,
    dynamic_attributes: Vec<DynamicAttribute>,
    summary: String,
    technical_overview: String,
}

struct VaultSpec {
    id: &'static str,
    file_stem: &'static str,
    name: &'static str,
    description: &'static str,
    hero_product_id: &'static str,
}

const VAULT_SPECS: &[VaultSpec] = &[
    VaultSpec {
        id: "zoenude-prep-vault",
        file_stem: "zoenude-prep-vault",
        name: "Zoe Nude Skin-First Prep",
        description: "Fermented bamboo sap cleansers, barrier ceramides, and invisible mineral SPF.",
        hero_product_id: "zn-prep-003",
    },
    VaultSpec {
        id: "zoenude-complexion-vault",
        file_stem: "zoenude-complexion-vault",
        name: "Bare Canvas Complexion",
        description: "Breathable serum foundations, caffeine concealers, and micronized bamboo silk powder.",
        hero_product_id: "zn-cmp-104",
    },
    VaultSpec {
        id: "zoenude-dimension-vault",
        file_stem: "zoenude-dimension-vault",
        name: "Petal & Starlight Dimension",
        description: "Dewy cream blushes, glass-skin liquid luminescence, and architectural bamboo sculpt sticks.",
        hero_product_id: "zn-chk-021",
    },
    VaultSpec {
        id: "zoenude-eyes-vault",
        file_stem: "zoenude-eyes-vault",
        name: "Architectural Eyes & Brows",
        description: "Waterproof brow pomades, bamboo peptide brow gels, cream shadows, and clean tubing mascara.",
        hero_product_id: "zn-eye-011",
    },
    VaultSpec {
        id: "zoenude-lips-vault",
        file_stem: "zoenude-lips-vault",
        name: "Velvet & Botanical Lips",
        description: "Squalane velvet liquid crimson, zero-plastic bamboo twist lipsticks, and botanical oil stains.",
        hero_product_id: "zn-lip-001",
    },
    VaultSpec {
        id: "zoenude-rituals-vault",
        file_stem: "zoenude-rituals-vault",
        name: "Bamboo Nails, Body & Tools",
        description: "Breathable bamboo-silica nail lacquers, Hinoki parfum, hand balm, and Moso bamboo tools.",
        hero_product_id: "zn-frg-001",
    },
];

#[tokio::main]
async fn main() -> Result<(), Box<dyn std::error::Error>> {
    println!("[1/4] Fetching structured catalog from Zoe Nude API (Local JSON Feed)...");

    let raw_json = fs::read_to_string(INPUT_FILE)?;
    let raw_data: Vec<ZoeNudeItem> = serde_json::from_str(&raw_json)?;

    println!("[2/4] Transforming {} items to Canonical Schema...", raw_data.len());
    let mut canonical_data = Vec::new();
    let mut vault_buckets: BTreeMap<String, Vec<String>> = BTreeMap::new();
    let mut all_ids: Vec<String> = Vec::new();

    let package_input_root = Path::new(PACKAGE_INPUT_ROOT);
    let package_configs_root = Path::new(PACKAGE_CONFIGS_ROOT);
    fs::create_dir_all(package_input_root)?;
    fs::create_dir_all(package_configs_root)?;

    println!("[3/4] Emitting KPSS v1 authoring JSON + Editorial .notes.json triads...");
    for item in &raw_data {
        all_ids.push(item.product_id.clone());
        vault_buckets
            .entry(item.vault_id.clone())
            .or_default()
            .push(item.product_id.clone());

        canonical_data.push(CanonicalItem {
            internal_id: item.product_id.clone(),
            name: item.display_name.clone(),
            brand: BRAND_NAME.to_string(),
            shade_name: item.shade_name.clone(),
            color_hex: item.hex_code.clone(),
            macro_category: item.primary_category.clone(),
            micro_category: item.secondary_category.clone(),
            formulation: item.formulation.clone(),
            chemistry_base: item.chemistry_base.clone(),
            finish: item.finish.clone(),
            coverage: item.coverage.clone(),
            temperature: item.temperature.clone(),
            volume: item.volume.clone(),
            pao_months: item.pao_months,
            hero_ingredient: item.hero_ingredient.clone(),
            ingredients: item.ingredients.clone(),
            image_url: item.image_url.clone(),
            description: item.description.clone(),
            usage_instructions: item.usage_instructions.clone(),
            price_usd: item.price_usd,
        });

        let target_dir = package_input_root
            .join(&item.primary_category)
            .join(&item.micro_folder);
        fs::create_dir_all(&target_dir)?;

        let kpss = KpssAuthoringFile {
            schema_version: 1,
            id: item.product_id.clone(),
            name: item.display_name.clone(),
            brand: BRAND_NAME.to_string(),
            macro_category: item.primary_category.clone(),
            micro_category: item.secondary_category.clone(),
            shade_name: item.shade_name.clone(),
            color_hex: item.hex_code.clone(),
            raw_image_input: format!("./{}.png", item.product_id),
            notes: item.description.clone(),
            hero_ingredient: item.hero_ingredient.clone(),
            price: item.price_usd,
            volume: item.volume.clone(),
            eco_score: "A".to_string(),
            ingredients: item.ingredients.clone(),
            contains_fragrance: item.contains_fragrance,
            recycling_instructions: item.sustainability_note.clone(),
            fda_data_verified: true,
            formulation: item.formulation.clone(),
            chemistry_base: item.chemistry_base.clone(),
            finish: item.finish.clone(),
            coverage: item.coverage.clone(),
            temperature: item.temperature.clone(),
            pao_months: item.pao_months,
            instructions: item.usage_instructions.clone(),
            allergens: item.allergens.clone(),
            is_vegan: true,
            is_cruelty_free: true,
        };

        let kpss_path = target_dir.join(format!("{}.json", item.product_id));
        fs::write(&kpss_path, serde_json::to_string_pretty(&kpss)?)?;

        let notes = EditorialNotesFile {
            product_id: item.product_id.clone(),
            card_title: format!("Zoe Nude Atelier: {}", item.display_name),
            description: format!(
                "{} Shade DNA: {} (`{}`).",
                item.description, item.shade_name, item.hex_code
            ),
            dynamic_attributes: vec![
                DynamicAttribute {
                    label: "Ritual Application".to_string(),
                    body: item.usage_instructions.clone(),
                },
                DynamicAttribute {
                    label: "Artist Tip".to_string(),
                    body: item.expert_tip.clone(),
                },
                DynamicAttribute {
                    label: "Skin-First Chemistry".to_string(),
                    body: item.formulation_insight.clone(),
                },
                DynamicAttribute {
                    label: "Bamboo Bio-Packaging".to_string(),
                    body: item.sustainability_note.clone(),
                },
            ],
            summary: item.description.clone(),
            technical_overview: format!(
                "Offered at ${:.2} for {}, this {} {} ({} finish, {} coverage) is powered by {} alongside {}. Housed in Zoe Nude's signature zero-plastic Moso bamboo bio-resin vessel.",
                item.price_usd,
                item.volume,
                BRAND_NAME,
                item.secondary_category,
                item.finish.to_lowercase(),
                item.coverage.to_lowercase(),
                item.hero_ingredient,
                item.ingredients.join(", ")
            ),
        };

        let notes_path = target_dir.join(format!("{}.notes.json", item.product_id));
        fs::write(&notes_path, serde_json::to_string_pretty(&notes)?)?;
    }

    let json_str = serde_json::to_string_pretty(&canonical_data)?;
    fs::write(OUTPUT_FILE, json_str)?;

    println!("[4/4] Writing Zoe Nude TOML package manifests...");
    for spec in VAULT_SPECS {
        if let Some(ids) = vault_buckets.get(spec.id) {
            let toml_body = format_toml_manifest(
                spec.id,
                spec.name,
                spec.description,
                BRAND_NAME,
                "CORE",
                spec.hero_product_id,
                ids,
            );
            let toml_path = package_configs_root.join(format!("{}.toml", spec.file_stem));
            fs::write(toml_path, toml_body)?;
        }
    }

    // Complete Zoe Nude Cosmetics Collection Hero Pack
    let complete_toml = format_toml_manifest(
        "com.zoenude.pack.cosmetics.complete",
        "Zoe Nude Complete Collection",
        "Clean, skin-first botanical pigment in zero-plastic Moso bamboo bio-resin vessels.",
        BRAND_NAME,
        "CORE",
        "zn-cmp-104",
        &all_ids,
    );
    fs::write(
        package_configs_root.join("zoenude-complete-cosmetics.toml"),
        complete_toml,
    )?;

    println!(
        "Success! Wrote {} canonical items to {} and emitted KPSS v1 files + 7 TOML manifests.",
        canonical_data.len(),
        OUTPUT_FILE
    );
    Ok(())
}

fn format_toml_manifest(
    id: &str,
    name: &str,
    description: &str,
    publisher: &str,
    pack_type: &str,
    hero_product_id: &str,
    includes: &[String],
) -> String {
    let quoted_ids: Vec<String> = includes
        .iter()
        .map(|item_id| format!("    \"{}\"", item_id))
        .collect();
    format!(
        "[package_metadata]\nid = \"{}\"\nname = \"{}\"\ndescription = \"{}\"\npublisher = \"{}\"\npack_type = \"{}\"\nhero_product_id = \"{}\"\n\n[assortment]\nincludes = [\n{}\n]\n",
        id,
        name,
        description,
        publisher,
        pack_type,
        hero_product_id,
        quoted_ids.join(",\n")
    )
}
