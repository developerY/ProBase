#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "==================================================="
echo " 🌐 KOCOLOR MASTER ECOSYSTEM DEPLOYMENT"
echo "==================================================="
echo "This script will sequentially build, sign, and deploy"
echo "all three inventory catalogs to their respective CDNs."
echo "==================================================="

# 1. Deploy Fashion
echo -e "\n\n🚀 STARTING [1/3]: FASHION CATALOG..."
bash "$ROOT/deploy_fashion.sh"

# 2. Deploy Cosmetics
echo -e "\n\n🚀 STARTING [2/3]: COSMETICS CATALOG..."
bash "$ROOT/deploy_cosmetics.sh"

# 3. Deploy Zoe Nude
echo -e "\n\n🚀 STARTING [3/3]: ZOE NUDE CATALOG..."
bash "$ROOT/deploy_zoenude.sh"

echo -e "\n==================================================="
echo " ✅ ALL CATALOGS SUCCESSFULLY DEPLOYED TO CLOUDFLARE"
echo "==================================================="
