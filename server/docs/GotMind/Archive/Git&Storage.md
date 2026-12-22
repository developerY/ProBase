### Git Ignore & External Storage Policy
Only source code, canonical feed schemas, and docs remain tracked in Git

**Gitignored & Unstaged** | Store Outside Git

| Scope | Ignored Patterns | Config File |
| :--- | :--- | :--- |
| Server Adapter Outputs | `Inventory/adapters//*_staging.json`, `Inventory/package/input/ZoeNude/`, `Inventory/package/input/package_configs/zoenude-*.toml`, `Inventory/adapters/*/Cargo.lock` | `server/.gitignore` |
| Server Compiler & Dist | `**/target/`, `Inventory/package/build/`, `Inventory/package/dist/`, `*.kpkg`, `*.zip`, `*manifest.json`, `*search_index.json`, `quality_report.json` | `server/.gitignore` |
| Backed-Up Images & Media | `*.png`, `*.jpg`, `*.jpeg`, `*.webp`, `*.avif`, `*.heic`, `*.tiff`, `*.psd`, `*.gif`, `*.mp4`, `*.mov`, `*.webm` | `server/.gitignore` & `kocolor/.gitignore` |
| KoColor Bundled Vaults | `features/starterpack/src/main/assets/zoenude/`, `*/src/main/assets/*/*.kpkg`, `*/src/main/assets/*/*.webp` | `kocolor/.gitignore` & `starterpack/.gitignore` |
| Secrets, Keys & Caches | `**/.keys/`, `*.key`, `*.pem`, `*.seed`, `*.p8`, `*.p12`, `**/.wrangler/`, `*.db`, `.sqlite` | `server/.gitignore` & `kocolor/.gitignore` |
