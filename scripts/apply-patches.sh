#!/usr/bin/env bash
set -euo pipefail

SIDE="${1:-all}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common.sh"

SIDE_LC="$(printf '%s' "$SIDE" | tr '[:upper:]' '[:lower:]')"
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "client" ]]; then
    invoke_patch_tool apply-workspace \
        "minecraft/src_original" \
        "minecraft/src" \
        "src/patches/client" \
        "src/common" \
        "src/client" \
        "src/resources/common" \
        "src/resources/client"
fi

if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "server" ]]; then
    invoke_patch_tool apply-workspace \
        "minecraft_server/src_original" \
        "minecraft_server/src" \
        "src/patches/server" \
        "src/common" \
        "src/server" \
        "src/resources/common" \
        "src/resources/server"
fi
