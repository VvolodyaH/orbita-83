#!/usr/bin/env bash
# Run from the repository root with NDK r27c, cmake and ninja.
set -eu
: "${ANDROID_NDK_ROOT:?Set ANDROID_NDK_ROOT}"
root=$PWD
work=$root/build/native
mkdir -p "$work"
rev=1642219b9d39a152f273ed18627efc509affa075
if [[ ! -d "$work/llama/.git" ]];then
 git init "$work/llama"
 git -C "$work/llama" fetch --depth=1 https://github.com/ggml-org/llama.cpp "$rev"
fi
git -C "$work/llama" checkout --detach "$rev"
src="$work/llama"
obj="$work/arm"
cmake -G Ninja -S "$src" -B "$obj" -DCMAKE_BUILD_TYPE=Release -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF -DGGML_CPU_KLEIDIAI=OFF -DLLAMA_BUILD_COMMON=OFF -DLLAMA_BUILD_TESTS=OFF -DLLAMA_BUILD_TOOLS=OFF -DLLAMA_BUILD_EXAMPLES=OFF -DLLAMA_BUILD_SERVER=OFF -DGGML_CCACHE=OFF -DBUILD_SHARED_LIBS=OFF -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_ROOT/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static -DGGML_CPU_ARM_ARCH=armv8-a
cmake --build "$obj" --target llama -j5
bin="$ANDROID_NDK_ROOT/toolchains/llvm/prebuilt/linux-x86_64/bin"
out=app/src/main/jniLibs
mkdir -p "$out/arm64-v8a"
mapfile -t libs < <(find "$obj" -name '*.a')
"$bin/aarch64-linux-android26-clang++" -std=c++17 -O2 -I"$src/include" -I"$src/ggml/include" app/src/main/cpp/engine.cpp -Wl,--start-group "${libs[@]}" -Wl,--end-group -shared -fPIC -static-libstdc++ -llog -landroid -Wl,-z,max-page-size=16384 -Wl,--exclude-libs,ALL -s -o "$out/arm64-v8a/libextract.so"
# Keep the rest of the launcher installable on non ARM64 devices.
for abi in x86:i686 x86_64:x86_64 armeabi-v7a:armv7a; do
 target=${abi#*:}-linux-android
 [[ $target != armv7a* ]] || target=armv7a-linux-androideabi
 mkdir -p "$out/${abi%:*}"
 echo 'int orbita_local_inference_available(void){return 0;}' | "$bin/${target}26-clang" -x c - -shared -fPIC -Wl,-z,max-page-size=16384 -s -o "$out/${abi%:*}/libcompat.so"
done
