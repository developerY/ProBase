#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIST_DIR="$ROOT/dist/staging"

echo "========================================"
echo " Cloudflare Pages Deployment (Cosmetics)"
echo "========================================"

export CATALOG_TARGET="cosmetics"
export KOCOLOR_KEY_ID="cosmetics-prod-01"

bash "$ROOT/runMe.sh"

echo "🧹 Cleaning up intermediate JSON assets before deployment..."
rm -rf "$DIST_DIR/inventory/dist/json"

echo "📝 Writing Cloudflare _headers file..."
cat << 'HEADERS' > "$DIST_DIR/_headers"
/*
  Access-Control-Allow-Origin: *
/inventory/dist/*manifest.json
  Content-Type: application/json
  Cache-Control: public, max-age=0, must-revalidate
/inventory/dist/*.kpkg
  Content-Type: application/octet-stream
  Cache-Control: public, max-age=0, must-revalidate
/inventory/dist/search_index.json
  Content-Type: application/json
  Cache-Control: public, max-age=0, must-revalidate
/inventory/dist/notes/*
  Content-Type: application/json
  Cache-Control: public, max-age=0, must-revalidate
/inventory/dist/assets/*
  Cache-Control: public, max-age=31536000, immutable
HEADERS

echo "🚀 Deploying to Cloudflare Pages (kocolor-cosmetics-cdn)..."
npx -y wrangler pages deploy "$DIST_DIR" \
  --project-name kocolor-cosmetics-cdn \
  --branch main \
  --commit-dirty=true
echo "✅ Deployment completed successfully."
