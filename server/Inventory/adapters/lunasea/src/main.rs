/**
 * LunaSea Cosmetics Adapter (Rust)
 * 
 * Demonstrates integrating a brand using a structured Shopify GraphQL API.
 * Maps Shopify tags and variant metadata into the KoColor Canonical Schema.
 */
use serde::{Deserialize, Serialize};
use std::fs;

const BRAND_NAME: &str = "LunaSea Cosmetics";
const OUTPUT_FILE: &str = "lunasea_staging.json";

#[derive(Debug, Deserialize)]
struct ShopifyNode {
    id: String,
    title: String,
    tags: Vec<String>,
    variants: ShopifyVariants,
}

#[derive(Debug, Deserialize)]
struct ShopifyVariants {
    edges: Vec<ShopifyVariantEdge>,
}

#[derive(Debug, Deserialize)]
struct ShopifyVariantEdge {
    node: ShopifyVariantNode,
}

#[derive(Debug, Deserialize)]
struct ShopifyVariantNode {
    price: String,
    sku: String,
    // Assuming color hex is stored in a metafield or extracted from title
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
    println!("[1/3] Fetching Shopify GraphQL data from LunaSea...");
    
    // Mocking a Shopify GraphQL response
    let raw_data = vec![
        ShopifyNode {
            id: "gid://shopify/Product/1001".to_string(),
            title: "Bioluminescent Dew Drop".to_string(),
            tags: vec!["highlighter".to_string(), "face".to_string()],
            variants: ShopifyVariants {
                edges: vec![ShopifyVariantEdge {
                    node: ShopifyVariantNode {
                        price: "38.00".to_string(),
                        sku: "ls-glow-01".to_string(),
                    }
                }]
            }
        },
        ShopifyNode {
            id: "gid://shopify/Product/1002".to_string(),
            title: "Abyssal Ink Liner".to_string(),
            tags: vec!["eyeliner".to_string(), "eyes".to_string()],
            variants: ShopifyVariants {
                edges: vec![ShopifyVariantEdge {
                    node: ShopifyVariantNode {
                        price: "24.00".to_string(),
                        sku: "ls-eye-02".to_string(),
                    }
                }]
            }
        }
    ];

    println!("[2/3] Transforming {} items to Canonical Schema...", raw_data.len());
    let mut canonical_data = Vec::new();
    
    for item in raw_data {
        let (macro_cat, micro_cat) = if item.tags.contains(&"highlighter".to_string()) {
            ("DIMENSION", "HIGHLIGHTER")
        } else if item.tags.contains(&"eyeliner".to_string()) {
            ("EYES", "EYELINER")
        } else {
            ("PREP", "PRIMER")
        };

        let sku = item.variants.edges.first().map(|e| e.node.sku.clone()).unwrap_or_default();
        
        // Mocking hex extraction from SKU or metafields
        let hex = if sku == "ls-glow-01" { "#E0F7FA" } else { "#0A192F" };

        canonical_data.push(CanonicalItem {
            internal_id: sku,
            name: item.title,
            brand: BRAND_NAME.to_string(),
            color_hex: hex.to_string(),
            macro_category: macro_cat.to_string(),
            micro_category: micro_cat.to_string(),
        });
    }

    let json_str = serde_json::to_string_pretty(&canonical_data)?;
    fs::write(OUTPUT_FILE, json_str)?;

    println!("[3/3] Success! Wrote {} items to {}", canonical_data.len(), OUTPUT_FILE);
    Ok(())
}
