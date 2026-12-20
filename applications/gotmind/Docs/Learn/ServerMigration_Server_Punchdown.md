# Server-Side Implementation Punchdown: GotMind Learn

This document provides a detailed, step-by-step checklist to build and deploy the static server architecture (Cloudflare CDN) that will host the GotMind Learn content.

## Phase 1: Data Extraction & Schema Design

- [ ] **1.1. Extract Catalog JSON:**
  - Create `catalog.json`.
  - Migrate all subjects, lessons, and learning paths from `LearnCatalog.kt` into a structured JSON array.
  - *Format:* Ensure fields match the Android Data Transfer Objects (DTOs) exactly (e.g., `id`, `subjectId`, `title`, `hook`, `readMinutes`, `imageUrl`, `points`, `knowledgeCheck`).
- [ ] **1.2. Design Daily Word Schema:**
  - Create `word_of_the_day.json`.
  - Design it to hold an array of words with a `publishDate` or use a single rotating object updated via CI/CD.
  - *Fields:* `id`, `word`, `pronunciation`, `partOfSpeech`, `definition`, `origin`.
- [ ] **1.3. Design Crossword JSON Schema:**
  - Create `crosswords.json` or a `/crosswords/` directory with individual puzzle files (`cw_001.json`).
  - *Fields:* `id`, `title`, `gridWidth`, `gridHeight`, `cells` (array of active cell coordinates), `clues` (nested objects for `across` and `down`).
- [ ] **1.4. Create Manifest/Version File:**
  - Create `manifest.json`.
  - *Fields:* `latestVersion` (integer), `lastUpdated` (ISO timestamp). This prevents the app from downloading unchanged data.

## Phase 2: Asset Organization

- [ ] **2.1. Gather Existing Assets:**
  - Collect the optimized WebP files (`img_learn_cosmos_path.webp`, `img_learn_ocean_tides.webp`, `img_learn_japanese_chado.webp`).
- [ ] **2.2. Structure the Repository:**
  - Initialize a new Git repository (e.g., `GotMind-Content`).
  - Create the following folder structure:
    ```
    public/
    ├── v1/
    │   ├── manifest.json
    │   ├── learn/
    │   │   ├── catalog.json
    │   │   ├── word_of_the_day.json
    │   │   └── crosswords.json
    │   └── assets/
    │       ├── img_learn_cosmos_path.webp
    │       └── ...
    ```

## Phase 3: Cloudflare Hosting & CDN Setup

- [ ] **3.1. Create Cloudflare Pages Project:**
  - Connect the `GotMind-Content` Git repository to Cloudflare Pages.
  - Set the build output directory to `public/`.
- [ ] **3.2. Configure Custom Domain:**
  - Bind a custom domain (e.g., `cdn.gotmind.app`) to the Cloudflare Pages project.
  - Ensure SSL/TLS is set to Strict.
- [ ] **3.3. Configure CORS & Cache-Control Headers:**
  - In the `public/` directory, create a `_headers` file for Cloudflare Pages:
    ```text
    /v1/assets/*
      Cache-Control: public, max-age=31536000, immutable
      Access-Control-Allow-Origin: *
    
    /v1/learn/*
      Cache-Control: public, max-age=3600
      Access-Control-Allow-Origin: *
      
    /v1/manifest.json
      Cache-Control: public, max-age=300
      Access-Control-Allow-Origin: *
    ```
- [ ] **3.4. Trigger Initial Deployment:**
  - Commit and push to `main` to trigger the Cloudflare Pages build.
  - Verify endpoints via browser/curl (e.g., `curl -I https://cdn.gotmind.app/v1/manifest.json`).

## Phase 4: CI/CD & Content Workflow

- [ ] **4.1. Write Validation Script:**
  - Write a simple Node.js or Python script in the repository to validate JSON syntax and schema compliance before merging PRs.
- [ ] **4.2. Automate Version Bumping:**
  - Add a GitHub Action that automatically bumps the `latestVersion` in `manifest.json` whenever a change is made to `/learn/` JSON files.
