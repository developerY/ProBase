/**
 * Zoe Nude Cosmetics Adapter (Rust)
 * 
 * Uses a mock structured API fetch. Since Zoe Nude is an internal brand,
 * their API natively provides HEX codes and structured categories,
 * eliminating the need for an LLM parsing step.
 */
use serde::{Deserialize, Serialize};
use std::fs;

const BRAND_NAME: &str = "Zoe Nude";
const OUTPUT_FILE: &str = "zoe_nude_staging.json";

#[derive(Debug, Deserialize)]
struct ZoeNudeItem {
    id: String,
    product_name: String,
    hex_color: String,
    product_type: String,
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
}

#[tokio::main]
async fn main() -> Result<(), Box<dyn std::error::Error>> {
    println!("[1/3] Fetching structured catalog from Zoe Nude API...");
    
    // Mocking an API response from a GraphQL or REST endpoint
    let raw_data = vec![
        ZoeNudeItem {
            id: "zn-lip-001".to_string(),
            product_name: "Midnight Crimson Velvet".to_string(),
            hex_color: "#7B001C".to_string(),
            product_type: "liquid_lipstick".to_string(),
            image_url: Some("https://cdn.zoenude.com/products/zn-lip-001.jpg".to_string()),
        },
        ZoeNudeItem {
            id: "zn-eye-042".to_string(),
            product_name: "Starlight Liquid Glow".to_string(),
            hex_color: "#F5E6D3".to_string(),
            product_type: "eyeshadow_liquid".to_string(),
            image_url: Some("https://cdn.zoenude.com/products/zn-eye-042.jpg".to_string()),
        }
    ];

    println!("[2/3] Transforming {} items to Canonical Schema...", raw_data.len());
    let mut canonical_data = Vec::new();
    
    for item in raw_data {
        let (macro_cat, micro_cat) = match item.product_type.as_str() {
            "liquid_lipstick" | "lipstick" => ("LIPS", "LIPSTICK"),
            "eyeshadow_liquid" | "eyeshadow_powder" => ("EYES", "EYESHADOW"),
            "foundation" => ("COMPLEXION", "FOUNDATION"),
            _ => ("DIMENSION", "BLUSH"),
        };

        canonical_data.push(CanonicalItem {
            internal_id: item.id,
            name: item.product_name,
            brand: BRAND_NAME.to_string(),
            color_hex: item.hex_color,
            macro_category: macro_cat.to_string(),
            micro_category: micro_cat.to_string(),
            image_url: item.image_url,
        });
    }

    let json_str = serde_json::to_string_pretty(&canonical_data)?;
    fs::write(OUTPUT_FILE, json_str)?;

    println!("[3/3] Success! Wrote {} items to {}", canonical_data.len(), OUTPUT_FILE);
    Ok(())
}
