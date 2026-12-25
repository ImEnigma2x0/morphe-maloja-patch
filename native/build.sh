#!/usr/bin/env bash
set -euo pipefail

: "${ANDROID_HOME:?Set ANDROID_HOME}"
: "${WHISPER_DIR:?Set WHISPER_DIR to a whisper.cpp v1.9.6 checkout}"
BUILD_DIR="${BUILD_DIR:-$(mktemp -d)}"
NDK="${ANDROID_NDK_HOME:-$(ls -d "$ANDROID_HOME"/ndk/* | sort -V | tail -1)}"
CMAKE_BIN="$(ls -d "$ANDROID_HOME"/cmake/*/bin | sort -V | tail -1)"
ROOT="$(cd "$(dirname "$0")" && pwd)"
OUT="$ROOT/../patches/src/main/resources/instagram/transcript/arm64-v8a"
JOBS="${JOBS:-2}"
mkdir -p "$OUT"

build() {
    local name="$1" arch="$2"
    "$CMAKE_BIN/cmake" -S "$ROOT" -B "$BUILD_DIR/$name" -G Ninja \
        -DCMAKE_MAKE_PROGRAM="$CMAKE_BIN/ninja" \
        -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
        -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-28 -DANDROID_STL=c++_static \
        -DCMAKE_BUILD_TYPE=Release -DWHISPER_DIR="$WHISPER_DIR" \
        -DJNI_LIBRARY_NAME="$name" -DGGML_CPU_ARM_ARCH="$arch" > "$BUILD_DIR/$name.log"
    "$CMAKE_BIN/cmake" --build "$BUILD_DIR/$name" --target "$name" -j "$JOBS" >> "$BUILD_DIR/$name.log"
    cp "$BUILD_DIR/$name/lib$name.so" "$OUT/"
}

build enigma_whisper armv8-a
build enigma_whisper_v82 armv8.2-a+fp16+dotprod
ls -l "$OUT"
