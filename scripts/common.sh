#!/usr/bin/env bash
set -euo pipefail

to_host_path() {
    local p="$1"
    if command -v cygpath >/dev/null 2>&1; then
        cygpath -m "$p"
    else
        printf '%s' "$p"
    fi
}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(to_host_path "$(cd "$SCRIPT_DIR/.." && pwd)")"
BUILD_TOOLS_DIR="$REPO_ROOT/.build-tools"
RETROMCP_JAR="$REPO_ROOT/RetroMCP-Java-CLI.jar"
LOCK_FILE="$REPO_ROOT/config/retromcp-lock.json"
OPTIONS_TEMPLATE="$REPO_ROOT/config/options.cfg.template"
OPTIONS_TARGET="$REPO_ROOT/options.cfg"

resolve_java_toolchain() {
    if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/javac" && -x "$JAVA_HOME/bin/java" ]]; then
        JAVA_BIN="$(to_host_path "$JAVA_HOME/bin/java")"
        JAVAC_BIN="$(to_host_path "$JAVA_HOME/bin/javac")"
    elif command -v javac >/dev/null 2>&1 && command -v java >/dev/null 2>&1; then
        JAVAC_BIN="$(to_host_path "$(command -v javac)")"
        JAVA_BIN="$(to_host_path "$(command -v java)")"
    else
        echo "ERROR: No JDK (java + javac) found. Install JDK 8, 17, or 21+ and set JAVA_HOME." >&2
        exit 1
    fi

    if [[ -f "${JAVA_BIN}.exe" ]]; then
        JAVA_BIN="${JAVA_BIN}.exe"
    fi
    if [[ -f "${JAVAC_BIN}.exe" ]]; then
        JAVAC_BIN="${JAVAC_BIN}.exe"
    fi
}

