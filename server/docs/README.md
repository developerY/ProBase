# Server & Cloudflare Documentation

Welcome to the backend documentation repository. This directory contains the architectural blueprints, deployment guides, and deployment archives for the server-side operations of the system. 

It is divided into two primary cloud-native components:

## 1. Gemma (AI Proxy)
The `Gemma` directory contains the Cloudflare Worker proxy configurations. This proxy acts as a secure intermediary for calling Google's Generative AI endpoints, executing Firebase App Check verification to prevent client-side credential abuse.
* **[Deployment Guide](./Gemma/Release/Deployment_Gemma_Proxy.md)**: Instructions on spinning up the zero-cost Cloudflare Worker proxy, injecting the API keys securely on the edge, and handling authentication.
* **[Archive](./Gemma/Archive/)**: Legacy specifications and raw instruction drafts for proxy scaffolding.

## 2. Inventory (Catalog Distribution)
The `Inventory` directory encompasses the Local-First package generation architecture for both **KoColor Atelier** and **Zoe Nude Cosmetics**. Instead of exposing live database endpoints, the server compiles deterministic, Zstd-compressed, Ed25519-signed `.kpkg` packages natively in Rust and distributes them globally on the **Cloudflare Pages Free Tier (`kocolor-cdn`)** alongside optional offline-first Android asset bundling.
* **[Cloudflare Free-Tier CDN Setup & Deployment Runbook](./Inventory/Cloudflare_CDN_Setup.md)**: End-to-end guide to restore backed-up studio images, run the Zoe Nude Rust adapter, generate/pin Ed25519 keys, compile and verify `.kpkg` vaults locally, bundle offline assets into KoColor, and deploy atomically to Cloudflare Pages (`kocolor-cdn.pages.dev` / `cdn.kocolor.com`).
* **[Git Ignore & External Storage Policy](./Inventory/Git&Storage.md)**: Summary of gitignored compiler outputs, backed-up studio photography, bundled APK vaults, and secret hygiene.
* **[Zoe Nude Cosmetics Catalog V1.0](./Inventory/Catalog/ZoeNude_Catalog_V1.md)**: Full 38-SKU Zoe Nude Cosmetics V1.0 catalog specification, Color DNA hexes, Level-3 facets, and zero-plastic Moso bamboo packaging details.
* **[Master Architecture](./Inventory/Release/Inventory_Master_Architecture.md)**: Details the design of the pipeline, focusing on Canonical Schema Normalization, Ed25519 signing validation, Zstd compression, and strict JSON sanitization guarantees.
* **[Archive](./Inventory/Archive/)**: Houses all previous documentation iterations, including legacy security protocols, distribution pipeline specs, and task scaffolding complete records.

## 3. GotMind (Learn Static CDN)
The `GotMind` directory documents the static-first Learn catalog pipeline. The Rust compiler in `server/gotmind-learn` validates content, content-hashes WebP artwork, compresses the canonical catalog with zstd, signs it with Ed25519, and publishes it to Cloudflare Pages (`cdn.gotmind.app`). The Android app verifies SHA-256 and the signature before decompressing and stores the catalog in Room.
* **[Cloudflare CDN Setup Runbook](./GotMind/Cloudflare_CDN_Setup.md)**: Step-by-step guide to create the signing key, build and verify the bundle, create the Pages project, attach `cdn.gotmind.app`, verify the live CDN, connect the Android app, publish updates, roll back, and rotate keys.
* **[Server-Side Spec](./GotMind/ServerSide.md)**: The two-part implementation blueprint (Rust compiler + Android ingestion).
* **[Pinned Values](./GotMind/version_db_summary.md)**: Current key ID, pinned public key, CDN URL, database version, and app version.
