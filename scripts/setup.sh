#!/usr/bin/env bash
set -euo pipefail

FORCE=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        -f|--force)
            FORCE=1
            shift
            ;;
        *)
            echo "ERROR: Unknown argument: $1" >&2
            exit 1
            ;;
    esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common.sh"

ensure_build_tools

LOCK_OK=0
if (( FORCE == 0 )) && [[ -d "$REPO_ROOT/libraries" ]]; then
    if invoke_patch_tool verify-lock "$LOCK_FILE" >/dev/null 2>&1; then
        LOCK_OK=1
    fi
fi

if (( LOCK_OK == 0 )); then
    echo "Running RetroMCP setup for b1.7.3..."
    invoke_retromcp setup b1.7.3
    invoke_patch_tool verify-lock "$LOCK_FILE"
else
    echo "RetroMCP setup & lockfile checksums already verified."
fi

CLIENT_READY=0
SERVER_READY=0
if [[ -f "$REPO_ROOT/minecraft/src_original/net/minecraft/client/Minecraft.java" \
   && -f "$REPO_ROOT/minecraft/jars/deobfuscated.jar" \
   && -f "$REPO_ROOT/minecraft/md5/original.md5" \
   && -f "$REPO_ROOT/minecraft/bin/net/minecraft/client/Minecraft.class" ]]; then
    CLIENT_READY=1
fi
if [[ -f "$REPO_ROOT/minecraft_server/src_original/net/minecraft/server/MinecraftServer.java" \
   && -f "$REPO_ROOT/minecraft_server/jars/deobfuscated.jar" \
   && -f "$REPO_ROOT/minecraft_server/md5/original.md5" \
   && -f "$REPO_ROOT/minecraft_server/bin/net/minecraft/server/MinecraftServer.class" ]]; then
    SERVER_READY=1
fi

if (( FORCE == 1 || CLIENT_READY == 0 || SERVER_READY == 0 )); then
    echo "Decompiling Minecraft Beta 1.7.3 client and server..."
    invoke_retromcp decompile -source=8 -target=8 -javacargs=-Xlint:-options
else
    echo "Decompiled client and server workspaces already present."
fi

"$SCRIPT_DIR/apply-patches.sh"
echo "Setup complete. Separate workspaces ready at minecraft/ and minecraft_server/."