get_java_major() {
    local ver_line
    ver_line="$("$JAVA_BIN" -version 2>&1 | head -n 1)"
    if [[ "$ver_line" =~ \"([0-9]+)(\.([0-9]+))? ]]; then
        local first="${BASH_REMATCH[1]}"
        local second="${BASH_REMATCH[3]:-}"
        if [[ "$first" == "1" && -n "$second" ]]; then
            echo "$second"
        else
            echo "$first"
        fi
        return 0
    fi
    echo "8"
}

sha256_file() {
    local file="$1"
    if command -v sha256sum >/dev/null 2>&1; then
        sha256sum "$file" | awk '{print tolower($1)}'
    elif command -v shasum >/dev/null 2>&1; then
        shasum -a 256 "$file" | awk '{print tolower($1)}'
    else
        echo "ERROR: Neither sha256sum nor shasum found." >&2
        exit 1
    fi
}

download_file() {
    local url="$1"
    local dest="$2"
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL "$url" -o "$dest"
    elif command -v wget >/dev/null 2>&1; then
        wget -qO "$dest" "$url"
    else
        echo "ERROR: Neither curl nor wget found to download $url" >&2
        exit 1
    fi
}

ensure_retromcp_jar() {
    local expected_sha url
    expected_sha="707ffc3f84d7f4a0840a2cabbdc09c51d872dc360b9586e65dadc923fd935e7e"
    url="https://github.com/MCPHackers/RetroMCP-Java/releases/download/v1.2/RetroMCP-Java-CLI.jar"

    if [[ -f "$RETROMCP_JAR" ]]; then
        local actual
        actual="$(sha256_file "$RETROMCP_JAR")"
        if [[ "$actual" == "$expected_sha" ]]; then
            return 0
        fi
        echo "WARNING: RetroMCP-Java-CLI.jar SHA-256 mismatch ($actual != $expected_sha); re-acquiring pinned v1.2..." >&2
        rm -f "$RETROMCP_JAR"
    fi

    if [[ -f "$REPO_ROOT/decompiledfiles.zip" ]] && command -v unzip >/dev/null 2>&1; then
        if unzip -p "$REPO_ROOT/decompiledfiles.zip" "RetroMCP-Java-CLI.jar" > "$RETROMCP_JAR" 2>/dev/null; then
            local actual
            actual="$(sha256_file "$RETROMCP_JAR")"
            if [[ "$actual" == "$expected_sha" ]]; then
                echo "Extracted pinned RetroMCP-Java-CLI.jar from local decompiledfiles.zip."
                return 0
            fi
            rm -f "$RETROMCP_JAR"
        fi
    fi

    echo "Downloading RetroMCP-Java-CLI.jar v1.2..."
    download_file "$url" "$RETROMCP_JAR"
    local actual
    actual="$(sha256_file "$RETROMCP_JAR")"
    if [[ "$actual" != "$expected_sha" ]]; then
        rm -f "$RETROMCP_JAR"
        echo "ERROR: Downloaded RetroMCP-Java-CLI.jar SHA-256 mismatch: expected $expected_sha, got $actual" >&2
        exit 1
    fi
}

ensure_build_tools() {
    resolve_java_toolchain
    ensure_retromcp_jar
    mkdir -p "$BUILD_TOOLS_DIR"

    local patch_src="$REPO_ROOT/tools/PatchTool.java"
    local probe_src="$REPO_ROOT/tools/ClientProbe.java"
    local patch_cls="$BUILD_TOOLS_DIR/PatchTool.class"
    local probe_cls="$BUILD_TOOLS_DIR/ClientProbe.class"

    if [[ ! -f "$patch_cls" || ! -f "$probe_cls" || "$patch_src" -nt "$patch_cls" || "$probe_src" -nt "$probe_cls" ]]; then
        local major
        major="$(get_java_major)"
        local javac_flags=("-cp" "$RETROMCP_JAR" "-d" "$BUILD_TOOLS_DIR")
        if (( major >= 9 )); then
            javac_flags+=("--release" "8" "-Xlint:-options")
        else
            javac_flags+=("-source" "8" "-target" "8")
        fi
        "$JAVAC_BIN" "${javac_flags[@]}" "$patch_src" "$probe_src"
    fi
}

invoke_patch_tool() {
    ensure_build_tools
    local sep=":"
    if [[ "${OS:-}" == "Windows_NT" ]] || uname -s | grep -qiE 'mingw|msys|cygwin'; then
        sep=";"
    fi
    (
        cd "$REPO_ROOT"
        "$JAVA_BIN" -cp "${BUILD_TOOLS_DIR}${sep}${RETROMCP_JAR}" PatchTool "$@"
    )
}

sync_retromcp_options() {
    invoke_patch_tool sync-config "$OPTIONS_TEMPLATE" "$OPTIONS_TARGET"
}

invoke_retromcp() {
    ensure_build_tools
    sync_retromcp_options

    local major
    major="$(get_java_major)"
    local jvm_flags=()
    if (( major >= 24 )); then
        jvm_flags+=("--enable-native-access=ALL-UNNAMED")
    fi

    local log_file="$BUILD_TOOLS_DIR/retromcp-last.log"
    local status=0
    (
        cd "$REPO_ROOT"
        set +e
        "$JAVA_BIN" "${jvm_flags[@]}" -jar "$RETROMCP_JAR" "$@" 2>&1 | tee "$log_file"
        exit "${PIPESTATUS[0]}"
    ) || status=$?

    if (( status != 0 )); then
        echo "ERROR: RetroMCP exited with status $status (command: $*)" >&2
        exit "$status"
    fi

    if grep -qE "Finished with errors!|Failed to compile!|Patching failed!|\[ERROR\]:|Exception in thread|Could not find compiling API|sources not found!" "$log_file"; then
        echo "ERROR: RetroMCP reported failure in output (command: $*)" >&2
        exit 1
    fi
}

get_side_arg() {
    local side
    side="$(printf '%s' "${1:-all}" | tr '[:upper:]' '[:lower:]')"
    case "$side" in
        all|any) echo "" ;;
        client) echo "client" ;;
        server) echo "server" ;;
        *)
            echo "ERROR: Invalid side '$side'. Expected: all, client, or server." >&2
            exit 1
            ;;
    esac
}
