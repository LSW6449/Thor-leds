#!/bin/sh
# Recompile le programme natif. Utilisation : ANDROID_NDK=/chemin/du/ndk native/build.sh
# Le nom lib*.so est nécessaire pour qu'Android l'extraie de l'APK ; c'est bien un exécutable.
set -e
cd "$(dirname "$0")"
"$ANDROID_NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android33-clang" \
    -Wall -Wextra -Wno-sign-compare -Werror -O2 -fPIE -pie -s -Wl,-z,max-page-size=16384 \
    -o ../app/src/main/jniLibs/arm64-v8a/libthorleds.so thorleds.c
