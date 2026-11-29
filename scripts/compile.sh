#!/usr/bin/env bash
set -euo pipefail

SIDE="${1:-all}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common.sh"

SIDE_ARG="$(get_side_arg "$SIDE")"
ARGS=("recompile")
if [[ -n "$SIDE_ARG" ]]; then
    ARGS+=("$SIDE_ARG")
fi
ARGS+=("-source=8" "-target=8" "-javacargs=-Xlint:-options")
invoke_retromcp "${ARGS[@]}"

SIDE_LC="$(printf '%s' "$SIDE" | tr '[:upper:]' '[:lower:]')"
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "client" ]]; then
    if [[ ! -f "$REPO_ROOT/minecraft/bin/net/minecraft/client/Minecraft.class" ]]; then
        echo "ERROR: Client compile verification failed: missing Minecraft.class" >&2
        exit 1
    fi
fi
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "server" ]]; then
    if [[ ! -f "$REPO_ROOT/minecraft_server/bin/net/minecraft/server/MinecraftServer.class" ]]; then
        echo "ERROR: Server compile verification failed: missing MinecraftServer.class" >&2
        exit 1
    fi
fi
echo "Compilation succeeded ($SIDE)."
