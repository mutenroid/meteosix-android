# Emulador

El emulador también vive en Podman. Usa `/dev/kvm` y una imagen propia con
Android 36 (API 36, `x86_64`, variante `default`).

## Arrancar

```sh
./emulator.sh start
./emulator.sh wait
./emulator.sh install
```

`start` construye la imagen `localhost/meteosix-emulator` si falta y arranca el
AVD `meteosix`. `wait` espera a `sys.boot_completed`. `install` copia el APK de
`dist/`, lo instala y abre la app.

## Capturas y toques

```sh
./emulator.sh shot
./emulator.sh tap 160 400
./emulator.sh stop
```

Las capturas van a `captures/` (ignorado por git). En `docs/capturas/` hay una
selección de las fases 3–6 en modo demostración. Para añadir el widget, abre
Ajustes y pulsa «Añadir widget a la pantalla de inicio»; el lanzador muestra el
diálogo de confirmación.

## Notas

- Se usa `-no-window`, `-gpu off` y `-no-snapshot` para que funcione headless
  dentro de Podman rootless.
- El modo ventana con Wayland no está verificado. Plan B: XWayland; Plan C:
  capturas + `adb shell input tap`.
- `./emulator.sh start` elimina los ficheros `.lock` del AVD antes de arrancar;
  un cierre abrupto los deja y el emulador se niega a iniciar.
- La imagen necesita unos 3 GB adicionales (emulador + system image).
