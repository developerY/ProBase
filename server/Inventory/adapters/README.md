# KoColor Brand Adapters (Rust)

This directory contains the integration scripts ("Adapters") for importing external cosmetic and fashion catalogs into the KoColor ecosystem. 

Since the primary backend operates on Rust (the Normalization Compiler, Ed25519 signing, and zstd compression), all ingestion adapters have been aligned to use **Rust/Cargo**.

Each script is responsible for **Phase 1: Ingestion**. They fetch raw data from a vendor (via API, scraping, or LLM text parsing), map the data to the `Canonical KoColor Schema`, and output a `*_staging.json` file. 

That staging file is then consumed by the Rust Normalization Compiler (Phase 2).

## Available Adapters

### 1. Zoe Nude Cosmetics (`/zoe_nude`)
*   **Type:** Structured API / Deterministic
*   **Usage:** Zoe Nude provides a structured JSON feed. This adapter maps their fields (`product_name`, `hex_color`, `type`) directly to KoColor's `MacroCategory` and `MicroCategory` enums natively via `serde`. No AI required.

### 2. MAC Cosmetics (`/mac`)
*   **Type:** Unstructured Text / AI-Parsed
*   **Usage:** Parses MAC's plain-text AI endpoint (`/llms-full.txt`). Since the data lacks strict JSON framing and HEX codes, this adapter uses a server-side Gemini prompt (via `tokio`) to extract shade names, infer HEX codes, and output the canonical schema.

### 3. Generic Template (`/generic`)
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
