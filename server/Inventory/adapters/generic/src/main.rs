/**
 * Generic Brand Integration Adapter Template (Rust)
 * 
 * Instructions:
 * 1. Implement logic to pull from the target brand's API or website.
 * 2. Implement the transformation logic to map their data to KoColor's schema.
 * 3. Run the script: `cargo run`
 */
use serde::{Deserialize, Serialize};
use std::fs;

const BRAND_NAME: &str = "Generic Brand";
const OUTPUT_FILE: &str = "generic_staging.json";

#[derive(Debug, Deserialize)]
struct VendorItem {
    vendor_id: String,
    title: String,
    hex_value: String,
    // category_tag: String,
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
}

#[tokio::main]
async fn main() -> Result<(), Box<dyn std::error::Error>> {
    println!("[1/3] Fetching data for {}...", BRAND_NAME);
    
    // TODO: Replace with actual fetch (e.g., reqwest::get)
    let raw_data = vec![
        VendorItem {
            vendor_id: "prod-123".to_string(),
            title: "Sample Lipstick".to_string(),
            hex_value: "#FF0000".to_string(),
        }
    ];

    println!("[2/3] Transforming {} items to Canonical Schema...", raw_data.len());
    let mut canonical_data = Vec::new();
    
    for item in raw_data {
        // TODO: Map vendor categories to KoColor Macro/Micro categories
        let macro_cat = "LIPS";
        let micro_cat = "LIPSTICK";

        canonical_data.push(CanonicalItem {
            internal_id: item.vendor_id,
            name: item.title,
            brand: BRAND_NAME.to_string(),
            color_hex: item.hex_value,
            macro_category: macro_cat.to_string(),
            micro_category: micro_cat.to_string(),
        });
    }

    let json_str = serde_json::to_string_pretty(&canonical_data)?;
    fs::write(OUTPUT_FILE, json_str)?;

    println!("[3/3] Success! Wrote {} items to {}", canonical_data.len(), OUTPUT_FILE);
    println!("\nNext Step: Run the Rust Normalizer on {} to generate the signed .pack file.", OUTPUT_FILE);
    Ok(())
}
