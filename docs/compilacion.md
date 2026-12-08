# Compilación

Todo el stack vive en un contenedor Podman rootless. En el host **no** hace
falta Android Studio, el SDK, Gradle ni un JDK.

## Requisitos

- Podman 5 o superior, en modo rootless.
- Unos 6 GB libres para la imagen, el SDK y la caché de Gradle.
- Red en la primera compilación (imagen base, SDK y dependencias de Maven).

## Uso

```sh
./build.sh assembleDebug   # APK de depuración en dist/meteosix-debug.apk
./build.sh test            # tests unitarios
./build.sh lint            # Android Lint
./build.sh bundleRelease   # AAB de release en dist/
```

La primera ejecución construye la imagen `localhost/meteosix-android-builder`
y descarga el SDK. Las siguientes reutilizan la imagen y el volumen de Gradle
`meteosix-gradle`.

## Qué hay dentro

- JDK 21 (`eclipse-temurin:21-jdk`).
- `cmdline-tools` 24.0.
- `platform-tools`, `platforms;android-37.1` y `build-tools;37.0.0`.
- AGP 9.5.3, Gradle 9.9.3 y Kotlin 2.4.21, fijados en
  `gradle/libs.versions.toml` y en el wrapper.

El proyecto se monta en `/workspace` con `:Z` (SELinux en *Enforcing*). La
caché de Gradle va al volumen `meteosix-gradle`; `HOME` y `GRADLE_USER_HOME`
apuntan ahí para que el usuario del contenedor tenga permisos.

## Detalles que importan

- **No crear `local.properties`.** El SDK se localiza por `ANDROID_HOME` /
  `ANDROID_SDK_ROOT`; una ruta del host rompería el build.
- **`compileSdk 37.1`** se declara con `compileSdk = 37` y
  `compileSdkMinor = 1`. Las librerías exigen 37 como mínimo.
- **AGP 9 usa *built-in Kotlin*.** No se aplica `org.jetbrains.kotlin.android`.
  El plugin de Compose fija la versión de Kotlin del build.
- **Sin `local.properties`, sin SDK en el host y sin Gradle en el host.**

## Firma de release

El keystore de release se creó en `~/keystores/meteosix/release.jks`, fuera del
repositorio, junto a `keystore.properties` y `LEEME.txt` (permisos 600). Hay que
guardar una copia offline: si se pierde, no se podrán publicar actualizaciones
con la misma firma. No se commitea ni se copia dentro del proyecto.

La configuración de firma se conectará en la Fase 7.

## Limpiar

```sh
podman rmi localhost/meteosix-android-builder:latest
podman volume rm meteosix-gradle
```

## Problemas frecuentes

- **Permisos en `.gradle` o `build/`:** comprobar que se está usando
  `--userns=keep-id` (lo hace `build.sh`).
- **SELinux:** si aparece un error de contexto, revisar que el montaje lleva
  `:Z`.
- **Build en frío lento:** la primera vez descarga imagen, SDK y dependencias;
  las siguientes usan la caché.
- **`compileSdk 37.1` no encontrado:** verificar que la imagen tiene
  `platforms;android-37.1`; reconstruirla si se cambió el `Containerfile`.
