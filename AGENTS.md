# AGENTS.md

Guía de entrada para agentes (OpenCode). **Lee `PLAN.md` completo antes de
tocar nada**: contiene el objetivo, las decisiones cerradas, la arquitectura y
las fases de trabajo.

## Estado

Plan revisado (v3) y aprobado. **Fases 0–7 implementadas** y **v0.4.0
publicada**: release firmada con R8, APK/AAB, widget y traducción al gallego.
El repositorio es público (GPLv3). La **clave API de MeteoSix nunca se
commitea**: cada usuario la introduce en Ajustes.

El usuario ya dio el visto bueno para empezar. Cada fase sigue siendo una rama
y una PR; no se mergea ni se etiqueta sin petición explícita.

## Este trabajo se hace en otro equipo

La implementación **no** se hace en la máquina donde se escribió el plan. No
des por hecho nada instalado. Antes de empezar:

1. `gh auth status` → **`mutenroid`** debe ser la cuenta activa.
2. Clonar la extensión de referencia **en `v1.2.0`** (es la especificación).
3. `podman --version` y `podman run --rm docker.io/library/eclipse-temurin:21-jdk java -version`.

Los pasos completos están en la **sección 12** de `PLAN.md`. No los resumas de
memoria: léelos.

## Qué NO hace falta instalar en el host

Android Studio, SDK de Android, Gradle, JDK, `gjs`, GNOME ni Node. Todo el stack
va en el contenedor. Ver sección 12bis de `PLAN.md`.

Tampoco hace falta una clave API para desarrollar: los tests usan un fixture
sintético local.

## Reglas de trabajo (no negociables)

1. **Cada cambio que pida el usuario es una rama y una PR.** Nunca commit
   directo a `main`.
2. **No mergees ni etiquetes versión** hasta que el usuario lo pida
   explícitamente. Aunque los tests estén en verde.
3. Commits en español, imperativo, [Conventional Commits][cc]
   (`feat:`, `fix:`, `docs:`, `build:`, `chore:`…).
4. Toda decisión nueva se documenta en `PLAN.md` o en `docs/`.
5. Si algo no se ha podido verificar, **dilo**. No des por hecho que funciona.
6. Identidad de git: `mutenroid <1957796+mutenroid@users.noreply.github.com>`.

## Entorno

- **Todo se compila en Podman rootless.** No instalar SDK, Gradle ni JDK en el
  host.
- El JDK del host puede ser incompatible (p. ej. 25) y no se toca. El JDK 21 va
  dentro de la imagen.
- SELinux en *Enforcing*: montar los volúmenes con `:Z`.
- `sudo` pide contraseña: cualquier instalación en el host la hace el usuario.

## Proyecto de referencia

La extensión de GNOME Shell es la especificación funcional, **congelada en
`v1.2.0`**:

```sh
export GH_TOKEN=$(gh auth token --user mutenroid)
git clone https://github.com/mutenroid/meteosix-weather.git ~/dev/meteosix-weather
cd ~/dev/meteosix-weather && git checkout v1.2.0
```

De ahí salen el parser, los iconos, los textos, `tests/fixtures/forecast.json`
y los casos de test que hay que portar a Kotlin. Ver secciones 3 y 12ter de
`PLAN.md`.

Se portan **`tests/parser.test.js`** (43 comprobaciones) y
**`tests/locations.test.js`**, sin red ni clave. `tests/api.test.js` es una
prueba manual contra el servicio real y no se porta.

## Antes de cada PR

- `./build.sh test` en verde.
- `./build.sh lint` sin errores.
- `CHANGELOG.md` actualizado si el cambio es visible para el usuario.
- Descripción de la PR con: qué cambia, cómo se ha verificado, y qué queda
  pendiente.

[cc]: https://www.conventionalcommits.org/es/v1.0.0/
