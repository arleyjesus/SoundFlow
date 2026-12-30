#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../sf01"
bin="${ANDROID_NDK_HOME:?}/toolchains/llvm/prebuilt/linux-x86_64/bin"
for pair in aarch64-linux-android:arm64-v8a armv7-linux-androideabi:armeabi-v7a i686-linux-android:x86 x86_64-linux-android:x86_64
do
  target=${pair%:*}
  abi=${pair#*:}
  rustup target add "$target"
  cc=${target/armv7-linux/armv7a-linux}
  export "CARGO_TARGET_$(echo "$target" | tr '[:lower:]-' '[:upper:]_')_LINKER=$bin/${cc}24-clang"
  RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384" cargo build --locked --release --target "$target"
  lib="target/$target/release/libsflab.so"
  "$bin/llvm-readelf" -lW "$lib" | awk '/^ *LOAD/ { n++; if ($NF !~ /^0x(4000|10000)$/) bad=1 } END { exit (!n || bad) }'
  "$bin/llvm-nm" -D "$lib" | grep ' T Java_sf_Lab_run'
  install -Dm644 "$lib" "../../app/build/sfPilot/$abi/libsflab.so"
done
