#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
    echo "Usage: $0 <generated-jni-libs-output-directory>" >&2
    exit 2
fi

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUTPUT_DIR="$1"
API_LEVEL="29"

NDK_ROOT=""
HOST_TAG=""

case "$(uname -s)-$(uname -m)" in
    Linux-x86_64) HOST_TAG="linux-x86_64" ;;
    *)
        echo "Rust Android cross-build currently supports Linux x86_64 hosts." >&2
        exit 1
        ;;
esac

resolve_ndk() {
    local candidate="$1"
    [[ -n "$candidate" ]] || return 1
    [[ -x "$candidate/toolchains/llvm/prebuilt/$HOST_TAG/bin/llvm-ar" ]] || return 1
    NDK_ROOT="$candidate"
    return 0
}

# Prefer explicit NDK variables, but do not trust an exported path without
# verifying its LLVM toolchain. SDK Manager can install a side-by-side NDK at
# a versioned path even when a runner exports a stale ANDROID_NDK_HOME value.
resolve_ndk "${ANDROID_NDK_HOME:-}" ||
    resolve_ndk "${ANDROID_NDK_ROOT:-}" ||
    resolve_ndk "${ANDROID_HOME:-}/ndk/28.2.13676358" ||
    resolve_ndk "${ANDROID_SDK_ROOT:-}/ndk/28.2.13676358"

if [[ -z "$NDK_ROOT" ]]; then
    for sdk_root in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}"; do
        [[ -d "$sdk_root/ndk" ]] || continue
        while IFS= read -r linker; do
            candidate="${linker%/toolchains/llvm/prebuilt/$HOST_TAG/bin/llvm-ar}"
            if resolve_ndk "$candidate"; then
                break 2
            fi
        done < <(find "$sdk_root/ndk" -type f -path "*/toolchains/llvm/prebuilt/$HOST_TAG/bin/llvm-ar" -print 2>/dev/null)
    done
fi

if [[ -z "$NDK_ROOT" ]]; then
    echo "Android NDK LLVM toolchain not found. ANDROID_NDK_HOME=${ANDROID_NDK_HOME:-<unset>} ANDROID_HOME=${ANDROID_HOME:-<unset>}" >&2
    exit 1
fi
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
    local target_env_underscored
    target_env="$(printf '%s' "$target" | tr '[:lower:]-' '[:upper:]_')"
    target_env_underscored="${target//-/_}"
    local linker_path="$TOOLCHAIN/$linker"
    local cxx_path="${linker_path}++"

    if [[ ! -x "$linker_path" ]]; then
        echo "Missing Android cross-linker: $linker_path" >&2
        exit 1
    fi
    if [[ ! -x "$cxx_path" ]]; then
        echo "Missing Android C++ cross-compiler: $cxx_path" >&2
        exit 1
    fi

    echo "Building complete Astra Rust launcher for $abi ($target)"
    # cc-rs dependencies need an explicit C++ compiler as well as Cargo's
    # Rust linker. Android NDK provides both wrappers beside each other.
    env \
        "CARGO_TARGET_${target_env}_LINKER=$linker_path" \
        "CC=$linker_path" \
        "CXX=$cxx_path" \
        "CC_${target}=$linker_path" \
        "CC_${target_env_underscored}=$linker_path" \
        "CXX_${target}=$cxx_path" \
        "CXX_${target_env_underscored}=$cxx_path" \
        "AR=$TOOLCHAIN/llvm-ar" \
        cargo build --release --manifest-path "$ROOT/native/Cargo.toml" --target "$target" --lib

    mkdir -p "$OUTPUT_DIR/$abi"
    install -m 0644 \
        "$CARGO_TARGET_DIR/$target/release/libastra_launcher.so" \
        "$OUTPUT_DIR/$abi/libastra_launcher.so"
}

build_target "arm64-v8a" "aarch64-linux-android" "aarch64-linux-android${API_LEVEL}-clang"
build_target "armeabi-v7a" "armv7-linux-androideabi" "armv7a-linux-androideabi${API_LEVEL}-clang"
build_target "x86" "i686-linux-android" "i686-linux-android${API_LEVEL}-clang"
build_target "x86_64" "x86_64-linux-android" "x86_64-linux-android${API_LEVEL}-clang"

echo "Rust launcher libraries written to $OUTPUT_DIR"
