#!/usr/bin/env bash
set -euo pipefail

SKIP_SERVER_BOOT=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        --skip-server-boot)
            SKIP_SERVER_BOOT=1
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

echo "[1/5] Verifying RetroMCP & Beta 1.7.3 lockfile checksums..."
invoke_patch_tool verify-lock "$LOCK_FILE"

echo "[2/5] Verifying built replacement JAR structures & Java 8 bytecode..."
invoke_patch_tool verify-jar client build/minecraft.jar jars/minecraft.jar
(cd "$REPO_ROOT" && "$JAVA_BIN" tools/NativeBuilder.java verify build/minecraft.jar)
invoke_patch_tool verify-jar server build/minecraft_server.jar jars/minecraft_server.jar

echo "[3/5] Verifying client classloading & Prism Launcher entrypoints..."
sep=":"
if [[ "${OS:-}" == "Windows_NT" ]] || uname -s | grep -qiE 'mingw|msys|cygwin'; then
    sep=";"
fi
(
    cd "$REPO_ROOT"
    probe_cp=".build-tools${sep}build/minecraft.jar"
    while IFS= read -r jar_path; do
        probe_cp="${probe_cp}${sep}${jar_path}"
    done < <(find "libraries" -type f -name '*.jar' | sort)
    "$JAVA_BIN" -cp "$probe_cp" ClientProbe
)

VERIFY_TMP="$REPO_ROOT/.verify-tmp"
rm -rf "$VERIFY_TMP"
mkdir -p "$VERIFY_TMP"
cleanup() {
    rm -rf "$VERIFY_TMP"
}
trap cleanup EXIT

echo "[4/5] Testing patch & overlay reconstruction in temporary directory..."
invoke_patch_tool apply-workspace "minecraft/src_original" "$VERIFY_TMP/client-src" "src/patches/client" "src/common" "src/client" "src/resources/common" "src/resources/client"
invoke_patch_tool apply-workspace "minecraft_server/src_original" "$VERIFY_TMP/server-src" "src/patches/server" "src/common" "src/server" "src/resources/common" "src/resources/server"

if (( SKIP_SERVER_BOOT == 0 )); then
    echo "[5/5] Running headless Beta 1.7.3 server boot smoke test..."
    invoke_patch_tool smoke-server "build/minecraft_server.jar" "$VERIFY_TMP/server-smoke" "$JAVA_BIN"
else
    echo "[5/5] Skipping server boot smoke test (--skip-server-boot)."
fi

echo "ALL VERIFICATION CHECKS PASSED."
