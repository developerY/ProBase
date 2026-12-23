#!/usr/bin/env bash
set -euo pipefail

# Delegate to deploy_all.sh
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec "$SCRIPT_DIR/deploy_all.sh" "$@"
