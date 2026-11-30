#!/usr/bin/env bash
set -euo pipefail

SIDE="all"
APPLY_PATCHES=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        --apply-patches)
            APPLY_PATCHES=1
            shift
            ;;
        all|any|client|server)
            SIDE="$1"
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

if (( APPLY_PATCHES == 1 )); then
    "$SCRIPT_DIR/apply-patches.sh" "$SIDE"
fi

SIDE_ARG="$(get_side_arg "$SIDE")"
ARGS=("build")
if [[ -n "$SIDE_ARG" ]]; then
    ARGS+=("$SIDE_ARG")
fi
ARGS+=("-fullbuild=true" "-source=8" "-target=8" "-javacargs=-Xlint:-options")
invoke_retromcp "${ARGS[@]}"

SIDE_LC="$(printf '%s' "$SIDE" | tr '[:upper:]' '[:lower:]')"
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "client" ]]; then
    (cd "$REPO_ROOT" && "$JAVA_BIN" tools/NativeBuilder.java package build/minecraft.jar)
    invoke_patch_tool verify-jar client build/minecraft.jar jars/minecraft.jar
fi
if [[ "$SIDE_LC" == "all" || "$SIDE_LC" == "server" ]]; then
    invoke_patch_tool verify-jar server build/minecraft_server.jar jars/minecraft_server.jar
fi
echo "Full build completed ($SIDE). Output JARs in build/."
