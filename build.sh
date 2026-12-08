#!/usr/bin/env bash
set -euo pipefail

readonly ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly IMAGE="${METEOSIX_BUILDER_IMAGE:-localhost/meteosix-android-builder:latest}"
readonly GRADLE_VOLUME="${METEOSIX_GRADLE_VOLUME:-meteosix-gradle}"

if [[ $# -eq 0 ]]; then
    echo "Uso: $0 <tarea> [tareas...]" >&2
    echo "Ejemplos: $0 assembleDebug | $0 test | $0 lint | $0 bundleRelease" >&2
    exit 64
fi

if ! command -v podman >/dev/null 2>&1; then
    echo "Error: Podman no está instalado." >&2
    exit 1
fi

if ! podman image exists "$IMAGE"; then
    echo "Construyendo la imagen $IMAGE (solo la primera vez)..."
    podman build -t "$IMAGE" -f "$ROOT_DIR/Containerfile" "$ROOT_DIR"
fi

TTY_ARGS=()
if [[ -t 0 && -t 1 ]]; then
    TTY_ARGS=(-it)
fi

KEYSTORE_ARGS=()
if [[ -d "$HOME/keystores/meteosix" ]]; then
    KEYSTORE_ARGS=(
        -v "$HOME/keystores/meteosix":/keystores:ro,Z
        -e METEOSIX_KEYSTORE_PROPERTIES=/keystores/keystore.properties
        -e METEOSIX_KEYSTORE_FILE=/keystores/release.jks
    )
fi

podman run --rm "${TTY_ARGS[@]}" \
    --userns=keep-id \
    -e HOME=/gradle \
    -e GRADLE_USER_HOME=/gradle/.gradle \
    -e ANDROID_USER_HOME=/gradle/.android \
    "${KEYSTORE_ARGS[@]}" \
    -v "$ROOT_DIR":/workspace:Z \
    -v "$GRADLE_VOLUME":/gradle \
    -w /workspace \
    "$IMAGE" \
    ./gradlew --no-daemon "$@"

if [[ " $* " == *" assembleDebug "* ]]; then
    mkdir -p "$ROOT_DIR/dist"
    cp "$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk" \
        "$ROOT_DIR/dist/meteosix-debug.apk"
    echo "APK: dist/meteosix-debug.apk"
fi

if [[ " $* " == *" assembleRelease "* ]]; then
    mkdir -p "$ROOT_DIR/dist"
    cp "$ROOT_DIR/app/build/outputs/apk/release/app-release.apk" \
        "$ROOT_DIR/dist/meteosix-release.apk"
    echo "APK release: dist/meteosix-release.apk"
fi

if [[ " $* " == *" bundleRelease "* ]]; then
    mkdir -p "$ROOT_DIR/dist"
    cp "$ROOT_DIR/app/build/outputs/bundle/release/app-release.aab" \
        "$ROOT_DIR/dist/meteosix-release.aab"
    echo "AAB: dist/meteosix-release.aab"
fi
