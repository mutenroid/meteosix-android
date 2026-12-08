#!/usr/bin/env bash
set -euo pipefail

readonly ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly BUILDER_IMAGE="${METEOSIX_BUILDER_IMAGE:-localhost/meteosix-android-builder:latest}"
readonly EMULATOR_IMAGE="${METEOSIX_EMULATOR_IMAGE:-localhost/meteosix-emulator:latest}"
readonly CONTAINER="${METEOSIX_EMULATOR_NAME:-meteosix-emulator}"
readonly AVD_VOLUME="${METEOSIX_AVD_VOLUME:-meteosix-avd}"

case "${1:-}" in
    start)
        if ! podman image exists "$BUILDER_IMAGE"; then
            podman build -t "$BUILDER_IMAGE" -f "$ROOT_DIR/Containerfile" "$ROOT_DIR"
        fi
        if ! podman image exists "$EMULATOR_IMAGE"; then
            podman build -t "$EMULATOR_IMAGE" -f "$ROOT_DIR/emulator/Containerfile" "$ROOT_DIR"
        fi

        podman volume create "$AVD_VOLUME" >/dev/null 2>&1 || true
        podman rm -f "$CONTAINER" >/dev/null 2>&1 || true

        podman run -d --name "$CONTAINER" \
            --device /dev/kvm \
            -e HOME=/tmp \
            -e ANDROID_AVD_HOME=/avd \
            -v "$AVD_VOLUME":/avd \
            -p 5554:5554 -p 5555:5555 \
            "$EMULATOR_IMAGE" \
            bash -lc '
                set -e
                if [ ! -d "$ANDROID_AVD_HOME/meteosix.avd" ]; then
                    echo no | avdmanager create avd \
                        -n meteosix \
                        -k "system-images;android-36;default;x86_64" \
                        --force
                fi
                rm -f "$ANDROID_AVD_HOME/meteosix.avd"/*.lock
                exec emulator -avd meteosix \
                    -no-window -no-audio -no-boot-anim -no-snapshot \
                    -no-metrics -gpu off -accel on
            '
        echo "Emulador arrancando. Espera con: ./emulator.sh wait"
        ;;
    wait)
        podman exec "$CONTAINER" adb wait-for-device
        until [ "$(podman exec "$CONTAINER" adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do
            sleep 2
        done
        echo "Emulador listo."
        ;;
    install)
        podman cp "$ROOT_DIR/dist/meteosix-debug.apk" "$CONTAINER":/tmp/app.apk
        podman exec "$CONTAINER" adb install -r /tmp/app.apk
        podman exec "$CONTAINER" adb shell am start \
            -n com.mutenroid.meteosix/.MainActivity
        ;;
    shot)
        mkdir -p "$ROOT_DIR/captures"
        podman exec "$CONTAINER" adb exec-out screencap -p \
            > "$ROOT_DIR/captures/$(date +%Y%m%d-%H%M%S).png"
        echo "Captura en $ROOT_DIR/captures/"
        ;;
    tap)
        podman exec "$CONTAINER" adb shell input tap "${2:?x}" "${3:?y}"
        ;;
    stop)
        podman rm -f "$CONTAINER"
        ;;
    *)
        echo "Uso: $0 start|wait|install|shot|tap <x> <y>|stop" >&2
        exit 64
        ;;
esac
