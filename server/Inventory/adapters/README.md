# KoColor Brand Adapters (Rust)

This directory contains the integration scripts ("Adapters") for importing external cosmetic and fashion catalogs into the KoColor ecosystem. 

Since the primary backend operates on Rust (the Normalization Compiler, Ed25519 signing, and zstd compression), all ingestion adapters have been aligned to use **Rust/Cargo**.

Each script is responsible for **Phase 1: Ingestion**. They fetch raw data from a vendor (via API, scraping, or LLM text parsing), map the data to the `Canonical KoColor Schema`, and output a `*_staging.json` file. 

That staging file is then consumed by the Rust Normalization Compiler (Phase 2).

## Available Adapters

### 1. Zoe Nude Cosmetics (`/zoe_nude`)
*   **Type:** Structured API / Deterministic
*   **Usage:** Zoe Nude provides a structured 38-item JSON feed (`raw_api_response.json`). Running `cargo run` maps every SKU to KoColor's canonical `MacroCategory`, `MicroCategory`, and Level-3 cosmetic facets (`Formulation`, `ChemistryBase`, `Finish`, `Coverage`, `Temperature`), outputs `zoe_nude_staging.json`, emits all KPSS v1 authoring triads (`.json` + `.notes.json`) into `../../package/input/ZoeNude/`, and writes 7 collection TOML manifests (`zoenude-*.toml`) into `../../package/input/package_configs/`. No AI required.

### 2. MAC Cosmetics (`/mac`)
*   **Type:** Unstructured Text / AI-Parsed
*   **Usage:** Parses MAC's plain-text AI endpoint (`/llms-full.txt`). Since the data lacks strict JSON framing and HEX codes, this adapter uses a server-side Gemini prompt (via `tokio`) to extract shade names, infer HEX codes, and output the canonical schema.

### 3. LunaSea Cosmetics (`/lunasea`)
*   **Type:** Shopify GraphQL / Deterministic
*   **Usage:** Queries the Shopify GraphQL Admin API to extract product tags and variant metadata. It maps custom tags to KoColor's taxonomy and extracts precise HEX codes from variant metafields, ensuring a clean sync without AI reliance.

### 4. Generic Template (`/generic`)
*   **Type:** Boilerplate
*   **Usage:** Copy this directory when onboarding a new brand (e.g., Sephora, Fenty, Nike). It contains the standard Rust structs (`#[derive(Serialize, Deserialize)]`), async runtime (`#[tokio::main]`), and file I/O scaffolding required to integrate with the compiler.

## How to Run
Ensure you have `cargo` and `rustc` installed.
```bash
# Example: Run the Zoe Nude adapter
cd zoe_nude
cargo run
# Generates -> zoe_nude_staging.json
```
