#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIST_DIR="$ROOT/dist/staging"

echo "========================================"
echo " Cloudflare Pages Deployment (Fashion)"
echo "========================================"

export CATALOG_TARGET="fashion"
export KOCOLOR_KEY_ID="fashion-prod-01"

bash "$ROOT/runMe.sh"

echo "🧹 Cleaning up intermediate JSON assets before deployment..."
rm -rf "$DIST_DIR/inventory/dist/json"

echo "📝 Writing Cloudflare _headers file..."
cat << 'HEADERS' > "$DIST_DIR/_headers"
/*
  Access-Control-Allow-Origin: *
/inventory/dist/assets/*
  Cache-Control: public, max-age=31536000, immutable
/inventory/dist/*.kpkg
  Cache-Control: public, max-age=31536000, immutable
/inventory/dist/notes/*
  Cache-Control: public, max-age=31536000, immutable
/inventory/dist/search_index.json
  Cache-Control: public, max-age=300
/inventory/dist/*manifest.json
  Cache-Control: public, max-age=300
HEADERS

echo "🚀 Deploying to Cloudflare Pages (kocolor-fashion-cdn)..."
npx wrangler pages deploy "$DIST_DIR" --project-name kocolor-fashion-cdn
echo "✅ Deployment completed successfully."
