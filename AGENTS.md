# AGENTS.md

Guía de entrada para agentes (OpenCode). **Lee `PLAN.md` completo antes de
tocar nada**: contiene el objetivo, las decisiones cerradas, la arquitectura y
las fases de trabajo.

## Estado

Plan revisado (v2) y aprobado. **Implementación no iniciada.**

**El usuario dará el visto bueno explícito antes de empezar.** No crear ramas
de implementación ni tocar código hasta entonces.

Empieza por la Fase 0 de `PLAN.md` cuando recibas ese visto bueno.

## Reglas de trabajo (no negociables)

1. **Cada cambio que pida el usuario es una rama y una PR.** Nunca commit
   directo a `main`.
2. **No mergees ni etiquetes versión** hasta que el usuario lo pida
   explícitamente. Aunque los tests estén en verde.
3. Commits en español, imperativo, [Conventional Commits][cc]
   (`feat:`, `fix:`, `docs:`, `build:`, `chore:`…).
4. Toda decisión nueva se documenta en `PLAN.md` o en `docs/`.
5. Si algo no se ha podido verificar, **dilo**. No des por hecho que funciona.

## Entorno

- **Todo se compila en Podman rootless.** No instalar SDK, Gradle ni JDK en el
  host.
- El JDK del host puede ser incompatible (p. ej. 25) y no se toca. El JDK 21 va
  dentro de la imagen.
- SELinux en *Enforcing*: montar los volúmenes con `:Z`.
- `sudo` pide contraseña: cualquier instalación en el host la hace el usuario.

## Proyecto de referencia

La extensión de GNOME Shell es la especificación funcional:

```sh
export GH_TOKEN=$(gh auth token --user mutenroid)
git clone https://github.com/mutenroid/meteosix-weather.git ~/dev/meteosix-weather
```

De ahí salen el parser, los iconos, los textos, `tests/fixtures/forecast.json`
y los casos de test que hay que portar a Kotlin. Ver sección 3 de `PLAN.md`.

## Antes de cada PR

- `./build.sh test` en verde.
- `./build.sh lint` sin errores.
- `CHANGELOG.md` actualizado si el cambio es visible para el usuario.
- Descripción de la PR con: qué cambia, cómo se ha verificado, y qué queda
  pendiente.

[cc]: https://www.conventionalcommits.org/es/v1.0.0/
