#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/common.sh"
resolve_java_toolchain
cd "$REPO_ROOT"

separator=:
case "${OS:-}:$(uname -s)" in
    Windows_NT:*|*:MINGW*|*:MSYS*|*:CYGWIN*) separator=';' ;;
esac

probe_dir="$(mktemp -d "$PWD/.rewind-probe.XXXXXXXX")"
trap 'rm -rf -- "$probe_dir"' EXIT

for side in minecraft minecraft_server; do
    if [[ ! -f "$side/bin/net/minecraft/src/World.class" ]]; then
        echo "Run scripts/build.sh --apply-patches before probing $side." >&2
        exit 1
    fi
    jar="build/$side.jar"
    classpath="$side/bin$separator$jar"
    while IFS= read -r library; do
        classpath="$classpath$separator$library"
    done < <(find libraries -name '*.jar' ! -name '*-sources.jar' | sort)
    output="$probe_dir/$side"
    mkdir -p "$output"
    "$JAVAC_BIN" -cp "$classpath" -d "$output" tools/RewindGameplayProbe.java
    "$JAVA_BIN" -Djava.awt.headless=true -cp "$output$separator$classpath" net.minecraft.src.RewindGameplayProbe "$output"
    if [[ "$side" == minecraft ]]; then
        "$JAVAC_BIN" -cp "$classpath" -d "$output" tools/RewindClientAssetProbe.java
        "$JAVA_BIN" -Djava.awt.headless=true -cp "$output$separator$classpath" net.minecraft.src.RewindClientAssetProbe "$output"
    fi
done
