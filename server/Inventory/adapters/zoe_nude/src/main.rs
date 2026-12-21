use serde::{Deserialize, Serialize};
use std::fs;

const BRAND_NAME: &str = "Zoe Nude Cosmetics";
const INPUT_FILE: &str = "raw_api_response.json";
const OUTPUT_FILE: &str = "zoe_nude_staging.json";

#[derive(Debug, Deserialize)]
struct ZoeNudeItem {
    product_id: String,
    display_name: String,
    hex_code: String,
    primary_category: String,
    secondary_category: String,
    price_usd: f64,
    description: String,
    usage_instructions: String,
    image_url: Option<String>,
}

#[derive(Debug, Serialize)]
struct CanonicalItem {
    #[serde(rename = "internalId")]
    internal_id: String,
    name: String,
    brand: String,
    #[serde(rename = "colorHex")]
    color_hex: String,
    #[serde(rename = "macroCategory")]
    macro_category: String,
    #[serde(rename = "microCategory")]
    micro_category: String,
    #[serde(rename = "imageUrl")]
    image_url: Option<String>,
    description: String,
    #[serde(rename = "usageInstructions")]
    usage_instructions: String,
    #[serde(rename = "priceUsd")]
    price_usd: f64,
}

#[tokio::main]
async fn main() -> Result<(), Box<dyn std::error::Error>> {
    println!("[1/3] Fetching structured catalog from Zoe Nude API (Local JSON Mock)...");
    
    let raw_json = fs::read_to_string(INPUT_FILE)?;
    let raw_data: Vec<ZoeNudeItem> = serde_json::from_str(&raw_json)?;

    println!("[2/3] Transforming {} items to Canonical Schema...", raw_data.len());
    let mut canonical_data = Vec::new();
    
    for item in raw_data {
        canonical_data.push(CanonicalItem {
            internal_id: item.product_id,
            name: item.display_name,
            brand: BRAND_NAME.to_string(),
            color_hex: item.hex_code,
            macro_category: item.primary_category,
            micro_category: item.secondary_category,
            image_url: item.image_url,
            description: item.description,
            usage_instructions: item.usage_instructions,
            price_usd: item.price_usd,
        });
    }

    let json_str = serde_json::to_string_pretty(&canonical_data)?;
    fs::write(OUTPUT_FILE, json_str)?;

    println!("[3/3] Success! Wrote {} items to {}", canonical_data.len(), OUTPUT_FILE);
    Ok(())
}
