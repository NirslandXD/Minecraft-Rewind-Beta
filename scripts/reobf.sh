#!/usr/bin/env bash
set -euo pipefail

SIDE="${1:-all}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common.sh"

SIDE_ARG="$(get_side_arg "$SIDE")"
ARGS=("reobfuscate")
if [[ -n "$SIDE_ARG" ]]; then
    ARGS+=("$SIDE_ARG")
fi
ARGS+=("-source=8" "-target=8" "-javacargs=-Xlint:-options")
invoke_retromcp "${ARGS[@]}"

SIDE_LC="$(printf '%s' "$SIDE" | tr '[:upper:]' '[:lower:]')"
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "client" ]]; then
    if [[ ! -f "$REPO_ROOT/minecraft/jars/reobfuscated.jar" ]]; then
        echo "ERROR: Client reobfuscation failed: missing reobfuscated.jar" >&2
        exit 1
    fi
fi
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "server" ]]; then
    if [[ ! -f "$REPO_ROOT/minecraft_server/jars/reobfuscated.jar" ]]; then
        echo "ERROR: Server reobfuscation failed: missing reobfuscated.jar" >&2
        exit 1
    fi
fi
echo "Reobfuscation succeeded ($SIDE)."
