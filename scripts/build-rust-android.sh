#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
    echo "Usage: $0 <generated-jni-libs-output-directory>" >&2
    exit 2
fi

ROOT="$(cd "$(dirname "\${BASH_SOURCE[0]}")/.." && pwd)"
OUTPUT_DIR="$1"
API_LEVEL="29"

NDK_ROOT="\${ANDROID_NDK_HOME:-\${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK_ROOT" && -n "\${ANDROID_HOME:-}" && -d "$ANDROID_HOME/ndk" ]]; then
    NDK_ROOT="$(find "$ANDROID_HOME/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
fi

if [[ -z "$NDK_ROOT" || ! -d "$NDK_ROOT" ]]; then
    echo "Android NDK not found. Set ANDROID_NDK_HOME or install the pinned NDK through sdkmanager." >&2
    exit 1
fi

case "$(uname -s)-$(uname -m)" in
    Linux-x86_64) HOST_TAG="linux-x86_64" ;;
    *)
        echo "Rust Android cross-build currently supports Linux x86_64 hosts." >&2
        exit 1
        ;;
esac

TOOLCHAIN="$NDK_ROOT/toolchains/llvm/prebuilt/$HOST_TAG/bin"
if [[ ! -x "$TOOLCHAIN/llvm-ar" ]]; then
    echo "Android NDK LLVM toolchain is incomplete: $TOOLCHAIN" >&2
    exit 1
fi

export CARGO_TARGET_DIR="$ROOT/native/target"

build_target() {
    local abi="$1"
    local target="$2"
    local linker="$3"
    local target_env
    target_env="$(printf '%s' "$target" | tr '[:lower:]-' '[:upper:]_')"
    local linker_path="$TOOLCHAIN/$linker"

    if [[ ! -x "$linker_path" ]]; then
        echo "Missing Android cross-linker: $linker_path" >&2
        exit 1
    fi

    echo "Building complete Astra Rust launcher for $abi ($target)"
    env "CARGO_TARGET_\${target_env}_LINKER=$linker_path" \
        cargo build --release --manifest-path "$ROOT/native/Cargo.toml" --target "$target" --lib

    mkdir -p "$OUTPUT_DIR/$abi"
    install -m 0644 \
        "$CARGO_TARGET_DIR/$target/release/libastra_launcher.so" \
        "$OUTPUT_DIR/$abi/libastra_launcher.so"
}

build_target "arm64-v8a" "aarch64-linux-android" "aarch64-linux-android\${API_LEVEL}-clang"
build_target "armeabi-v7a" "armv7-linux-androideabi" "armv7a-linux-androideabi\${API_LEVEL}-clang"
build_target "x86" "i686-linux-android" "i686-linux-android\${API_LEVEL}-clang"
build_target "x86_64" "x86_64-linux-android" "x86_64-linux-android\${API_LEVEL}-clang"

echo "Rust launcher libraries written to $OUTPUT_DIR"
