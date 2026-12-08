# Traspaso — lee esto primero

Trabajo pendiente en este repo. **Las fases 0–7 están implementadas** y la
**v0.3.0 está publicada**: release firmada, R8, APK/AAB, widget y traducciones.
El repositorio es público (GPLv3) y la clave API se introduce a mano en Ajustes.

## Orden de lectura

1. **`PLAN.md`** — todo: objetivo, decisiones cerradas, API, stack, arquitectura,
   fases y criterios de aceptación. Es largo a propósito; es la especificación.
2. **`AGENTS.md`** — reglas de trabajo y qué no instalar.

## Antes de escribir una línea de código

El usuario ya dio el visto bueno para la Fase 0. Para las siguientes fases,
cada cambio sigue siendo una rama y una PR; no crear ramas de implementación
sin petición.

## Puesta en marcha en un equipo nuevo (resumen)

```sh
# 1. Cuenta correcta de GitHub (el repo es privado, vive en mutenroid)
gh auth status          # mutenroid debe ser la ACTIVA
gh auth switch -u mutenroid

# 2. Este repo
git clone https://github.com/mutenroid/meteosix-android.git ~/dev/meteosix-android
cd ~/dev/meteosix-android

# 3. La extensión de referencia, CONGELADA en v1.2.0 (es la especificación)
export GH_TOKEN=$(gh auth token --user mutenroid)
git clone https://github.com/mutenroid/meteosix-weather.git ~/dev/meteosix-weather
cd ~/dev/meteosix-weather && git checkout v1.2.0

# 4. Podman funcionando
podman --version
podman run --rm docker.io/library/eclipse-temurin:21-jdk java -version   # OpenJDK 21

# 5. Publicar una versión nueva
# El repo es público; ver docs/distribucion.md y actualizar versionCode/tag.
```

Detalle completo en la **sección 12** de `PLAN.md`.

## No hace falta instalar

Android Studio, SDK de Android, Gradle, JDK, `gjs`, GNOME ni Node en el host.
Todo el stack de compilación va en un contenedor Podman.

Tampoco hace falta clave de API para desarrollar: los tests usan un fixture.

## Reglas que no se negocian

- Cada cambio, **una rama y una PR**.
- **No mergear ni etiquetar** sin petición explícita del usuario.
- Commits en español, Conventional Commits.
- Si algo no se ha verificado, decirlo.
