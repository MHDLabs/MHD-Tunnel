#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
if [[ -z "${NDK_HOME:-}" || ! -d "$NDK_HOME" ]]; then
    echo "NDK_HOME must point to an installed Android NDK." >&2
    exit 1
fi

ABIS="armeabi-v7a arm64-v8a x86 x86_64"
BUILD_DIR="$(mktemp -d)"
trap 'rm -rf "$BUILD_DIR"' EXIT

mkdir -p "$BUILD_DIR/jni"
ln -s "$SCRIPT_DIR/hev-socks5-tunnel" "$BUILD_DIR/jni/hev-socks5-tunnel"
printf '%s\n' 'include $(call all-subdir-makefiles)' > "$BUILD_DIR/jni/Android.mk"

pushd "$BUILD_DIR" >/dev/null
"$NDK_HOME/ndk-build" \
    NDK_PROJECT_PATH=. \
    APP_BUILD_SCRIPT=jni/Android.mk \
    "APP_ABI=$ABIS" \
    APP_PLATFORM=android-24 \
    NDK_LIBS_OUT="$BUILD_DIR/libs" \
    NDK_OUT="$BUILD_DIR/obj" \
    "APP_CFLAGS=-O3 -DPKGNAME=com/v2ray/ang/service" \
    "APP_LDFLAGS=-Wl,--build-id=none -Wl,--hash-style=gnu"
popd >/dev/null

# MHD Tunnel only uses HEV as the VPN TUN adapter. The standalone root-mode
# executable is intentionally not built or packaged.
APP_LIBS_DIR="$SCRIPT_DIR/app/libs"
rm -rf "$APP_LIBS_DIR"
mkdir -p "$APP_LIBS_DIR"
cp -r "$BUILD_DIR/libs/"* "$APP_LIBS_DIR/"

for abi in $ABIS; do
    library="$APP_LIBS_DIR/$abi/libhev-socks5-tunnel.so"
    if [[ ! -s "$library" ]]; then
        echo "Missing HEV JNI library for ABI: $abi" >&2
        exit 1
    fi
done

echo "Built HEV VPN adapter for: $ABIS"
