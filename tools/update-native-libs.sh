#!/usr/bin/env sh
# Compiles the C++ code (the engine and the board reader) and stores the libraries in
# engine/prebuilt and vision/prebuilt. Needs the NDK and CMake. See docs/BUILDING.md, section 5.
set -e
cd "$(dirname "$0")/.."
./gradlew updatePrebuiltNative -Pbaduk.nativeFromSource=true
echo
echo "Done. A normal build now packs the new libraries."
