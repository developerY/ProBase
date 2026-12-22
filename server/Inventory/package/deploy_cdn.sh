#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIST_DIR="$ROOT/dist/staging"

echo "========================================"
echo " Cloudflare Pages Deployment"
echo "========================================"

if [ ! -d "$DIST_DIR" ]; then
    echo "❌ Error: $DIST_DIR does not exist. Run runMe.sh first."
    exit 1
fi

echo "🧹 Cleaning up intermediate JSON assets before deployment..."
# We don't want to deploy raw JSON inputs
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

echo "🚀 Deploying $DIST_DIR to Cloudflare Pages (kocolor-cdn)..."
npx wrangler pages deploy "$DIST_DIR" --project-name kocolor-cdn

echo "✅ Deployment completed successfully."
