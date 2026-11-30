#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
NDK_VERSION="27.2.12479018"
ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-$ANDROID_HOME/ndk/$NDK_VERSION}}"

if [[ ! -d "$ANDROID_HOME" ]]; then
    echo "Android SDK not found: $ANDROID_HOME" >&2
    exit 1
fi

if [[ ! -d "$ANDROID_NDK_HOME" ]]; then
    echo "Android NDK $NDK_VERSION not found: $ANDROID_NDK_HOME" >&2
    echo "Install it with: sdkmanager 'ndk;$NDK_VERSION'" >&2
    exit 1
fi

export ANDROID_HOME ANDROID_NDK_HOME
export ANDROID_NDK_ROOT="$ANDROID_NDK_HOME"

rustup target add aarch64-linux-android x86_64-linux-android

if ! cargo ndk --version >/dev/null 2>&1; then
    cargo install cargo-ndk --locked --version 4.1.2
fi

cd "$ROOT"
cargo ndk -t arm64-v8a -t x86_64 -o app/src/main/jniLibs build \
    --release --manifest-path "$ROOT/rust/Cargo.toml"

"$ROOT/gradlew" --no-daemon :app:assembleDebug
